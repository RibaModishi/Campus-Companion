package com.example.campus_companion_prog.api

import android.util.Log
import com.example.campus_companion_prog.BuildConfig
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Builds the Retrofit client used to talk to the Campus Companion API.
 *
 * API_BASE_URL defaults to the emulator host address and can be overridden
 * from local.properties, Gradle properties, or the environment.
 *
 * Source: docs/android-integration/RetrofitClient.kt (Khumo handover kit).
 */
object RetrofitClient {

    private const val TAG = "RetrofitClient"

    /** Override with API_BASE_URL in local.properties, Gradle properties, or the environment. */
    private val baseUrl = BuildConfig.API_BASE_URL

    private const val TOKEN_TIMEOUT_SECONDS = 12L

    /**
     * [Tasks.await] on the thread that is waiting for the token deadlocks:
     * Firebase posts the result back to that same thread. Read the token on
     * this pool instead, and give up after [TOKEN_TIMEOUT_SECONDS].
     */
    private val tokenExecutor = Executors.newCachedThreadPool()

    private val authInterceptor = Interceptor { chain ->
        val user = FirebaseAuth.getInstance().currentUser
        val token = user?.let { firebaseIdToken(it) }
        val request = if (token != null) {
            Log.d(TAG, "Attaching Firebase Bearer token")
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            if (user == null) {
                Log.d(TAG, "No signed-in user — sending request without auth header")
            }
            chain.request()
        }
        chain.proceed(request)
    }

    private fun firebaseIdToken(user: FirebaseUser): String? {
        return try {
            tokenExecutor.submit(Callable {
                Tasks.await(
                    user.getIdToken(false),
                    TOKEN_TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
                ).token
            }).get(TOKEN_TIMEOUT_SECONDS + 2, TimeUnit.SECONDS)
        } catch (ex: Exception) {
            Log.w(TAG, "Failed to fetch Firebase ID token", ex)
            null
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: CampusCompanionApi by lazy {
        Log.i(TAG, "Creating Retrofit client")
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CampusCompanionApi::class.java)
    }
}

fun HttpException.toApiError(): ApiError? = try {
    val body = response()?.errorBody()?.string()
    if (body != null) Gson().fromJson(body, ApiError::class.java) else null
} catch (ex: Exception) {
    null
}
