package id.web.c2r.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.web.c2r.data.local.*
import id.web.c2r.data.remote.CheckinStatusDto
import id.web.c2r.data.remote.C2rRemote
import id.web.c2r.data.remote.LeaderboardResponse
import id.web.c2r.data.repository.C2rRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuthLaunchState {
    data object Checking : AuthLaunchState
    data object NeedsOnboarding : AuthLaunchState // intro slides (baru pertama kali)
    data object NeedsUsername : AuthLaunchState // Firebase masuk, belum punya profil C2R
    data object Unauthenticated : AuthLaunchState
    data object Authenticated : AuthLaunchState
}

class C2rViewModel(application: Application) : AndroidViewModel(application) {
    private val db = C2rDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    private val firebaseAuth = C2rRemote.firebaseAuthOrNull()
    private val api = C2rRemote.createApi(firebaseAuth)
    private val repo = C2rRepository(db.c2rDao(), prefs, api, firebaseAuth, application.applicationContext)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _infoMessage = MutableStateFlow<String?>(null)
    val infoMessage: StateFlow<String?> = _infoMessage.asStateFlow()

    private val _detailError = MutableStateFlow<String?>(null)
    /** Galat pemuatan detail topik terakhir; ditampilkan inline di PostDetailScreen. */
    val detailError: StateFlow<String?> = _detailError.asStateFlow()

    private val _detailLoading = MutableStateFlow(false)
    /** True selama loadTopicDetail berjalan; false saat selesai (sukses/gagal). */
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    val isOfflineMode: StateFlow<Boolean> = repo.isOfflineMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )

    val needsOnboarding: StateFlow<Boolean> = repo.needsOnboarding

    val authLaunchState: StateFlow<AuthLaunchState> = combine(
        repo.onboardingDone,
        repo.isAuthenticated,
        repo.needsOnboarding
    ) { onboardingDone, isAuthed, needsOnb ->
        when {
            isAuthed && needsOnb -> AuthLaunchState.NeedsUsername
            isAuthed -> AuthLaunchState.Authenticated
            !onboardingDone -> AuthLaunchState.NeedsOnboarding
            else -> AuthLaunchState.Unauthenticated
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthLaunchState.Checking)

    val profile: StateFlow<UserProfileEntity?> = repo.profile.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val communities: StateFlow<List<CommunityEntity>> = repo.communities.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val posts: StateFlow<List<PostEntity>> = repo.posts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val conversations: StateFlow<List<ConversationEntity>> = repo.conversations.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repo.notifications.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val blockedUsers: StateFlow<List<BlockedUserEntity>> = repo.blockedUsers.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _checkinStatus = MutableStateFlow<CheckinStatusDto?>(null)
    val checkinStatus: StateFlow<CheckinStatusDto?> = _checkinStatus.asStateFlow()

    private val _leaderboard = MutableStateFlow<LeaderboardResponse?>(null)
    val leaderboard: StateFlow<LeaderboardResponse?> = _leaderboard.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PostEntity>?>(null)
    val searchResults: StateFlow<List<PostEntity>?> = _searchResults.asStateFlow()

    init {
        viewModelScope.launch {
            repo.syncSessionOnStart()
            refreshFeed()
        }
    }

    /**
     * Flow per-id WAJIB di-cache di sini (bukan dibuat baru tiap pemanggilan).
     * Alasan: `stateIn(...)` membuat StateFlow BARU setiap kali dipanggil.
     * Bila composable memanggil `vm.observePost(id)` di tiap recomposition,
     * `collectAsStateWithLifecycle()` (lifecycle-runtime-compose 2.8.7)
     * me-reset state-nya ke nilai awal flow baru (null) karena `remember`
     * dan `LaunchedEffect`-nya keyed pada instance flow — layar detail
     * berkedip/terjebak di loading selamanya meski Room sudah punya datanya.
     * Cache per-id membuat instance flow stabil selama ViewModel hidup.
     */
    private val communityFlows = mutableMapOf<String, StateFlow<CommunityEntity?>>()
    private val postFlows = mutableMapOf<String, StateFlow<PostEntity?>>()
    private val commentFlows = mutableMapOf<String, StateFlow<List<CommentEntity>>>()
    private val conversationFlows = mutableMapOf<String, StateFlow<ConversationEntity?>>()
    private val messageFlows = mutableMapOf<String, StateFlow<List<ChatMessageEntity>>>()

    fun observeCommunity(id: String): StateFlow<CommunityEntity?> =
        communityFlows.getOrPut(id) {
            repo.observeCommunity(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observePost(id: String): StateFlow<PostEntity?> =
        postFlows.getOrPut(id) {
            repo.observePost(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observeComments(postId: String): StateFlow<List<CommentEntity>> =
        commentFlows.getOrPut(postId) {
            repo.observeComments(postId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun observeConversation(id: String): StateFlow<ConversationEntity?> =
        conversationFlows.getOrPut(id) {
            repo.observeConversation(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        }

    fun observeMessages(conversationId: String): StateFlow<List<ChatMessageEntity>> =
        messageFlows.getOrPut(conversationId) {
            repo.observeMessages(conversationId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        }

    fun clearError() {
        _actionError.value = null
    }

    fun clearInfo() {
        _infoMessage.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch { repo.setOnboardingDone() }
    }

    // ---- Auth (Firebase asli; login palsu sudah dihapus) ----

    fun login(
        identifier: String,
        password: String,
        onSuccess: () -> Unit,
        onNeedsOnboarding: () -> Unit
    ) {
        viewModelScope.launch {
            repo.login(identifier, password)
                .onSuccess {
                    _actionError.value = null
                    if (repo.needsOnboarding.value) onNeedsOnboarding() else onSuccess()
                }
                .onFailure {
                    if (repo.needsOnboarding.value) onNeedsOnboarding()
                    else _actionError.value = it.message
                }
        }
    }

    fun register(
        username: String,
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onNeedsOnboarding: () -> Unit
    ) {
        viewModelScope.launch {
            repo.register(username, email, password)
                .onSuccess {
                    _actionError.value = null
                    if (repo.needsOnboarding.value) onNeedsOnboarding() else onSuccess()
                }
                .onFailure {
                    if (repo.needsOnboarding.value) onNeedsOnboarding()
                    else _actionError.value = it.message
                }
        }
    }

    fun setupUsername(username: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.completeUsernameOnboarding(username)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            repo.sendPasswordReset(email)
                .onSuccess {
                    _actionError.value = null
                    _infoMessage.value =
                        "Tautan pemulihan dikirim ke ${email.trim()}. Cek kotak masuk (dan folder spam)."
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.logout()
            onDone()
        }
    }

    // ---- Sinkronisasi ----

    /** Pull-to-refresh: muat ulang Pos, feed, dan profil dari API (cache Room bila gagal). */
    fun refreshFeed() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repo.refreshAll()
                .onSuccess { _actionError.value = null }
                .onFailure { _actionError.value = it.message }
            _isRefreshing.value = false
        }
    }

    /**
     * Muat detail topik. Galat TIDAK lagi dilempar ke _actionError (supaya
     * tidak dobel dengan snackbar) — melainkan ke _detailError yang
     * ditampilkan inline di PostDetailScreen beserta tombol coba lagi.
     * Sukses membersihkan error sebelumnya.
     */
    fun loadTopicDetail(topicId: String) {
        viewModelScope.launch {
            _detailLoading.value = true
            _detailError.value = null
            repo.loadTopicDetail(topicId, hitView = true)
                .onSuccess { _detailError.value = null }
                .onFailure { _detailError.value = it.message }
            _detailLoading.value = false
        }
    }

    fun searchTopics(query: String) {
        viewModelScope.launch {
            repo.searchTopics(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = null
    }

    fun toggleOfflineMode(offline: Boolean) {
        viewModelScope.launch {
            repo.setOfflineMode(offline)
            if (!offline) refreshFeed()
        }
    }

    // ---- Aksi feed / komunitas ----

    fun toggleCommunityJoin(community: CommunityEntity) {
        viewModelScope.launch {
            repo.toggleCommunityJoin(community)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun toggleLike(post: PostEntity) {
        viewModelScope.launch {
            repo.toggleLike(post)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun toggleBookmark(post: PostEntity) {
        viewModelScope.launch {
            repo.toggleBookmark(post)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun createPost(content: String, community: CommunityEntity?, imageUri: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.createPost(content, community, imageUri)
                .onSuccess { res ->
                    _actionError.value = null
                    if (res.awarded > 0) _infoMessage.value = "Topik diterbitkan (+${res.awarded} POSK)."
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deletePost(postId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deletePost(postId)
                .onSuccess { onDone() }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun addComment(postId: String, content: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.addComment(postId, content)
                .onSuccess { res ->
                    _actionError.value = null
                    if (res.awarded > 0) _infoMessage.value = "Balasan terkirim (+${res.awarded} POSK)."
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun votePoll(topicId: String, optionIdx: Int) {
        viewModelScope.launch {
            repo.votePoll(topicId, optionIdx)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun markBestAnswer(topicId: String, replyId: String) {
        viewModelScope.launch {
            repo.markBestAnswer(topicId, replyId)
                .onFailure { _actionError.value = it.message }
        }
    }

    // ---- Profil / check-in / leaderboard ----

    fun updateProfile(displayName: String, username: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val currentUsername = profile.value?.username
            repo.updateProfile(displayName, username, bio)
                .onSuccess {
                    _actionError.value = null
                    if (currentUsername != null && username.trim().lowercase() != currentUsername) {
                        _infoMessage.value =
                            "Username tidak bisa diubah lewat API C2R; nama tampilan dan bio sudah disimpan."
                    }
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun setPrivateAccount(isPrivate: Boolean) {
        viewModelScope.launch {
            repo.setPrivateAccount(isPrivate)
                .onFailure { _actionError.value = it.message }
        }
    }

    fun uploadAvatarPhoto(uri: Uri) {
        viewModelScope.launch {
            repo.uploadAvatarPhoto(uri)
                .onSuccess { _infoMessage.value = "Foto profil diperbarui." }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun refreshCheckin() {
        viewModelScope.launch {
            repo.getCheckinStatus()
                .onSuccess { _checkinStatus.value = it }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun claimCheckin() {
        viewModelScope.launch {
            repo.claimCheckin()
                .onSuccess { res ->
                    _infoMessage.value = "Check-in berhasil! +${res.reward} POSK (streak ${res.streak})."
                    refreshCheckin()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun refreshLeaderboard() {
        viewModelScope.launch {
            repo.getLeaderboard()
                .onSuccess { _leaderboard.value = it }
                .onFailure { _actionError.value = it.message }
        }
    }

    // ---- Lokal saja (tanpa endpoint API): chat, notifikasi, blokir ----

    fun sendMessage(conversationId: String, content: String, attachmentLabel: String? = null, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.sendMessage(conversationId, content, attachmentLabel)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch { repo.markConversationRead(conversationId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repo.markAllNotificationsRead() }
    }

    fun unblockUser(id: String) {
        viewModelScope.launch { repo.unblockUser(id) }
    }
}
