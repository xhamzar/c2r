use c2r_shared::{LoginRequest, RegisterRequest};
use c2r_validation::{validate_email, validate_login, validate_register};
use dioxus::prelude::*;

use crate::application::MobileAppState;
use crate::presentation::components::{EmptyState, ProtectedShell};
use crate::presentation::routes::C2rRoute;

#[component]
pub fn SplashScreen() -> Element {
    let nav = use_navigator();
    use_effect(move || {
        nav.replace(C2rRoute::OnboardingScreen {});
    });
    rsx! {
        div { style: "min-height:100vh;display:flex;flex-direction:column;justify-content:center;align-items:center;padding:24px;",
            h1 { "C2R" }
            p { "Connect to Reality" }
            p { style: "color:var(--c2r-slate);margin-top:12px;", "Bersama, lebih dekat dengan komunitas." }
        }
    }
}

#[component]
pub fn OnboardingScreen() -> Element {
    let nav = use_navigator();
    let mut step = use_signal(|| 0usize);
    rsx! {
        div { style: "min-height:100vh;display:flex;flex-direction:column;justify-content:space-between;padding:24px;",
            div { style: "text-align:right;",
                button { class: "c2r-btn-outline", style: "width:auto;padding:0 16px;", onclick: move |_| { nav.replace(C2rRoute::LoginScreen {}); }, "Lewati" }
            }
            div { style: "text-align:center;",
                h2 { "Bangun Koneksi di Komunitas" }
                p { style: "color:var(--c2r-slate);margin-top:8px;", "Diskusi, berbagi, dan tumbuh bersama. (Slide {step() + 1}/3)" }
            }
            button {
                class: "c2r-btn-primary",
                onclick: move |_| {
                    if step() < 2 {
                        step.set(step() + 1);
                    } else {
                        nav.replace(C2rRoute::LoginScreen {});
                    }
                },
                "Lanjut ->"
            }
        }
    }
}

#[component]
pub fn LoginScreen() -> Element {
    let mut app_state = use_context::<MobileAppState>();
    let nav = use_navigator();
    let mut identifier = use_signal(String::new);
    let mut password = use_signal(String::new);
    let mut error_msg = use_signal(|| Option::<String>::None);

    rsx! {
        div { style: "padding:24px;display:flex;flex-direction:column;gap:14px;",
            h2 { "Masuk ke Akun" }
            p { style: "color:var(--c2r-slate);", "Akses komunitas favoritmu" }
            input { class: "c2r-input", placeholder: "Email atau Username", value: "{identifier}", oninput: move |e| identifier.set(e.value()) }
            input { class: "c2r-input", r#type: "password", placeholder: "Password", value: "{password}", oninput: move |e| password.set(e.value()) }
            if let Some(err) = error_msg() {
                p { style: "color:var(--c2r-danger);font-size:13px;", "{err}" }
            }
            button {
                class: "c2r-btn-primary",
                onclick: move |_| {
                    let req = LoginRequest { identifier: identifier(), password: password() };
                    match validate_login(&req) {
                        Ok(()) => {
                            error_msg.set(None);
                            app_state.sign_in_local(req.identifier.clone(), req.identifier);
                            nav.replace(C2rRoute::HomeFeedScreen {});
                        }
                        Err(err) => error_msg.set(Some(err.to_string())),
                    }
                },
                "Masuk"
            }
            Link { to: C2rRoute::ForgotPasswordScreen {}, "Lupa Password?" }
            Link { to: C2rRoute::RegisterScreen {}, "Daftar Akun" }
        }
    }
}

#[component]
pub fn RegisterScreen() -> Element {
    let mut app_state = use_context::<MobileAppState>();
    let nav = use_navigator();
    let mut username = use_signal(String::new);
    let mut email = use_signal(String::new);
    let mut password = use_signal(String::new);
    let mut error_msg = use_signal(|| Option::<String>::None);

    rsx! {
        div { style: "padding:24px;display:flex;flex-direction:column;gap:14px;",
            h2 { "Daftar Akun" }
            p { style: "color:var(--c2r-slate);", "Bergabung dengan komunitas kami" }
            input { class: "c2r-input", placeholder: "Username", value: "{username}", oninput: move |e| username.set(e.value()) }
            input { class: "c2r-input", placeholder: "Email", value: "{email}", oninput: move |e| email.set(e.value()) }
            input { class: "c2r-input", r#type: "password", placeholder: "Password", value: "{password}", oninput: move |e| password.set(e.value()) }
            if let Some(err) = error_msg() {
                p { style: "color:var(--c2r-danger);font-size:13px;", "{err}" }
            }
            button {
                class: "c2r-btn-primary",
                onclick: move |_| {
                    let req = RegisterRequest {
                        username: username(),
                        email: email(),
                        password: password(),
                        display_name: None,
                    };
                    match validate_register(&req) {
                        Ok(()) => {
                            error_msg.set(None);
                            app_state.sign_in_local(req.username.clone(), req.username);
                            nav.replace(C2rRoute::HomeFeedScreen {});
                        }
                        Err(err) => error_msg.set(Some(err.to_string())),
                    }
                },
                "Daftar"
            }
            Link { to: C2rRoute::LoginScreen {}, "Sudah punya akun? Masuk" }
        }
    }
}

#[component]
pub fn ForgotPasswordScreen() -> Element {
    let mut email = use_signal(String::new);
    let mut feedback = use_signal(|| Option::<String>::None);
    rsx! {
        div { style: "padding:24px;display:flex;flex-direction:column;gap:14px;",
            h2 { "Lupa Password" }
            input { class: "c2r-input", placeholder: "Email terdaftar", value: "{email}", oninput: move |e| email.set(e.value()) }
            if let Some(msg) = feedback() { p { "{msg}" } }
            button {
                class: "c2r-btn-primary",
                onclick: move |_| {
                    match validate_email(&email()) {
                        Ok(()) => feedback.set(Some("Tautan pemulihan dikirim ke email Anda.".to_string())),
                        Err(err) => feedback.set(Some(err.to_string())),
                    }
                },
                "Kirim Tautan Reset"
            }
            Link { to: C2rRoute::LoginScreen {}, "Kembali ke Masuk" }
        }
    }
}

#[component]
pub fn HomeFeedScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "home", title: "C2R",
            div { style: "display:flex;justify-content:space-between;margin-bottom:16px;",
                span { "Untukmu · Komunitas · Trending" }
                Link { to: C2rRoute::CreatePostScreen {}, "+ Buat" }
            }
            EmptyState { title: "Feed siap disinkronkan", subtitle: "Hubungkan server Axum pada Phase 3-5 atau muat cache lokal." }
        }
    }
}

#[component]
pub fn ExploreCommunitiesScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "communities", title: "Komunitas",
            EmptyState { title: "Direktori Komunitas", subtitle: "Daftar komunitas publik & privat akan disinkronkan pada Phase 5." }
        }
    }
}

#[component]
pub fn CommunityDetailScreen(id: String) -> Element {
    rsx! {
        ProtectedShell { active_tab: "communities", title: "Detail Komunitas",
            p { "Komunitas ID: {id}" }
        }
    }
}

#[component]
pub fn CreatePostScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "home", title: "Buat Postingan",
            p { "Form pembuatan postingan teks dan gambar." }
        }
    }
}

#[component]
pub fn PostDetailScreen(id: String) -> Element {
    rsx! {
        ProtectedShell { active_tab: "home", title: "Detail Postingan",
            p { "Postingan ID: {id}" }
        }
    }
}

#[component]
pub fn ChatListScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "messages", title: "Pesan",
            EmptyState { title: "Belum ada percakapan", subtitle: "Pesan pribadi & grup real-time hadir pada Phase 6." }
        }
    }
}

#[component]
pub fn PrivateChatScreen(id: String) -> Element {
    rsx! {
        ProtectedShell { active_tab: "messages", title: "Chat Pribadi",
            p { "Percakapan Pribadi: {id}" }
        }
    }
}

#[component]
pub fn GroupChatScreen(id: String) -> Element {
    rsx! {
        ProtectedShell { active_tab: "messages", title: "Chat Grup",
            p { "Percakapan Grup: {id}" }
        }
    }
}

#[component]
pub fn NotificationsScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "activity", title: "Aktivitas",
            EmptyState { title: "Belum ada notifikasi", subtitle: "Balasan, mention, dan undangan komunitas muncul di sini." }
        }
    }
}

#[component]
pub fn UserProfileScreen() -> Element {
    let mut app_state = use_context::<MobileAppState>();
    rsx! {
        ProtectedShell { active_tab: "profile", title: "Profil",
            div { style: "display:flex;flex-direction:column;gap:12px;",
                Link { to: C2rRoute::EditProfileScreen {}, class: "c2r-btn-outline", "Edit Profil" }
                Link { to: C2rRoute::SettingsScreen {}, class: "c2r-btn-outline", "Pengaturan" }
                button { class: "c2r-btn-primary", onclick: move |_| app_state.sign_out(), "Keluar" }
            }
        }
    }
}

#[component]
pub fn EditProfileScreen() -> Element {
    rsx! { ProtectedShell { active_tab: "profile", title: "Edit Profil", p { "Ubah nama tampilan dan bio." } } }
}

#[component]
pub fn SearchScreen() -> Element {
    rsx! { ProtectedShell { active_tab: "home", title: "Cari", p { "Cari postingan, komunitas, dan pengguna." } } }
}

#[component]
pub fn SettingsScreen() -> Element {
    rsx! {
        ProtectedShell { active_tab: "profile", title: "Pengaturan",
            div { style: "display:flex;flex-direction:column;gap:10px;",
                Link { to: C2rRoute::PrivacySecurityScreen {}, "Privasi & Keamanan" }
                Link { to: C2rRoute::BlockedUsersScreen {}, "Pengguna Diblokir" }
            }
        }
    }
}

#[component]
pub fn PrivacySecurityScreen() -> Element {
    rsx! { ProtectedShell { active_tab: "profile", title: "Privasi & Keamanan", p { "Kelola sesi aktif dan privasi akun." } } }
}

#[component]
pub fn BlockedUsersScreen() -> Element {
    rsx! { ProtectedShell { active_tab: "profile", title: "Pengguna Diblokir", p { "Daftar pengguna yang diblokir." } } }
}
