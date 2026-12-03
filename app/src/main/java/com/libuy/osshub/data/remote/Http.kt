package com.libuy.osshub.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, msg: String) : Exception("HTTP $code: $msg")

object Http {
    private const val TAG = "OSSHub-Http"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor(HttpLoggingInterceptor { msg -> Log.d(TAG, msg) }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String =
        withContext(Dispatchers.IO) {
            Log.d(TAG, "GET $url")
            val req = Request.Builder()
                .url(url)
                .apply {
                    header("User-Agent", "OSSHub/1.0")
                    headers.forEach { (k, v) -> header(k, v) }
                }
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    Log.d(TAG, "-> ${resp.code} ${resp.message}")
                    if (!resp.isSuccessful) throw ApiException(resp.code, resp.message)
                    resp.body?.string() ?: throw ApiException(-1, "empty body")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "请求失败: ${t.message}", t)
                throw t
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
