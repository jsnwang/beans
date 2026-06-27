package com.moo.beans.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

@Serializable
internal data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val safetySettings: List<GeminiSafetySetting>? = null,
)

@Serializable
internal data class GeminiContent(
    val parts: List<GeminiPart>,
)

@Serializable
internal data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: GeminiInlineData? = null,
)

@Serializable
internal data class GeminiInlineData(
    @SerialName("mime_type") val mimeType: String,
    val data: String,
)

@Serializable
internal data class GeminiGenerationConfig(
    @SerialName("response_mime_type") val responseMimeType: String? = null,
    @SerialName("response_schema") val responseSchema: JsonElement? = null,
)

@Serializable
internal data class GeminiSafetySetting(
    val category: String,
    val threshold: String,
)

@Serializable
internal data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val promptFeedback: GeminiPromptFeedback? = null,
    val error: GeminiError? = null,
)

@Serializable
internal data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null,
)

@Serializable
internal data class GeminiPromptFeedback(
    val blockReason: String? = null,
)

@Serializable
internal data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)

@Serializable
internal data class GeminiItem(
    val description: String,
    val price: Double,
)

@Serializable
internal data class GeminiReceiptData(
    val items: List<GeminiItem> = emptyList(),
    val tip: Double? = null,
    val tax: Double? = null,
    val name: String? = null,
)

internal val RECEIPT_SCHEMA: JsonElement = buildJsonObject {
    put("type", JsonPrimitive("OBJECT"))
    put("properties", buildJsonObject {
        put("items", buildJsonObject {
            put("type", JsonPrimitive("ARRAY"))
            put("items", buildJsonObject {
                put("type", JsonPrimitive("OBJECT"))
                put("properties", buildJsonObject {
                    put("description", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                    put("price", buildJsonObject { put("type", JsonPrimitive("NUMBER")) })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("description"))
                    add(JsonPrimitive("price"))
                })
            })
        })
        put("tip", buildJsonObject {
            put("type", JsonPrimitive("NUMBER"))
            put("nullable", JsonPrimitive(true))
        })
        put("tax", buildJsonObject {
            put("type", JsonPrimitive("NUMBER"))
            put("nullable", JsonPrimitive(true))
        })
        put("name", buildJsonObject {
            put("type", JsonPrimitive("STRING"))
            put("nullable", JsonPrimitive(true))
        })
    })
    put("required", buildJsonArray {
        add(JsonPrimitive("items"))
    })
}

internal val PERMISSIVE_SAFETY_SETTINGS: List<GeminiSafetySetting> = listOf(
    GeminiSafetySetting("HARM_CATEGORY_HARASSMENT", "BLOCK_NONE"),
    GeminiSafetySetting("HARM_CATEGORY_HATE_SPEECH", "BLOCK_NONE"),
    GeminiSafetySetting("HARM_CATEGORY_SEXUALLY_EXPLICIT", "BLOCK_NONE"),
    GeminiSafetySetting("HARM_CATEGORY_DANGEROUS_CONTENT", "BLOCK_NONE"),
)
