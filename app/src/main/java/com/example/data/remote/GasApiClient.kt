package com.example.data.remote

import com.example.data.model.BackendResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GasApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val plainTextJson = "text/plain;charset=utf-8".toMediaType()

    suspend fun get(
        baseUrl: String,
        action: String,
        params: Map<String, String> = emptyMap(),
        token: String? = null
    ): BackendResult = withContext(Dispatchers.IO) {
        try {
            val httpUrl = baseUrl.trim().toHttpUrlOrNull()
                ?: return@withContext BackendResult(
                    success = false,
                    message = "Invalid Apps Script URL",
                    usedDemoFallback = true
                )
            val urlBuilder = httpUrl.newBuilder().addQueryParameter("action", action)
            if (!token.isNullOrBlank()) {
                urlBuilder.addQueryParameter("token", token)
            }
            params.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext BackendResult(
                        success = false,
                        rawJson = body,
                        message = "HTTP ${response.code}",
                        usedDemoFallback = true
                    )
                }
                val looksLikeJson = body.trimStart().startsWith("{") || body.trimStart().startsWith("[")
                if (!looksLikeJson) {
                    return@withContext BackendResult(
                        success = false,
                        rawJson = body,
                        message = "Non-JSON response from backend",
                        usedDemoFallback = true
                    )
                }
                val isOk = runCatching {
                    if (body.trimStart().startsWith("{")) {
                        val obj = JSONObject(body)
                        obj.optBoolean("success", obj.optString("status", "ok") != "error")
                    } else true
                }.getOrDefault(true)
                BackendResult(
                    success = isOk,
                    rawJson = body,
                    message = if (isOk) "Synced" else "Backend reported error",
                    usedDemoFallback = !isOk
                )
            }
        } catch (e: Exception) {
            BackendResult(
                success = false,
                message = e.localizedMessage ?: "Network unavailable",
                usedDemoFallback = true
            )
        }
    }

    suspend fun post(
        baseUrl: String,
        action: String,
        payload: JSONObject,
        token: String? = null
    ): BackendResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = baseUrl.trim()
            if (trimmed.toHttpUrlOrNull() == null) {
                return@withContext BackendResult(
                    success = false,
                    message = "Invalid Apps Script URL",
                    usedDemoFallback = true
                )
            }
            val bodyObj = JSONObject(payload.toString())
            bodyObj.put("action", action)
            if (!token.isNullOrBlank() && !bodyObj.has("token")) {
                bodyObj.put("token", token)
            }
            val requestBody = bodyObj.toString().toRequestBody(plainTextJson)
            val request = Request.Builder()
                .url(trimmed)
                .post(requestBody)
                .header("Content-Type", "text/plain;charset=utf-8")
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext BackendResult(
                        success = false,
                        rawJson = body,
                        message = "HTTP ${response.code}",
                        usedDemoFallback = true
                    )
                }
                val looksLikeJson = body.trimStart().startsWith("{") || body.trimStart().startsWith("[")
                if (!looksLikeJson) {
                    return@withContext BackendResult(
                        success = false,
                        rawJson = body,
                        message = "Non-JSON response",
                        usedDemoFallback = true
                    )
                }
                val ok = runCatching {
                    if (body.trimStart().startsWith("{")) {
                        val obj = JSONObject(body)
                        obj.optBoolean("success", obj.optString("status", "ok") != "error")
                    } else true
                }.getOrDefault(true)
                BackendResult(
                    success = ok,
                    rawJson = body,
                    message = runCatching {
                        JSONObject(body).optString("message", if (ok) "Saved to Sheets" else "Request failed")
                    }.getOrDefault(if (ok) "Saved" else "Failed"),
                    usedDemoFallback = !ok
                )
            }
        } catch (e: Exception) {
            BackendResult(
                success = false,
                message = e.localizedMessage ?: "Network unavailable",
                usedDemoFallback = true
            )
        }
    }
}
