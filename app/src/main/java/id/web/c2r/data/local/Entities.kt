package id.web.c2r.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val email: String,
    val bio: String,
    val followersCount: Int,
    val followingCount: Int,
    val isPrivateAccount: Boolean = false,
    // Field tambahan dari API C2R (ViewerSession); default agar konstruktor lama tetap jalan.
    val coins: Int = 0,
    val avatar: String = "",
    val role: String = "member",
    val headline: String = "",
    val location: String = "",
    val checkinStreak: Int = 0,
    val emailVerified: Boolean = false,
    val topicsCount: Int = 0,
    val repliesCount: Int = 0
)

@Entity(tableName = "communities")
data class CommunityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val memberCount: Int,
    val visibility: String, // "Publik" or "Privat"
    val description: String,
    val rules: String,
    val isJoined: Boolean,
    val roleLabel: String = "Anggota"
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val communityId: String?,
    val communityName: String?,
    val content: String,
    val hasBannerDrawable: Boolean = false,
    val imageUri: String? = null,
    val likesCount: Int,
    val commentsCount: Int,
    val isLiked: Boolean = false,
    val isBookmarked: Boolean = false,
    val timeLabel: String,
    val createdAtEpochMs: Long,
    // Field tambahan dari API C2R (Topic); default agar konstruktor lama tetap jalan.
    val title: String = "",
    val views: Int = 0,
    val isQuestion: Boolean = false,
    val solutionReplyId: String = "",
    val authorAvatar: String = ""
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorName: String,
    val content: String,
    val timeLabel: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val kind: String, // "direct" or "group"
    val title: String,
    val lastMessagePreview: String,
    val timeLabel: String,
    val isOnline: Boolean,
    val unreadCount: Int = 0,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val clientMessageId: String,
    val conversationId: String,
    val senderName: String,
    val isMine: Boolean,
    val content: String,
    val attachmentLabel: String? = null,
    val timeLabel: String,
    val deliveryStatus: String, // "PENDING", "SENT", "READ"
    val createdAtEpochMs: Long
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String,
    val timeLabel: String,
    val isRead: Boolean = false,
    val createdAtEpochMs: Long
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val blockedAtLabel: String
)
