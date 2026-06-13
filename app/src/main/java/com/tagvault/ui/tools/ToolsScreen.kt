package com.tagvault.ui.tools

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tagvault.TagVaultApp
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.TagEntity
import com.tagvault.ui.home.HomeViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ==================== 主页面 ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    homeViewModel: HomeViewModel,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("🧮 计算器", "⚔️ PK对决", "🔑 序列码")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("工具箱") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "返回") } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = { Text(t, fontSize = 13.sp) })
                }
            }
            when (selectedTab) {
                0 -> CalculatorTab(homeViewModel)
                1 -> BattleTab(homeViewModel)
                2 -> ImportExportTab()
            }
        }
    }
}

// ==================== 计算器 ====================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CalculatorTab(homeViewModel: HomeViewModel) {
    val allTags by homeViewModel.allTags.collectAsStateWithLifecycle()
    val actresses by homeViewModel.actressesWithTags.collectAsStateWithLifecycle()
    var selectedTagIds by remember { mutableStateOf(setOf<Long>()) }
    var useAnd by remember { mutableStateOf(true) }

    val results = remember(selectedTagIds, useAnd, actresses) {
        if (selectedTagIds.isEmpty()) emptyList()
        else actresses.filter { awt ->
            val tagIds = awt.tags.map { it.id }.toSet()
            if (useAnd) selectedTagIds.all { it in tagIds }
            else selectedTagIds.any { it in tagIds }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(if (useAnd) "同时满足所有标签" else "满足任一标签即可",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                FilterChip(selected = useAnd, onClick = { useAnd = true }, label = { Text("AND") })
                FilterChip(selected = !useAnd, onClick = { useAnd = false }, label = { Text("OR") })
            }
        }
        item {
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                allTags.forEach { tag ->
                    FilterChip(
                        selected = tag.id in selectedTagIds,
                        onClick = { selectedTagIds = if (tag.id in selectedTagIds) selectedTagIds - tag.id else selectedTagIds + tag.id },
                        label = { Text(tag.name, fontSize = 12.sp) }
                    )
                }
            }
        }
        item { Divider() }
        item {
            Text("结果: ${results.size} 位", fontWeight = FontWeight.Medium, fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        }
        items(results, key = { it.actress.id }) { awt ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(com.tagvault.util.NameMapper.getDisplayName(awt.actress.name), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("已冲${awt.actress.hitCount}次 · ${awt.tags.joinToString(", ") { it.name }}", fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), maxLines = 1)
                    }
                    if (awt.actress.rating > 0) Text("⭐".repeat(awt.actress.rating), fontSize = 10.sp)
                }
            }
        }
    }
}

// ==================== PK对决 ====================

@Composable
private fun BattleTab(homeViewModel: HomeViewModel) {
    val context = LocalContext.current
    val actresses by homeViewModel.actressesWithTags.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var left by remember { mutableStateOf<ActressWithTags?>(null) }
    var right by remember { mutableStateOf<ActressWithTags?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    var totalBattles by remember { mutableIntStateOf(0) }
    var wins by remember { mutableIntStateOf(0) }

    fun newRound() {
        val pool = actresses.filter { it.actress.hitCount > 0 }.ifEmpty { actresses }
        if (pool.size < 2) return
        val shuffled = pool.shuffled()
        left = shuffled[0]
        right = shuffled[1]
        result = null
    }

    LaunchedEffect(actresses) { if (left == null) newRound() }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (result != null) {
            Text(result!!, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text("胜负: $wins/$totalBattles", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            Spacer(Modifier.height(16.dp))
            Button(onClick = { newRound() }) { Text("再来一局") }
        } else if (left != null && right != null) {
            Text("⚔️ 选一个你更喜欢的", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BattleCard(left!!, "❤️") {
                    totalBattles++
                    wins++
                    val repo = TagVaultApp.instance.repository
                    scope.launch { repo.incrementDuelWins(left!!.actress.id) }
                    result = "你选了 ${com.tagvault.util.NameMapper.getDisplayName(left!!.actress.name)} ❤️"
                }
                BattleCard(right!!, "💙") {
                    totalBattles++
                    val repo2 = TagVaultApp.instance.repository
                    scope.launch { repo2.incrementDuelWins(right!!.actress.id) }
                    result = "你选了 ${com.tagvault.util.NameMapper.getDisplayName(right!!.actress.name)} 💙"
                }
            }
        } else {
            Text("需要至少 2 位女优才能对战", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BattleCard(awt: ActressWithTags, emoji: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(140.dp).height(180.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(emoji, fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            Text(com.tagvault.util.NameMapper.getDisplayName(awt.actress.name),
                fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
            if (awt.actress.hitCount > 0) Text("已冲${awt.actress.hitCount}次", fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
            if (awt.actress.duelWins > 0) Text("🏆${awt.actress.duelWins}胜", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

// ==================== 导入导出 ====================

@Composable
private fun ImportExportTab() {
    val context = LocalContext.current
    var exportCode by remember { mutableStateOf("") }
    var importCode by remember { mutableStateOf("") }
    var importResult by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("导出数据", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Button(
            onClick = {
                scope.launch {
                    try {
                        val repo = TagVaultApp.instance.repository
                        val json = repo.exportToJson()
                        exportCode = json
                    } catch (e: Exception) {
                        exportCode = "导出失败: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("生成序列码") }

        if (exportCode.isNotBlank()) {
            OutlinedTextField(
                value = exportCode, onValueChange = {},
                readOnly = true, modifier = Modifier.fillMaxWidth().height(150.dp),
                label = { Text("序列码（复制后可在其他设备导入）") }
            )
            Button(onClick = {
                val clip = context.getSystemService(android.content.ClipboardManager::class.java)
                clip?.setPrimaryClip(android.content.ClipData.newPlainText("backup", exportCode))
                Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("复制序列码") }
        }

        Divider()

        Text("导入数据", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        OutlinedTextField(
            value = importCode, onValueChange = { importCode = it },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            label = { Text("粘贴序列码") }
        )
        Button(
            onClick = {
                scope.launch {
                    try {
                        val repo = TagVaultApp.instance.repository
                        val msg = repo.importFromJson(importCode)
                        importResult = msg
                        if (msg.startsWith("成功")) importCode = ""
                    } catch (e: Exception) {
                        importResult = "导入失败: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = importCode.isNotBlank()
        ) { Text("导入") }

        importResult?.let {
            Text(it, color = if (it.startsWith("成功")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
    }
}
