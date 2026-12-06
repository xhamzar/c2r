use serde::{Deserialize, Serialize};
use uuid::Uuid;

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub enum AuthSessionState {
    Checking,
    Unauthenticated,
    Authenticated {
        user_id: Uuid,
        username: String,
        display_name: String,
    },
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum LoadState<T> {
    Loading,
    Empty,
    Ready(T),
    Error,
}
