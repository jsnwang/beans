package com.moo.beans.data

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val GEMINI_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

private const val PROMPT = """You are a receipt parser. Look at this receipt image and extract the customer's line items plus the tip and tax printed on the receipt.

Return an object with:
- items: array of {description, price}
  - description: the item name, including modifiers, combined into one short string
  - price: the line total in dollars, as a number
- tip: the tip/gratuity total in dollars that appears on the receipt as the one the customer actually paid (handwritten in, pre-charged, or auto-gratuity). OMIT this field if no tip line appears, or if the receipt only prints suggested-tip amounts (e.g. "15% = ${'$'}X, 18% = ${'$'}Y, 20% = ${'$'}Z").
- tax: the tax/GST/HST/VAT total in dollars. OMIT if not present.
- name: a short name for this receipt. Prefer the business/restaurant/store name printed on the receipt. If no name is legible, invent a short descriptive name from the items instead (e.g. "Coffee & pastries", "Grocery run"). Keep it under 30 characters. OMIT only if the image has neither a legible name nor any items.

Skip these completely from items: subtotals, totals, payment lines (cash/card/visa/etc.), vendor info (it belongs in name, not items), table or server numbers, dates, phone numbers, addresses, discount or coupon lines, rounding adjustments, thank-you messages.

If a single ordered item spans multiple visual lines, combine them into one description.
If the receipt is unreadable or contains no orderable items, return {"items": []}.

Return ONLY the JSON object described by the schema."""

class GeminiReceiptScanner(
    private val config: GeminiConfig,
    private val httpClient: HttpClient,
) : ReceiptScanner {

    private val log = Logger.withTag("ReceiptScanner")

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun scan(jpeg: ByteArray): ScannedReceipt {
        if (!config.isConfigured) {
            throw ReceiptScanException("Receipt scanning is not configured (missing API key).")
        }
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = PROMPT),
                        GeminiPart(
                            inlineData = GeminiInlineData(
                                mimeType = "image/jpeg",
                                data = Base64.encode(jpeg),
                            ),
                        ),
                    ),
                ),
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                responseSchema = RECEIPT_SCHEMA,
            ),
            safetySettings = PERMISSIVE_SAFETY_SETTINGS,
        )

        val rawBody: String = try {
            httpClient.post("$GEMINI_ENDPOINT?key=${config.apiKey}") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.bodyAsText()
        } catch (e: ClientRequestException) {
            throw mapClientError(e.response.status, e)
        } catch (e: ServerResponseException) {
            throw ReceiptScanException("Gemini server error (${e.response.status.value}). Try again.", e)
        } catch (e: IOException) {
            throw ReceiptScanException("No internet connection.", e)
        }

        val response: GeminiResponse = try {
            LENIENT_JSON.decodeFromString(GeminiResponse.serializer(), rawBody)
        } catch (e: SerializationException) {
            log.w { "Failed to deserialize Gemini response: $rawBody" }
            throw ReceiptScanException("Unexpected response format from Gemini.", e)
        }

        response.error?.let { err ->
            log.w { "Gemini returned error body: $rawBody" }
            val tag = err.status ?: err.code?.toString() ?: "error"
            throw ReceiptScanException("Gemini error ($tag): ${err.message ?: "unknown"}")
        }
        response.promptFeedback?.blockReason?.let { reason ->
            log.w { "Gemini blocked the prompt ($reason): $rawBody" }
            throw ReceiptScanException("Receipt blocked by Gemini safety filter ($reason).")
        }

        val candidate = response.candidates.firstOrNull() ?: run {
            log.w { "Gemini returned no candidates: $rawBody" }
            throw ReceiptScanException("Empty response from Gemini.")
        }

        val text = candidate.content?.parts?.firstOrNull()?.text ?: run {
            log.w { "Gemini candidate had no text (finishReason=${candidate.finishReason}): $rawBody" }
            val reason = candidate.finishReason ?: "unknown"
            throw ReceiptScanException("Model returned no text (finishReason: $reason).")
        }

        val data = try {
            LENIENT_JSON.decodeFromString<GeminiReceiptData>(text)
        } catch (e: SerializationException) {
            log.w { "Could not parse receipt JSON. Raw text: $text" }
            throw ReceiptScanException("Could not parse receipt from response.", e)
        }

        val cleanedItems = data.items
            .filter { it.description.isNotBlank() && it.price > 0.0 }
            .map { LineItem(description = it.description.trim(), price = it.price) }

        return ScannedReceipt(
            items = cleanedItems,
            tip = data.tip?.takeIf { it > 0.0 },
            tax = data.tax?.takeIf { it > 0.0 },
            name = data.name?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    private fun mapClientError(status: HttpStatusCode, cause: Throwable): ReceiptScanException = when (status) {
        HttpStatusCode.Forbidden, HttpStatusCode.Unauthorized ->
            ReceiptScanException("API key rejected. Check your Gemini key restrictions.", cause)
        HttpStatusCode.TooManyRequests ->
            ReceiptScanException("Daily quota reached. Try again later.", cause)
        else -> ReceiptScanException("Request failed (${status.value}).", cause)
    }

    private companion object {
        val LENIENT_JSON = Json { ignoreUnknownKeys = true; isLenient = true }
    }
}
