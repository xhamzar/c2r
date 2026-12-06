package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedUserEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PostEntity
import com.example.data.local.UserProfileEntity
import com.example.ui.components.*

@Composable
fun NotificationsScreen(
    notifications: List<NotificationEntity>,
    onMarkAllRead: () -> Unit
) {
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
                text = "Aktivitas",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onMarkAllRead) {
                Text("Tandai dibaca")
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

        if (notifications.isEmpty()) {
            C2rEmptyView(
                title = "Belum ada aktivitas",
                subtitle = "Notifikasi komentar, balasan, dan pengumuman akan muncul di sini."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(notifications, key = { it.id }) { notif ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (notif.isRead) MaterialTheme.colorScheme.background
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = when (notif.category) {
                                "Pengumuman" -> Icons.Outlined.Campaign
                                "Pengikut" -> Icons.Outlined.PersonAdd
                                else -> Icons.Outlined.ChatBubbleOutline
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (notif.isRead) FontWeight.Medium else FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${notif.category} · ${notif.timeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
fun UserProfileScreen(
    profile: UserProfileEntity?,
    posts: List<PostEntity>,
    onOpenSettings: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPost: (String) -> Unit,
    onToggleLike: (PostEntity) -> Unit,
    onToggleBookmark: (PostEntity) -> Unit,
    onSharePost: (PostEntity) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Postingan", "Disukai", "Bookmark")

    val userPosts = remember(posts, profile, activeTab) {
        when (activeTab) {
            0 -> posts.filter { it.authorHandle.removePrefix("@") == (profile?.username ?: "rizkypratama") }
            1 -> posts.filter { it.isLiked }
            else -> posts.filter { it.isBookmarked }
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
                text = "Profil",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("profile_settings_button")
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    C2rAvatar(name = profile?.displayName ?: "Rizky Pratama", size = 78.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = profile?.displayName ?: "Rizky Pratama",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${profile?.username ?: "rizkypratama"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = profile!!.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStat(count = posts.count { it.authorHandle.removePrefix("@") == (profile?.username ?: "rizkypratama") }.toString(), label = "Postingan")
                        ProfileStat(count = formatCompactCount(profile?.followersCount ?: 1240), label = "Pengikut")
                        ProfileStat(count = (profile?.followingCount ?: 320).toString(), label = "Mengikuti")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    C2rOutlinedButton(
                        text = "Edit Profil",
                        onClick = onEditProfile,
                        testTag = "profile_edit_button"
                    )
                }

                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }

            if (userPosts.isEmpty()) {
                item {
                    C2rEmptyView(
                        title = "Belum ada konten",
                        subtitle = "Daftar ${tabs[activeTab].lowercase()} Anda akan muncul di sini."
                    )
                }
            } else {
                items(userPosts, key = { it.id }) { post ->
                    C2rPostItem(
                        post = post,
                        onOpenPost = { onOpenPost(post.id) },
                        onToggleLike = { onToggleLike(post) },
                        onToggleBookmark = { onToggleBookmark(post) },
                        onShare = { onSharePost(post) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatCompactCount(value: Int): String {
    return if (value >= 1000) String.format(java.util.Locale.US, "%.1fK", value / 1000f) else value.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    profile: UserProfileEntity?,
    errorMessage: String?,
    onBack: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName ?: "") }
    var username by remember(profile) { mutableStateOf(profile?.username ?: "") }
    var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Profil", style = MaterialTheme.typography.titleLarge) },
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
            Text("Nama Tampilan", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            C2rTextField(
                value = displayName,
                onValueChange = { displayName = it },
                placeholder = "Nama lengkap",
                testTag = "edit_profile_name"
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Username", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            C2rTextField(
                value = username,
                onValueChange = { username = it },
                placeholder = "username",
                testTag = "edit_profile_username"
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Bio", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                placeholder = { Text("Ceritakan minat atau keahlian Anda...") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
                shape = MaterialTheme.shapes.medium
            )
            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.weight(1f))
            C2rPrimaryButton(
                text = "Simpan Perubahan",
                onClick = { onSave(displayName, username, bio) },
                testTag = "edit_profile_save"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isOfflineMode: Boolean,
    onBack: () -> Unit,
    onToggleOffline: (Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenBlocked: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan", style = MaterialTheme.typography.titleLarge) },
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
            ListItem(
                headlineContent = { Text("Simulasi Mode Luring (Offline)", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Uji cache lokal & penandaan pesan PENDING saat luring") },
                leadingContent = { Icon(Icons.Outlined.CloudOff, contentDescription = null) },
                trailingContent = {
                    Switch(checked = isOfflineMode, onCheckedChange = onToggleOffline)
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ListItem(
                headlineContent = { Text("Privasi & Keamanan", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Kelola visibilitas akun dan sesi perangkat") },
                leadingContent = { Icon(Icons.Outlined.Security, contentDescription = null) },
                trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenPrivacy)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ListItem(
                headlineContent = { Text("Pengguna Diblokir", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Tinjau atau buka blokir akun") },
                leadingContent = { Icon(Icons.Outlined.Block, contentDescription = null) },
                trailingContent = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                modifier = Modifier.clickable(onClick = onOpenBlocked)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ListItem(
                headlineContent = { Text("Keluar dari Akun", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
                leadingContent = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                modifier = Modifier.clickable(onClick = onLogout).testTag("settings_logout_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(
    isPrivateAccount: Boolean,
    onBack: () -> Unit,
    onTogglePrivate: (Boolean) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privasi & Keamanan", style = MaterialTheme.typography.titleLarge) },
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
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ListItem(
                headlineContent = { Text("Akun Privat", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Hanya pengikut yang disetujui dapat melihat aktivitas profil Anda.") },
                trailingContent = { Switch(checked = isPrivateAccount, onCheckedChange = onTogglePrivate) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ListItem(
                headlineContent = { Text("Sesi & Penyimpanan Aman", fontWeight = FontWeight.Medium) },
                supportingContent = { Text("Sesi aktif disimpan di DataStore lokal; rotasi refresh token & Argon2 disiapkan pada Phase 4.") }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedUsersScreen(
    blockedUsers: List<BlockedUserEntity>,
    onBack: () -> Unit,
    onUnblock: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengguna Diblokir", style = MaterialTheme.typography.titleLarge) },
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
        if (blockedUsers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                C2rEmptyView(
                    title = "Tidak ada pengguna diblokir",
                    subtitle = "Akun yang Anda blokir akan tampil di daftar ini."
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(blockedUsers, key = { it.id }) { user ->
                    ListItem(
                        headlineContent = { Text(user.displayName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("@${user.username} · ${user.blockedAtLabel}") },
                        leadingContent = { C2rAvatar(name = user.displayName, size = 40.dp) },
                        trailingContent = {
                            OutlinedButton(onClick = { onUnblock(user.id) }) {
                                Text("Buka Blokir")
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        }
    }
}
