package id.web.c2r.data.remote

import com.squareup.moshi.JsonClass

/**
 * DTO wire format API C2R (Rust/Axum), sesuai ~/workspace/c2r-notes/api-contract.md.
 * Semua timestamp wire format string ISO 8601 UTC ("2026-12-04T05:20:18.123Z").
 * Field opsional diberi default supaya respons yang tidak mengirimnya tetap terurai.
 */

@JsonClass(generateAdapter = true)
data class ErrorDto(
    val error: String = ""
)

@JsonClass(generateAdapter = true)
data class PollDto(
    val question: String = "",
    val options: List<String> = emptyList(),
    val counts: List<Int> = emptyList(),
    val totalVotes: Int = 0,
    val closesAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ReactionsDto(
    val counts: Map<String, Int> = emptyMap(),
    val mine: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TopicDto(
    val id: String = "",
    val node: String = "umum",
    val author: String = "",
    val authorUid: String = "",
    val avatar: String? = null,
    val title: String = "",
    val content: String = "",
    val contentRaw: String? = null,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val locked: Boolean = false,
    val edited: Boolean = false,
    val isQuestion: Boolean = false,
    val solutionReplyId: String = "",
    val poll: PollDto? = null,
    val myPollVote: Int? = null,
    val hidden: Boolean = false,
    val replies: Int = 0,
    val views: Int = 0,
    val jualPrices: List<Int> = emptyList(),
    val created: String = "",
    val last: String = "",
    val reactions: ReactionsDto? = null,
    val rxTotal: Int? = null,
    val isShowcase: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ReplyDto(
    val id: String = "",
    val topicId: String = "",
    val parentReplyId: String = "",
    val author: String = "",
    val authorUid: String = "",
    val avatar: String? = null,
    val content: String = "",
    val quoteId: String = "",
    val quoteAuthor: String = "",
    val quoteSnippet: String = "",
    val jualPrices: List<Int> = emptyList(),
    val edited: Boolean = false,
    val hidden: Boolean = false,
    val mutedByViewer: Boolean = false,
    val created: String = "",
    val reactions: ReactionsDto? = null
)

@JsonClass(generateAdapter = true)
data class TopicsResponse(
    val topics: List<TopicDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val per_page: Int = 20,
    val pages: Int = 1
)

@JsonClass(generateAdapter = true)
data class TopicDetailResponse(
    val topic: TopicDto = TopicDto(),
    val replies: List<ReplyDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RevisionDto(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val editedBy: String = "",
    val created: String = ""
)

@JsonClass(generateAdapter = true)
data class CreateTopicRequest(
    val id: String? = null,
    val node: String = "umum",
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val isQuestion: Boolean = false,
    val poll: PollRequest? = null,
    val contentRaw: String? = null,
    val jualPrices: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PollRequest(
    val question: String = "",
    val options: List<String> = emptyList(),
    val durationDays: Int? = null
)

@JsonClass(generateAdapter = true)
data class CreateTopicResponse(
    val id: String = "",
    val awarded: Int = 0,
    val balance: Int = 0
)

@JsonClass(generateAdapter = true)
data class UpdateTopicRequest(
    val title: String? = null,
    val content: String? = null,
    val tags: List<String>? = null,
    val isQuestion: Boolean? = null,
    val contentRaw: String? = null,
    val jualPrices: List<Int>? = null
)

@JsonClass(generateAdapter = true)
data class CreateReplyRequest(
    val id: String? = null,
    val content: String = "",
    val parentReplyId: String? = null,
    val quoteId: String? = null,
    val quoteAuthor: String? = null,
    val quoteSnippet: String? = null,
    val contentRaw: String? = null,
    val jualPrices: List<Int> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateReplyResponse(
    val id: String = "",
    val awarded: Int = 0,
    val balance: Int = 0
)

@JsonClass(generateAdapter = true)
data class PollVoteRequest(
    val optionIdx: Int = 0
)

@JsonClass(generateAdapter = true)
data class PollVoteResponse(
    val poll: PollDto = PollDto(),
    val myVote: Int? = null
)

@JsonClass(generateAdapter = true)
data class BestAnswerRequest(
    val replyId: String = ""
)

@JsonClass(generateAdapter = true)
data class BestAnswerResponse(
    val solutionReplyId: String = "",
    val rewarded: Int = 0
)

@JsonClass(generateAdapter = true)
data class ReactionRequest(
    val targetKind: String = "topic", // "topic" | "reply"
    val targetId: String = "",
    val emoji: String = "like" // like | love | fire | idea | laugh
)

@JsonClass(generateAdapter = true)
data class ReactionResponse(
    val counts: Map<String, Int> = emptyMap(),
    val mine: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NodeDto(
    val id: String = "",
    val name: String = "",
    val desc: String = "",
    val order: Int = 0,
    val color: String = "",
    val owner: String = "",
    val ownerUid: String = "",
    val topics: Int = 0,
    val followers: Int = 0
)

@JsonClass(generateAdapter = true)
data class NodesResponse(
    val nodes: List<NodeDto> = emptyList(),
    val favs: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateNodeRequest(
    val name: String = "",
    val desc: String = "",
    val color: String = "#2e4b3f"
)

@JsonClass(generateAdapter = true)
data class CreateNodeResponse(
    val node: NodeDto = NodeDto(),
    val coins: Int = 0
)

@JsonClass(generateAdapter = true)
data class FollowNodeRequest(
    val follow: Boolean = true
)

@JsonClass(generateAdapter = true)
data class FollowNodeResponse(
    val fav: Boolean = false,
    val followers: Int = 0
)

@JsonClass(generateAdapter = true)
data class UserSettingsDto(
    val theme: String = "light",
    val density: String = "comfortable",
    val textSize: String = "normal",
    val profileVisibility: String = "public", // "public" | "members"
    val allowTip: Boolean = true,
    val allowReply: String = "everyone",
    val hideJualPreview: Boolean = false,
    val notifReply: Boolean = true,
    val notifMention: Boolean = true,
    val notifFollow: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ViewerSessionDto(
    val uid: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val username: String = "",
    val displayName: String = "",
    val headline: String = "",
    val bio: String = "",
    val location: String = "",
    val role: String = "member",
    val coins: Int = 0,
    val avatar: String = "",
    val avatarAsset: Map<String, String>? = null,
    val settings: UserSettingsDto = UserSettingsDto(),
    val checkinStreak: Int = 0,
    val lastCheckinDate: String = "",
    val topicsCount: Int = 0,
    val repliesCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class OnboardingRequest(
    val username: String = ""
)

@JsonClass(generateAdapter = true)
data class ProfileStatsDto(
    val topics: Int = 0,
    val replies: Int = 0,
    val followers: Int = 0,
    val following: Int = 0
)

@JsonClass(generateAdapter = true)
data class OwnedNodeDto(
    val id: String = "",
    val name: String = "",
    val color: String = ""
)

/**
 * GET /api/v1/profiles/{username}. Bila profil ber-visibilitas "members" dan
 * pemanggil tamu, server hanya mengembalikan {username, profileVisibility} —
 * semua field lain kosong/null, dan UI wajib menampilkan kartu "hanya untuk warga".
 */
@JsonClass(generateAdapter = true)
data class PublicProfileDto(
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val headline: String = "",
    val location: String = "",
    val skills: List<String> = emptyList(),
    val links: Map<String, String> = emptyMap(),
    val bannerPreset: String = "",
    val bannerUrl: String = "",
    val pinnedTopicId: String = "",
    val pinnedTopic: TopicDto? = null,
    val settings: UserSettingsDto? = null,
    val role: String = "member",
    val joined: String = "",
    val bio: String = "",
    val avatar: String = "",
    val coins: Int = 0,
    val owned: List<String> = emptyList(),
    val ownedNodes: List<OwnedNodeDto> = emptyList(),
    val isFollowing: Boolean = false,
    val blockModeWithViewer: String = "none",
    val checkinStreak: Int = 0,
    val bestAnswersCount: Int = 0,
    val stats: ProfileStatsDto? = null,
    val profileVisibility: String? = null
)

@JsonClass(generateAdapter = true)
data class PatchProfileRequest(
    val avatarPreset: String? = null,
    val avatarPhoto: String? = null,
    val avatarConfig: Map<String, String>? = null,
    val bio: String? = null,
    val displayName: String? = null,
    val headline: String? = null,
    val location: String? = null,
    val skills: List<String>? = null,
    val links: Map<String, String>? = null,
    val bannerPreset: String? = null,
    val bannerUrl: String? = null,
    val pinnedTopicId: String? = null
)

@JsonClass(generateAdapter = true)
data class PatchSettingsRequest(
    val theme: String? = null,
    val density: String? = null,
    val textSize: String? = null,
    val profileVisibility: String? = null,
    val allowTip: Boolean? = null,
    val allowReply: String? = null,
    val hideJualPreview: Boolean? = null,
    val notifReply: Boolean? = null,
    val notifMention: Boolean? = null,
    val notifFollow: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class MemberReplyDto(
    val id: String = "",
    val topicId: String = "",
    val snippet: String = "",
    val created: String = "",
    val topicTitle: String = ""
)

@JsonClass(generateAdapter = true)
data class MemberMediaDto(
    val kind: String = "",
    val url: String = "",
    val thumbUrl: String = "",
    val youtubeId: String? = null,
    val sourceKind: String = "",
    val topicId: String = "",
    val topicTitle: String = "",
    val created: String = ""
)

@JsonClass(generateAdapter = true)
data class FavsResponse(
    val ids: List<String> = emptyList(),
    val topics: List<TopicDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FavResponse(
    val fav: Boolean = false
)

@JsonClass(generateAdapter = true)
data class FollowUserRequest(
    val follow: Boolean = true
)

@JsonClass(generateAdapter = true)
data class FollowUserResponse(
    val following: Boolean = false,
    val followersCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class CheckinStatusDto(
    val claimedToday: Boolean = false,
    val streak: Int = 0,
    val nextStreak: Int = 1,
    val nextReward: Int = 2,
    val lastCheckinDate: String = ""
)

@JsonClass(generateAdapter = true)
data class CheckinClaimResponse(
    val streak: Int = 0,
    val reward: Int = 0,
    val balance: Int = 0
)

@JsonClass(generateAdapter = true)
data class LeaderboardStatsDto(
    val membersCount: Int = 0,
    val topicsCount: Int = 0,
    val repliesCount: Int = 0,
    val nodesCount: Int = 0,
    val solvedQuestionsCount: Int = 0,
    val activePollsCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class MemberItemDto(
    val username: String = "",
    val displayName: String = "",
    val avatar: String = "",
    val role: String = "member",
    val coins: Int = 0,
    val topicsCount: Int = 0,
    val repliesCount: Int = 0,
    val bestAnswersCount: Int = 0,
    val checkinStreak: Int = 0,
    val score: Int = 0
)

@JsonClass(generateAdapter = true)
data class LeaderboardResponse(
    val stats: LeaderboardStatsDto = LeaderboardStatsDto(),
    val topCoins: List<MemberItemDto> = emptyList(),
    val topContributors: List<MemberItemDto> = emptyList(),
    val topStreaks: List<MemberItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MediaUploadResponse(
    val path: String = "",
    val size: Long = 0L
)
