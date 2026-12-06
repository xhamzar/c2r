package id.web.c2r.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.web.c2r.data.local.CommentEntity
import id.web.c2r.data.local.CommunityEntity
import id.web.c2r.data.local.PostEntity
import id.web.c2r.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    posts: List<PostEntity>,
    isRefreshing: Boolean,
    isOffline: Boolean,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCreatePost: () -> Unit,
    onOpenCommunities: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenCommunity: (String) -> Unit,
    onToggleLike: (PostEntity) -> Unit,
    onToggleBookmark: (PostEntity) -> Unit,
    onSharePost: (PostEntity) -> Unit
) {
    var activeFilter by remember { mutableStateOf("Untukmu") }
    val filteredPosts = remember(posts, activeFilter) {
        when (activeFilter) {
            "Trending" -> posts.sortedByDescending { it.likesCount }
            "Komunitas" -> posts.filter { !it.communityName.isNullOrBlank() }
            else -> posts
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Editorial Top Bar matching mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            C2rBrandMark(size = 30.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "C2R",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_search_button")
            ) {
                Icon(Icons.Outlined.Search, contentDescription = "Cari")
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Notifikasi")
            }
        }

        C2rOfflineBanner(visible = isOffline)
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    // Story / Quick Navigation Circles matching mockup
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickCircleItem(
                            label = "Tambah",
                            isActive = false,
                            icon = { Icon(Icons.Filled.Add, contentDescription = "Tambah postingan") },
                            onClick = onCreatePost
                        )
                        QuickCircleItem(
                            label = "Komunitas",
                            isActive = activeFilter == "Komunitas",
                            icon = { Icon(Icons.Outlined.Groups, contentDescription = "Filter Komunitas") },
                            onClick = {
                                activeFilter = "Komunitas"
                                onOpenCommunities()
                            }
                        )
                        QuickCircleItem(
                            label = "Trending",
                            isActive = activeFilter == "Trending",
                            icon = { Icon(Icons.Outlined.TrendingUp, contentDescription = "Filter Trending") },
                            onClick = { activeFilter = "Trending" }
                        )
                        QuickCircleItem(
                            label = "Untukmu",
                            isActive = activeFilter == "Untukmu",
                            icon = { Icon(Icons.Outlined.Article, contentDescription = "Filter Untukmu") },
                            onClick = { activeFilter = "Untukmu" }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                }

                if (filteredPosts.isEmpty()) {
                    item {
                        C2rEmptyView(
                            title = "Belum ada postingan",
                            subtitle = "Mulai diskusi pertama Anda di komunitas C2R.",
                            actionLabel = "Buat Postingan",
                            onAction = onCreatePost
                        )
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        C2rPostItem(
                            post = post,
                            onOpenPost = { onOpenPost(post.id) },
                            onToggleLike = { onToggleLike(post) },
                            onToggleBookmark = { onToggleBookmark(post) },
                            onShare = { onSharePost(post) },
                            onOpenCommunity = post.communityId?.let { cid -> { onOpenCommunity(cid) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCircleItem(
    label: String,
    isActive: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .border(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            ) {
                icon()
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    communities: List<CommunityEntity>,
    errorMessage: String?,
    onBack: () -> Unit,
    onPublish: (String, CommunityEntity?, String?) -> Unit
) {
    var content by remember { mutableStateOf("") }
    var selectedCommunity by remember { mutableStateOf<CommunityEntity?>(communities.firstOrNull()) }
    var selectedImageUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedImageUri = uri?.toString()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Buat Postingan", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "Pilih Komunitas",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(communities, key = { it.id }) { community ->
                    val selected = selectedCommunity?.id == community.id
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCommunity = community },
                        label = { Text(community.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Bagikan pemikiran, diskusi, atau temuan teknis Anda...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .testTag("create_post_content_input"),
                shape = MaterialTheme.shapes.medium
            )

            if (selectedImageUri != null) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Pratinjau gambar pilihan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            C2rOutlinedButton(
                text = if (selectedImageUri == null) "Lampirkan Gambar (Photo Picker)" else "Ganti Gambar",
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                testTag = "create_post_pick_image_button"
            )

            Spacer(modifier = Modifier.weight(1f))
            C2rPrimaryButton(
                text = "Terbitkan Postingan",
                onClick = { onPublish(content, selectedCommunity, selectedImageUri) },
                testTag = "create_post_submit_button"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    post: PostEntity?,
    comments: List<CommentEntity>,
    currentUsername: String,
    onBack: () -> Unit,
    onToggleLike: (PostEntity) -> Unit,
    onToggleBookmark: (PostEntity) -> Unit,
    onDeletePost: (String) -> Unit,
    onAddComment: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var commentText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Diskusi", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (post != null && post.authorHandle.removePrefix("@") == currentUsername) {
                        IconButton(onClick = { onDeletePost(post.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus postingan")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            // Kolom komentar hanya masuk akal bila topiknya ada; saat
            // loading/gagal/tidak ditemukan, sembunyikan supaya user tidak
            // mengirim komentar ke topik yang tidak tampil.
            if (post != null) {
                Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Tulis komentar...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("post_comment_input"),
                        shape = MaterialTheme.shapes.medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(commentText)
                                commentText = ""
                            }
                        },
                        modifier = Modifier.testTag("post_comment_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim komentar")
                    }
                }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (post != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    C2rPostItem(
                        post = post,
                        onOpenPost = {},
                        onToggleLike = { onToggleLike(post) },
                        onToggleBookmark = { onToggleBookmark(post) },
                        onShare = {}
                    )
                }
                item {
                    Text(
                        text = "Komentar (${comments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                if (comments.isEmpty()) {
                    item {
                        C2rEmptyView(
                            title = "Belum ada komentar",
                            subtitle = "Jadilah yang pertama menanggapi diskusi ini."
                        )
                    }
                } else {
                    items(comments, key = { it.id }) { cmt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            C2rAvatar(name = cmt.authorName, size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(cmt.authorName, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        cmt.timeLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(cmt.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    }
                }
            }
        } else if (isLoading) {
            // Masih memuat: tampilkan loading, BUKAN error.
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                C2rLoadingView("Memuat detail postingan...")
            }
        } else if (!errorMessage.isNullOrBlank()) {
            // Gagal memuat (404/jaringan/401/dll): pesan + tombol coba lagi.
            // Sebelum perbaikan ini, layar menampilkan loading selamanya
            // karena error hanya dilempar ke snackbar lewat _actionError.
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                C2rErrorRetryView(message = errorMessage, onRetry = onRetry)
            }
        } else {
            // Selesai memuat tapi topik tidak ada di cache maupun server
            // (mis. sudah dihapus): empty state yang jujur + tombol kembali.
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                C2rEmptyView(
                    title = "Topik tidak ditemukan atau sudah dihapus.",
                    subtitle = "Topik mungkin sudah dihapus, atau belum tersimpan di perangkat ini.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    posts: List<PostEntity>,
    communities: List<CommunityEntity>,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenCommunity: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matchingCommunities = remember(query, communities) {
        if (query.isBlank()) communities
        else communities.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true)
        }
    }
    val matchingPosts = remember(query, posts) {
        if (query.isBlank()) emptyList()
        else posts.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                it.authorName.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cari di C2R", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                C2rTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Cari topik, postingan, atau komunitas...",
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    testTag = "global_search_input"
                )
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (matchingCommunities.isNotEmpty()) {
                    item {
                        Text(
                            text = "Komunitas",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    items(matchingCommunities, key = { it.id }) { comm ->
                        ListItem(
                            headlineContent = { Text(comm.name, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("${comm.memberCount} anggota · ${comm.category}") },
                            leadingContent = { C2rAvatar(name = comm.name, size = 40.dp) },
                            modifier = Modifier.clickable { onOpenCommunity(comm.id) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
                if (matchingPosts.isNotEmpty()) {
                    item {
                        Text(
                            text = "Postingan",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(matchingPosts, key = { it.id }) { post ->
                        ListItem(
                            headlineContent = { Text(post.authorName, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(post.content, maxLines = 2) },
                            modifier = Modifier.clickable { onOpenPost(post.id) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
                if (query.isNotBlank() && matchingCommunities.isEmpty() && matchingPosts.isEmpty()) {
                    item {
                        C2rEmptyView(
                            title = "Hasil tidak ditemukan",
                            subtitle = "Coba kata kunci lain untuk \"$query\"."
                        )
                    }
                }
            }
        }
    }
}
