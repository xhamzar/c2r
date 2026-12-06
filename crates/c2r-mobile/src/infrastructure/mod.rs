use c2r_shared::{ApiErrorResponse, AuthResponse, LoginRequest, RegisterRequest};
use reqwest::Client;
use thiserror::Error;

#[derive(Debug, Error)]
pub enum ApiClientError {
    #[error("Koneksi jaringan terputus.")]
    Network(#[from] reqwest::Error),
    #[error("Server mengembalikan galat: {0}")]
    Api(String),
}

#[derive(Clone)]
pub struct C2rApiClient {
    base_url: String,
    http: Client,
}

impl C2rApiClient {
    pub fn new(base_url: impl Into<String>) -> Self {
        Self {
            base_url: base_url.into(),
            http: Client::new(),
        }
    }

    pub async fn login(&self, req: &LoginRequest) -> Result<AuthResponse, ApiClientError> {
        let url = format!("{}/api/v1/auth/login", self.base_url);
        let resp = self.http.post(url).json(req).send().await?;
        if resp.status().is_success() {
            Ok(resp.json::<AuthResponse>().await?)
        } else {
            let err = resp
                .json::<ApiErrorResponse>()
                .await
                .map(|e| e.message)
                .unwrap_or_else(|_| "Gagal masuk ke akun".to_string());
            Err(ApiClientError::Api(err))
        }
    }

    pub async fn register(&self, req: &RegisterRequest) -> Result<AuthResponse, ApiClientError> {
        let url = format!("{}/api/v1/auth/register", self.base_url);
        let resp = self.http.post(url).json(req).send().await?;
        if resp.status().is_success() {
            Ok(resp.json::<AuthResponse>().await?)
        } else {
            let err = resp
                .json::<ApiErrorResponse>()
                .await
                .map(|e| e.message)
                .unwrap_or_else(|_| "Gagal mendaftarkan akun".to_string());
            Err(ApiClientError::Api(err))
        }
    }
}
