package com.calisthenics.ai.di

import android.util.Log
import com.calisthenics.ai.BuildConfig
import com.calisthenics.ai.data.remote.api.AuthInterceptor
import com.calisthenics.ai.data.remote.api.CalisthenicsApi
import com.calisthenics.ai.data.remote.api.TokenAuthenticator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TAG = "CalisthenicsHttp"

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            // Never default to Level.BODY globally so large multipart uploads cannot be buffered into RAM.
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    private fun buildBodySafeLoggingInterceptor(
        headersLogger: HttpLoggingInterceptor
    ): okhttp3.Interceptor {
        if (!BuildConfig.DEBUG) {
            return headersLogger
        }
        val bodyLogger = HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            level = HttpLoggingInterceptor.Level.BODY
        }
        return okhttp3.Interceptor { chain ->
            val request = chain.request()
            if (shouldSkipBodyLogging(request)) {
                headersLogger.intercept(chain)
            } else {
                bodyLogger.intercept(chain)
            }
        }
    }

    private fun shouldSkipBodyLogging(request: okhttp3.Request): Boolean {
        val path = request.url.encodedPath
        if (path.contains("/storage") ||
            path.endsWith("/annotated") ||
            path.endsWith("/original") ||
            path.contains("/media")
        ) {
            return true
        }
        val body = request.body ?: return false
        if (body is okhttp3.MultipartBody) {
            return true
        }
        val contentType = body.contentType()
        val mediaTypeMain = contentType?.type?.lowercase()
        val mediaSubType = contentType?.subtype?.lowercase()
        if (mediaTypeMain in BINARY_OR_STREAMING_TYPES || mediaSubType == "octet-stream") {
            return true
        }
        val contentLength = runCatching { body.contentLength() }.getOrDefault(-1L)
        return contentLength < 0L || contentLength > MAX_LOGGABLE_BODY_BYTES
    }

    private val BINARY_OR_STREAMING_TYPES = setOf("multipart", "video", "image", "audio")
    private const val MAX_LOGGABLE_BODY_BYTES = 256L * 1024L

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        val diagnosticInterceptor = Interceptor { chain ->
            val req = chain.request()
            val startMs = System.currentTimeMillis()
            try {
                val res = chain.proceed(req)
                val elapsedMs = System.currentTimeMillis() - startMs
                if (req.url.encodedPath.contains("/admin/ai") || elapsedMs > 5000L || !res.isSuccessful) {
                    Log.i(TAG, "${req.method} ${req.url.encodedPath} -> ${res.code} (${elapsedMs}ms)")
                }
                res
            } catch (ex: Exception) {
                val elapsedMs = System.currentTimeMillis() - startMs
                Log.w(TAG, "${req.method} ${req.url.encodedPath} failed after ${elapsedMs}ms: ${ex.javaClass.simpleName}")
                throw ex
            }
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(diagnosticInterceptor)
            .authenticator(tokenAuthenticator)
            .addInterceptor(buildBodySafeLoggingInterceptor(loggingInterceptor))
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .pingInterval(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(300, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideCalisthenicsApi(retrofit: Retrofit): CalisthenicsApi {
        return retrofit.create(CalisthenicsApi::class.java)
    }
}
