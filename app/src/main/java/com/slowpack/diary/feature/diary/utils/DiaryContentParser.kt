package com.slowpack.diary.feature.diary.utils

/**
 * 💡 日记图文混排块实体定义
 */
sealed class ContentBlock {
    // ✍ 纯文本段落块
    data class Text(val text: String) : ContentBlock()
    
    // 🖼 插入的就地配图块
    data class Image(val filename: String, val absolutePath: String) : ContentBlock()
}

/**
 * 💡 日记正文高级解析器与文本净化处理工具
 */
object DiaryContentParser {

    private val imageTagRegex = Regex("\\[image:(img_[^\\]]+)\\]")

    /**
     * 1. 🔍 将混合的正文文本解析为结构化的图文块流
     * @param content 原始的正文文本内容
     * @param imagePaths 数据库/实体中存储的全部物理图片路径列表
     */
    fun parseDiaryContent(content: String, imagePaths: List<String>): List<ContentBlock> {
        if (content.isBlank()) return emptyList()

        val blocks = mutableListOf<ContentBlock>()
        var lastIndex = 0

        imageTagRegex.findAll(content).forEach { matchResult ->
            // 提取标记前面的文字段落
            val textBefore = content.substring(lastIndex, matchResult.range.first)
            if (textBefore.isNotEmpty()) {
                blocks.add(ContentBlock.Text(textBefore))
            }

            // 提取图片文件名并匹配真实绝对路径
            val filename = matchResult.groupValues[1]
            val absolutePath = imagePaths.find { it.endsWith(filename) } ?: ""
            blocks.add(ContentBlock.Image(filename, absolutePath))
            
            lastIndex = matchResult.range.last + 1
        }

        // 提取最后一个标记后面的残存段落
        if (lastIndex < content.length) {
            val textAfter = content.substring(lastIndex)
            if (textAfter.isNotEmpty()) {
                blocks.add(ContentBlock.Text(textAfter))
            }
        }

        return blocks
    }

    /**
     * 2. 🧹 彻底过滤净化图片标签，供日记列表卡片提取纯净的正文摘要
     */
    fun stripImageTags(content: String): String {
        if (content.isBlank()) return ""
        return content.replace(imageTagRegex, "").trim()
    }

    /**
     * 3. 📊 获取纯净的字数统计，剥离占位插图标记，保障统计数值绝对精确
     */
    fun getCleanWordCount(content: String): Int {
        val cleanText = stripImageTags(content)
        // 过滤空格及空换行，统计真实输入字数
        return cleanText.replace(Regex("\\s+"), "").length
    }

    /**
     * 4. 📝 把正文中的 [image:xxx.jpg] 标签转换为 Markdown 图片语法 ![](prefix/xxx.jpg)
     * 服务于导出场景，让导出后的 .md 在 Typora / Obsidian 直接渲染图文。
     */
    fun imageTagToMarkdown(content: String, prefix: String): String {
        if (content.isBlank()) return ""
        return imageTagRegex.replace(content) { match ->
            val filename = match.groupValues[1]
            "\n\n![]($prefix$filename)\n\n"
        }
    }
}
