package com.tagvault.ui.detail

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.entity.CodeEntity
import com.tagvault.data.entity.TagEntity
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(
    navController: NavHostController,
    actressId: Long,
    viewModel: DetailViewModel = viewModel(factory = DetailViewModel.Factory())
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(actressId) { viewModel.loadActress(actressId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val displayName = state.actressWithTags?.actress?.name?.let { com.tagvault.util.NameMapper.getDisplayName(it) }
                    if (displayName != null) Text(displayName, maxLines = 1) else Text("详情")
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        when {
            state.loading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(state.error!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadActress(actressId) }) { Text("重试") }
                    }
                }
            }
            else -> {
                val awt = state.actressWithTags ?: return@Scaffold
                DetailContent(state = state, awt = awt, actressId = actressId, viewModel = viewModel, padding = padding)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailContent(
    state: DetailState,
    awt: ActressWithTags,
    actressId: Long,
    viewModel: DetailViewModel,
    padding: PaddingValues
) {
    var nameText by remember(actressId) { mutableStateOf(awt.actress.name) }
    var isEditingName by remember(actressId) { mutableStateOf(false) }
    var noteText by remember(actressId) { mutableStateOf(awt.actress.note) }

    LaunchedEffect(awt.actress.name, awt.actress.note) {
        if (!isEditingName) nameText = awt.actress.name
        noteText = awt.actress.note
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        // Header section: name + stats + hit button
        item {
            HeaderSection(
                nameText = nameText,
                isEditingName = isEditingName,
                hitCount = awt.actress.hitCount,
                onNameChange = { nameText = it },
                onStartEdit = { isEditingName = true },
                onSaveName = {
                    if (nameText.isNotBlank()) viewModel.updateName(nameText)
                    isEditingName = false
                },
                onCancelEdit = {
                    nameText = awt.actress.name
                    isEditingName = false
                },
                onHit = { viewModel.hitActress() }
            )
        }

        // Photo section
        item {
            PhotoSection(
                photoPath = awt.actress.photoPath,
                actressName = awt.actress.name,
                onPhotoSelected = { viewModel.updatePhoto(it) },
                onPhotoRemoved = { viewModel.removePhoto() }
            )
        }

        // Tag management header
        item {
            Text("标签管理", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }

        // Linked tags
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("已关联 (${awt.tags.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        if (awt.tags.isNotEmpty()) {
                            Text("点击移除", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                    if (awt.tags.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("暂无标签，从下方添加", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        TagFlowRow(tags = awt.tags.map { it.name }, isSelected = true, onClick = { index -> viewModel.toggleTag(awt.tags[index].id) })
                    }
                }
            }
        }

        // Available tags
        item {
            val linkedTagIds = awt.tags.map { it.id }.toSet()
            val availableTags = state.allTags.filter { it.id !in linkedTagIds }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("可用标签 ($availableTags.size)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        if (availableTags.isNotEmpty()) {
                            Text("点击添加", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                    if (availableTags.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("所有标签均已关联", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        TagFlowRow(tags = availableTags.map { "+ " + it.name }, isSelected = false, onClick = { index -> viewModel.toggleTag(availableTags[index].id) })
                    }
                }
            }
        }

        // Code management section
        item {
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(4.dp))
            Text("番号管理", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
        }

        // Linked codes
        item {
            val clipboard = LocalClipboardManager.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("已关联 (${state.codes.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.tertiary)
                        if (state.codes.isNotEmpty()) {
                            Text("点击冲·长按复制·移除", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                    if (state.codes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("暂无关联番号", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        state.codes.forEach { code ->
                            var showRemoveConfirm by remember(code.id) { mutableStateOf(false) }
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).combinedClickable(
                                    onClick = { viewModel.hitCode(code.id) },
                                    onLongClick = { clipboard.setText(AnnotatedString(code.code)) }
                                ),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(code.code, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        if (code.title.isNotBlank()) {
                                            Text(code.title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(if (code.hitCount > 0) "已冲${code.hitCount}次" else "未冲", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                                    }
                                    IconButton(onClick = { showRemoveConfirm = true }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = "移除番号", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                                    }
                                }
                            }
                            if (showRemoveConfirm) {
                                AlertDialog(
                                    onDismissRequest = { showRemoveConfirm = false },
                                    title = { Text("移除番号") },
                                    text = { Text("移除「${code.code}」？") },
                                    confirmButton = { TextButton(onClick = { viewModel.unlinkCode(code.id); showRemoveConfirm = false }) { Text("移除", color = MaterialTheme.colorScheme.error) } },
                                    dismissButton = { TextButton(onClick = { showRemoveConfirm = false }) { Text("取消") } }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Available codes to link
        item {
            val linkedCodeIds = state.codes.map { it.id }.toSet()
            val availableCodes = state.allCodes.filter { it.id !in linkedCodeIds }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("可用番号 ($availableCodes.size)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        if (availableCodes.isNotEmpty()) {
                            Text("点击关联", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                    if (availableCodes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text("所有番号均已关联", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        availableCodes.take(20).forEach { code ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp).combinedClickable(onClick = { viewModel.linkCode(code.id) }, onLongClick = {}),
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                            ) {
                                Text(code.code, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                            }
                        }
                        if (availableCodes.size > 20) {
                            Text("还有 ${availableCodes.size - 20} 个番号...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.padding(start = 10.dp, top = 4.dp))
                        }
                    }
                }
            }
        }

        // Notes section
        item {
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(4.dp))
            Text("备注", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("备注内容") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val msg = state.saveMessage
                        if (msg != null) {
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Button(
                            onClick = { viewModel.updateNote(noteText) },
                            enabled = !state.saving
                        ) {
                            if (state.saving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(if (state.saving) "保存中..." else "保存备注")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(40.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HeaderSection(
    nameText: String,
    isEditingName: Boolean,
    hitCount: Int,
    onNameChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onSaveName: () -> Unit,
    onCancelEdit: () -> Unit,
    onHit: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isEditingName) {
                OutlinedTextField(value = nameText, onValueChange = onNameChange, label = { Text("老师名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onSaveName) { Text("保存") }
                    OutlinedButton(onClick = onCancelEdit) { Text("取消") }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nameText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text("已冲 $hitCount 次", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onStartEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "修改名称", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        Button(
                            onClick = onHit,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) { Text("就冲这个", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagFlowRow(tags: List<String>, isSelected: Boolean, onClick: (Int) -> Unit) {
    Layout(content = {
        tags.forEachIndexed { index, tag ->
            if (isSelected) {
                InputChip(selected = true, onClick = { onClick(index) }, label = { Text(tag) }, trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "移除", modifier = Modifier.size(16.dp)) })
            } else {
                FilterChip(selected = false, onClick = { onClick(index) }, label = { Text(tag) })
            }
        }
    }, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        if (measurables.isEmpty()) {
            layout(0, 0) {}
        } else {
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            val gap = 6.dp.roundToPx()
            val maxWidth = constraints.maxWidth
            var x = 0
            var y = 0
            var rowHeight = 0
            val positions = placeables.map { placeable ->
                if (x + placeable.width > maxWidth && x > 0) { x = 0; y += rowHeight; rowHeight = 0 }
                val pos = Pair(x, y)
                x += placeable.width + gap
                rowHeight = maxOf(rowHeight, placeable.height)
                pos
            }
            val totalHeight = if (positions.isEmpty()) 0 else y + rowHeight
            layout(maxWidth, totalHeight) {
                placeables.forEachIndexed { index, placeable ->
                    val (px, py) = positions[index]
                    placeable.place(px, py)
                }
            }
        }
    }
}

@Composable
private fun PhotoSection(photoPath: String, actressName: String, onPhotoSelected: (String) -> Unit, onPhotoRemoved: () -> Unit) {
    val context = LocalContext.current
    val hasPhoto = photoPath.isNotBlank() && File(photoPath).exists()

    val imagePicker = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val dir = File(context.filesDir, "seed_photos")
                if (!dir.exists()) dir.mkdirs()
                val safeName = actressName.replace(Regex("[/\\\\?%*:|\"<>]"), "_")
                val destFile = File(dir, "${safeName}_custom.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (destFile.exists() && destFile.length() > 0) {
                    onPhotoSelected(destFile.absolutePath)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "读取照片失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("照片", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                if (hasPhoto) {
                    AsyncImage(model = File(photoPath), contentDescription = actressName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape))
                } else {
                    val colors = listOf(Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFF9575CD), Color(0xFF7986CB), Color(0xFF64B5F6), Color(0xFF4FC3F7), Color(0xFF4DD0E1), Color(0xFF4DB6AC), Color(0xFF81C784), Color(0xFFAED581), Color(0xFFFF8A65), Color(0xFFA1887F), Color(0xFF90A4AE), Color(0xFFFFB74D))
                    val bgColor = colors[actressName.hashCode().and(0x7FFFFFFF) % colors.size]
                    Surface(modifier = Modifier.fillMaxSize(), shape = CircleShape, color = bgColor) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(text = actressName.take(1), fontSize = 52.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { imagePicker.launch("image/*") }, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasPhoto) "更换照片" else "添加照片", fontSize = 13.sp)
                }
                if (hasPhoto) {
                    OutlinedButton(onClick = { onPhotoRemoved() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("删除", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
