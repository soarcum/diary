package com.slowpack.diary.feature.diary.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.slowpack.diary.feature.diary.data.DiaryEntry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.slowpack.diary.feature.diary.utils.DiaryContentParser

/**
 * 💡 高颜值瀑布流多媒体日记列表屏
 * 1. 采用 Material 3 的 LargeTopAppBar 与流畅的 StaggeredGrid 瀑布流自适应布局。
 * 2. 交互惊艳：支持在日记卡片上直接免跳转播放/停止录音，配有炫酷的音量高亮状态。
 * 3. 稳健的异常防范：支持长按激活带确认机制的安全删除对话框，保护数据不被意外丢失。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiaryListScreen(
    viewModel: DiaryViewModel,
    onNavigateToEdit: (String?) -> Unit
) {
    val diaries by viewModel.diaries.collectAsState()
    
    // 💡 删除对话框状态维护
    var diaryToDelete by remember { mutableStateOf<DiaryEntry?>(null) }
    
    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { 
                    Column {
                        Text("Diary", fontWeight = FontWeight.Bold)
                        Text(
                            "记录生活的美好瞬间 · 共 ${diaries.size} 篇",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { 
                    // 💡 点击直接全自动聚焦/载入今天的这篇唯一日记并返回编辑页
                    viewModel.loadOrCreateTodayDiary()
                    onNavigateToEdit(null) 
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = FloatingActionButtonDefaults.largeShape
            ) {
                Icon(Icons.Default.Edit, contentDescription = "聚焦今日")
            }
        }
    ) { padding ->
        if (diaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAlt,
                        contentDescription = "暂无日记",
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "笔尖还未触及纸张",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "点击右下角的按钮，写下您的第一篇融合文字、语音与珍贵照片的立体日记吧",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                verticalItemSpacing = 12.dp,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(diaries, key = { it.id }) { diary ->
                    DiaryCard(
                        diary = diary,
                        isPlaying = viewModel.playingDiaryId == diary.id && viewModel.isPlayingAudio,
                        onPlayClick = {
                            diary.audioPath?.let { path ->
                                viewModel.togglePlayAudio(diary.id, path)
                            }
                        },
                        onClick = {
                            viewModel.startEditing(diary.id)
                            onNavigateToEdit(diary.id)
                        },
                        onLongClick = {
                            diaryToDelete = diary
                        }
                    )
                }
            }
        }
    }

    // 💡 删除确认对话框
    diaryToDelete?.let { diary ->
        AlertDialog(
            onDismissRequest = { diaryToDelete = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = "确认删除", tint = MaterialTheme.colorScheme.error) },
            title = { Text("确认删除日记？") },
            text = { Text("“${diary.title}”将被永久删除，日记中录制的音频及照片文件也将从您的手机中安全销毁，且无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDiary(diary.id)
                        diaryToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("彻底删除", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { diaryToDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}

/**
 * 💡 卡片子组件，支持圆角渐变阴影，封面渲染和状态感知音频按钮
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiaryCard(
    diary: DiaryEntry,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val formattedDate = SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault()).format(Date(diary.createdAt))
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardDefaults.shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // 💡 如果添加了照片，展示第一张作为卡片封面
            if (diary.imagePaths.isNotEmpty()) {
                AsyncImage(
                    model = File(diary.imagePaths.first()),
                    contentDescription = "日记首图",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            Text(
                text = diary.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = DiaryContentParser.stripImageTags(diary.content),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // 💡 录音快捷操作行
            if (diary.audioPath != null) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPlayClick,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.VolumeUp else Icons.Default.PlayArrow,
                                contentDescription = "播放控制",
                                modifier = Modifier.size(18.dp),
                                tint = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPlaying) "播放中..." else "现场录音",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // 💡 底部时间和状态指示器
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                
                Row {
                    if (diary.imagePaths.size > 1) {
                        Icon(
                            imageVector = Icons.Default.Photo,
                            contentDescription = "多张图片",
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = diary.imagePaths.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}
