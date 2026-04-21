package com.thesystem.core.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.*

// ─────────────────────────────────────────────────────────────────────────────
// CODEFORCES API
// Docs: https://codeforces.com/apiHelp
// ─────────────────────────────────────────────────────────────────────────────

interface CodeforcesApiService {
    @GET("user.status")
    suspend fun getUserStatus(
        @Query("handle") handle: String,
        @Query("from") from: Int = 1,
        @Query("count") count: Int = 50
    ): Response<CfStatusResponse>
}

@JsonClass(generateAdapter = true)
data class CfStatusResponse(
    @Json(name = "status") val status: String,
    @Json(name = "result") val result: List<CfSubmission>?
)

@JsonClass(generateAdapter = true)
data class CfSubmission(
    @Json(name = "id") val id: Long,
    @Json(name = "creationTimeSeconds") val creationTimeSeconds: Long,
    @Json(name = "verdict") val verdict: String?,
    @Json(name = "programmingLanguage") val programmingLanguage: String,
    @Json(name = "problem") val problem: CfProblem
)

@JsonClass(generateAdapter = true)
data class CfProblem(
    @Json(name = "contestId") val contestId: Int?,
    @Json(name = "index") val index: String,
    @Json(name = "name") val name: String,
    @Json(name = "rating") val rating: Int?
)

// Extension: check if submission qualifies for quest verification
fun CfSubmission.isAcceptedPython(): Boolean =
    verdict == "OK" && programmingLanguage.contains("python", ignoreCase = true)

fun CfSubmission.isAfter(timestampMs: Long): Boolean =
    creationTimeSeconds * 1000 > timestampMs

// ─────────────────────────────────────────────────────────────────────────────
// COMPANION WEB APP API
// Next.js on Vercel — lectures + profile bridge
// ─────────────────────────────────────────────────────────────────────────────

interface CompanionApiService {
    @GET("api/lectures")
    suspend fun getLectures(
        @Header("Authorization") bearerToken: String,
        @Query("hunter_id") hunterId: String,
        @Query("since") sinceMs: Long? = null
    ): Response<CompanionLecturesResponse>

    @GET("api/hunter/{hunterId}/profile")
    suspend fun getHunterProfile(
        @Header("Authorization") bearerToken: String,
        @Path("hunterId") hunterId: String
    ): Response<CompanionHunterProfile>
}

@JsonClass(generateAdapter = true)
data class CompanionLecturesResponse(
    @Json(name = "lectures") val lectures: List<CompanionLecture>
)

@JsonClass(generateAdapter = true)
data class CompanionLecture(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "channel") val channel: String,
    @Json(name = "duration_min") val durationMin: Int,
    @Json(name = "track_type") val trackType: String,
    @Json(name = "watched_at") val watchedAtMs: Long
)

@JsonClass(generateAdapter = true)
data class CompanionHunterProfile(
    @Json(name = "hunter_id") val hunterId: String,
    @Json(name = "total_lectures") val totalLectures: Int,
    @Json(name = "total_minutes") val totalMinutes: Int
)

// ─────────────────────────────────────────────────────────────────────────────
// GEMMA 4 CLOUD API
// Google Generative Language API
// ─────────────────────────────────────────────────────────────────────────────

interface GemmaApiService {
    @POST("v1beta/models/gemma-3-27b-it:generateContent")
    suspend fun generateContent(
        @Body request: GemmaRequest
    ): Response<GemmaResponse>
}

@JsonClass(generateAdapter = true)
data class GemmaRequest(
    @Json(name = "system_instruction") val systemInstruction: GemmaContent,
    @Json(name = "contents") val contents: List<GemmaContent>,
    @Json(name = "generationConfig") val generationConfig: GemmaGenerationConfig = GemmaGenerationConfig()
)

@JsonClass(generateAdapter = true)
data class GemmaContent(
    @Json(name = "parts") val parts: List<GemmaPart>,
    @Json(name = "role") val role: String? = null
)

@JsonClass(generateAdapter = true)
data class GemmaPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GemmaGenerationConfig(
    @Json(name = "temperature") val temperature: Float = 0.3f,  // low = deterministic eval
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int = 512,
    @Json(name = "responseMimeType") val responseMimeType: String = "application/json"
)

@JsonClass(generateAdapter = true)
data class GemmaResponse(
    @Json(name = "candidates") val candidates: List<GemmaCandidate>?
)

@JsonClass(generateAdapter = true)
data class GemmaCandidate(
    @Json(name = "content") val content: GemmaContent
)

// Expected JSON shape returned by Gemma 4 for anti-cheat eval:
// { "score": 8.5, "pass": true, "feedback": "Good explanation of..." }

@JsonClass(generateAdapter = true)
data class EvalResult(
    @Json(name = "score") val score: Float,
    @Json(name = "pass") val pass: Boolean,
    @Json(name = "feedback") val feedback: String
)

// System prompt constants
object GemmaPrompts {
    const val ANTI_CHEAT_SYSTEM = """
You are a strict technical evaluator for a self-improvement system.
The user has watched an educational lecture and submitted a summary.
Your job: evaluate their comprehension on a scale of 0.0 to 10.0.

Scoring rules:
- 0-3: Vague, generic, or clearly copied. No technical substance.
- 4-6: Some correct points but shallow. Missing key concepts.
- 7-8: Solid understanding. Key concepts explained in own words.
- 9-10: Deep understanding. Can explain implications and edge cases.

Pass threshold: 7.0

ALWAYS respond with ONLY valid JSON in this exact format:
{"score": <float>, "pass": <boolean>, "feedback": "<one sentence of specific feedback>"}

Do not include any other text, markdown, or explanation outside the JSON.
"""

    const val MICRO_QUEST_SYSTEM = """
You are the System Administrator for a gamified learning engine.
Generate personalized micro-quests based on the hunter's weak areas and available time.

ALWAYS respond with ONLY valid JSON array in this exact format:
[
  {
    "title": "<specific actionable quest title>",
    "type": "<DSA|ML|CIVIL|YT_LECTURE|PROJECT>",
    "severity": "<S|A|B|C|D>",
    "xp_reward": <int>,
    "hp_penalty": <int>,
    "verification_method": "<CF_API|CODECHEF_SCRAPE|AI_EVAL|COMPANION_API|MANUAL>",
    "description": "<1-2 sentence description>",
    "estimated_minutes": <int>
  }
]

Generate exactly 3 quests. No other text outside the JSON array.
"""

    const val DAILY_DEBRIEF_SYSTEM = """
You are a harsh but fair mentor reviewing a hunter's daily performance log.
Be direct. Identify patterns. Name what was avoided. Recommend tomorrow's priority.
Keep the response under 150 words. Plain text only — no markdown, no bullet points.
"""
}
