package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

interface ClipForgeApiService {

    @GET("health")
    suspend fun healthCheck(): HealthResponse

    @POST("api/auth/register")
    suspend fun register(@Body request: AuthRequest): AuthResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: AuthRequest): AuthResponse

    @POST("api/projects")
    suspend fun createProject(
        @Header("Authorization") bearer: String,
        @Body request: CreateProjectRequest
    ): RemoteProjectDto

    @POST("api/projects/validate-source")
    suspend fun validateSource(@Body request: ValidateSourceRequest): ValidateSourceResponse

    @POST("api/projects/analyze")
    suspend fun analyzeProject(
        @Header("Authorization") bearer: String,
        @Body request: AnalyzeProjectRequest
    ): AnalyzeProjectResponse

    @GET("api/projects")
    suspend fun listProjects(@Header("Authorization") bearer: String): List<RemoteProjectDto>

    @GET("api/projects/{projectId}")
    suspend fun getProject(
        @Header("Authorization") bearer: String,
        @Path("projectId") projectId: String
    ): RemoteProjectDto

    @GET("api/projects/{projectId}/transcript")
    suspend fun getTranscript(
        @Header("Authorization") bearer: String,
        @Path("projectId") projectId: String
    ): List<RemoteTranscriptSegmentDto>

    @GET("api/projects/{projectId}/clips")
    suspend fun getClips(
        @Header("Authorization") bearer: String,
        @Path("projectId") projectId: String
    ): List<RemoteClipDto>

    @POST("api/projects/{projectId}/generate-clips")
    suspend fun generateClips(
        @Header("Authorization") bearer: String,
        @Path("projectId") projectId: String,
        @Body request: GenerateClipsRequest
    ): List<RemoteClipDto>

    @POST("api/clips/{clipId}/render")
    suspend fun renderClip(
        @Header("Authorization") bearer: String,
        @Path("clipId") clipId: String
    ): JobStatusDto

    @POST("api/clips/{clipId}/enhance")
    suspend fun enhanceClip(
        @Header("Authorization") bearer: String,
        @Path("clipId") clipId: String,
        @Body patch: ClipSettingsPatchRequest
    ): JobStatusDto

    @POST("api/clips/{clipId}/subtitles")
    suspend fun updateClipSubtitles(
        @Header("Authorization") bearer: String,
        @Path("clipId") clipId: String,
        @Body patch: ClipSettingsPatchRequest
    ): JobStatusDto

    @PATCH("api/clips/{clipId}/settings")
    suspend fun patchClipSettings(
        @Header("Authorization") bearer: String,
        @Path("clipId") clipId: String,
        @Body patch: ClipSettingsPatchRequest
    ): RemoteClipDto

    @POST("api/clips/{clipId}/export")
    suspend fun exportClip(
        @Header("Authorization") bearer: String,
        @Path("clipId") clipId: String
    ): JobStatusDto

    @GET("api/jobs/{jobId}")
    suspend fun getJobStatus(
        @Header("Authorization") bearer: String,
        @Path("jobId") jobId: String
    ): JobStatusDto

    @DELETE("api/projects/{projectId}")
    suspend fun deleteProject(
        @Header("Authorization") bearer: String,
        @Path("projectId") projectId: String
    )

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()

        fun create(baseUrl: String): ClipForgeApiService {
            val sanitized = baseUrl.trim().trimEnd('/').let {
                if (it.startsWith("http://") || it.startsWith("https://")) "$it/" else "http://$it/"
            }
            return Retrofit.Builder()
                .baseUrl(sanitized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(ClipForgeApiService::class.java)
        }
    }
}
