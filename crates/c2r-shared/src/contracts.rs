use chrono::{DateTime, Utc};
use serde::{Deserialize, Serialize};
use uuid::Uuid;

use crate::models::{ChatMessage, CommunityVisibility, UserProfile};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct RegisterRequest {
    pub username: String,
    pub email: String,
    pub password: String,
    pub display_name: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct LoginRequest {
    pub identifier: String,
    pub password: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ForgotPasswordRequest {
    pub email: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct RefreshTokenRequest {
    pub refresh_token: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AuthTokens {
    pub access_token: String,
    pub refresh_token: String,
    pub expires_in_secs: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AuthResponse {
    pub profile: UserProfile,
    pub tokens: AuthTokens,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CreateCommunityRequest {
    pub name: String,
    pub category: String,
    pub description: String,
    pub rules: String,
    pub visibility: CommunityVisibility,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CreatePostRequest {
    pub community_id: Option<Uuid>,
    pub content: String,
    pub image_url: Option<String>,
    pub is_announcement: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SendMessageRequest {
    pub client_message_id: Uuid,
    pub conversation_id: Uuid,
    pub reply_to_message_id: Option<Uuid>,
    pub content: String,
    pub attachment_url: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CursorPage<T> {
    pub items: Vec<T>,
    pub next_cursor: Option<String>,
    pub has_more: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct ApiErrorResponse {
    pub code: String,
    pub message: String,
    pub request_id: Option<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", rename_all = "snake_case")]
pub enum WsClientEvent {
    SendMessage(SendMessageRequest),
    Typing {
        conversation_id: Uuid,
        is_typing: bool,
    },
    MarkDelivered {
        conversation_id: Uuid,
        message_id: Uuid,
    },
    MarkRead {
        conversation_id: Uuid,
        message_id: Uuid,
    },
    Ping,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", rename_all = "snake_case")]
pub enum WsServerEvent {
    MessageAck {
        client_message_id: Uuid,
        message: ChatMessage,
    },
    NewMessage(ChatMessage),
    Typing {
        conversation_id: Uuid,
        user_id: Uuid,
        is_typing: bool,
    },
    ReceiptUpdated {
        conversation_id: Uuid,
        message_id: Uuid,
        user_id: Uuid,
        read_at: Option<DateTime<Utc>>,
    },
    PresenceChanged {
        user_id: Uuid,
        is_online: bool,
        last_seen_at: DateTime<Utc>,
    },
    Pong,
}
