package id.web.c2r

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.web.c2r.ui.components.C2rBottomNavBar
import id.web.c2r.ui.screens.*
import id.web.c2r.ui.theme.C2rTheme
import id.web.c2r.ui.viewmodel.AuthLaunchState
import id.web.c2r.ui.viewmodel.C2rViewModel
import kotlinx.coroutines.launch

object C2rRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val USERNAME_SETUP = "username_setup"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
    const val COMMUNITIES = "communities"
    const val COMMUNITY_DETAIL = "community_detail/{id}"
    const val CREATE_POST = "create_post"
    const val POST_DETAIL = "post_detail/{id}"
    const val MESSAGES = "messages"
    const val PRIVATE_CHAT = "private_chat/{id}"
    const val GROUP_CHAT = "group_chat/{id}"
    const val ACTIVITY = "activity"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val BLOCKED = "blocked"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            C2rTheme {
                C2rAppRoot()
            }
        }
    }
}

@Composable
fun C2rAppRoot(vm: C2rViewModel = viewModel()) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val launchState by vm.authLaunchState.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val communities by vm.communities.collectAsStateWithLifecycle()
    val posts by vm.posts.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val blockedUsers by vm.blockedUsers.collectAsStateWithLifecycle()
    val isOffline by vm.isOfflineMode.collectAsStateWithLifecycle()
    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val actionError by vm.actionError.collectAsStateWithLifecycle()
    val infoMessage by vm.infoMessage.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelTabs = setOf(
        C2rRoutes.HOME,
        C2rRoutes.COMMUNITIES,
        C2rRoutes.MESSAGES,
        C2rRoutes.ACTIVITY,
        C2rRoutes.PROFILE
    )

    val unreadMessages = remember(conversations) { conversations.sumOf { it.unreadCount } }
    val unreadNotifications = remember(notifications) { notifications.count { !it.isRead } }

    // Galat dari aksi di layar yang tidak menampilkan error inline (feed,
    // detail, komunitas, ...) ditampilkan lewat snackbar. Layar auth /
    // buat-postingan / edit-profil menampilkan error-nya sendiri.
    val inlineErrorRoutes = remember {
        setOf(
            C2rRoutes.LOGIN,
            C2rRoutes.REGISTER,
            C2rRoutes.USERNAME_SETUP,
            C2rRoutes.FORGOT_PASSWORD,
            C2rRoutes.CREATE_POST,
            C2rRoutes.EDIT_PROFILE
        )
    }
    LaunchedEffect(actionError, currentRoute) {
        if (actionError != null && currentRoute !in inlineErrorRoutes) {
            snackbarHostState.showSnackbar(actionError!!)
            vm.clearError()
        }
    }
    LaunchedEffect(infoMessage, currentRoute) {
        if (infoMessage != null && currentRoute != C2rRoutes.FORGOT_PASSWORD) {
            snackbarHostState.showSnackbar(infoMessage!!)
            vm.clearInfo()
        }
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan melalui"))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute in topLevelTabs) {
                C2rBottomNavBar(
                    currentRoute = currentRoute!!,
                    unreadMessages = unreadMessages,
                    unreadNotifications = unreadNotifications,
                    onNavigate = { target ->
                        navController.navigate(target) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (currentRoute in topLevelTabs) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = C2rRoutes.SPLASH
            ) {
                composable(C2rRoutes.SPLASH) {
                    SplashScreen(
                        launchState = launchState,
                        onNavigateNext = { state ->
                            val target = when (state) {
                                AuthLaunchState.Authenticated -> C2rRoutes.HOME
                                AuthLaunchState.NeedsOnboarding -> C2rRoutes.ONBOARDING
                                AuthLaunchState.NeedsUsername -> C2rRoutes.USERNAME_SETUP
                                else -> C2rRoutes.LOGIN
                            }
                            navController.navigate(target) {
                                popUpTo(C2rRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(C2rRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onFinished = {
                            vm.completeOnboarding()
                            navController.navigate(C2rRoutes.LOGIN) {
                                popUpTo(C2rRoutes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(C2rRoutes.LOGIN) {
                    LoginScreen(
                        errorMessage = actionError,
                        onClearError = vm::clearError,
                        onLogin = { identifier, password ->
                            vm.login(
                                identifier,
                                password,
                                onSuccess = {
                                    navController.navigate(C2rRoutes.HOME) {
                                        popUpTo(C2rRoutes.LOGIN) { inclusive = true }
                                    }
                                },
                                onNeedsOnboarding = {
                                    navController.navigate(C2rRoutes.USERNAME_SETUP) {
                                        popUpTo(C2rRoutes.LOGIN) { inclusive = true }
                                    }
                                }
                            )
                        },
                        onNavigateRegister = {
                            vm.clearError()
                            navController.navigate(C2rRoutes.REGISTER)
                        },
                        onNavigateForgotPassword = {
                            vm.clearError()
                            navController.navigate(C2rRoutes.FORGOT_PASSWORD)
                        }
                    )
                }

                composable(C2rRoutes.REGISTER) {
                    RegisterScreen(
                        errorMessage = actionError,
                        onClearError = vm::clearError,
                        onRegister = { username, email, password ->
                            vm.register(
                                username,
                                email,
                                password,
                                onSuccess = {
                                    navController.navigate(C2rRoutes.HOME) {
                                        popUpTo(C2rRoutes.LOGIN) { inclusive = true }
                                    }
                                },
                                onNeedsOnboarding = {
                                    navController.navigate(C2rRoutes.USERNAME_SETUP) {
                                        popUpTo(C2rRoutes.LOGIN) { inclusive = true }
                                    }
                                }
                            )
                        },
                        onNavigateLogin = {
                            vm.clearError()
                            navController.popBackStack()
                        }
                    )
                }

                composable(C2rRoutes.USERNAME_SETUP) {
                    UsernameSetupScreen(
                        errorMessage = actionError,
                        onClearError = vm::clearError,
                        onSubmit = { username ->
                            vm.setupUsername(username) {
                                navController.navigate(C2rRoutes.HOME) {
                                    popUpTo(C2rRoutes.USERNAME_SETUP) { inclusive = true }
                                }
                            }
                        },
                        onBackToLogin = {
                            vm.clearError()
                            navController.navigate(C2rRoutes.LOGIN) {
                                popUpTo(C2rRoutes.USERNAME_SETUP) { inclusive = true }
                            }
                        }
                    )
                }

                composable(C2rRoutes.FORGOT_PASSWORD) {
                    ForgotPasswordScreen(
                        errorMessage = actionError,
                        infoMessage = infoMessage,
                        onClearError = vm::clearError,
                        onClearInfo = vm::clearInfo,
                        onSendReset = vm::sendPasswordReset,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(C2rRoutes.HOME) {
                    HomeFeedScreen(
                        posts = posts,
                        isRefreshing = isRefreshing,
                        isOffline = isOffline,
                        onRefresh = vm::refreshFeed,
                        onOpenSearch = { navController.navigate(C2rRoutes.SEARCH) },
                        onOpenNotifications = { navController.navigate(C2rRoutes.ACTIVITY) },
                        onCreatePost = { navController.navigate(C2rRoutes.CREATE_POST) },
                        onOpenCommunities = { navController.navigate(C2rRoutes.COMMUNITIES) },
                        onOpenPost = { id -> navController.navigate("post_detail/$id") },
                        onOpenCommunity = { id -> navController.navigate("community_detail/$id") },
                        onToggleLike = vm::toggleLike,
                        onToggleBookmark = { post ->
                            vm.toggleBookmark(post)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (post.isBookmarked) "Dihapus dari bookmark." else "Disimpan ke bookmark."
                                )
                            }
                        },
                        onSharePost = { post ->
                            shareText("Postingan dari ${post.authorName}", post.content)
                        }
                    )
                }

                composable(C2rRoutes.COMMUNITIES) {
                    ExploreCommunitiesScreen(
                        communities = communities,
                        isOffline = isOffline,
                        onOpenCommunity = { id -> navController.navigate("community_detail/$id") },
                        onToggleJoin = vm::toggleCommunityJoin,
                        onCreatePost = { navController.navigate(C2rRoutes.CREATE_POST) }
                    )
                }

                composable(
                    route = C2rRoutes.COMMUNITY_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val community by vm.observeCommunity(id).collectAsStateWithLifecycle()
                    CommunityDetailScreen(
                        community = community,
                        posts = posts,
                        onBack = { navController.popBackStack() },
                        onToggleJoin = vm::toggleCommunityJoin,
                        onOpenPost = { postId -> navController.navigate("post_detail/$postId") },
                        onToggleLike = vm::toggleLike,
                        onToggleBookmark = vm::toggleBookmark,
                        onShare = { post -> shareText("Postingan C2R", post.content) }
                    )
                }

                composable(C2rRoutes.CREATE_POST) {
                    CreatePostScreen(
                        communities = communities,
                        errorMessage = actionError,
                        onBack = {
                            vm.clearError()
                            navController.popBackStack()
                        },
                        onPublish = { content, comm, uri ->
                            vm.createPost(content, comm, uri) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(
                    route = C2rRoutes.POST_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val post by vm.observePost(id).collectAsStateWithLifecycle()
                    val comments by vm.observeComments(id).collectAsStateWithLifecycle()
                    val detailError by vm.detailError.collectAsStateWithLifecycle()
                    val detailLoading by vm.detailLoading.collectAsStateWithLifecycle()
                    LaunchedEffect(id) { vm.loadTopicDetail(id) }
                    PostDetailScreen(
                        post = post,
                        comments = comments,
                        currentUsername = profile?.username ?: "",
                        isLoading = detailLoading,
                        errorMessage = detailError,
                        onRetry = { vm.loadTopicDetail(id) },
                        onBack = { navController.popBackStack() },
                        onToggleLike = vm::toggleLike,
                        onToggleBookmark = vm::toggleBookmark,
                        onDeletePost = { postId ->
                            vm.deletePost(postId) { navController.popBackStack() }
                        },
                        onAddComment = { text ->
                            vm.addComment(id, text) {}
                        }
                    )
                }

                composable(C2rRoutes.MESSAGES) {
                    ChatListScreen(
                        conversations = conversations,
                        isOffline = isOffline,
                        onOpenConversation = { conv ->
                            vm.markConversationRead(conv.id)
                            if (conv.kind == "group") {
                                navController.navigate("group_chat/${conv.id}")
                            } else {
                                navController.navigate("private_chat/${conv.id}")
                            }
                        }
                    )
                }

                composable(
                    route = C2rRoutes.PRIVATE_CHAT,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val conv by vm.observeConversation(id).collectAsStateWithLifecycle()
                    val msgs by vm.observeMessages(id).collectAsStateWithLifecycle()
                    ChatThreadScreen(
                        conversation = conv,
                        messages = msgs,
                        isOffline = isOffline,
                        isGroup = false,
                        onBack = { navController.popBackStack() },
                        onSendMessage = { text, attach -> vm.sendMessage(id, text, attach) {} }
                    )
                }

                composable(
                    route = C2rRoutes.GROUP_CHAT,
                    arguments = listOf(navArgument("id") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("id") ?: return@composable
                    val conv by vm.observeConversation(id).collectAsStateWithLifecycle()
                    val msgs by vm.observeMessages(id).collectAsStateWithLifecycle()
                    ChatThreadScreen(
                        conversation = conv,
                        messages = msgs,
                        isOffline = isOffline,
                        isGroup = true,
                        onBack = { navController.popBackStack() },
                        onSendMessage = { text, attach -> vm.sendMessage(id, text, attach) {} }
                    )
                }

                composable(C2rRoutes.ACTIVITY) {
                    NotificationsScreen(
                        notifications = notifications,
                        onMarkAllRead = vm::markAllNotificationsRead
                    )
                }

                composable(C2rRoutes.PROFILE) {
                    UserProfileScreen(
                        profile = profile,
                        posts = posts,
                        onOpenSettings = { navController.navigate(C2rRoutes.SETTINGS) },
                        onEditProfile = { navController.navigate(C2rRoutes.EDIT_PROFILE) },
                        onOpenPost = { id -> navController.navigate("post_detail/$id") },
                        onToggleLike = vm::toggleLike,
                        onToggleBookmark = vm::toggleBookmark,
                        onSharePost = { post -> shareText("Postingan C2R", post.content) }
                    )
                }

                composable(C2rRoutes.EDIT_PROFILE) {
                    EditProfileScreen(
                        profile = profile,
                        errorMessage = actionError,
                        onBack = {
                            vm.clearError()
                            navController.popBackStack()
                        },
                        onSave = { name, handle, bio ->
                            vm.updateProfile(name, handle, bio) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable(C2rRoutes.SEARCH) {
                    SearchScreen(
                        posts = posts,
                        communities = communities,
                        onBack = { navController.popBackStack() },
                        onOpenPost = { id -> navController.navigate("post_detail/$id") },
                        onOpenCommunity = { id -> navController.navigate("community_detail/$id") }
                    )
                }

                composable(C2rRoutes.SETTINGS) {
                    SettingsScreen(
                        isOfflineMode = isOffline,
                        onBack = { navController.popBackStack() },
                        onToggleOffline = vm::toggleOfflineMode,
                        onOpenPrivacy = { navController.navigate(C2rRoutes.PRIVACY) },
                        onOpenBlocked = { navController.navigate(C2rRoutes.BLOCKED) },
                        onLogout = {
                            vm.logout {
                                navController.navigate(C2rRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(C2rRoutes.PRIVACY) {
                    PrivacySecurityScreen(
                        isPrivateAccount = profile?.isPrivateAccount ?: false,
                        onBack = { navController.popBackStack() },
                        onTogglePrivate = vm::setPrivateAccount
                    )
                }

                composable(C2rRoutes.BLOCKED) {
                    BlockedUsersScreen(
                        blockedUsers = blockedUsers,
                        onBack = { navController.popBackStack() },
                        onUnblock = vm::unblockUser
                    )
                }
            }
        }
    }
}
