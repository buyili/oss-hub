package com.libuy.osshub.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, msg: String) : Exception("HTTP $code: $msg")

object Http {
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(url)
                .apply {
                    header("User-Agent", "OSSHub/1.0")
                    headers.forEach { (k, v) -> header(k, v) }
                }
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw ApiException(resp.code, resp.message)
                resp.body?.string() ?: throw ApiException(-1, "empty body")
            }
        }
}

fun JsonObject.str(key: String): String {
    val e = this[key] ?: return ""
    if (e is JsonNull) return ""
    return (e as? JsonPrimitive)?.content ?: ""
}

fun JsonObject.long(key: String): Long =
    (this[key] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L

fun JsonObject.bool(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: false

fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
