#[cfg(test)]
mod tests {
    use c2r_server::domain::{ensure_can_manage_community, ensure_can_moderate};
    use c2r_server::infrastructure::{JwtService, PasswordService};
    use c2r_shared::{CommunityRole, LoginRequest, RegisterRequest, SendMessageRequest};
    use c2r_validation::{validate_login, validate_message, validate_register, validate_upload, ValidationError};
    use uuid::Uuid;

    #[test]
    fn register_validation_enforces_username_email_and_password() {
        let valid = RegisterRequest {
            username: "rizky_pratama".to_string(),
            email: "rizky@c2r.id".to_string(),
            password: "Password123".to_string(),
            display_name: Some("Rizky Pratama".to_string()),
        };
        assert!(validate_register(&valid).is_ok());

        let invalid = RegisterRequest {
            username: "a!".to_string(),
            email: "bukan-email".to_string(),
            password: "123".to_string(),
            display_name: None,
        };
        assert_eq!(validate_register(&invalid), Err(ValidationError::InvalidUsername));
    }

    #[test]
    fn login_and_message_validation_work() {
        let login = LoginRequest {
            identifier: "rizky@c2r.id".to_string(),
            password: "Password123".to_string(),
        };
        assert!(validate_login(&login).is_ok());

        let empty_msg = SendMessageRequest {
            client_message_id: Uuid::new_v4(),
            conversation_id: Uuid::new_v4(),
            reply_to_message_id: None,
            content: "   ".to_string(),
            attachment_url: None,
        };
        assert_eq!(validate_message(&empty_msg), Err(ValidationError::EmptyMessage));
    }

    #[test]
    fn upload_validation_rejects_oversized_and_unsafe_mime() {
        assert!(validate_upload("image/png", 1024).is_ok());
        assert_eq!(validate_upload("application/x-msdownload", 1024), Err(ValidationError::UnsupportedMimeType));
        assert_eq!(validate_upload("image/png", 15 * 1024 * 1024), Err(ValidationError::FileTooLarge));
    }

    #[test]
    fn community_role_permissions_enforce_hierarchy() {
        assert!(ensure_can_manage_community(Some(CommunityRole::Owner)).is_ok());
        assert!(ensure_can_manage_community(Some(CommunityRole::Administrator)).is_ok());
        assert!(ensure_can_manage_community(Some(CommunityRole::Moderator)).is_err());
        assert!(ensure_can_moderate(Some(CommunityRole::Moderator)).is_ok());
        assert!(ensure_can_moderate(Some(CommunityRole::Member)).is_err());
        assert!(ensure_can_moderate(None).is_err());
    }

    #[test]
    fn argon2_hash_and_jwt_roundtrip() {
        let passwords = PasswordService;
        let hash = passwords.hash("C2RStrongPass99").expect("hash");
        assert!(passwords.verify("C2RStrongPass99", &hash));
        assert!(!passwords.verify("WrongPass", &hash));

        let jwt = JwtService::new("test-only-ephemeral-secret-32-chars", 300);
        let user_id = Uuid::new_v4();
        let token = jwt.issue_access_token(user_id).expect("token");
        let claims = jwt.verify_access_token(&token).expect("verify");
        assert_eq!(claims.sub, user_id);
    }
}
