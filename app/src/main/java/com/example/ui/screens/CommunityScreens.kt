package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CommunityEntity
import com.example.data.local.PostEntity
import com.example.ui.components.*

@Composable
fun ExploreCommunitiesScreen(
    communities: List<CommunityEntity>,
    isOffline: Boolean,
    onOpenCommunity: (String) -> Unit,
    onToggleJoin: (CommunityEntity) -> Unit,
    onCreatePost: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua", "Teknologi", "Diskusi", "Hobi")

    val filtered = remember(communities, searchQuery, selectedCategory) {
        communities.filter { c ->
            val matchCat = selectedCategory == "Semua" || c.category.equals(selectedCategory, ignoreCase = true)
            val matchSearch = searchQuery.isBlank() || c.name.contains(searchQuery, ignoreCase = true)
            matchCat && matchSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Komunitas",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCreatePost) {
                Icon(Icons.Outlined.EditNote, contentDescription = "Buat postingan")
            }
        }

        C2rOfflineBanner(visible = isOffline)

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            C2rTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Cari komunitas...",
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                testTag = "communities_search_input"
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

        if (filtered.isEmpty()) {
            C2rEmptyView(
                title = "Komunitas tidak ditemukan",
                subtitle = "Coba ubah filter kategori atau kata kunci pencarian."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { community ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCommunity(community.id) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        C2rAvatar(name = community.name, size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = community.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatMemberCount(community.memberCount)} · ${community.visibility}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (community.isJoined) {
                            OutlinedButton(
                                onClick = { onToggleJoin(community) },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("Bergabung", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = { onToggleJoin(community) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("Gabung", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityDetailScreen(
    community: CommunityEntity?,
    posts: List<PostEntity>,
    onBack: () -> Unit,
    onToggleJoin: (CommunityEntity) -> Unit,
    onOpenPost: (String) -> Unit,
    onToggleLike: (PostEntity) -> Unit,
    onToggleBookmark: (PostEntity) -> Unit,
    onShare: (PostEntity) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Feed", "Anggota", "Tentang")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(community?.name ?: "Detail Komunitas", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Outlined.Share, contentDescription = "Bagikan komunitas")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (community == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                C2rLoadingView("Memuat detail komunitas...")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_rust_mountain_banner_1796556663795),
                        contentDescription = "Banner ${community.name}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            C2rAvatar(name = community.name, size = 54.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(community.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${formatMemberCount(community.memberCount)} · Komunitas ${community.visibility}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = community.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (community.isJoined) {
                            C2rOutlinedButton(
                                text = "Sudah Bergabung (${community.roleLabel})",
                                onClick = { onToggleJoin(community) },
                                testTag = "community_detail_leave"
                            )
                        } else {
                            C2rPrimaryButton(
                                text = "Gabung Komunitas",
                                onClick = { onToggleJoin(community) },
                                testTag = "community_detail_join"
                            )
                        }
                    }

                    TabRow(
                        selectedTabIndex = activeTab,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = activeTab == index,
                                onClick = { activeTab = index },
                                text = { Text(title, style = MaterialTheme.typography.labelLarge) }
                            )
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        val communityPosts = posts.filter { it.communityId == community.id }
                        if (communityPosts.isEmpty()) {
                            item {
                                C2rEmptyView(
                                    title = "Belum ada diskusi",
                                    subtitle = "Postingan di ${community.name} akan tampil di sini."
                                )
                            }
                        } else {
                            items(communityPosts, key = { it.id }) { post ->
                                C2rPostItem(
                                    post = post,
                                    onOpenPost = { onOpenPost(post.id) },
                                    onToggleLike = { onToggleLike(post) },
                                    onToggleBookmark = { onToggleBookmark(post) },
                                    onShare = { onShare(post) }
                                )
                            }
                        }
                    }
                    1 -> {
                        val sampleRoster = listOf(
                            Triple("Rizky Pratama", "@rizkypratama", "Owner"),
                            Triple("Andi Saputra", "@andisaputra", "Moderator"),
                            Triple("Dinda Ayu", "@dindaayu", "Anggota")
                        )
                        items(sampleRoster) { (name, handle, role) ->
                            ListItem(
                                headlineContent = { Text(name, fontWeight = FontWeight.SemiBold) },
                                supportingContent = { Text(handle) },
                                leadingContent = { C2rAvatar(name = name, size = 40.dp) },
                                trailingContent = {
                                    Text(
                                        text = role,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        }
                    }
                    else -> {
                        item {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Aturan Komunitas", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(community.rules, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMemberCount(count: Int): String {
    return if (count >= 1000) {
        String.format(java.util.Locale.US, "%.1fk anggota", count / 1000f)
    } else {
        "$count anggota"
    }
}
