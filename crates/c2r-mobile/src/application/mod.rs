use dioxus::prelude::*;
use uuid::Uuid;

use crate::domain::AuthSessionState;

#[derive(Clone, Copy)]
pub struct MobileAppState {
    pub auth: Signal<AuthSessionState>,
    pub is_offline: Signal<bool>,
    pub onboarding_completed: Signal<bool>,
}

pub fn use_init_app_state() -> MobileAppState {
    use_context_provider(|| MobileAppState {
        auth: Signal::new(AuthSessionState::Unauthenticated),
        is_offline: Signal::new(false),
        onboarding_completed: Signal::new(false),
    })
}

impl MobileAppState {
    pub fn sign_in_local(&mut self, username: String, display_name: String) {
        self.auth.set(AuthSessionState::Authenticated {
            user_id: Uuid::new_v4(),
            username,
            display_name,
        });
    }

    pub fn sign_out(&mut self) {
        self.auth.set(AuthSessionState::Unauthenticated);
    }
}
