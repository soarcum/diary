package com.slowpack.diary.feature.diary.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * 💡 启发引导问题静态列表
 */
val DIARY_PROMPTS = listOf(
    "🍳 今天早上/中午/晚上吃了什么美食？",
    "🎨 今天的心情可以用什么颜色或词语形容？",
    "✅ 今天完成了哪件最让你有成就感的事？",
    "🎵 今天听到了什么好歌，或看到了什么有趣的故事？",
    "❤️ 今天有什么让你感到温暖、被爱或感激的瞬间？",
    "💪 今天遇到了什么小挑战，你是怎么克服它的？",
    "🍃 今天的身体状态和天气怎么样？",
    "💬 今天跟谁聊天了，聊了些什么有趣的话题？",
    "🌟 今天有没有为自己做一件有意义的事（如运动、阅读、冥想）？",
    "💯 如果给今天打个分（1-10分），你会给几分？为什么？"
)

/**
 * 💡 莫兰迪柔和配色系，用以实现富有高级设计感的多彩视觉卡片
 */
val MORANDI_COLORS = listOf(
    Color(0xFFE8ECE9), // 温柔灰绿
    Color(0xFFEAE3D2), // 麦芽奶茶
    Color(0xFFF1DEC9), // 暖粉杏色
    Color(0xFFD2E0FB), // 晴空淡蓝
    Color(0xFFF9F3CC), // 淡柠檬黄
    Color(0xFFD7E5CA), // 嫩芽淡绿
    Color(0xFFECC9C9), // 樱花淡粉
    Color(0xFFE5D4FF), // 薰衣草紫
    Color(0xFFFDF0F0), // 晨曦玫瑰
    Color(0xFFDEE5E8)  // 迷雾冷灰
)

/**
 * 💡 10 区块启发式问答面板组件
 * 采用极简手风琴式可折叠卡片盒设计，在用户写不出东西时给予灵感启发，实时回传作答至主流程。
 */
@Composable
fun PromptQuestionsPanel(
    answers: Map<String, String>,
    onAnswerChange: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 💡 点击展开/折叠面板，丝滑手势动画
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = "写作启发",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "写不出什么？试着回答启发问题",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                    contentDescription = "展开折叠",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(animationSpec = tween(300)) + expandVertically(),
                exit = fadeOut(animationSpec = tween(300)) + shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    DIARY_PROMPTS.forEachIndexed { index, prompt ->
                        val morandiColor = MORANDI_COLORS[index % MORANDI_COLORS.size]
                        val currentAnswer = answers[prompt] ?: ""
                        
                        PromptItemCard(
                            prompt = prompt,
                            answer = currentAnswer,
                            bgColor = morandiColor,
                            onAnswerChange = { newText ->
                                onAnswerChange(prompt, newText)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 💡 单个启发卡片子组件，控制在 40 行内，践行 SRP
 */
@Composable
fun PromptItemCard(
    prompt: String,
    answer: String,
    bgColor: Color,
    onAnswerChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor.copy(alpha = 0.5f))
            .padding(12.dp)
    ) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        TextField(
            value = answer,
            onValueChange = onAnswerChange,
            placeholder = { Text("在此快速作答...", style = MaterialTheme.typography.bodyMedium) },
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(0.dp)
        )
    }
}
