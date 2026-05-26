package com.simapp.api

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private var currentToken: String = ""
    private var currentBaseUrl: String = ""
    private var retrofit: Retrofit? = null

    @Synchronized
    fun setToken(token: String) {
        currentToken = token
    }

    @Synchronized
    fun setBaseUrl(url: String) {
        currentBaseUrl = url.trimEnd('/')
    }

    private val authInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
        if (currentToken.isNotBlank()) {
            request.addHeader("Authorization", "Bearer $currentToken")
        }
        chain.proceed(request.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val service: ApiService
        @Synchronized
        get() {
            if (currentBaseUrl.isBlank()) {
                throw IllegalStateException("API client not configured. Set base URL first.")
            }
            if (retrofit == null || retrofit?.baseUrl().toString().trimEnd('/') != currentBaseUrl) {
                retrofit = Retrofit.Builder()
                    .baseUrl(currentBaseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
            }
            return retrofit!!.create(ApiService::class.java)
        }

    fun createClient(baseUrl: String, token: String): ApiService {
        val url = baseUrl.trimEnd('/')
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
                chain.proceed(request)
            }
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
