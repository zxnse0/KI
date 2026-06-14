package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class ThinkingConfig(
    @Json(name = "thinkingLevel") val thinkingLevel: String
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    @Json(name = "responseMimeType") val responseMimeType: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "thinkingConfig") val thinkingConfig: ThinkingConfig? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: Content? = null,
    @Json(name = "finishReason") val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>? = null
)

// Our custom parsed AI command response
@JsonClass(generateAdapter = true)
data class KanVoiceCommand(
    @Json(name = "action") val action: String, // "CREATE", "DELETE", "COMPLETE", "LIST", "CLEAR_COMPLETED", "NONE"
    @Json(name = "title") val title: String? = null,
    @Json(name = "category") val category: String? = null, // "Work", "Personal", "Shopping", "Ideas"
    @Json(name = "taskId") val taskId: Int? = null,
    @Json(name = "speech_reply") val speechReply: String // the direct text reply message to speak/display
)
