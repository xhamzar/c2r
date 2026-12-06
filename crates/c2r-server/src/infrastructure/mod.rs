use std::env;

use argon2::{
    password_hash::{rand_core::OsRng, PasswordHash, PasswordHasher, PasswordVerifier, SaltString},
    Argon2,
};
use chrono::Utc;
use jsonwebtoken::{decode, encode, DecodingKey, EncodingKey, Header, Validation};
use serde::{Deserialize, Serialize};
use sqlx::{postgres::PgPoolOptions, PgPool};
use thiserror::Error;
use uuid::Uuid;

#[derive(Debug, Error)]
pub enum InfraError {
    #[error("Variabel lingkungan wajib tidak ditemukan: {0}")]
    MissingEnv(&'static str),
    #[error("Gagal terhubung ke database: {0}")]
    Database(#[from] sqlx::Error),
    #[error("Gagal memproses password hash")]
    PasswordHash,
    #[error("Token JWT tidak valid")]
    Jwt,
}

#[derive(Debug, Clone)]
pub struct ServerConfig {
    pub host: String,
    pub port: u16,
    pub database_url: String,
    pub jwt_secret: String,
    pub access_ttl_secs: i64,
    pub cors_origin: String,
}

impl ServerConfig {
    pub fn from_env() -> Result<Self, InfraError> {
        let database_url = env::var("DATABASE_URL").map_err(|_| InfraError::MissingEnv("DATABASE_URL"))?;
        let jwt_secret = env::var("JWT_SECRET").map_err(|_| InfraError::MissingEnv("JWT_SECRET"))?;
        let host = env::var("HOST").unwrap_or_else(|_| "0.0.0.0".to_string());
        let port = env::var("PORT")
            .ok()
            .and_then(|v| v.parse().ok())
            .unwrap_or(8080);
        let access_ttl_secs = env::var("JWT_ACCESS_TTL_SECS")
            .ok()
            .and_then(|v| v.parse().ok())
            .unwrap_or(900);
        let cors_origin = env::var("CORS_ORIGIN").unwrap_or_else(|_| "https://c2r.local".to_string());

        Ok(Self {
            host,
            port,
            database_url,
            jwt_secret,
            access_ttl_secs,
            cors_origin,
        })
    }
}

pub async fn build_pg_pool(database_url: &str) -> Result<PgPool, InfraError> {
    let pool = PgPoolOptions::new()
        .max_connections(16)
        .connect(database_url)
        .await?;
    Ok(pool)
}

pub struct PasswordService;

impl PasswordService {
    pub fn hash(&self, plain: &str) -> Result<String, InfraError> {
        let salt = SaltString::generate(&mut OsRng);
        Argon2::default()
            .hash_password(plain.as_bytes(), &salt)
            .map(|h| h.to_string())
            .map_err(|_| InfraError::PasswordHash)
    }

    pub fn verify(&self, plain: &str, encoded_hash: &str) -> bool {
        let Ok(parsed) = PasswordHash::new(encoded_hash) else {
            return false;
        };
        Argon2::default()
            .verify_password(plain.as_bytes(), &parsed)
            .is_ok()
    }
}

#[derive(Debug, Serialize, Deserialize)]
pub struct AccessClaims {
    pub sub: Uuid,
    pub exp: i64,
    pub iat: i64,
}

pub struct JwtService {
    encoding: EncodingKey,
    decoding: DecodingKey,
    ttl_secs: i64,
}

impl JwtService {
    pub fn new(secret: &str, ttl_secs: i64) -> Self {
        Self {
            encoding: EncodingKey::from_secret(secret.as_bytes()),
            decoding: DecodingKey::from_secret(secret.as_bytes()),
            ttl_secs,
        }
    }

    pub fn issue_access_token(&self, user_id: Uuid) -> Result<String, InfraError> {
        let now = Utc::now().timestamp();
        let claims = AccessClaims {
            sub: user_id,
            iat: now,
            exp: now + self.ttl_secs,
        };
        encode(&Header::default(), &claims, &self.encoding).map_err(|_| InfraError::Jwt)
    }

    pub fn verify_access_token(&self, token: &str) -> Result<AccessClaims, InfraError> {
        decode::<AccessClaims>(token, &self.decoding, &Validation::default())
            .map(|data| data.claims)
            .map_err(|_| InfraError::Jwt)
    }
}
