package com.moo.beans.data

import ai.nobodywho.Chat
import ai.nobodywho.Prompt
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.TimeSource

internal const val SYSTEM_PROMPT =
    "You are a receipt parser. Look at the receipt image and extract the customer's line items plus " +
        "the tip, tax, and a short name for the receipt. Reply with ONLY a single JSON object — no " +
        "prose, no markdown fences — of exactly this shape:\n" +
        "{\"items\":[{\"description\":string,\"price\":number}],\"tip\":number|null," +
        "\"tax\":number|null,\"name\":string|null}\n" +
        "Rules:\n" +
        "- items: each ordered item with its line-total price in dollars as a number.\n" +
        "- Exclude subtotals, totals, payment lines, taxes, tips, discounts, and vendor info from items.\n" +
        "- tip: the gratuity actually paid, or null if none is printed.\n" +
        "- tax: the tax/GST/HST/VAT total, or null if none.\n" +
        "- name: the store/restaurant name if legible, otherwise a short name guessed from the items.\n" +
        "- Use null (not 0) when a value is absent. Output nothing but the JSON object."

private const val USER_PROMPT = "Extract this receipt as JSON."

/**
 * On-device [ReceiptScanner] backed by NobodyWho. Writes the JPEG to a temp file (vision input is a
 * path), runs the warm [Chat], and parses the JSON reply leniently (NobodyWho's Kotlin API can't
 * grammar-constrain output, so we tolerate stray prose + retry once). The user reviews items in the
 * wizard, which absorbs the occasional misread.
 */
class NobodyWhoReceiptScanner(
    private val context: Context,
    private val loader: NobodyWhoModelLoader,
    private val modelState: StateFlow<ModelState>,
) : ReceiptScanner {

    private val log = Logger.withTag("ReceiptScanner")

    override suspend fun scan(jpeg: ByteArray): ScannedReceipt {
        if (modelState.value !is ModelState.Ready) {
            throw ReceiptScanException("The offline scanning model is still downloading.")
        }
        val tmp = File.createTempFile("receipt", ".jpg", context.cacheDir)
            .apply { writeBytes(downscaleJpeg(jpeg)) }
        try {
            // First scan loads the ~3.3 GB model into RAM (silent + slow on CPU); warm afterwards.
            log.i { "Loading model into memory — first scan can take a while on CPU…" }
            val loadStart = TimeSource.Monotonic.markNow()
            val chat = loader.chat()
            log.i { "Model ready in ${loadStart.elapsedNow()}; running scan…" }

            chat.resetHistory()
            val reply = askWithHeartbeat(chat, Prompt(Prompt.Text(USER_PROMPT), Prompt.Image(tmp.absolutePath)), "scan")
            parse(reply)?.let { return it }

            // One retry — the VLM occasionally wraps or truncates the JSON.
            log.i { "Reply wasn't valid JSON; retrying once…" }
            chat.resetHistory()
            val retry = askWithHeartbeat(
                chat,
                Prompt(Prompt.Text("$USER_PROMPT Reply with ONLY the JSON object."), Prompt.Image(tmp.absolutePath)),
                "retry",
            )
            return parse(retry)
                ?: throw ReceiptScanException("Couldn't read the receipt. Try again or add items manually.")
        } catch (e: CancellationException) {
            // The caller (camera screen) cancelled — user hit Cancel, backed out, or navigated away.
            // This is not a scan failure; let it propagate so structured concurrency stays intact.
            log.i { "Scan cancelled by caller after ${e.message ?: "no message"}" }
            throw e
        } catch (e: ReceiptScanException) {
            throw e
        } catch (e: Exception) {
            log.w(e) { "On-device scan failed" }
            throw ReceiptScanException("Scanning failed: ${e.message ?: "unknown error"}", e)
        } finally {
            tmp.delete()
        }
    }

    /**
     * Streams the reply token-by-token instead of waiting on [completed], logging a heartbeat so
     * `adb logcat -s ReceiptScanner` shows the scan is alive (first token = image prefill finished;
     * periodic counts = generation speed). Accumulates the tokens into the full reply string.
     */
    private suspend fun askWithHeartbeat(chat: Chat, prompt: Prompt, label: String): String {
        val sb = StringBuilder()
        var tokens = 0
        val start = TimeSource.Monotonic.markNow()
        // The gap between here and the first token is the image prefill — the slowest CPU step, with
        // no output. If logcat sits here a long time it's prefilling, not hung.
        log.i { "[$label] prefilling image + prompt (no output until generation starts; slow on CPU)…" }
        chat.ask(prompt).asFlow().collect { token ->
            if (tokens == 0) {
                log.i { "[$label] first token after ${start.elapsedNow()} — image prefilled, now generating…" }
            }
            sb.append(token)
            tokens++
            if (tokens % 20 == 0) {
                val secs = start.elapsedNow().inWholeMilliseconds / 1000.0
                val rate = if (secs > 0) tokens / secs else 0.0
                log.i { "[$label] $tokens tokens, ${secs.toInt()}s elapsed (~${rate.toInt()} tok/s)…" }
            }
        }
        log.i { "[$label] complete: $tokens tokens in ${start.elapsedNow()}" }
        return sb.toString()
    }

    private fun parse(text: String): ScannedReceipt? {
        val json = extractJsonObject(text) ?: return null
        val data = runCatching { LENIENT.decodeFromString<OnDeviceReceiptData>(json) }.getOrNull() ?: return null
        val items = data.items
            .filter { it.description.isNotBlank() && it.price > 0.0 }
            .map { LineItem(description = it.description.trim(), price = it.price) }
        if (items.isEmpty() && data.name.isNullOrBlank()) return null
        return ScannedReceipt(
            items = items,
            tip = data.tip?.takeIf { it > 0.0 },
            tax = data.tax?.takeIf { it > 0.0 },
            name = data.name?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    /**
     * Shrinks the photo so its longest side is [maxDim]px before sending. Receipt photos are huge and
     * a vision model's token count scales with pixels, so this keeps the prompt inside the context
     * window and makes inference much faster, while staying legible for OCR. Falls back to the
     * original bytes if decoding fails.
     */
    private fun downscaleJpeg(jpeg: ByteArray, maxDim: Int = 1280, quality: Int = 90): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return jpeg
        if (longest <= maxDim) return jpeg

        // Coarse power-of-two downsample at decode, then exact scale to maxDim.
        var sample = 1
        while (longest / (sample * 2) >= maxDim) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size,
            BitmapFactory.Options().apply { inSampleSize = sample }) ?: return jpeg

        val curLongest = maxOf(decoded.width, decoded.height)
        val scaled = if (curLongest > maxDim) {
            val f = maxDim.toFloat() / curLongest
            Bitmap.createScaledBitmap(decoded, (decoded.width * f).toInt(), (decoded.height * f).toInt(), true)
        } else decoded

        return ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    }

    /** The reply may wrap JSON in prose/markdown — grab the outermost object. */
    private fun extractJsonObject(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start in 0 until end) text.substring(start, end + 1) else null
    }

    private companion object {
        val LENIENT = Json { ignoreUnknownKeys = true; isLenient = true }
    }
}

@Serializable
private data class OnDeviceReceiptData(
    val items: List<OnDeviceItem> = emptyList(),
    val tip: Double? = null,
    val tax: Double? = null,
    val name: String? = null,
)

@Serializable
private data class OnDeviceItem(
    val description: String = "",
    val price: Double = 0.0,
)
