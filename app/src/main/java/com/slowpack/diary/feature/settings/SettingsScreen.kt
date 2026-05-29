package com.slowpack.diary.feature.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.slowpack.diary.core.settings.AppSettings
import com.slowpack.diary.core.settings.ThemeMode
import com.slowpack.diary.feature.diary.ui.DiaryViewModel

/**
 * 💡 设置中心：分组化呈现外观、编辑器、保存策略、更新、危险区
 * 1. 全部状态实时双向同步至 AppSettings（SharedPreferences + StateFlow），即调即生效。
 * 2. 单一职责：本屏只负责开关展示与持久化触发，业务危险操作（清空全部）走 ViewModel 通道。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: DiaryViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { AppSettings.get(context) }

    val themeMode by settings.themeMode.collectAsState()
    val dynamicColor by settings.dynamicColor.collectAsState()
    val showToolbar by settings.showEditorToolbar.collectAsState()
    val showPrompt by settings.showPromptPanel.collectAsState()
    val autoSaveMs by settings.autoSaveDelayMs.collectAsState()
    val autoCheck by settings.autoCheckUpdate.collectAsState()

    var clearDialogOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SectionTitle("🎨 外观")
            ThemeModeRow(themeMode = themeMode, onChange = settings::setThemeMode)
            SwitchRow(
                title = "Material You 动态取色",
                subtitle = "Android 12+ 自动从壁纸取主题色",
                checked = dynamicColor,
                onChange = settings::setDynamicColor
            )

            SectionTitle("✍ 编辑器")
            SwitchRow(
                title = "底部快捷工具栏",
                subtitle = "时间、心情、天气、待办等一键插入",
                checked = showToolbar,
                onChange = settings::setShowEditorToolbar
            )
            SwitchRow(
                title = "启发问题面板",
                subtitle = "灵感空白时的 10 区块灵感卡",
                checked = showPrompt,
                onChange = settings::setShowPromptPanel
            )

            SectionTitle("💾 自动保存")
            AutoSaveDelayRow(currentMs = autoSaveMs, onChange = settings::setAutoSaveDelayMs)

            SectionTitle("🚀 更新")
            SwitchRow(
                title = "启动时自动检查新版本",
                subtitle = "关闭后将不再弹出升级提示",
                checked = autoCheck,
                onChange = settings::setAutoCheckUpdate
            )

            SectionTitle("⚠️ 危险区")
            DangerRow(
                title = "清空全部日记",
                subtitle = "彻底删除所有日记、图片和录音，无法恢复",
                onClick = { clearDialogOpen = true }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (clearDialogOpen) {
        AlertDialog(
            onDismissRequest = { clearDialogOpen = false },
            icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("确认清空全部日记？") },
            text = { Text("这一步将永久删除所有日记条目以及关联的图片、录音文件，操作不可撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearDialogOpen = false
                        viewModel.deleteAllDiaries {
                            Toast.makeText(context, "🧹 所有日记已彻底清空", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("彻底清空", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { clearDialogOpen = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
    )
}


/**
 * 💡 通用开关行：标题 + 描述 + Switch
 */
@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/**
 * 💡 主题模式三选一（跟随系统 / 浅色 / 深色）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeRow(themeMode: ThemeMode, onChange: (ThemeMode) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text("主题模式", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val options = listOf(ThemeMode.SYSTEM to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.DARK to "深色")
            options.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = themeMode == mode,
                    onClick = { onChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                ) { Text(label) }
            }
        }
    }
}

/**
 * 💡 自动保存延迟选择（500ms / 1.5s / 3s）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoSaveDelayRow(currentMs: Long, onChange: (Long) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text("防抖延迟", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(
            "输入停止后多少毫秒触发后台静默保存",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val options = listOf(500L to "极速 0.5s", 1500L to "默认 1.5s", 3000L to "省电 3s")
            options.forEachIndexed { index, (ms, label) ->
                SegmentedButton(
                    selected = currentMs == ms,
                    onClick = { onChange(ms) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                ) { Text(label) }
            }
        }
    }
}

/**
 * 💡 危险操作行：醒目错误色 + 描述
 */
@Composable
private fun DangerRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
