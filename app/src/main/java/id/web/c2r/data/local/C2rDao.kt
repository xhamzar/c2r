package id.web.c2r.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface C2rDao {

    @Query("SELECT * FROM user_profile LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM communities ORDER BY memberCount DESC")
    fun observeCommunities(): Flow<List<CommunityEntity>>

    @Query("SELECT * FROM communities WHERE id = :id LIMIT 1")
    fun observeCommunityById(id: String): Flow<CommunityEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunities(items: List<CommunityEntity>)

    @Query("UPDATE communities SET isJoined = :joined, memberCount = :memberCount WHERE id = :id")
    suspend fun updateCommunityMembership(id: String, joined: Boolean, memberCount: Int)

    @Query("SELECT * FROM posts ORDER BY createdAtEpochMs DESC")
    fun observePosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :id LIMIT 1")
    fun observePostById(id: String): Flow<PostEntity?>

    @Query("SELECT * FROM posts WHERE id = :id LIMIT 1")
    suspend fun getPostByIdOnce(id: String): PostEntity?

    @Query("SELECT * FROM posts")
    suspend fun getAllPostsOnce(): List<PostEntity>

    @Query("SELECT * FROM communities WHERE id = :id LIMIT 1")
    suspend fun getCommunityByIdOnce(id: String): CommunityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<PostEntity>)

    @Query("UPDATE posts SET isLiked = :liked, likesCount = :likesCount WHERE id = :id")
    suspend fun updatePostLike(id: String, liked: Boolean, likesCount: Int)

    @Query("UPDATE posts SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun updatePostBookmark(id: String, bookmarked: Boolean)

    @Query("UPDATE posts SET commentsCount = commentsCount + 1 WHERE id = :postId")
    suspend fun incrementPostCommentCount(postId: String)

    @Query("DELETE FROM posts WHERE id = :id")
    suspend fun deletePost(id: String)

    @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY createdAtEpochMs ASC")
    fun observeComments(postId: String): Flow<List<CommentEntity>>

    @Query("DELETE FROM comments WHERE postId = :postId")
    suspend fun deleteCommentsForPost(postId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: CommentEntity)

    @Query("SELECT * FROM conversations ORDER BY updatedAtEpochMs DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeConversationById(id: String): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversations(items: List<ConversationEntity>)

    @Query("UPDATE conversations SET lastMessagePreview = :preview, timeLabel = :timeLabel, unreadCount = 0, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateConversationPreview(id: String, preview: String, timeLabel: String, updatedAt: Long)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
    suspend fun markConversationRead(id: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAtEpochMs ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET deliveryStatus = :status WHERE deliveryStatus = 'PENDING'")
    suspend fun markPendingMessagesSynced(status: String)

    @Query("SELECT * FROM notifications ORDER BY createdAtEpochMs DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("SELECT * FROM blocked_users ORDER BY displayName ASC")
    fun observeBlockedUsers(): Flow<List<BlockedUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedUsers(items: List<BlockedUserEntity>)

    @Query("DELETE FROM blocked_users WHERE id = :id")
    suspend fun unblockUser(id: String)

    @Query("SELECT COUNT(*) FROM communities")
    suspend fun countCommunities(): Int

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}
