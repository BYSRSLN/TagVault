package com.tagvault.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tagvault.ui.theme.ThemePrefs

@Composable
fun SettingsScreen(
    networkEnabled: Boolean = true,
    indexLastUpdate: String? = null,
    onNetworkToggle: (Boolean) -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    var darkMode by remember { mutableStateOf(ThemePrefs.isDarkMode) }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("设置", fontWeight = FontWeight.Bold, fontSize = 24.sp)

        // 深色模式
        Card {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("深色模式", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                    Text(if (darkMode) "当前：深色" else "当前：浅色", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
                Switch(checked = darkMode, onCheckedChange = {
                    darkMode = it
                    ThemePrefs.toggle(context)
                })
            }
        }

        // 联网更新
        Card {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("联网更新推荐", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                        Text(
                            "从 GitHub (gfriends) 获取最新热门女优和新人推荐",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        if (indexLastUpdate != null) {
                            Text("上次更新: $indexLastUpdate", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Switch(checked = networkEnabled, onCheckedChange = onNetworkToggle)
                }
                if (networkEnabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onRefresh,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("立即刷新") }
                }
            }
        }

        // 关于
        Card {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("关于", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text("TagVault v1.0", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                Text("数据来源: GitHub xinxin8816/gfriends", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            }
        }
    }
}
