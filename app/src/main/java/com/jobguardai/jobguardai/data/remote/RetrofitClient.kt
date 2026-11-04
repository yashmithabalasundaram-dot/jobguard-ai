package com.jobguardai.jobguardai.data.remote

import android.content.Context
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import com.jobguardai.jobguardai.data.local.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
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

    // Default Android Emulator loopback to host PC XAMPP Apache
    // For physical device testing, automatic fallback to host PC LAN IP is included below
    var BASE_URL = "http://10.0.2.2/jobguard_ai/backend/api/"
    const val LAN_HOST = "172.23.54.137"

    private var appContext: Context? = null
    private var apiServiceInstance: ApiService? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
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
            val request = requestBuilder.build()

            try {
                chain.proceed(request)
            } catch (e: IOException) {
                // If emulator loopback 10.0.2.2 fails (e.g. running on a physical Android device),
                // automatically fallback to host PC LAN IP address!
                val urlStr = request.url().toString()
                if (urlStr.contains("10.0.2.2")) {
                    val fallbackUrl = urlStr.replace("10.0.2.2", LAN_HOST)
                    val fallbackReq = request.newBuilder().url(fallbackUrl).build()
                    chain.proceed(fallbackReq)
                } else {
                    throw e
                }
            }
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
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
