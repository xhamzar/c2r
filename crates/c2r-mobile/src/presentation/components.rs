use dioxus::prelude::*;

use crate::application::MobileAppState;
use crate::domain::AuthSessionState;
use crate::presentation::routes::C2rRoute;

#[component]
pub fn ProtectedShell(active_tab: &'static str, title: &'static str, children: Element) -> Element {
    let app_state = use_context::<MobileAppState>();
    let navigator = use_navigator();

    let is_authed = matches!(
        &*app_state.auth.read(),
        AuthSessionState::Authenticated { .. }
    );
    if !is_authed {
        navigator.replace(C2rRoute::LoginScreen {});
        return rsx! { LoadingState { message: "Mengalihkan ke halaman masuk..." } };
    }

    rsx! {
        div { class: "c2r-shell",
            if *app_state.is_offline.read() {
                OfflineBanner {}
            }
            header { class: "c2r-topbar",
                strong { "{title}" }
                div { style: "display:flex;gap:12px;",
                    Link { to: C2rRoute::SearchScreen {}, "Cari" }
                    Link { to: C2rRoute::NotificationsScreen {}, "Notifikasi" }
                }
            }
            main { class: "c2r-content",
                {children}
            }
            BottomNav { active_tab }
        }
    }
}

#[component]
pub fn BottomNav(active_tab: &'static str) -> Element {
    rsx! {
        nav { class: "c2r-bottom-nav",
            Link { to: C2rRoute::HomeFeedScreen {}, class: if active_tab == "home" { "c2r-nav-item active" } else { "c2r-nav-item" }, "Beranda" }
            Link { to: C2rRoute::ExploreCommunitiesScreen {}, class: if active_tab == "communities" { "c2r-nav-item active" } else { "c2r-nav-item" }, "Komunitas" }
            Link { to: C2rRoute::ChatListScreen {}, class: if active_tab == "messages" { "c2r-nav-item active" } else { "c2r-nav-item" }, "Pesan" }
            Link { to: C2rRoute::NotificationsScreen {}, class: if active_tab == "activity" { "c2r-nav-item active" } else { "c2r-nav-item" }, "Aktivitas" }
            Link { to: C2rRoute::UserProfileScreen {}, class: if active_tab == "profile" { "c2r-nav-item active" } else { "c2r-nav-item" }, "Profil" }
        }
    }
}

#[component]
pub fn LoadingState(message: &'static str) -> Element {
    rsx! {
        div { style: "padding:32px;text-align:center;color:var(--c2r-slate);", "{message}" }
    }
}

#[component]
pub fn EmptyState(title: &'static str, subtitle: &'static str) -> Element {
    rsx! {
        div { style: "padding:32px;text-align:center;border:1px solid var(--c2r-border);border-radius:10px;",
            h3 { style: "margin-bottom:8px;", "{title}" }
            p { style: "color:var(--c2r-slate);", "{subtitle}" }
        }
    }
}

#[component]
pub fn ErrorState(message: String, on_retry: EventHandler<()>) -> Element {
    rsx! {
        div { style: "padding:20px;border:1px solid var(--c2r-danger);border-radius:10px;",
            p { style: "color:var(--c2r-danger);margin-bottom:12px;", "{message}" }
            button { class: "c2r-btn-outline", onclick: move |_| on_retry.call(()), "Coba Lagi" }
        }
    }
}

#[component]
pub fn OfflineBanner() -> Element {
    rsx! {
        div { style: "padding:8px 16px;background:var(--c2r-ink);color:#fff;font-size:12px;text-align:center;",
            "Mode luring aktif — data disimpan di cache lokal."
        }
    }
}
