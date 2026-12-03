package com.example.campusconnect.core.network

import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.feature.auth.data.remote.AuthApi
import com.example.campusconnect.feature.events.data.remote.EventsApi
import com.example.campusconnect.feature.registrations.data.remote.RegistrationApi
import com.example.campusconnect.feature.map.data.remote.MapApi
import com.example.campusconnect.feature.metadata.clubs.remote.ClubApi
import com.example.campusconnect.feature.metadata.courses.remote.CourseApi
import com.example.campusconnect.feature.metadata.eventcategories.remote.EventCategoryApi
import com.example.campusconnect.feature.metadata.hostels.remote.HostelApi
import com.example.campusconnect.feature.posts.data.remote.PostsApi
import com.example.campusconnect.feature.profile.data.remote.ProfileApi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private val refreshOnlyClient = OkHttpClient.Builder()
        .connectTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .readTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .writeTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .build()

    /**
     * Separate client: refresh requests must never invoke RefreshAuthenticator recursively.
     */
    val refreshAuthApi: AuthApi = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .client(refreshOnlyClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AuthApi::class.java)

    private val authInterceptor = Interceptor { chain ->
        val builder = chain.request().newBuilder()

        val request = builder.build()
        val path = request.url.encodedPath
        val publicAuthPath = path in setOf(
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/auth/logout",
            "/auth/password-reset/request",
            "/auth/password-reset/verify",
            "/auth/password-reset/reset"
        )

        if (!publicAuthPath && request.header(ApiConfig.HEADER_AUTH) == null) {
            SessionManager.getToken()?.takeIf { it.isNotBlank() }?.let { token ->
                builder.header(ApiConfig.HEADER_AUTH, "Bearer $token")
            }
        }

        builder.addHeader(ApiConfig.HEADER_ACCEPT, "application/json")
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        redactHeader(ApiConfig.HEADER_AUTH)
        level = HttpLoggingInterceptor.Level.HEADERS
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .authenticator(RefreshAuthenticator())
        .connectTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .readTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .writeTimeout(ApiConfig.TIMEOUT_SEC, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(ApiConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val profileApi: ProfileApi = retrofit.create(ProfileApi::class.java)
    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val eventsApi: EventsApi = retrofit.create(EventsApi::class.java)
    val registrationApi: RegistrationApi = retrofit.create(RegistrationApi::class.java)
    val postsApi: PostsApi = retrofit.create(PostsApi::class.java)
    val mapApi: MapApi = retrofit.create(MapApi::class.java)
    val courseApi: CourseApi = retrofit.create(CourseApi::class.java)
    val clubApi: ClubApi = retrofit.create(ClubApi::class.java)
    val eventCategoryApi: EventCategoryApi =
        retrofit.create(EventCategoryApi::class.java)
    val hostelApi: HostelApi = retrofit.create(HostelApi::class.java)
}
