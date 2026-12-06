use dioxus::prelude::*;

use super::screens::*;

#[derive(Clone, Routable, Debug, PartialEq)]
pub enum C2rRoute {
    #[route("/")]
    SplashScreen {},
    #[route("/onboarding")]
    OnboardingScreen {},
    #[route("/login")]
    LoginScreen {},
    #[route("/register")]
    RegisterScreen {},
    #[route("/forgot-password")]
    ForgotPasswordScreen {},
    #[route("/home")]
    HomeFeedScreen {},
    #[route("/communities")]
    ExploreCommunitiesScreen {},
    #[route("/communities/:id")]
    CommunityDetailScreen { id: String },
    #[route("/posts/new")]
    CreatePostScreen {},
    #[route("/posts/:id")]
    PostDetailScreen { id: String },
    #[route("/messages")]
    ChatListScreen {},
    #[route("/messages/direct/:id")]
    PrivateChatScreen { id: String },
    #[route("/messages/group/:id")]
    GroupChatScreen { id: String },
    #[route("/notifications")]
    NotificationsScreen {},
    #[route("/profile")]
    UserProfileScreen {},
    #[route("/profile/edit")]
    EditProfileScreen {},
    #[route("/search")]
    SearchScreen {},
    #[route("/settings")]
    SettingsScreen {},
    #[route("/settings/privacy")]
    PrivacySecurityScreen {},
    #[route("/settings/blocked")]
    BlockedUsersScreen {},
}
