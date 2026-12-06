package id.web.c2r.data.remote

import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Interface Retrofit untuk API C2R asli (https://c2r.web.id/api/v1).
 * Auth: Firebase ID token sebagai header Bearer, dipasang AuthInterceptor
 * (lihat AuthInterceptor.kt). Endpoint baca bersifat publik; endpoint tulis
 * butuh token + email terverifikasi + profil (ditegakkan server).
 *
 * Endpoint yang TIDAK ada di API Rust dan sengaja tidak dibuat di sini:
 * notifikasi, DM/chat, blokir (tulis), tip/grant, riwayat koin, unlock [jual].
 */
interface C2rApi {

    // ---- Topik ----
    @GET("topics")
    suspend fun listTopics(
        @Query("node") node: String? = null,
        @Query("tag") tag: String? = null,
        @Query("q") q: String? = null,
        @Query("author") author: String? = null,
        @Query("sort") sort: String = "latest",
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 20
    ): TopicsResponse

    @GET("topics/{id}")
    suspend fun getTopic(
        @Path("id") id: String,
        @Query("hitView") hitView: Boolean = false
    ): TopicDetailResponse

    @POST("topics")
    suspend fun createTopic(@Body body: CreateTopicRequest): CreateTopicResponse

    @PATCH("topics/{id}")
    suspend fun updateTopic(@Path("id") id: String, @Body body: UpdateTopicRequest)

    @DELETE("topics/{id}")
    suspend fun deleteTopic(@Path("id") id: String)

    @POST("topics/{id}/replies")
    suspend fun createReply(
        @Path("id") topicId: String,
        @Body body: CreateReplyRequest
    ): CreateReplyResponse

    @GET("topics/{id}/revisions")
    suspend fun getRevisions(@Path("id") id: String): List<RevisionDto>

    @POST("topics/{id}/poll/vote")
    suspend fun votePoll(@Path("id") id: String, @Body body: PollVoteRequest): PollVoteResponse

    @POST("topics/{id}/best-answer")
    suspend fun markBestAnswer(
        @Path("id") id: String,
        @Body body: BestAnswerRequest
    ): BestAnswerResponse

    // ---- Reaksi & favorit ----
    @POST("reactions")
    suspend fun react(@Body body: ReactionRequest): ReactionResponse

    @GET("favs")
    suspend fun getFavs(): FavsResponse

    @POST("favs/{topicId}")
    suspend fun toggleFav(@Path("topicId") topicId: String): FavResponse

    @POST("users/{username}/follow")
    suspend fun followUser(
        @Path("username") username: String,
        @Body body: FollowUserRequest
    ): FollowUserResponse

    // ---- Pos Jaga (nodes / komunitas) ----
    @GET("nodes")
    suspend fun listNodes(): NodesResponse

    @POST("nodes")
    suspend fun createNode(@Body body: CreateNodeRequest): CreateNodeResponse

    @POST("nodes/{id}/follow")
    suspend fun followNode(
        @Path("id") id: String,
        @Body body: FollowNodeRequest
    ): FollowNodeResponse

    // ---- Profil ----
    @GET("profiles/me")
    suspend fun getMyProfile(): ViewerSessionDto

    @POST("profiles")
    suspend fun createProfile(@Body body: OnboardingRequest): ViewerSessionDto

    @GET("profiles/{username}")
    suspend fun getPublicProfile(@Path("username") username: String): PublicProfileDto

    @PATCH("profiles/me")
    suspend fun patchMyProfile(@Body body: PatchProfileRequest): ViewerSessionDto

    @PATCH("profiles/me/settings")
    suspend fun patchMySettings(@Body body: PatchSettingsRequest): UserSettingsDto

    @GET("profiles/{username}/replies")
    suspend fun getMemberReplies(@Path("username") username: String): List<MemberReplyDto>

    @GET("profiles/{username}/media")
    suspend fun getMemberMedia(@Path("username") username: String): List<MemberMediaDto>

    // ---- Check-in & leaderboard ----
    @GET("checkin")
    suspend fun getCheckinStatus(): CheckinStatusDto

    @POST("checkin")
    suspend fun claimCheckin(): CheckinClaimResponse

    @GET("leaderboard")
    suspend fun getLeaderboard(): LeaderboardResponse

    // ---- Media (raw binary, maks 5 MB; Content-Type dari RequestBody) ----
    @POST("media")
    suspend fun uploadMedia(@Body body: RequestBody): MediaUploadResponse
}
