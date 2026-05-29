package com.slowpack.diary.feature.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 💡 编辑器快捷插入工具栏
 * 1. 横向贴顶吸附式按钮排，单击即插，零跳转零阻塞。
 * 2. 心情/天气以 DropdownMenu 弹层提供常用 emoji 候选。
 * 3. 全部插入动作经 onInsert 回调透传至 ViewModel.insertTextAtCursor，统一光标推进 + 自动保存。
 */
@Composable
fun EditorToolbar(
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var moodMenuOpen by remember { mutableStateOf(false) }
    var weatherMenuOpen by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        LazyRow(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                ToolbarChip(icon = Icons.Default.AccessTime, label = "时间") {
                    val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    onInsert("$now ")
                }
            }
            item {
                ToolbarChip(icon = Icons.Default.CalendarMonth, label = "日期") {
                    val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                    onInsert("\n— $now —\n")
                }
            }
            item {
                Box {
                    ToolbarChip(icon = Icons.Default.MoodBad, label = "心情") { moodMenuOpen = true }
                    EmojiPickerMenu(
                        expanded = moodMenuOpen,
                        emojis = MOOD_EMOJIS,
                        onDismiss = { moodMenuOpen = false },
                        onPick = {
                            moodMenuOpen = false
                            onInsert("$it ")
                        }
                    )
                }
            }
            item {
                Box {
                    ToolbarChip(icon = Icons.Default.WbSunny, label = "天气") { weatherMenuOpen = true }
                    EmojiPickerMenu(
                        expanded = weatherMenuOpen,
                        emojis = WEATHER_EMOJIS,
                        onDismiss = { weatherMenuOpen = false },
                        onPick = {
                            weatherMenuOpen = false
                            onInsert("$it ")
                        }
                    )
                }
            }
            item { ToolbarChip(icon = Icons.Default.HorizontalRule, label = "分隔") { onInsert("\n———————\n") } }
            item { ToolbarChip(icon = Icons.Default.CheckBoxOutlineBlank, label = "待办") { onInsert("\n☐ ") } }
            item { ToolbarChip(icon = Icons.Default.FormatQuote, label = "引用") { onInsert("\n> ") } }
            item { ToolbarChip(icon = Icons.Default.Sell, label = "标签") { onInsert(" #") } }
        }
    }
}

/**
 * 💡 工具栏内单个胶囊按钮（图标 + 简短文案），高约 32dp，触控友好
 */
@Composable
private fun ToolbarChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 💡 心情/天气共享的 emoji 下拉选择面板（紧凑横排，单击即插）
 */
@Composable
private fun EmojiPickerMenu(
    expanded: Boolean,
    emojis: List<String>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            emojis.forEach { emoji ->
                Text(
                    text = emoji,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPick(emoji) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private val MOOD_EMOJIS = listOf("😊", "😄", "🥰", "😌", "😐", "😔", "😢", "😡", "😴", "🤔")
private val WEATHER_EMOJIS = listOf("☀️", "⛅", "☁️", "🌧", "⛈", "❄️", "🌫", "🌪", "🌈", "🌙")
