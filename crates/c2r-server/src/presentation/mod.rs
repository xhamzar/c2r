use axum::{
    extract::{ws::WebSocketUpgrade, Path, State},
    http::{HeaderValue, Method, StatusCode},
    response::IntoResponse,
    routing::{get, post},
    Json, Router,
};
use c2r_shared::{ApiErrorResponse, LoginRequest, RegisterRequest};
use c2r_validation::{validate_login, validate_register};
use serde::Serialize;
use tower_http::{cors::CorsLayer, limit::RequestBodyLimitLayer, trace::TraceLayer};
use uuid::Uuid;

use crate::application::AppState;

#[derive(Serialize)]
struct HealthResponse {
    status: &'static str,
    service: &'static str,
}

pub fn build_router(state: AppState, cors_origin: &str) -> Router {
    let origin = cors_origin
        .parse::<HeaderValue>()
        .unwrap_or_else(|_| HeaderValue::from_static("https://c2r.local"));

    let cors = CorsLayer::new()
        .allow_origin(origin)
        .allow_methods([Method::GET, Method::POST, Method::PATCH, Method::DELETE])
        .allow_headers([axum::http::header::AUTHORIZATION, axum::http::header::CONTENT_TYPE]);

    Router::new()
        .route("/health", get(health_check))
        .route("/api/v1/auth/register", post(register_handler))
        .route("/api/v1/auth/login", post(login_handler))
        .route("/api/v1/communities/{id}", get(community_by_id_handler))
        .route("/api/v1/posts/{id}", get(post_by_id_handler))
        .route("/ws", get(ws_upgrade_handler))
        .layer(RequestBodyLimitLayer::new(10 * 1024 * 1024))
        .layer(TraceLayer::new_for_http())
        .layer(cors)
        .with_state(state)
}

async fn health_check() -> Json<HealthResponse> {
    Json(HealthResponse {
        status: "ok",
        service: "c2r-server",
    })
}

async fn register_handler(
    State(_state): State<AppState>,
    Json(payload): Json<RegisterRequest>,
) -> impl IntoResponse {
    if let Err(err) = validate_register(&payload) {
        return (
            StatusCode::BAD_REQUEST,
            Json(ApiErrorResponse {
                code: "VALIDATION_ERROR".to_string(),
                message: err.to_string(),
                request_id: None,
            }),
        );
    }
    (
        StatusCode::NOT_IMPLEMENTED,
        Json(ApiErrorResponse {
            code: "PHASE_4_PENDING".to_string(),
            message: "Endpoint registrasi penuh dijadwalkan pada Phase 4.".to_string(),
            request_id: None,
        }),
    )
}

async fn login_handler(
    State(_state): State<AppState>,
    Json(payload): Json<LoginRequest>,
) -> impl IntoResponse {
    if let Err(err) = validate_login(&payload) {
        return (
            StatusCode::BAD_REQUEST,
            Json(ApiErrorResponse {
                code: "VALIDATION_ERROR".to_string(),
                message: err.to_string(),
                request_id: None,
            }),
        );
    }
    (
        StatusCode::NOT_IMPLEMENTED,
        Json(ApiErrorResponse {
            code: "PHASE_4_PENDING".to_string(),
            message: "Endpoint autentikasi penuh dijadwalkan pada Phase 4.".to_string(),
            request_id: None,
        }),
    )
}

async fn community_by_id_handler(Path(id): Path<Uuid>) -> impl IntoResponse {
    (
        StatusCode::NOT_IMPLEMENTED,
        Json(ApiErrorResponse {
            code: "PHASE_5_PENDING".to_string(),
            message: format!("Detail komunitas {id} dijadwalkan pada Phase 5."),
            request_id: None,
        }),
    )
}

async fn post_by_id_handler(Path(id): Path<Uuid>) -> impl IntoResponse {
    (
        StatusCode::NOT_IMPLEMENTED,
        Json(ApiErrorResponse {
            code: "PHASE_5_PENDING".to_string(),
            message: format!("Detail postingan {id} dijadwalkan pada Phase 5."),
            request_id: None,
        }),
    )
}

async fn ws_upgrade_handler(ws: WebSocketUpgrade) -> impl IntoResponse {
    ws.on_upgrade(|mut socket| async move {
        let _ = socket.close().await;
    })
}
