package com.tagvault.ui.home

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.tagvault.TagVaultApp
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.dao.CodeWithActresses
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.CodeEntity
import com.tagvault.data.entity.ProfileEntity
import com.tagvault.data.entity.TagEntity
import com.tagvault.ui.nav.Screen
import com.tagvault.ui.theme.ThemePrefs
import com.tagvault.util.GfriendsPhotoLoader
import com.tagvault.util.NameMapper
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(LocalContext.current.applicationContext as android.app.Application))
) {
    val actresses by viewModel.actressesWithTags.collectAsStateWithLifecycle()
    val currentFilter by viewModel.filter.collectAsStateWithLifecycle()
    val currentQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val dailyCode by viewModel.dailyCode.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val popularActresses by viewModel.popularActresses.collectAsStateWithLifecycle()
    val discoverActresses by viewModel.discoverActresses.collectAsStateWithLifecycle()
    val networkEnabled by viewModel.networkEnabled.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val indexLastUpdate by viewModel.indexLastUpdate.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var actressToDelete by remember { mutableStateOf<ActressEntity?>(null) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var batchText by remember { mutableStateOf("") }
    var showDrawer by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // 首次启动引导
    var showFirstLaunchDialog by remember {
        mutableStateOf(context.getSharedPreferences("tagvault_first", android.content.Context.MODE_PRIVATE)
            .getBoolean("shown_welcome", false).not())
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showDrawer = true }) {
                        Icon(Icons.Filled.Menu, contentDescription = "菜单", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                    DropdownMenu(expanded = showDrawer, onDismissRequest = { showDrawer = false }) {
                        DropdownMenuItem(text = { Text("🧮  标签计算器") }, onClick = { showDrawer = false; navController.navigate(Screen.Tools.route) })
                        DropdownMenuItem(text = { Text("⚔️  PK 对决") }, onClick = { showDrawer = false; navController.navigate(Screen.Tools.route) })
                        DropdownMenuItem(text = { Text("🔑  序列码") }, onClick = { showDrawer = false; navController.navigate(Screen.Tools.route) })
                        DropdownMenuItem(text = { Text("🎬  番号管理") }, onClick = { showDrawer = false; navController.navigate(Screen.CodeManage.route) })
                    }
                    Spacer(Modifier.width(8.dp))
                    ProfileSwitcher(
                        activeProfile = activeProfile,
                        allProfiles = allProfiles,
                        expanded = showProfileMenu,
                        onToggle = { showProfileMenu = !showProfileMenu },
                        onDismiss = { showProfileMenu = false },
                        onSelect = { profile ->
                            coroutineScope.launch { viewModel.switchProfile(profile.id) }
                            showProfileMenu = false
                        }
                    )
                }
                Row {
                    IconButton(onClick = { ThemePrefs.toggle(context) }) {
                        Icon(
                            if (ThemePrefs.isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "切换主题",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = { showBatchDialog = true }) {
                        Icon(Icons.Filled.PlaylistAdd, contentDescription = "批量", modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { navController.navigate(Screen.CodeManage.route) }) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = "番号管理", modifier = Modifier.size(22.dp))
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.AddActress.route) },
                containerColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            ) {
                Icon(Icons.Filled.Add, contentDescription = "添加", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Search bar
            OutlinedTextField(
                value = currentQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("搜索或回车创建...", fontSize = 14.sp) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (currentQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "清除", modifier = Modifier.size(14.dp))
                        }
                    }
                },
                keyboardActions = KeyboardActions(onDone = {
                    if (currentQuery.isNotBlank()) {
                        viewModel.quickAdd(currentQuery) { success ->
                            if (success) {
                                Toast.makeText(context, "已创建「$currentQuery」", Toast.LENGTH_SHORT).show()
                                viewModel.setSearchQuery("")
                            }
                        }
                    }
                })
            )

            // Filter chips
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = currentFilter == HomeFilter.ALL,
                    onClick = { viewModel.setFilter(HomeFilter.ALL) },
                    label = { Text("全部", fontSize = 13.sp) },
                    modifier = Modifier.height(32.dp)
                )
                FilterChip(
                    selected = currentFilter == HomeFilter.PENDING,
                    onClick = { viewModel.setFilter(HomeFilter.PENDING) },
                    label = { Text("未冲", fontSize = 13.sp) },
                    modifier = Modifier.height(32.dp)
                )
                FilterChip(
                    selected = currentFilter == HomeFilter.FAVORITES,
                    onClick = { viewModel.setFilter(HomeFilter.FAVORITES) },
                    label = { Text("收藏", fontSize = 13.sp) },
                    modifier = Modifier.height(32.dp)
                )
            }

            if (actresses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("搜索框输入名字，回车快速创建", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Daily code recommendation card
                    if (currentQuery.isBlank() && currentFilter == HomeFilter.ALL) {
                        item {
                            FeatureMiniCard("番号管理", "🎬") { navController.navigate(Screen.CodeManage.route) }
                        }
                        dailyCode?.let { cwa ->
                            val code = cwa.code
                            val actressNames = cwa.actresses.joinToString(", ") { it.name }
                            item {
                                Card(
                                    onClick = {
                                        viewModel.hitCode(code.id)
                                        Toast.makeText(context, "已冲「${code.code}」！", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("🎬", fontSize = 28.sp)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("推荐番号", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                                Text(code.code, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                                if (code.title.isNotBlank()) {
                                                    Text(code.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                if (actressNames.isNotBlank()) {
                                                    Text(actressNames, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Text("就冲 →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        TextButton(
                                            onClick = { viewModel.refreshDailyCode() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) { Text("换一个", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }

                    // ===== 推荐引擎（基于 gfriends GitHub 实时数据） =====
                    if (currentQuery.isBlank() && currentFilter == HomeFilter.ALL) {
                        // 网络状态栏
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔥 发现", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    if (indexLastUpdate != null) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(indexLastUpdate!!, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                                    }
                                }
                                Row {
                                    if (isRefreshing) {
                                        Text("更新中...", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    } else {
                                        TextButton(
                                            onClick = { viewModel.refreshRecommendations(true) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) { Text(if (networkEnabled) "刷新" else "离线", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }

                        // 热门推荐 — 横向滚动
                        if (popularActresses.isNotEmpty()) {
                            item {
                                Text("📈 热门推荐", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 4.dp))
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(popularActresses.take(10)) { info ->
                                        Card(
                                            onClick = { viewModel.quickAdd(info.name) { added ->
                                                if (added) Toast.makeText(context, "已添加「${info.name}」", Toast.LENGTH_SHORT).show()
                                            }},
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                            modifier = Modifier.width(100.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Surface(
                                                    modifier = Modifier.size(48.dp), shape = CircleShape,
                                                    color = Color(0xFFFF6B8A).copy(alpha = 0.2f)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(info.name.take(1), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFFFF6B8A))
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(info.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("🔥${info.popularityScore.toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.tertiary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 发现新人 — 横向滚动
                        if (discoverActresses.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                Text("🆕 发现新人", fontSize = 12.sp, fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(bottom = 4.dp))
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(discoverActresses.take(10)) { info ->
                                        Card(
                                            onClick = { viewModel.addFromDiscovery(info.name) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)),
                                            modifier = Modifier.width(100.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Surface(
                                                    modifier = Modifier.size(48.dp), shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text("+", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(info.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${info.directories.size}个目录", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Actress cards
                    items(actresses.withIndex().toList(), key = { it.value.actress.id }) { (_, awt) ->
                        val codeCount by viewModel.getCodeCount(awt.actress.id).collectAsStateWithLifecycle(initialValue = 0)
                        ActressCard(
                            awt = awt,
                            codeCount = codeCount,
                            onHit = { viewModel.hitActress(awt.actress.id) },
                            onDelete = { actressToDelete = awt.actress },
                            onFavorite = {
                                viewModel.updateRating(awt.actress.id, if (awt.actress.rating >= 4) 0 else 4)
                            },
                            onDeleteTag = { tag -> viewModel.unlinkTag(awt.actress.id, tag.id) },
                            onHitWithCode = { codeId -> viewModel.hitCode(codeId) }
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation
    actressToDelete?.let { actress ->
        AlertDialog(
            onDismissRequest = { actressToDelete = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除「${actress.name}」吗？") },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteActress(actress); actressToDelete = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { actressToDelete = null }) { Text("取消") } }
        )
    }

    // Batch add dialog
    if (showBatchDialog) {
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            title = { Text("批量添加") },
            text = {
                Column {
                    Text("每行一个名字", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        placeholder = { Text("名字1\n名字2\n名字3...") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val names = batchText.lines().map { it.trim() }.filter { it.isNotBlank() }
                    if (names.isNotEmpty()) {
                        viewModel.batchAdd(names)
                        Toast.makeText(context, "已添加 ${names.size} 位老师", Toast.LENGTH_SHORT).show()
                    }
                    batchText = ""
                    showBatchDialog = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showBatchDialog = false }) { Text("取消") } }
        )
    }

    // 首次启动引导对话框
    if (showFirstLaunchDialog) {
        AlertDialog(
            onDismissRequest = {
                showFirstLaunchDialog = false
                context.getSharedPreferences("tagvault_first", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("shown_welcome", true).apply()
            },
            title = { Text("🎉 欢迎使用 TagVault") },
            text = {
                Column {
                    Text("已内置 38 位女优真人照片，启动即可浏览。")
                    Spacer(Modifier.height(8.dp))
                    Text("点击「刷新」按钮可从 GitHub 获取最新推荐。")
                    Spacer(Modifier.height(8.dp))
                    Text("⚠️ 温馨提示：如果刷新失败，可能需要科学上网。", color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Text("离线也能正常使用所有功能。", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showFirstLaunchDialog = false
                    context.getSharedPreferences("tagvault_first", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("shown_welcome", true).apply()
                }) { Text("知道了") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeatureMiniCard(label: String, icon: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 24.sp)
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ActressCard(
    awt: ActressWithTags,
    codeCount: Int = 0,
    onHit: () -> Unit,
    onDelete: () -> Unit,
    onFavorite: () -> Unit = {},
    onDeleteTag: (TagEntity) -> Unit,
    onHitWithCode: (Long) -> Unit = {}
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tagToDelete by remember { mutableStateOf<TagEntity?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCodePicker by remember { mutableStateOf(false) }
    var linkedCodes by remember { mutableStateOf<List<CodeEntity>>(emptyList()) }
    val onLongClickCopy: () -> Unit = {
        clipboardManager.setText(AnnotatedString(NameMapper.getCopyName(awt.actress.name)))
        Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
    }

    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = onLongClickCopy),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActressAvatar(photoPath = awt.actress.photoPath, name = awt.actress.name, context = context)

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(NameMapper.getDisplayName(awt.actress.name), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (awt.actress.rating > 0) {
                        Text("⭐".repeat(awt.actress.rating), fontSize = 11.sp)
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        if (awt.actress.hitCount > 0) "已冲${awt.actress.hitCount}次" else "未冲",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    if (codeCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)) {
                            Text("🎬$codeCount", modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp), fontSize = 10.sp, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                if (awt.tags.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        awt.tags.take(4).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                                modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { tagToDelete = tag })
                            ) {
                                Text(tag.name, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (awt.tags.size > 4) {
                            Text("+${awt.tags.size - 4}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    if (codeCount > 0) {
                        showCodePicker = true
                    } else {
                        onHit()
                        Toast.makeText(context, "已冲「${awt.actress.name}」！", Toast.LENGTH_SHORT).show()
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) { Text("冲", fontSize = 12.sp) }

            Spacer(Modifier.width(4.dp))

            IconButton(onClick = {
                scope.launch {
                    TagVaultApp.instance.repository.updateActressRating(awt.actress.id, if (awt.actress.rating >= 4) 0 else 4)
                }
            }, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (awt.actress.rating >= 4) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "收藏",
                    modifier = Modifier.size(16.dp),
                    tint = if (awt.actress.rating >= 4) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                )
            }

            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除") },
            text = { Text("删除「${awt.actress.name}」？") },
            confirmButton = { TextButton(onClick = { onDelete(); showDeleteConfirm = false }) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } }
        )
    }

    // Code picker dialog
    if (showCodePicker) {
        LaunchedEffect(Unit) {
            try {
                val repo = TagVaultApp.instance.repository
                linkedCodes = repo.getCodesByActressId(awt.actress.id).first()
            } catch (_: Exception) { linkedCodes = emptyList() }
        }
        AlertDialog(
            onDismissRequest = { showCodePicker = false },
            title = { Text("选择番号") },
            text = {
                Column {
                    Text("「${awt.actress.name}」的番号：", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    if (linkedCodes.isEmpty()) {
                        Text("暂无关联番号", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                    }
                    linkedCodes.forEach { code ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).combinedClickable(
                                onClick = {
                                    onHitWithCode(code.id)
                                    onHit()
                                    Toast.makeText(context, "已冲「${code.code}」→「${awt.actress.name}」", Toast.LENGTH_SHORT).show()
                                    showCodePicker = false
                                },
                                onLongClick = {}
                            ),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("🎬", fontSize = 16.sp)
                                Spacer(Modifier.width(8.dp))
                                Text(code.code, fontWeight = FontWeight.Medium, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(if (code.hitCount > 0) "已冲${code.hitCount}次" else "未冲", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            onHit()
                            Toast.makeText(context, "已冲「${awt.actress.name}」！", Toast.LENGTH_SHORT).show()
                            showCodePicker = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("跳过，直接冲老师", fontSize = 12.sp) }
                }
            },
            dismissButton = { TextButton(onClick = { showCodePicker = false }) { Text("取消") } },
            confirmButton = {}
        )
    }

    tagToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text("移除标签") },
            text = { Text("移除「${tag.name}」？") },
            confirmButton = { TextButton(onClick = { onDeleteTag(tag); tagToDelete = null }) { Text("移除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { tagToDelete = null }) { Text("取消") } }
        )
    }
}

@Composable
fun ActressAvatar(photoPath: String, name: String, context: android.content.Context, size: Int = 44) {
    val sizeDp = size.dp
    Surface(
        modifier = Modifier.size(sizeDp),
        shape = CircleShape,
        color = if (photoPath.isNotBlank() && File(photoPath).exists()) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (photoPath.isNotBlank() && File(photoPath).exists()) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            var lazyPhoto by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(name) {
                val dir = File(context.filesDir, "seed_photos")
                if (!dir.exists()) dir.mkdirs()
                try {
                    val path = GfriendsPhotoLoader.getPhoto(name, dir)
                    if (path.isNotBlank()) lazyPhoto = path
                } catch (_: Exception) {}
            }
            if (lazyPhoto != null) {
                val lp = lazyPhoto!!
                if (File(lp).exists()) {
                    AsyncImage(
                        model = File(lp),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    DefaultAvatar(sizeDp, name)
                }
            } else {
                DefaultAvatar(sizeDp, name)
            }
        }
    }
}

@Composable
private fun DefaultAvatar(sizeDp: Dp, name: String = "") {
    val colors = listOf(
        Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8),
        Color(0xFF9575CD), Color(0xFF7986CB), Color(0xFF64B5F6),
        Color(0xFF4FC3F7), Color(0xFF4DD0E1), Color(0xFF4DB6AC),
        Color(0xFF81C784), Color(0xFFAED581), Color(0xFFFF8A65),
        Color(0xFFA1887F), Color(0xFF90A4AE), Color(0xFFFFB74D)
    )
    val bgColor = if (name.isNotBlank()) colors[name.hashCode().and(0x7FFFFFFF) % colors.size] else MaterialTheme.colorScheme.surfaceVariant
    val initial = if (name.isNotBlank()) name.take(1) else ""

    Surface(modifier = Modifier.fillMaxSize(), shape = CircleShape, color = bgColor) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (initial.isNotEmpty()) {
                Text(text = initial, fontSize = (sizeDp.value * 0.42f).sp, fontWeight = FontWeight.Bold, color = Color.White)
            } else {
                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(sizeDp * 0.55f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProfileSwitcher(
    activeProfile: ProfileEntity?,
    allProfiles: List<ProfileEntity>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (ProfileEntity) -> Unit
) {
    Box {
        TextButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
            Text(activeProfile?.name ?: "默认", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            allProfiles.forEach { profile ->
                DropdownMenuItem(
                    text = {
                        Text(profile.name + if (profile.isActive) " (当前)" else "", fontWeight = if (profile.isActive) FontWeight.Bold else FontWeight.Normal)
                    },
                    onClick = { onSelect(profile) }
                )
            }
        }
    }
}
