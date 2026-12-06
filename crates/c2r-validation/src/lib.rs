use c2r_shared::{CreateCommunityRequest, CreatePostRequest, LoginRequest, RegisterRequest, SendMessageRequest};
use thiserror::Error;

#[derive(Debug, Error, PartialEq, Eq)]
pub enum ValidationError {
    #[error("Username harus 3-32 karakter (huruf, angka, garis bawah).")]
    InvalidUsername,
    #[error("Format email tidak valid.")]
    InvalidEmail,
    #[error("Kata sandi minimal 8 karakter dan mengandung huruf serta angka.")]
    WeakPassword,
    #[error("Email atau username wajib diisi.")]
    MissingIdentifier,
    #[error("Nama komunitas harus 3-60 karakter.")]
    InvalidCommunityName,
    #[error("Konten postingan tidak boleh kosong dan maksimal 5000 karakter.")]
    InvalidPostContent,
    #[error("Pesan tidak boleh kosong jika tidak ada lampiran.")]
    EmptyMessage,
    #[error("Ukuran file melebihi batas maksimum 10 MB.")]
    FileTooLarge,
    #[error("Tipe MIME file tidak diizinkan.")]
    UnsupportedMimeType,
}

pub fn validate_username(username: &str) -> Result<(), ValidationError> {
    let trimmed = username.trim();
    if trimmed.len() < 3 || trimmed.len() > 32 {
        return Err(ValidationError::InvalidUsername);
    }
    if !trimmed
        .chars()
        .all(|c| c.is_ascii_alphanumeric() || c == '_')
    {
        return Err(ValidationError::InvalidUsername);
    }
    Ok(())
}

pub fn validate_email(email: &str) -> Result<(), ValidationError> {
    let trimmed = email.trim();
    let Some((local, domain)) = trimmed.split_once('@') else {
        return Err(ValidationError::InvalidEmail);
    };
    if local.is_empty() || domain.len() < 3 || !domain.contains('.') || trimmed.contains(' ') {
        return Err(ValidationError::InvalidEmail);
    }
    Ok(())
}

pub fn validate_password(password: &str) -> Result<(), ValidationError> {
    if password.len() < 8 {
        return Err(ValidationError::WeakPassword);
    }
    let has_alpha = password.chars().any(|c| c.is_ascii_alphabetic());
    let has_digit = password.chars().any(|c| c.is_ascii_digit());
    if !has_alpha || !has_digit {
        return Err(ValidationError::WeakPassword);
    }
    Ok(())
}

pub fn validate_register(req: &RegisterRequest) -> Result<(), ValidationError> {
    validate_username(&req.username)?;
    validate_email(&req.email)?;
    validate_password(&req.password)?;
    Ok(())
}

pub fn validate_login(req: &LoginRequest) -> Result<(), ValidationError> {
    if req.identifier.trim().is_empty() {
        return Err(ValidationError::MissingIdentifier);
    }
    if req.password.is_empty() {
        return Err(ValidationError::WeakPassword);
    }
    Ok(())
}

pub fn validate_community(req: &CreateCommunityRequest) -> Result<(), ValidationError> {
    let len = req.name.trim().chars().count();
    if !(3..=60).contains(&len) {
        return Err(ValidationError::InvalidCommunityName);
    }
    Ok(())
}

pub fn validate_post(req: &CreatePostRequest) -> Result<(), ValidationError> {
    let len = req.content.trim().chars().count();
    if len == 0 || len > 5000 {
        return Err(ValidationError::InvalidPostContent);
    }
    Ok(())
}

pub fn validate_message(req: &SendMessageRequest) -> Result<(), ValidationError> {
    if req.content.trim().is_empty() && req.attachment_url.is_none() {
        return Err(ValidationError::EmptyMessage);
    }
    Ok(())
}

pub fn validate_upload(mime_type: &str, size_bytes: usize) -> Result<(), ValidationError> {
    const MAX_UPLOAD_BYTES: usize = 10 * 1024 * 1024;
    if size_bytes == 0 || size_bytes > MAX_UPLOAD_BYTES {
        return Err(ValidationError::FileTooLarge);
    }
    let allowed = matches!(
        mime_type,
        "image/jpeg" | "image/png" | "image/webp" | "application/pdf"
    );
    if !allowed {
        return Err(ValidationError::UnsupportedMimeType);
    }
    Ok(())
}
