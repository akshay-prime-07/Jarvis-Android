package com.akshay.jarvis

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class GeminiClient {
    data class IntentResult(
        val kind: String,
        val response: String,
        val appName: String = "",
        val packageName: String = "",
        val phoneNumber: String = "",
        val message: String = "",
        val url: String = "",
        val query: String = ""
    )

    fun interpret(command: String): IntentResult {
        val key = BuildConfig.GEMINI_API_KEY
        require(key.isNotBlank()) { "Gemini API key missing. Add GEMINI_API_KEY to AndroidPort/local.properties and sync Gradle." }

        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${BuildConfig.GEMINI_MODEL}:generateContent?key=$key"
        val instruction = """You are the command parser for an Android voice assistant named JARVIS.
Return ONLY valid JSON with keys: kind, response, appName, packageName, phoneNumber, message, url, query.
Allowed kind values: reply, open_app, call, sms, open_url, web_search.
For ordinary questions use reply and put a concise spoken answer in response.
For opening an app use open_app; appName is the human app name and packageName may be empty if unknown.
For calling use call and phoneNumber only when the user clearly supplied a number. Do not invent contact numbers.
For SMS use sms, phoneNumber only if explicitly supplied, and message as dictated text. Never claim it was sent.
For web searches use web_search and query. For a specific website use open_url and url.
Never choose actions unrelated to the user's command. If required information is missing, use reply and ask one short clarification.
User command: $command"""

        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction)))))
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val raw = stream.bufferedReader().use { it.readText() }
            if (conn.responseCode !in 200..299) error("Gemini API error ${conn.responseCode}: $raw")
            val text = JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            val cleaned = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val json = JSONObject(cleaned)
            return IntentResult(
                kind = json.optString("kind", "reply"),
                response = json.optString("response", "Okay."),
                appName = json.optString("appName"),
                packageName = json.optString("packageName"),
                phoneNumber = json.optString("phoneNumber"),
                message = json.optString("message"),
                url = json.optString("url"),
                query = json.optString("query")
            )
        } finally {
            conn.disconnect()
        }
    }
}
