package com.slowpack.diary.feature.diary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.slowpack.diary.feature.diary.utils.ContentBlock
import com.slowpack.diary.feature.diary.utils.DiaryContentParser
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 💡 杂志级高级排版日记图文预览主板
 * 1. 采用全屏流畅滚动布局，呈现宛如排版精细的电子期刊画报。
 * 2. 精美混合渲染：文字段落配置高可读性的行间距；正文插图配置圆角、柔和阴影，实现就地立体配图。
 * 3. 稳健冗余防爆：如用户添加了照片但未在正文处引用，会自动在底部呈现“未归档配图”画廊，绝对保证用户照片完全可见。
 * 4. 莫兰迪启发式问答专属卡片组：自动隐藏未作答问题，以雅致的高饱和渐变色呈现精彩答案。
 */
@Composable
fun DiaryPreviewContent(
    title: String,
    content: String,
    imagePaths: List<String>,
    audioPath: String?,
    createdAt: Long,
    answers: Map<String, String>,
    editId: String?,
    playingDiaryId: String?,
    isPlayingAudio: Boolean,
    onTogglePlayAudio: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.getDefault()).format(Date(createdAt))
    val cleanWordCount = DiaryContentParser.getCleanWordCount(content)
    
    // 💡 1. 解析获得结构化的排版块列表
    val blocks = DiaryContentParser.parseDiaryContent(content, imagePaths)
    
    // 💡 2. 找到所有被成功在正文引用的图片文件名，用来在底部过滤出“未归档图片”
    val placedImageFilenames = blocks.filterIsInstance<ContentBlock.Image>().map { it.filename }
    val unplacedImagePaths = imagePaths.filter { path ->
        placedImageFilenames.none { filename -> path.endsWith(filename) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 40.dp)
    ) {
        // 📰 1. 极简杂志风顶冠区
        Text(
            text = title.ifBlank { "无标题日记" },
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 36.sp
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            
            // 🏷 优雅的字数胶囊徽章
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            ) {
                Text(
                    text = "$cleanWordCount 字",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 🎙 2. 现场声波播放器 (大卡片拟物化精致设计)
        if (audioPath != null && editId != null) {
            val isPlaying = playingDiaryId == editId && isPlayingAudio
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onTogglePlayAudio(editId, audioPath) },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.VolumeUp else Icons.Default.VolumeUp, // 使用统一图标，靠动效或状态区分
                            contentDescription = "播放控制",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (isPlaying) "声音播放中..." else "珍贵声音笔记",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "还原书写此刻的真实心境音场",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ✍ 3. 高级图文块混排渲染器
        SelectionContainer {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                blocks.forEach { block ->
                    when (block) {
                        is ContentBlock.Text -> {
                            Text(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 28.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f)
                            )
                        }
                        is ContentBlock.Image -> {
                            if (block.absolutePath.isNotEmpty()) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .shadow(8.dp, RoundedCornerShape(16.dp), clip = false)
                                ) {
                                    AsyncImage(
                                        model = File(block.absolutePath),
                                        contentDescription = "就地配图",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 360.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 🎨 4. 未归档图片时光画廊
        if (unplacedImagePaths.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "配图",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "🎨 更多时光配图",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                unplacedImagePaths.forEach { path ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(110.dp)
                            .shadow(4.dp, RoundedCornerShape(12.dp), clip = false)
                    ) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "配图快照",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // 💬 5. 启发问答回显卡片区 (只渲染已填写的精彩作答)
        val answeredQuestions = answers.filter { it.value.isNotBlank() }
        if (answeredQuestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(28.dp))
            Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = "启发问答",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "🌟 今日灵感印记",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            answeredQuestions.forEach { (question, answer) ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.04f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = answer,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
