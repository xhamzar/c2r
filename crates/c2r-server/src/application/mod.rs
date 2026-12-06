use std::sync::Arc;

use sqlx::PgPool;

use crate::infrastructure::{JwtService, PasswordService, ServerConfig};

#[derive(Clone)]
pub struct AppState {
    pub pool: PgPool,
    pub config: ServerConfig,
    pub passwords: Arc<PasswordService>,
    pub jwt: Arc<JwtService>,
}

impl AppState {
    pub fn new(pool: PgPool, config: ServerConfig) -> Self {
        let jwt = Arc::new(JwtService::new(&config.jwt_secret, config.access_ttl_secs));
        Self {
            pool,
            config,
            passwords: Arc::new(PasswordService),
            jwt,
        }
    }
}
