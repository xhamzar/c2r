package id.web.c2r.data.repository

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import id.web.c2r.data.local.*
import id.web.c2r.data.remote.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Repository offline-first: Room adalah cache + sumber data UI (Flow),
 * API C2R asli (https://c2r.web.id/api/v1) adalah sumber kebenaran.
 *
 * - Feed / komunitas / profil: diambil dari API, disimpan ke Room; saat
 *   offline atau API tidak terjangkau, UI membaca cache Room. Bila cache
 *   kosong, layar menampilkan empty state yang jujur — TIDAK ADA data palsu.
 * - Login palsu dan data seed fiktif SUDAH DIHAPUS. Auth memakai Firebase
 *   Auth SDK (email/password) + onboarding profil via POST /api/v1/profiles.
 * - Layar tanpa endpoint API (chat/DM, notifikasi, blokir tulis) hanya
 *   membaca Room lokal; pesan/notifikasi tidak dikirim ke server mana pun.
 */
class C2rRepository(
    private val dao: C2rDao,
    private val prefs: SessionPreferences,
    private val api: C2rApi,
    private val auth: FirebaseAuth?,
    private val appContext: Context
) {
    val isAuthenticated: Flow<Boolean> = prefs.isAuthenticated
    val onboardingDone: Flow<Boolean> = prefs.onboardingDone
    val isOfflineMode: Flow<Boolean> = prefs.isOfflineMode

    private val _needsOnboarding = MutableStateFlow(false)
    /** True bila user Firebase masuk tapi belum punya profil C2R (GET /profiles/me 404). */
    val needsOnboarding: StateFlow<Boolean> = _needsOnboarding.asStateFlow()

    val profile: Flow<UserProfileEntity?> = dao.observeProfile()
    val communities: Flow<List<CommunityEntity>> = dao.observeCommunities()
    val posts: Flow<List<PostEntity>> = dao.observePosts()
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()
    val blockedUsers: Flow<List<BlockedUserEntity>> = dao.observeBlockedUsers()

    fun observeCommunity(id: String): Flow<CommunityEntity?> = dao.observeCommunityById(id)
    fun observePost(id: String): Flow<PostEntity?> = dao.observePostById(id)
    fun observeComments(postId: String): Flow<List<CommentEntity>> = dao.observeComments(postId)
    fun observeConversation(id: String): Flow<ConversationEntity?> = dao.observeConversationById(id)
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessages(conversationId)

    // ============================== Sesi & Auth ==============================

    /**
     * Dipanggil sekali saat aplikasi mulai: selaraskan status login DataStore
     * dengan sesi Firebase yang sebenarnya, lalu muat profil.
     */
    suspend fun syncSessionOnStart() {
        val user = auth?.currentUser
        val authed = prefs.isAuthenticated.first()
        if (user == null) {
            if (authed) prefs.setAuthenticated(false)
            _needsOnboarding.value = false
            return
        }
        if (!authed) {
            prefs.setAuthenticated(true, "")
            prefs.setActiveEmail(user.email ?: "")
        }
        refreshProfile()
    }

    suspend fun setOnboardingDone() = prefs.setOnboardingDone(true)

    /**
     * Login BENAR via Firebase Auth. `identifier` boleh email, atau username
     * yang pernah dipakai di perangkat ini (email-nya diambil dari DataStore);
     * Firebase sendiri hanya menerima email.
     */
    suspend fun login(identifier: String, password: String): Result<Unit> {
        val id = identifier.trim()
        if (id.isBlank()) return Result.failure(IllegalArgumentException("Email atau username wajib diisi."))
        if (password.isBlank()) return Result.failure(IllegalArgumentException("Kata sandi wajib diisi."))
        val firebase = auth
            ?: return Result.failure(IllegalStateException(ApiError.FIREBASE_NOT_CONFIGURED))
        val email = when {
            id.contains("@") -> id
            else -> {
                val savedUser = prefs.activeUsername.first()
                val savedEmail = prefs.activeEmail.first()
                if (!savedEmail.isNullOrBlank() && savedUser == id.lowercase()) savedEmail
                else return Result.failure(
                    IllegalArgumentException(
                        "Masuk memakai alamat email. Login dengan username hanya bisa " +
                            "di perangkat yang sama dengan saat mendaftar."
                    )
                )
            }
        }
        return try {
            firebase.signInWithEmailAndPassword(email, password).await()
            val user = firebase.currentUser
            prefs.setAuthenticated(true, "")
            prefs.setActiveEmail(user?.email ?: email)
            refreshProfile()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /**
     * Register BENAR: buat akun Firebase, kirim email verifikasi (best-effort),
     * lalu onboarding profil C2R via POST /api/v1/profiles (bonus 20 POSK).
     * Bila onboarding gagal (mis. username sudah dipakai), akun Firebase
     * tetap jadi; user bisa masuk lalu memilih username lewat layar setup.
     */
    suspend fun register(username: String, email: String, password: String): Result<Unit> {
        val cleanUser = username.trim().lowercase()
        val cleanEmail = email.trim()
        val usernameError = validateUsername(cleanUser)
        if (usernameError != null) return Result.failure(IllegalArgumentException(usernameError))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        if (password.length < 8) {
            return Result.failure(IllegalArgumentException("Kata sandi minimal 8 karakter."))
        }
        val firebase = auth
            ?: return Result.failure(IllegalStateException(ApiError.FIREBASE_NOT_CONFIGURED))
        return try {
            firebase.createUserWithEmailAndPassword(cleanEmail, password).await()
            runCatching { firebase.currentUser?.sendEmailVerification()?.await() }
            prefs.setActiveEmail(cleanEmail)
            val session = api.createProfile(OnboardingRequest(username = cleanUser))
            dao.upsertProfile(mapSession(session, dao.observeProfile().first()))
            _needsOnboarding.value = false
            prefs.setAuthenticated(true, cleanUser)
            prefs.setOnboardingDone(true)
            Result.success(Unit)
        } catch (e: HttpException) {
            if (e.code() == 400 || e.code() == 409) {
                // Akun Firebase sudah jadi; arahkan ke setup username.
                _needsOnboarding.value = true
                prefs.setAuthenticated(true, cleanUser)
            }
            Result.failure(Exception(ApiError.message(e)))
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** Onboarding profil untuk akun Firebase yang sudah masuk tapi belum punya profil. */
    suspend fun completeUsernameOnboarding(username: String): Result<Unit> {
        val cleanUser = username.trim().lowercase()
        val usernameError = validateUsername(cleanUser)
        if (usernameError != null) return Result.failure(IllegalArgumentException(usernameError))
        return try {
            val session = api.createProfile(OnboardingRequest(username = cleanUser))
            dao.upsertProfile(mapSession(session, dao.observeProfile().first()))
            _needsOnboarding.value = false
            prefs.setAuthenticated(true, cleanUser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val clean = email.trim()
        if (!clean.contains("@") || !clean.contains(".")) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        val firebase = auth
            ?: return Result.failure(IllegalStateException(ApiError.FIREBASE_NOT_CONFIGURED))
        return try {
            firebase.sendPasswordResetEmail(clean).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    suspend fun logout() {
        runCatching { auth?.signOut() }
        prefs.setAuthenticated(false)
        _needsOnboarding.value = false
        dao.clearProfile()
    }

    private fun validateUsername(username: String): String? {
        if (username.length !in 3..24) return "Username 3–24 karakter."
        if (!username.all { it.isLetterOrDigit() || it == '_' }) {
            return "Username hanya boleh huruf, angka, dan garis bawah."
        }
        return null
    }

    // ============================== Sinkronisasi API -> Room ==============================

    suspend fun refreshAll(): Result<Unit> {
        val errors = mutableListOf<String>()
        refreshNodes().onFailure { errors += it.message ?: "Gagal memuat komunitas." }
        refreshFeed().onFailure { errors += it.message ?: "Gagal memuat feed." }
        if (auth?.currentUser != null) {
            refreshProfile().onFailure { errors += it.message ?: "Gagal memuat profil." }
        }
        return if (errors.isEmpty()) Result.success(Unit)
        else Result.failure(Exception(errors.first()))
    }

    /** GET /api/v1/topics?sort=latest — disimpan ke Room (upsert, flag lokal dipertahankan). */
    suspend fun refreshFeed(sort: String = "latest", page: Int = 1): Result<Unit> {
        if (prefs.isOfflineMode.first()) return Result.success(Unit)
        return try {
            val res = api.listTopics(sort = sort, page = page, perPage = 20)
            dao.insertPosts(res.topics.map { mapTopic(it) })
            refreshFavsQuiet()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** GET /api/v1/topics?q=… (tanpa menulis cache; hasil dikembalikan langsung). */
    suspend fun searchTopics(query: String): Result<List<PostEntity>> {
        val q = query.trim()
        if (q.isBlank()) return Result.success(emptyList())
        if (prefs.isOfflineMode.first()) {
            val cached = dao.getAllPostsOnce().filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.content.contains(q, ignoreCase = true) ||
                    it.authorName.contains(q, ignoreCase = true)
            }
            return Result.success(cached)
        }
        return try {
            val res = api.listTopics(q = q, perPage = 20)
            Result.success(res.topics.map { mapTopic(it) })
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** GET /api/v1/nodes — `favs` menentukan status diikuti. */
    suspend fun refreshNodes(): Result<Unit> {
        if (prefs.isOfflineMode.first()) return Result.success(Unit)
        return try {
            val res = api.listNodes()
            val favs = res.favs.toSet()
            dao.insertCommunities(res.nodes.map { mapNode(it, favs) })
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /**
     * GET /api/v1/profiles/me. 404 = belum onboarding -> [needsOnboarding] true
     * (bukan error fatal). Statistik pengikut/mengikuti dilengkapi dari profil
     * publik bila memungkinkan.
     */
    suspend fun refreshProfile(): Result<Unit> {
        if (auth?.currentUser == null) return Result.success(Unit)
        return try {
            val session = api.getMyProfile()
            dao.upsertProfile(mapSession(session, dao.observeProfile().first()))
            _needsOnboarding.value = false
            runCatching { api.getPublicProfile(session.username) }.onSuccess { pub ->
                val cur = dao.observeProfile().first()
                if (cur != null && pub.stats != null) {
                    dao.upsertProfile(
                        cur.copy(
                            followersCount = pub.stats.followers,
                            followingCount = pub.stats.following
                        )
                    )
                }
            }
            Result.success(Unit)
        } catch (e: HttpException) {
            if (e.code() == 404) {
                _needsOnboarding.value = true
                Result.success(Unit)
            } else {
                Result.failure(Exception(ApiError.message(e)))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /**
     * GET /api/v1/topics/{id}?hitView=true — sekali per pembukaan detail.
     * Server mendedup views per user per topik per hari, jadi aman dipanggil
     * tiap kali detail dibuka (tidak menambah views berulang).
     */
    suspend fun loadTopicDetail(topicId: String, hitView: Boolean = true): Result<Unit> {
        if (prefs.isOfflineMode.first()) return Result.success(Unit)
        return try {
            val res = api.getTopic(topicId, hitView = hitView)
            dao.insertPost(mapTopic(res.topic))
            dao.deleteCommentsForPost(topicId)
            res.replies.forEach { dao.insertComment(mapReply(it, topicId)) }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** Sinkron status bookmark dari GET /api/v1/favs (diam-diam, best-effort). */
    private suspend fun refreshFavsQuiet() {
        if (auth?.currentUser == null) return
        runCatching {
            val favIds = api.getFavs().ids.toSet()
            dao.getAllPostsOnce().forEach { post ->
                val want = post.id in favIds
                if (post.isBookmarked != want) dao.updatePostBookmark(post.id, want)
            }
        }
    }

    // ============================== Aksi tulis ==============================

    /**
     * POST /api/v1/topics. Judul diturunkan dari baris pertama konten (UI
     * buat-postingan belum punya kolom judul). Gambar diupload dulu via
     * POST /api/v1/media lalu URL-nya ditempel di akhir konten.
     * Blok [jual] di-parsing di client (lihat JualParser).
     */
    suspend fun createPost(
        content: String,
        community: CommunityEntity?,
        imageUri: String?
    ): Result<CreateTopicResponse> {
        val raw0 = content.trim()
        if (raw0.isEmpty()) {
            return Result.failure(IllegalArgumentException("Isi postingan tidak boleh kosong."))
        }
        val title = deriveTitle(raw0)
            ?: return Result.failure(
                IllegalArgumentException("Judul minimal 3 karakter. Tulis baris pertama yang lebih panjang.")
            )
        val nodeId = community?.id ?: "umum"
        if (dao.observeProfile().first() == null) {
            return Result.failure(IllegalStateException("Profil belum dimuat. Masuk dulu, lalu coba lagi."))
        }
        var raw = raw0
        if (!imageUri.isNullOrBlank()) {
            val uploaded = uploadImageUri(Uri.parse(imageUri))
                .getOrElse { return Result.failure(it) }
            raw = "$raw0\n\n${C2rRemote.SITE_URL}$uploaded"
        }
        val tmpId = JualParser.genId("t")
        val parsed = JualParser.extract(raw, "topic", tmpId)
        return try {
            val res = api.createTopic(
                CreateTopicRequest(
                    id = tmpId,
                    node = nodeId,
                    title = title,
                    content = parsed.publicContent,
                    tags = emptyList(),
                    isQuestion = false,
                    contentRaw = raw,
                    jualPrices = parsed.prices
                )
            )
            refreshProfile() // saldo berubah (reward +5 bila ada)
            refreshFeed()
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            api.deleteTopic(postId)
            dao.deletePost(postId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /**
     * POST /api/v1/topics/{id}/replies.
     * GOTCHA: reward balasan (2 POSK) hanya diberikan bila `contentRaw`
     * panjangnya >= 10 karakter — karena itu `contentRaw` SELALU dikirim.
     */
    suspend fun addComment(postId: String, content: String): Result<CreateReplyResponse> {
        val raw = content.trim()
        if (raw.isEmpty()) {
            return Result.failure(IllegalArgumentException("Komentar tidak boleh kosong."))
        }
        val tmpId = JualParser.genId("r")
        val parsed = JualParser.extract(raw, "reply", tmpId)
        return try {
            val res = api.createReply(
                postId,
                CreateReplyRequest(
                    id = tmpId,
                    content = parsed.publicContent,
                    contentRaw = raw,
                    jualPrices = parsed.prices
                )
            )
            refreshProfile()
            loadTopicDetail(postId, hitView = false)
            Result.success(res)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** POST /api/v1/reactions (toggle emoji "like" pada topik). */
    suspend fun toggleLike(post: PostEntity): Result<Unit> {
        if (auth?.currentUser == null) {
            return Result.failure(IllegalStateException("Masuk dulu untuk memberi reaksi."))
        }
        return try {
            val res = api.react(
                ReactionRequest(targetKind = "topic", targetId = post.id, emoji = "like")
            )
            dao.updatePostLike(post.id, "like" in res.mine, res.counts["like"] ?: 0)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** POST /api/v1/favs/{topicId} (toggle bookmark). */
    suspend fun toggleBookmark(post: PostEntity): Result<Unit> {
        if (auth?.currentUser == null) {
            return Result.failure(IllegalStateException("Masuk dulu untuk menyimpan bookmark."))
        }
        return try {
            val res = api.toggleFav(post.id)
            dao.updatePostBookmark(post.id, res.fav)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** POST /api/v1/nodes/{id}/follow. */
    suspend fun toggleCommunityJoin(community: CommunityEntity): Result<Unit> {
        if (auth?.currentUser == null) {
            return Result.failure(IllegalStateException("Masuk dulu untuk mengikuti Pos Jaga."))
        }
        return try {
            val res = api.followNode(community.id, FollowNodeRequest(follow = !community.isJoined))
            dao.updateCommunityMembership(community.id, res.fav, res.followers)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /**
     * PATCH /api/v1/profiles/me. CATATAN: username TIDAK bisa diubah lewat
     * endpoint ini (server mengabaikan/menolaknya) — hanya displayName & bio
     * yang dikirim; ViewModel memberi tahu user bila ia mengubah username.
     */
    suspend fun updateProfile(displayName: String, username: String, bio: String): Result<Unit> {
        if (displayName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Nama tampilan minimal 2 karakter."))
        }
        val current = dao.observeProfile().first()
            ?: return Result.failure(IllegalStateException("Profil tidak ditemukan."))
        return try {
            val session = api.patchMyProfile(
                PatchProfileRequest(displayName = displayName.trim(), bio = bio.trim())
            )
            dao.upsertProfile(mapSession(session, current))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** PATCH /api/v1/profiles/me/settings — akun privat dipetakan ke profileVisibility "members". */
    suspend fun setPrivateAccount(isPrivate: Boolean): Result<Unit> {
        val current = dao.observeProfile().first() ?: return Result.success(Unit)
        return try {
            api.patchMySettings(
                PatchSettingsRequest(profileVisibility = if (isPrivate) "members" else "public")
            )
            dao.upsertProfile(current.copy(isPrivateAccount = isPrivate))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    // ---- Check-in, leaderboard, polling, jawaban terbaik, profil publik ----

    suspend fun getCheckinStatus(): Result<CheckinStatusDto> =
        apiCall { api.getCheckinStatus() }

    suspend fun claimCheckin(): Result<CheckinClaimResponse> {
        val result = apiCall { api.claimCheckin() }
        if (result.isSuccess) refreshProfile()
        return result
    }

    suspend fun getLeaderboard(): Result<LeaderboardResponse> =
        apiCall { api.getLeaderboard() }

    suspend fun votePoll(topicId: String, optionIdx: Int): Result<PollVoteResponse> {
        val result = apiCall { api.votePoll(topicId, PollVoteRequest(optionIdx)) }
        if (result.isSuccess) loadTopicDetail(topicId, hitView = false)
        return result
    }

    suspend fun markBestAnswer(topicId: String, replyId: String): Result<BestAnswerResponse> {
        val result = apiCall { api.markBestAnswer(topicId, BestAnswerRequest(replyId)) }
        if (result.isSuccess) loadTopicDetail(topicId, hitView = false)
        return result
    }

    suspend fun getPublicProfile(username: String): Result<PublicProfileDto> =
        apiCall { api.getPublicProfile(username) }

    /** Upload foto profil: kompres -> POST /api/v1/media -> PATCH avatarPhoto. */
    suspend fun uploadAvatarPhoto(uri: Uri): Result<String> {
        val path = uploadImageUri(uri).getOrElse { return Result.failure(it) }
        return try {
            val session = api.patchMyProfile(PatchProfileRequest(avatarPhoto = path))
            dao.upsertProfile(mapSession(session, dao.observeProfile().first()))
            Result.success(path)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    /** POST /api/v1/media (raw binary). Mengembalikan path, mis. "/media/<sha256>.jpg". */
    suspend fun uploadImageUri(uri: Uri): Result<String> {
        val compressed = MediaCompressor.compress(appContext.contentResolver, uri)
            ?: return Result.failure(
                IllegalStateException("Gambar tidak bisa dibaca atau formatnya tidak didukung.")
            )
        if (compressed.bytes.size > MediaCompressor.MAX_BYTES) {
            return Result.failure(IllegalArgumentException("Gambar lebih dari 5 MB setelah kompresi."))
        }
        return try {
            val body = compressed.bytes.toRequestBody(compressed.mimeType.toMediaType())
            val res = api.uploadMedia(body)
            Result.success(res.path)
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }

    // ============================== Lokal saja (tanpa endpoint API) ==============================

    suspend fun setOfflineMode(offline: Boolean) {
        prefs.setOfflineMode(offline)
        if (!offline) {
            dao.markPendingMessagesSynced("SENT")
        }
    }

    /**
     * TIDAK ADA endpoint DM/chat di API Rust — pesan hanya tersimpan di Room
     * lokal perangkat dan TIDAK terkirim ke server. Layar chat menampilkan
     * empty state yang jujur sampai backend menyediakan endpoint-nya.
     */
    suspend fun sendMessage(conversationId: String, content: String, attachmentLabel: String? = null): Result<Unit> {
        val trimmed = content.trim()
        if (trimmed.isEmpty() && attachmentLabel == null) {
            return Result.failure(IllegalArgumentException("Pesan tidak boleh kosong."))
        }
        val profile = dao.observeProfile().first()
            ?: return Result.failure(IllegalStateException("Masuk dulu untuk mengirim pesan."))
        val offline = prefs.isOfflineMode.first()
        val now = System.currentTimeMillis()
        val timeText = SimpleDateFormat("HH.mm", Locale.getDefault()).format(Date(now))
        val preview = trimmed.ifEmpty { "Lampiran: $attachmentLabel" }
        dao.insertMessage(
            ChatMessageEntity(
                clientMessageId = "msg_${now}_${(0..9999).random()}",
                conversationId = conversationId,
                senderName = profile.displayName,
                isMine = true,
                content = preview,
                attachmentLabel = attachmentLabel,
                timeLabel = timeText,
                deliveryStatus = if (offline) "PENDING" else "READ",
                createdAtEpochMs = now
            )
        )
        dao.updateConversationPreview(conversationId, preview, timeText, now)
        return Result.success(Unit)
    }

    suspend fun markConversationRead(conversationId: String) {
        dao.markConversationRead(conversationId)
    }

    /** Lokal saja: API Rust tidak menulis/menyediakan notifikasi. */
    suspend fun markAllNotificationsRead() {
        dao.markAllNotificationsRead()
    }

    /** Lokal saja: TIDAK ADA endpoint tulis blokir di API Rust. */
    suspend fun unblockUser(id: String) {
        dao.unblockUser(id)
    }

    // ============================== Pemetaan DTO -> Entity ==============================

    private suspend fun mapTopic(dto: TopicDto): PostEntity {
        val existing = dao.getPostByIdOnce(dto.id)
        val nodeName = dao.getCommunityByIdOnce(dto.node)?.name ?: dto.node
        val createdEpoch = TimeUtils.parseIsoToEpoch(dto.created)
        return PostEntity(
            id = dto.id,
            authorId = dto.authorUid,
            authorName = dto.author,
            authorHandle = "@${dto.author}",
            communityId = dto.node,
            communityName = nodeName,
            title = dto.title,
            content = JualParser.stripMarkers(dto.content),
            hasBannerDrawable = false,
            imageUri = extractFirstImageUrl(dto.content),
            likesCount = dto.reactions?.counts?.get("like")
                ?: dto.rxTotal
                ?: existing?.likesCount
                ?: 0,
            commentsCount = dto.replies,
            isLiked = dto.reactions?.mine?.contains("like")
                ?: existing?.isLiked
                ?: false,
            isBookmarked = existing?.isBookmarked ?: false,
            views = dto.views,
            isQuestion = dto.isQuestion,
            solutionReplyId = dto.solutionReplyId,
            timeLabel = TimeUtils.relativeLabel(createdEpoch),
            createdAtEpochMs = if (createdEpoch == 0L) System.currentTimeMillis() else createdEpoch
        )
    }

    private fun mapReply(dto: ReplyDto, topicId: String): CommentEntity {
        val createdEpoch = TimeUtils.parseIsoToEpoch(dto.created)
        val content = when {
            dto.content.isNotBlank() -> JualParser.stripMarkers(dto.content)
            dto.mutedByViewer -> "(Balasan ini disembunyikan.)"
            else -> "(Balasan kosong.)"
        }
        return CommentEntity(
            id = dto.id,
            postId = topicId,
            authorName = dto.author,
            content = content,
            timeLabel = TimeUtils.relativeLabel(createdEpoch),
            createdAtEpochMs = if (createdEpoch == 0L) System.currentTimeMillis() else createdEpoch
        )
    }

    private fun mapNode(dto: NodeDto, favs: Set<String>): CommunityEntity {
        val myUid = auth?.currentUser?.uid
        return CommunityEntity(
            id = dto.id,
            name = dto.name,
            category = "Pos Jaga",
            memberCount = dto.followers,
            visibility = "Publik",
            description = dto.desc,
            rules = "",
            isJoined = dto.id in favs,
            roleLabel = if (!myUid.isNullOrBlank() && dto.ownerUid == myUid) "Pemilik" else "Anggota"
        )
    }

    private fun mapSession(s: ViewerSessionDto, existing: UserProfileEntity?): UserProfileEntity {
        return UserProfileEntity(
            id = s.uid,
            username = s.username,
            displayName = s.displayName.ifBlank { s.username },
            email = s.email,
            bio = s.bio,
            // Statistik pengikut/mengikuti tidak ada di ViewerSession; pertahankan
            // nilai dari profil publik (diisi refreshProfile) atau 0.
            followersCount = existing?.followersCount ?: 0,
            followingCount = existing?.followingCount ?: 0,
            isPrivateAccount = s.settings.profileVisibility == "members",
            coins = s.coins,
            avatar = s.avatar,
            role = s.role,
            headline = s.headline,
            location = s.location,
            checkinStreak = s.checkinStreak,
            emailVerified = s.emailVerified,
            topicsCount = s.topicsCount,
            repliesCount = s.repliesCount
        )
    }

    private fun deriveTitle(raw: String): String? {
        val firstLine = raw.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: return null
        if (firstLine.length in 3..160) return firstLine
        if (firstLine.length > 160) return firstLine.take(160)
        val condensed = raw.replace(Regex("\\s+"), " ").trim()
        return condensed.take(160).takeIf { it.length >= 3 }
    }

    private fun extractFirstImageUrl(content: String): String? {
        val regex = Regex("""(https://\S+?\.(?:png|jpg|jpeg|gif|webp|avif))|(/media/[A-Za-z0-9_]+?\.(?:png|jpg|jpeg|gif|webp))""")
        val match = regex.find(content) ?: return null
        val url = match.value.trimEnd('.', ',', ')', ']', '"')
        return if (url.startsWith("/media/")) C2rRemote.SITE_URL + url else url
    }

    private suspend fun <T> apiCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            Result.failure(Exception(ApiError.message(e)))
        }
    }
}
