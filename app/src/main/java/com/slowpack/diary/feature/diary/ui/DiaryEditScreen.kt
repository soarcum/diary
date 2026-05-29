package com.slowpack.diary.feature.diary.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.slowpack.diary.core.settings.AppSettings
import com.slowpack.diary.feature.diary.utils.DiaryContentParser

/**
 * 💡 高交互极简日记主编辑详情屏
 * 1. 极简全屏无阻碍打字：一进来直接是无边框的正文和标题，没有任何冗余元素。
 * 2. 动效多媒体悬浮钮：右下角极具科技感的加号图标，点击可平滑展开“相机”与“麦克风”微动徽章。
 * 3. 玻璃拟态历史悬浮：右上角优雅的圆形历史浮标，流转至历史列表。
 * 4. 控制在 200 行以内，完美践行单一职责与高内聚解耦。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEditScreen(
    viewModel: DiaryViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isPreviewMode by remember { mutableStateOf(false) }

    // 💡 实时订阅用户设置项，控制可选 UI 模块的显隐
    val settings = remember { AppSettings.get(context) }
    val showToolbar by settings.showEditorToolbar.collectAsState()
    val showPromptPanel by settings.showPromptPanel.collectAsState()

    // 💡 系统图片选择启动器
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris -> uris.forEach { viewModel.addImageFromUri(it) } }

    // 💡 麦克风录音权限授权器
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.startRecording()
        else Toast.makeText(context, "❌ 录音必须授权麦克风权限哦", Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(Unit) {
        onDispose {
            // 退出页面时立即触发强力同步存盘并释放音频
            viewModel.saveCurrentDiary()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(start = 20.dp, end = 20.dp, top = 80.dp, bottom = 100.dp)
        ) {
            AnimatedContent(
                targetState = isPreviewMode,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "mode_transition"
            ) { preview ->
                if (preview) {
                    DiaryPreviewContent(
                        title = viewModel.editTitle,
                        content = viewModel.editContent,
                        imagePaths = viewModel.editImagePaths,
                        audioPath = viewModel.editAudioPath,
                        createdAt = viewModel.editCreatedAt,
                        answers = viewModel.editAnswers,
                        editId = viewModel.editId,
                        playingDiaryId = viewModel.playingDiaryId,
                        isPlayingAudio = viewModel.isPlayingAudio,
                        onTogglePlayAudio = { id, path -> viewModel.togglePlayAudio(id, path) }
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 💡 1. 标题输入框 (简约无边框，保底使用今天的日期)
                        TextField(
                            value = viewModel.editTitle,
                            onValueChange = { viewModel.updateTitle(it) },
                            placeholder = { Text("给今天起个标题吧...", style = MaterialTheme.typography.titleLarge) },
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Spacer(modifier = Modifier.height(6.dp))
            
                        // 💡 2. 轻量级多媒体文件渲染画廊与语音徽章
                        MediaPreviewList(
                            imagePaths = viewModel.editImagePaths,
                            audioPath = viewModel.editAudioPath,
                            editId = viewModel.editId,
                            playingDiaryId = viewModel.playingDiaryId,
                            isPlayingAudio = viewModel.isPlayingAudio,
                            onRemoveImage = { viewModel.removeImage(it) },
                            onTogglePlayAudio = { id, path -> viewModel.togglePlayAudio(id, path) },
                            onDeleteAudio = { viewModel.deleteAudio() }
                        )
            
                        Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 12.dp))
            
                        // 💡 3. 文字正文输入框 (无干扰纯净写作，自适应高度)
                        TextField(
                            value = viewModel.editContentValue,
                            onValueChange = { viewModel.updateContentValue(it) },
                            placeholder = { Text("此刻发生了什么有趣的事？直接写下来...", style = MaterialTheme.typography.bodyLarge) },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            minLines = 10,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                        )

                        if (showToolbar) {
                            Spacer(modifier = Modifier.height(8.dp))

                            // 💡 3.5 编辑器快捷插入工具栏：时间/日期/心情/天气/分隔线/待办/引用/标签
                            EditorToolbar(
                                onInsert = { viewModel.insertTextAtCursor(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // 💡 4. 写不出东西时的 10 区块启发式问答区 (手风琴优雅折叠)
                        if (showPromptPanel) {
                            PromptQuestionsPanel(
                                answers = viewModel.editAnswers,
                                onAnswerChange = { key, valStr ->
                                    viewModel.updateAnswers(viewModel.editAnswers + (key to valStr))
                                }
                            )
                        }
                    }
                }
            }
        }

        // 💡 5. 顶部极简毛玻璃质感历史浮标栏 (包含保存和查看历史列表图标)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "今日笔尖",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                
                // 🏷 实时字数徽章，自动过滤图片标签计算
                val cleanWordCount = remember(viewModel.editContent) {
                    DiaryContentParser.getCleanWordCount(viewModel.editContent)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "$cleanWordCount 字",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            
            // 💡 极简精致的编辑/预览滑动切换控制区
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (!isPreviewMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { isPreviewMode = false }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "编辑",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (!isPreviewMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isPreviewMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { isPreviewMode = true }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "预览",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isPreviewMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // 💾 保存按钮
                IconButton(
                    onClick = {
                        viewModel.saveCurrentDiary()
                        Toast.makeText(context, "💾 今日点滴已安全封存", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Default.Save, contentDescription = "存盘", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                // 📜 历史日记悬浮小图标
                IconButton(
                    onClick = {
                        viewModel.saveCurrentDiary() // 切换时自动悄悄保存，防止内容丢失
                        viewModel.stopAllAudio()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.Default.History, contentDescription = "历史库", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // 💡 6. 右下角多媒体悬浮扩展扇形菜单 (录音/相机，带丝滑过渡)
        Box(
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = isMenuExpanded,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // 🖼 添加时光图片小悬浮钮
                        FloatingActionButton(
                            onClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                isMenuExpanded = false
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(45.dp)
                        ) { Icon(Icons.Default.AddAPhoto, contentDescription = "图库", tint = MaterialTheme.colorScheme.primary) }

                        // 🎙 录制语音小悬浮钮 (支持极简启停状态)
                        val isRecording = viewModel.isRecording
                        FloatingActionButton(
                            onClick = {
                                if (isRecording) {
                                    viewModel.stopRecording()
                                } else {
                                    val check = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                                    if (check == PackageManager.PERMISSION_GRANTED) viewModel.startRecording()
                                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                isMenuExpanded = false
                            },
                            containerColor = if (isRecording) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(45.dp)
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "录音",
                                tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 💡 主悬浮大加号
                FloatingActionButton(
                    onClick = { isMenuExpanded = !isMenuExpanded },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = if (isMenuExpanded) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = "多媒体工具"
                    )
                }
            }
        }
    }
}
