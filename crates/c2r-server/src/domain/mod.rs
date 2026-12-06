use c2r_shared::CommunityRole;
use thiserror::Error;

#[derive(Debug, Error)]
pub enum DomainError {
    #[error("Autentikasi diperlukan.")]
    Unauthorized,
    #[error("Akses ditolak untuk aksi ini.")]
    Forbidden,
    #[error("Data tidak ditemukan.")]
    NotFound,
    #[error("Konflik data: {0}")]
    Conflict(String),
    #[error("{0}")]
    Validation(#[from] c2r_validation::ValidationError),
    #[error("Kesalahan internal server.")]
    Internal,
}

pub fn ensure_can_manage_community(role: Option<CommunityRole>) -> Result<(), DomainError> {
    match role {
        Some(r) if r.can_manage_community() => Ok(()),
        _ => Err(DomainError::Forbidden),
    }
}

pub fn ensure_can_moderate(role: Option<CommunityRole>) -> Result<(), DomainError> {
    match role {
        Some(r) if r.can_moderate_content() => Ok(()),
        _ => Err(DomainError::Forbidden),
    }
}
