package com.tagvault.ui.codes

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.tagvault.data.dao.CodeWithActresses
import com.tagvault.data.entity.CodeEntity
import com.tagvault.util.NameMapper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CodeManageScreen(
    navController: NavHostController,
    viewModel: CodeManageViewModel = viewModel(factory = CodeManageViewModel.Factory())
) {
    val codes by viewModel.filteredCodes.collectAsStateWithLifecycle()
    val currentFilter by viewModel.filter.collectAsStateWithLifecycle()
    val currentQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val allActresses by viewModel.allActresses.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var codeToDelete by remember { mutableStateOf<CodeEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var addCode by remember { mutableStateOf("") }
    var addTitle by remember { mutableStateOf("") }
    var selectedActressIds by remember { mutableStateOf(setOf<Long>()) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回", modifier = Modifier.size(24.dp))
                    }
                    Text("番号管理", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            ) { Icon(Icons.Filled.Add, contentDescription = "添加番号", tint = MaterialTheme.colorScheme.onPrimary) }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = currentQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("搜索番号或标题...", fontSize = 14.sp) },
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
                }
            )

            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = currentFilter == CodeFilter.ALL, onClick = { viewModel.setFilter(CodeFilter.ALL) }, label = { Text("全部", fontSize = 13.sp) }, modifier = Modifier.height(32.dp))
                FilterChip(selected = currentFilter == CodeFilter.UNHIT, onClick = { viewModel.setFilter(CodeFilter.UNHIT) }, label = { Text("未冲", fontSize = 13.sp) }, modifier = Modifier.height(32.dp))
                FilterChip(selected = currentFilter == CodeFilter.HIT, onClick = { viewModel.setFilter(CodeFilter.HIT) }, label = { Text("已冲", fontSize = 13.sp) }, modifier = Modifier.height(32.dp))
            }

            if (codes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无番号，点击 + 添加", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(codes, key = { it.code.id }) { cwa ->
                        CodeCard(
                            cwa = cwa,
                            onClick = {
                                // 长按复制，单击显示详情
                                clipboard.setText(AnnotatedString(cwa.code.code))
                                Toast.makeText(context, "已复制「${cwa.code.code}」", Toast.LENGTH_SHORT).show()
                            },
                            onHit = {
                                viewModel.hitCode(cwa.code.id)
                                Toast.makeText(context, "已冲「${cwa.code.code}」！", Toast.LENGTH_SHORT).show()
                            },
                            onDelete = { codeToDelete = cwa.code },
                            onCopy = {
                                clipboard.setText(AnnotatedString(cwa.code.code))
                                Toast.makeText(context, "已复制「${cwa.code.code}」", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    codeToDelete?.let { code ->
        AlertDialog(
            onDismissRequest = { codeToDelete = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除「${code.code}」吗？") },
            confirmButton = { TextButton(onClick = { viewModel.deleteCode(code); codeToDelete = null }) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { codeToDelete = null }) { Text("取消") } }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false; addCode = ""; addTitle = ""; selectedActressIds = emptySet() },
            title = { Text("添加番号") },
            text = {
                Column {
                    Text("输入番号（如 SSIS-001）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = addCode, onValueChange = { addCode = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("番号") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = addTitle, onValueChange = { addTitle = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("标题（可选）") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Text("关联老师（可选）: ${selectedActressIds.size} 位", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    Spacer(Modifier.height(4.dp))
                    if (allActresses.isEmpty()) {
                        Text("暂无可选老师", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                    } else {
                        allActresses.take(10).forEach { awt ->
                            val selected = awt.actress.id in selectedActressIds
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp).combinedClickable(
                                    onClick = { selectedActressIds = if (selected) selectedActressIds - awt.actress.id else selectedActressIds + awt.actress.id },
                                    onLongClick = {}
                                ),
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(NameMapper.getDisplayName(awt.actress.name), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (addCode.isNotBlank()) {
                        viewModel.addCodeWithActresses(addCode, addTitle, selectedActressIds.toList()) { success ->
                            if (success) Toast.makeText(context, "已添加", Toast.LENGTH_SHORT).show()
                        }
                        showAddDialog = false; addCode = ""; addTitle = ""; selectedActressIds = emptySet()
                    }
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false; addCode = ""; addTitle = ""; selectedActressIds = emptySet() }) { Text("取消") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CodeCard(cwa: CodeWithActresses, onClick: () -> Unit, onHit: () -> Unit, onDelete: () -> Unit, onCopy: () -> Unit) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onCopy),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(44.dp), shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)) {
                Box(contentAlignment = Alignment.Center) { Text("🎬", fontSize = 22.sp) }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(cwa.code.code, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (cwa.code.title.isNotBlank()) {
                    Text(cwa.code.title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (cwa.code.hitCount > 0) "已冲${cwa.code.hitCount}次" else "未冲", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    if (cwa.actresses.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(cwa.actresses.joinToString(", ") { it.name }, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            FilledTonalButton(onClick = onHit, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), modifier = Modifier.height(32.dp)) { Text("冲", fontSize = 12.sp) }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除") },
            text = { Text("删除「${cwa.code.code}」？") },
            confirmButton = { TextButton(onClick = { onDelete(); showDeleteConfirm = false }) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } }
        )
    }
}
