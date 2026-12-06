package com.example.data.repository

import com.example.data.local.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class C2rRepository(
    private val dao: C2rDao,
    private val prefs: SessionPreferences
) {
    val isAuthenticated: Flow<Boolean> = prefs.isAuthenticated
    val onboardingDone: Flow<Boolean> = prefs.onboardingDone
    val isOfflineMode: Flow<Boolean> = prefs.isOfflineMode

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

    suspend fun ensureSeeded() {
        if (dao.countCommunities() > 0) return

        val now = System.currentTimeMillis()
        dao.upsertProfile(
            UserProfileEntity(
                id = "user_rizky",
                username = "rizkypratama",
                displayName = "Rizky Pratama",
                email = "rizky@c2r.id",
                bio = "System engineer & pegiat komunitas Rust Indonesia. Membangun perangkat lunak yang andal dan terbuka.",
                followersCount = 1240,
                followingCount = 320,
                isPrivateAccount = false
            )
        )

        dao.insertCommunities(
            listOf(
                CommunityEntity(
                    id = "comm_rust",
                    name = "Rust Indonesia",
                    category = "Teknologi",
                    memberCount = 12500,
                    visibility = "Publik",
                    description = "Komunitas untuk belajar, berbagi, dan berkembang bersama Rust, Axum, dan sistem terdistribusi.",
                    rules = "1. Jaga diskusi tetap teknis dan santun.\n2. Sertakan konteks kode saat bertanya.\n3. Dilarang spam atau promosi terselubung.",
                    isJoined = true,
                    roleLabel = "Moderator"
                ),
                CommunityEntity(
                    id = "comm_android",
                    name = "Android Developer",
                    category = "Teknologi",
                    memberCount = 8700,
                    visibility = "Publik",
                    description = "Forum diskusi arsitektur Android modern, Kotlin, FFI/JNI, dan praktik terbaik performa mobile.",
                    rules = "1. Hormati sesama pengembang.\n2. Gunakan tag topik yang sesuai.\n3. Hindari duplikasi thread.",
                    isJoined = true,
                    roleLabel = "Anggota"
                ),
                CommunityEntity(
                    id = "comm_oss",
                    name = "Open Source",
                    category = "Diskusi",
                    memberCount = 6100,
                    visibility = "Publik",
                    description = "Ruang kolaborasi proyek sumber terbuka, lisensi, tata kelola repositori, dan kontribusi pertama.",
                    rules = "1. Patuhi kode etik kontributor.\n2. Berikan ulasan kode yang konstruktif.",
                    isJoined = false
                ),
                CommunityEntity(
                    id = "comm_gaming",
                    name = "Gaming Community",
                    category = "Hobi",
                    memberCount = 15300,
                    visibility = "Publik",
                    description = "Diskusi game indie, arsitektur engine, dan turnamen komunitas akhir pekan.",
                    rules = "1. Sportif dan tanpa ujaran kebencian.\n2. Tandai spoiler cerita.",
                    isJoined = false
                ),
                CommunityEntity(
                    id = "comm_photo",
                    name = "Fotografi",
                    category = "Hobi",
                    memberCount = 4200,
                    visibility = "Privat",
                    description = "Komunitas kurasi fotografi dokumenter, jalanan, dan kritik komposisi editorial.",
                    rules = "1. Hanya unggah karya orisinal.\n2. Sertakan data EXIF bila berkenan.",
                    isJoined = false
                )
            )
        )

        dao.insertPosts(
            listOf(
                PostEntity(
                    id = "post_1",
                    authorId = "user_rizky",
                    authorName = "Rizky Pratama",
                    authorHandle = "@rizkypratama",
                    communityId = "comm_rust",
                    communityName = "Rust Indonesia",
                    content = "Teknologi Rust semakin luar biasa untuk pengembangan aplikasi Android dan layanan backend berkinerja tinggi!",
                    hasBannerDrawable = true,
                    likesCount = 128,
                    commentsCount = 2,
                    isLiked = false,
                    isBookmarked = true,
                    timeLabel = "2 jam yang lalu",
                    createdAtEpochMs = now - 7_200_000L
                ),
                PostEntity(
                    id = "post_2",
                    authorId = "user_rizky",
                    authorName = "Rizky Pratama",
                    authorHandle = "@rizkypratama",
                    communityId = "comm_rust",
                    communityName = "Rust Indonesia",
                    content = "Mari diskusi tentang pola arsitektur async di Rust dengan Tokio dan Axum 0.8. Bagaimana kalian mengelola graceful shutdown dan backpressure WebSocket?",
                    hasBannerDrawable = false,
                    likesCount = 56,
                    commentsCount = 1,
                    isLiked = true,
                    isBookmarked = false,
                    timeLabel = "1 jam yang lalu",
                    createdAtEpochMs = now - 3_600_000L
                ),
                PostEntity(
                    id = "post_3",
                    authorId = "user_andi",
                    authorName = "Andi Saputra",
                    authorHandle = "@andisaputra",
                    communityId = "comm_android",
                    communityName = "Android Developer",
                    content = "Tips offline-first: selalu simpan client_message_id di SQLite lokal sebelum mengirim frame WebSocket agar retry tidak membuat pesan ganda.",
                    hasBannerDrawable = false,
                    likesCount = 89,
                    commentsCount = 0,
                    isLiked = false,
                    isBookmarked = false,
                    timeLabel = "45 menit yang lalu",
                    createdAtEpochMs = now - 2_700_000L
                )
            )
        )

        dao.insertComment(
            CommentEntity(
                id = "cmt_1",
                postId = "post_1",
                authorName = "Andi Saputra",
                content = "Setuju banget! Shared domain models antara mobile dan Axum bikin kontrak API jauh lebih aman.",
                timeLabel = "1 jam yang lalu",
                createdAtEpochMs = now - 3_500_000L
            )
        )
        dao.insertComment(
            CommentEntity(
                id = "cmt_2",
                postId = "post_1",
                authorName = "Dinda Ayu",
                content = "Ditunggu sesi berbagi tentang migrasi PostgreSQL dan SQLx-nya!",
                timeLabel = "30 menit yang lalu",
                createdAtEpochMs = now - 1_800_000L
            )
        )
        dao.insertComment(
            CommentEntity(
                id = "cmt_3",
                postId = "post_2",
                authorName = "Budi Santoso",
                content = "Kami pakai tokio::sync::broadcast + bounded channel per koneksi supaya klien lambat tidak menahan memori.",
                timeLabel = "20 menit yang lalu",
                createdAtEpochMs = now - 1_200_000L
            )
        )

        dao.insertConversations(
            listOf(
                ConversationEntity(
                    id = "conv_andi",
                    kind = "direct",
                    title = "Andi Saputra",
                    lastMessagePreview = "Siap, nanti aku kabari.",
                    timeLabel = "09.24",
                    isOnline = true,
                    unreadCount = 1,
                    updatedAtEpochMs = now - 300_000L
                ),
                ConversationEntity(
                    id = "conv_rust_group",
                    kind = "group",
                    title = "Teknologi Rust",
                    lastMessagePreview = "Budi: Siap, terima kasih!",
                    timeLabel = "08.50",
                    isOnline = false,
                    unreadCount = 0,
                    updatedAtEpochMs = now - 2_400_000L
                ),
                ConversationEntity(
                    id = "conv_android_group",
                    kind = "group",
                    title = "Komunitas Android",
                    lastMessagePreview = "Rina: Ada update?",
                    timeLabel = "Kemarin",
                    isOnline = false,
                    unreadCount = 2,
                    updatedAtEpochMs = now - 86_400_000L
                ),
                ConversationEntity(
                    id = "conv_dinda",
                    kind = "direct",
                    title = "Dinda Ayu",
                    lastMessagePreview = "Sampai ketemu!",
                    timeLabel = "Kemarin",
                    isOnline = false,
                    unreadCount = 0,
                    updatedAtEpochMs = now - 90_000_000L
                )
            )
        )

        dao.insertMessages(
            listOf(
                ChatMessageEntity(
                    clientMessageId = "msg_1",
                    conversationId = "conv_andi",
                    senderName = "Andi Saputra",
                    isMine = false,
                    content = "Halo! 👋",
                    timeLabel = "09.20",
                    deliveryStatus = "READ",
                    createdAtEpochMs = now - 600_000L
                ),
                ChatMessageEntity(
                    clientMessageId = "msg_2",
                    conversationId = "conv_andi",
                    senderName = "Rizky Pratama",
                    isMine = true,
                    content = "Halo juga! Ada rencana ngopi minggu ini?",
                    timeLabel = "09.22",
                    deliveryStatus = "READ",
                    createdAtEpochMs = now - 450_000L
                ),
                ChatMessageEntity(
                    clientMessageId = "msg_3",
                    conversationId = "conv_andi",
                    senderName = "Andi Saputra",
                    isMine = false,
                    content = "Siap, nanti aku kabari.",
                    timeLabel = "09.24",
                    deliveryStatus = "READ",
                    createdAtEpochMs = now - 300_000L
                ),
                ChatMessageEntity(
                    clientMessageId = "msg_4",
                    conversationId = "conv_rust_group",
                    senderName = "Budi Santoso",
                    isMine = false,
                    content = "Skema migrasi 0001_initial_schema.sql sudah siap ditinjau.",
                    timeLabel = "08.50",
                    deliveryStatus = "READ",
                    createdAtEpochMs = now - 2_400_000L
                )
            )
        )

        dao.insertNotifications(
            listOf(
                NotificationEntity(
                    id = "notif_1",
                    title = "Komentar baru dari Andi Saputra",
                    body = "Mengomentari postingan Anda di Rust Indonesia.",
                    category = "Komentar",
                    timeLabel = "15 menit lalu",
                    isRead = false,
                    createdAtEpochMs = now - 900_000L
                ),
                NotificationEntity(
                    id = "notif_2",
                    title = "Pengumuman Komunitas Android Developer",
                    body = "Jadwal diskusi arsitektur offline-first hari Sabtu pukul 19.00 WIB.",
                    category = "Pengumuman",
                    timeLabel = "2 jam lalu",
                    isRead = false,
                    createdAtEpochMs = now - 7_200_000L
                ),
                NotificationEntity(
                    id = "notif_3",
                    title = "Dinda Ayu mulai mengikuti Anda",
                    body = "Lihat profil Dinda Ayu untuk terhubung kembali.",
                    category = "Pengikut",
                    timeLabel = "Kemarin",
                    isRead = true,
                    createdAtEpochMs = now - 86_400_000L
                )
            )
        )

        dao.insertBlockedUsers(
            listOf(
                BlockedUserEntity(
                    id = "blk_1",
                    username = "akun_spam99",
                    displayName = "Promosi Otomatis",
                    blockedAtLabel = "Diblokir 3 hari lalu"
                )
            )
        )
    }

    suspend fun setOnboardingDone() = prefs.setOnboardingDone(true)

    suspend fun login(identifier: String, password: String): Result<Unit> {
        if (identifier.isBlank()) return Result.failure(IllegalArgumentException("Email atau username wajib diisi."))
        if (password.length < 8) return Result.failure(IllegalArgumentException("Kata sandi minimal 8 karakter."))
        ensureSeeded()
        val existing = dao.observeProfile().first()
        if (existing != null) {
            val cleanHandle = identifier.substringBefore("@").trim().lowercase().ifBlank { existing.username }
            dao.upsertProfile(
                existing.copy(
                    username = cleanHandle,
                    email = if (identifier.contains("@")) identifier.trim() else existing.email
                )
            )
        }
        prefs.setAuthenticated(true, identifier.trim())
        return Result.success(Unit)
    }

    suspend fun register(username: String, email: String, password: String): Result<Unit> {
        val cleanUser = username.trim()
        val cleanEmail = email.trim()
        if (cleanUser.length < 3 || !cleanUser.all { it.isLetterOrDigit() || it == '_' }) {
            return Result.failure(IllegalArgumentException("Username harus 3-32 karakter (huruf, angka, garis bawah)."))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        if (password.length < 8 || !password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Kata sandi minimal 8 karakter dengan huruf dan angka."))
        }
        ensureSeeded()
        dao.upsertProfile(
            UserProfileEntity(
                id = "user_${UUID.randomUUID().toString().take(8)}",
                username = cleanUser.lowercase(),
                displayName = cleanUser,
                email = cleanEmail,
                bio = "Anggota baru komunitas Connect to Reality.",
                followersCount = 1,
                followingCount = 4
            )
        )
        prefs.setAuthenticated(true, cleanUser)
        return Result.success(Unit)
    }

    suspend fun logout() {
        prefs.setAuthenticated(false)
    }

    suspend fun setOfflineMode(offline: Boolean) {
        prefs.setOfflineMode(offline)
        if (!offline) {
            dao.markPendingMessagesSynced("SENT")
        }
    }

    suspend fun toggleCommunityJoin(community: CommunityEntity) {
        val nextJoined = !community.isJoined
        val nextCount = if (nextJoined) community.memberCount + 1 else (community.memberCount - 1).coerceAtLeast(0)
        dao.updateCommunityMembership(community.id, nextJoined, nextCount)
    }

    suspend fun toggleLike(post: PostEntity) {
        val nextLiked = !post.isLiked
        val nextCount = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0)
        dao.updatePostLike(post.id, nextLiked, nextCount)
    }

    suspend fun toggleBookmark(post: PostEntity) {
        dao.updatePostBookmark(post.id, !post.isBookmarked)
    }

    suspend fun createPost(content: String, community: CommunityEntity?, imageUri: String?): Result<Unit> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Isi postingan tidak boleh kosong."))
        }
        val profile = dao.observeProfile().first()
        val now = System.currentTimeMillis()
        dao.insertPost(
            PostEntity(
                id = "post_${UUID.randomUUID()}",
                authorId = profile?.id ?: "user_rizky",
                authorName = profile?.displayName ?: "Rizky Pratama",
                authorHandle = "@${profile?.username ?: "rizkypratama"}",
                communityId = community?.id,
                communityName = community?.name,
                content = trimmed,
                hasBannerDrawable = false,
                imageUri = imageUri,
                likesCount = 0,
                commentsCount = 0,
                isLiked = false,
                isBookmarked = false,
                timeLabel = "Baru saja",
                createdAtEpochMs = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun deletePost(postId: String) {
        dao.deletePost(postId)
    }

    suspend fun addComment(postId: String, content: String): Result<Unit> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Komentar tidak boleh kosong."))
        }
        val profile = dao.observeProfile().first()
        dao.insertComment(
            CommentEntity(
                id = "cmt_${UUID.randomUUID()}",
                postId = postId,
                authorName = profile?.displayName ?: "Rizky Pratama",
                content = trimmed,
                timeLabel = "Baru saja",
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        dao.incrementPostCommentCount(postId)
        return Result.success(Unit)
    }

    suspend fun sendMessage(conversationId: String, content: String, attachmentLabel: String? = null): Result<Unit> {
        val trimmed = content.trim()
        if (trimmed.isEmpty() && attachmentLabel == null) {
            return Result.failure(IllegalArgumentException("Pesan tidak boleh kosong."))
        }
        val profile = dao.observeProfile().first()
        val offline = prefs.isOfflineMode.first()
        val now = System.currentTimeMillis()
        val timeText = SimpleDateFormat("HH.mm", Locale.getDefault()).format(Date(now))
        val preview = trimmed.ifEmpty { "Lampiran: $attachmentLabel" }
        dao.insertMessage(
            ChatMessageEntity(
                clientMessageId = UUID.randomUUID().toString(),
                conversationId = conversationId,
                senderName = profile?.displayName ?: "Rizky Pratama",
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

    suspend fun markAllNotificationsRead() {
        dao.markAllNotificationsRead()
    }

    suspend fun updateProfile(displayName: String, username: String, bio: String): Result<Unit> {
        if (displayName.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Nama tampilan minimal 2 karakter."))
        }
        if (username.trim().length < 3) {
            return Result.failure(IllegalArgumentException("Username minimal 3 karakter."))
        }
        val current = dao.observeProfile().first() ?: return Result.failure(IllegalStateException("Profil tidak ditemukan."))
        dao.upsertProfile(
            current.copy(
                displayName = displayName.trim(),
                username = username.trim().lowercase(),
                bio = bio.trim()
            )
        )
        return Result.success(Unit)
    }

    suspend fun setPrivateAccount(isPrivate: Boolean) {
        val current = dao.observeProfile().first() ?: return
        dao.upsertProfile(current.copy(isPrivateAccount = isPrivate))
    }

    suspend fun unblockUser(id: String) {
        dao.unblockUser(id)
    }
}
