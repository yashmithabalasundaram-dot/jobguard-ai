package com.jobguardai.jobguardai.data.remote

import android.content.Context
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import com.jobguardai.jobguardai.data.local.SessionManager
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class BooleanTypeAdapter : TypeAdapter<Boolean>() {
    override fun write(out: JsonWriter, value: Boolean?) {
        if (value == null) {
            out.nullValue()
        } else {
            out.value(value)
        }
    }

    override fun read(reader: JsonReader): Boolean {
        return when (reader.peek()) {
            JsonToken.BOOLEAN -> reader.nextBoolean()
            JsonToken.NUMBER -> reader.nextInt() != 0
            JsonToken.STRING -> {
                val s = reader.nextString()
                s.equals("true", ignoreCase = true) || s == "1"
            }
            JsonToken.NULL -> {
                reader.nextNull()
                false
            }
            else -> {
                reader.skipValue()
                false
            }
        }
    }
}

object RetrofitClient {

    private const val EMULATOR_HOST = "10.0.2.2"
    val LAN_HOST: String = com.jobguardai.jobguardai.BuildConfig.LOCAL_SERVER_IP
    private const val LOCALHOST = "127.0.0.1"

    @Volatile
    var currentWorkingHost: String? = null

    private val failedHostCooldownMs = ConcurrentHashMap<String, Long>()
    private const val HOST_COOLDOWN_MS = 15_000L

    fun isRunningOnEmulator(): Boolean {
        val fp = android.os.Build.FINGERPRINT.lowercase()
        val model = android.os.Build.MODEL.lowercase()
        val product = android.os.Build.PRODUCT.lowercase()
        val brand = android.os.Build.BRAND.lowercase()
        return fp.contains("generic") ||
                fp.contains("emulator") ||
                model.contains("emulator") ||
                model.contains("android sdk built for") ||
                product.contains("sdk_gphone") ||
                product.contains("emulator") ||
                (brand.startsWith("generic") && android.os.Build.DEVICE.lowercase().startsWith("generic"))
    }

    fun resetWorkingHost() {
        currentWorkingHost = null
        failedHostCooldownMs.clear()
    }

    fun getCandidateHosts(): List<String> {
        if (com.jobguardai.jobguardai.BuildConfig.IS_PRODUCTION) {
            return emptyList()
        }
        val list = mutableListOf<String>()
        val custom = appContext?.let { SessionManager.getInstance(it).getServerIp() }
        if (!custom.isNullOrBlank()) {
            list.add(custom.trim())
        }
        if (isRunningOnEmulator()) {
            list.add(EMULATOR_HOST)
            list.add(LAN_HOST)
            list.add(LOCALHOST)
        } else {
            // Physical Phone:
            // 1. LAN Host (PC Wi-Fi / Ethernet IP) works directly across all physical devices without ADB
            list.add(LAN_HOST)
            // 2. 127.0.0.1 works when ADB Reverse is active over USB/Wi-Fi debugging
            list.add(LOCALHOST)
            // 3. Fallback emulator host if running on an unusual emulator
            list.add(EMULATOR_HOST)
        }
        return list.distinct()
    }

    var BASE_URL: String = when {
        com.jobguardai.jobguardai.BuildConfig.IS_PRODUCTION -> com.jobguardai.jobguardai.BuildConfig.API_BASE_URL
        isRunningOnEmulator() -> "http://$EMULATOR_HOST/jobguard_ai/backend/api/"
        else -> com.jobguardai.jobguardai.BuildConfig.API_BASE_URL
    }

    private var appContext: Context? = null
    private var apiServiceInstance: ApiService? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private fun applyHostToUrl(url: okhttp3.HttpUrl, target: String): okhttp3.HttpUrl {
        val builder = url.newBuilder()
        if (target.contains(":")) {
            val parts = target.split(":")
            builder.host(parts[0])
            parts[1].toIntOrNull()?.let { builder.port(it) }
        } else {
            builder.host(target)
            builder.port(80)
        }
        return builder.build()
    }

    private fun getOkHttpClient(): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()

            // Attach Bearer token if session exists
            appContext?.let { ctx ->
                val token = SessionManager.getInstance(ctx).getAuthToken()
                if (!token.isNullOrBlank()) {
                    requestBuilder.addHeader("Authorization", "Bearer $token")
                }
            }

            requestBuilder.addHeader("Accept", "application/json")
            requestBuilder.addHeader("Cache-Control", "no-cache")
            requestBuilder.addHeader("Pragma", "no-cache")

            if (com.jobguardai.jobguardai.BuildConfig.IS_PRODUCTION) {
                return@Interceptor chain.proceed(requestBuilder.build())
            }

            val candidates = getCandidateHosts()
            val now = System.currentTimeMillis()
            val activeHost = currentWorkingHost ?: candidates.firstOrNull {
                val failedAt = failedHostCooldownMs[it] ?: 0L
                (now - failedAt) > HOST_COOLDOWN_MS
            } ?: candidates.firstOrNull() ?: LOCALHOST

            val initialUrl = applyHostToUrl(original.url(), activeHost)
            val initialRequest = requestBuilder.url(initialUrl).build()

            try {
                val response = chain.proceed(initialRequest)
                currentWorkingHost = activeHost
                failedHostCooldownMs.remove(activeHost)
                return@Interceptor response
            } catch (e: IOException) {
                failedHostCooldownMs[activeHost] = System.currentTimeMillis()
                if (currentWorkingHost == activeHost) currentWorkingHost = null
            }

            var lastException: IOException? = null
            for (candidate in candidates) {
                if (candidate == activeHost) continue
                val failedAt = failedHostCooldownMs[candidate] ?: 0L
                if ((System.currentTimeMillis() - failedAt) <= HOST_COOLDOWN_MS) continue
                try {
                    val fallbackUrl = applyHostToUrl(original.url(), candidate)
                    val fallbackReq = requestBuilder.url(fallbackUrl).build()
                    val response = chain.proceed(fallbackReq)
                    if (response.isSuccessful || response.code() < 500) {
                        currentWorkingHost = candidate
                        failedHostCooldownMs.remove(candidate)
                        return@Interceptor response
                    }
                    response.close()
                } catch (e: IOException) {
                    failedHostCooldownMs[candidate] = System.currentTimeMillis()
                    lastException = e
                }
            }

            throw lastException ?: IOException("Failed to connect to JobGuard AI backend on any host: $candidates")
        }

        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)

        return builder.build()
    }

    fun getSessionManager(): SessionManager? {
        return appContext?.let { SessionManager.getInstance(it) }
    }

    fun getApiService(): ApiService {
        return apiServiceInstance ?: synchronized(this) {
            val booleanAdapter = BooleanTypeAdapter()
            val gson = GsonBuilder()
                .registerTypeAdapter(Boolean::class.java, booleanAdapter)
                .registerTypeAdapter(Boolean::class.javaObjectType, booleanAdapter)
                .setLenient()
                .create()

            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(getOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()

            val instance = retrofit.create(ApiService::class.java)
            apiServiceInstance = instance
            instance
        }
    }
}
