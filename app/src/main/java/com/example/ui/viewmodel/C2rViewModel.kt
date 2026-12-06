package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.C2rRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AuthLaunchState {
    data object Checking : AuthLaunchState
    data object NeedsOnboarding : AuthLaunchState
    data object Unauthenticated : AuthLaunchState
    data object Authenticated : AuthLaunchState
}

class C2rViewModel(application: Application) : AndroidViewModel(application) {
    private val db = C2rDatabase.getInstance(application)
    private val prefs = SessionPreferences(application)
    private val repo = C2rRepository(db.c2rDao(), prefs)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _simulateLoadError = MutableStateFlow(false)
    val simulateLoadError: StateFlow<Boolean> = _simulateLoadError.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    val isOfflineMode: StateFlow<Boolean> = repo.isOfflineMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )

    val authLaunchState: StateFlow<AuthLaunchState> = combine(
        repo.onboardingDone,
        repo.isAuthenticated
    ) { onboardingDone, isAuthed ->
        when {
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

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun observeCommunity(id: String): StateFlow<CommunityEntity?> =
        repo.observeCommunity(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun observePost(id: String): StateFlow<PostEntity?> =
        repo.observePost(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun observeComments(postId: String): StateFlow<List<CommentEntity>> =
        repo.observeComments(postId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeConversation(id: String): StateFlow<ConversationEntity?> =
        repo.observeConversation(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun observeMessages(conversationId: String): StateFlow<List<ChatMessageEntity>> =
        repo.observeMessages(conversationId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearError() {
        _actionError.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch { repo.setOnboardingDone() }
    }

    fun login(identifier: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.login(identifier, password)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun register(username: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.register(username, email, password)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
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

    fun refreshFeed() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _simulateLoadError.value = false
            delay(450)
            repo.ensureSeeded()
            _isRefreshing.value = false
        }
    }

    fun toggleOfflineMode(offline: Boolean) {
        viewModelScope.launch { repo.setOfflineMode(offline) }
    }

    fun toggleCommunityJoin(community: CommunityEntity) {
        viewModelScope.launch { repo.toggleCommunityJoin(community) }
    }

    fun toggleLike(post: PostEntity) {
        viewModelScope.launch { repo.toggleLike(post) }
    }

    fun toggleBookmark(post: PostEntity) {
        viewModelScope.launch { repo.toggleBookmark(post) }
    }

    fun createPost(content: String, community: CommunityEntity?, imageUri: String?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.createPost(content, community, imageUri)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun deletePost(postId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deletePost(postId)
            onDone()
        }
    }

    fun addComment(postId: String, content: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.addComment(postId, content)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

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

    fun updateProfile(displayName: String, username: String, bio: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repo.updateProfile(displayName, username, bio)
                .onSuccess {
                    _actionError.value = null
                    onSuccess()
                }
                .onFailure { _actionError.value = it.message }
        }
    }

    fun setPrivateAccount(isPrivate: Boolean) {
        viewModelScope.launch { repo.setPrivateAccount(isPrivate) }
    }

    fun unblockUser(id: String) {
        viewModelScope.launch { repo.unblockUser(id) }
    }
}
