package com.slowpack.diary.feature.diary.utils

import android.content.Context
import android.net.Uri
import com.slowpack.diary.feature.diary.data.DiaryEntry
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 💡 日记导出工具：单篇 Markdown 与批量 ZIP 双形态
 * 1. 单篇 .md：图片以相对路径 ./media/xxx.jpg 引用，便于在桌面 Typora/Obsidian 直接阅读。
 * 2. 批量 .zip：根目录 diaries 目录存 .md，media 目录存附件，一份压缩包带走所有笔记。
 * 3. 所有写出走 ContentResolver/Uri，原生 SAF（系统文件选择器）零权限合规。
 */
object DiaryExporter {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val safeNameFmt = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())

    /**
     * 1. 📝 把单条日记构造为标准 Markdown 文本
     * @param mediaPrefix 图片引用路径前缀（默认 ./media/，批量压缩包内会改为同名前缀以保持引用一致）
     */
    fun buildMarkdown(diary: DiaryEntry, mediaPrefix: String = "./media/"): String {
        val sb = StringBuilder()
        sb.append("# ").append(diary.title.ifBlank { dateFmt.format(Date(diary.createdAt)) }).append("\n\n")
        sb.append("> 📅 ").append(dateFmt.format(Date(diary.createdAt))).append("\n\n")

        // 💡 正文：把 [image:img_xxx.jpg] 转为 Markdown 图片语法
        val content = DiaryContentParser.imageTagToMarkdown(diary.content, mediaPrefix)
        if (content.isNotBlank()) {
            sb.append(content.trim()).append("\n\n")
        }

        // 💡 启发问答：以二级小节呈现
        if (diary.answers.isNotEmpty()) {
            sb.append("---\n\n## 💭 启发问答\n\n")
            diary.answers.forEach { (q, a) ->
                if (a.isNotBlank()) {
                    sb.append("**").append(q).append("**\n\n")
                    sb.append(a.trim()).append("\n\n")
                }
            }
        }

        // 💡 录音附件标注（无法在 Markdown 中直接播放，给出文件名提示）
        diary.audioPath?.let { path ->
            val name = File(path).name
            sb.append("---\n\n🎙 录音附件：`").append(name).append("`\n")
        }
        return sb.toString()
    }

    /**
     * 2. 📤 单篇导出：写入用户在 SAF 选择的 .md 文件 Uri
     * 注意：仅写出文本与正文中的图片引用名，附件文件本身不导出（单文件场景）
     */
    fun exportSingleMarkdown(context: Context, diary: DiaryEntry, uri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(buildMarkdown(diary).toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * 3. 📦 批量导出：把多篇日记 + media 附件打包为 ZIP，写入用户在 SAF 选择的 .zip Uri
     * 结构：
     *   diaries/2025-05-29_1200_xxxx.md
     *   media/img_xxx.jpg
     *   media/rec_xxx.mp4
     */
    fun exportBatchAsZip(context: Context, diaries: List<DiaryEntry>, uri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(out).use { zip ->
                    val writtenMedia = HashSet<String>()
                    diaries.forEach { diary ->
                        writeDiaryEntryIntoZip(zip, diary, writtenMedia)
                    }
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun writeDiaryEntryIntoZip(
        zip: ZipOutputStream,
        diary: DiaryEntry,
        writtenMedia: HashSet<String>
    ) {
        // 📝 写 markdown 文本（图片引用使用 ../media/xxx，便于解压后双击直读）
        val mdName = "diaries/${safeNameFmt.format(Date(diary.createdAt))}_${diary.id.take(6)}.md"
        zip.putNextEntry(ZipEntry(mdName))
        zip.write(buildMarkdown(diary, "../media/").toByteArray(Charsets.UTF_8))
        zip.closeEntry()

        // 🖼 写图片附件
        diary.imagePaths.forEach { path ->
            writeFileIntoZip(zip, path, writtenMedia)
        }
        // 🎙 写录音附件
        diary.audioPath?.let { path -> writeFileIntoZip(zip, path, writtenMedia) }
    }

    private fun writeFileIntoZip(zip: ZipOutputStream, absolutePath: String, written: HashSet<String>) {
        val src = File(absolutePath)
        if (!src.exists()) return
        val entryName = "media/${src.name}"
        if (!written.add(entryName)) return
        zip.putNextEntry(ZipEntry(entryName))
        src.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    /**
     * 4. 🏷 推荐的默认导出文件名（含时间戳，避免覆盖）
     */
    fun suggestSingleFileName(diary: DiaryEntry): String {
        val ts = safeNameFmt.format(Date(diary.createdAt))
        val cleanTitle = diary.title.take(20).replace(Regex("[/\\\\:*?\"<>|]"), "_")
        return "diary_${ts}_$cleanTitle.md"
    }

    fun suggestBatchFileName(): String {
        val now = safeNameFmt.format(Date())
        return "diary_export_$now.zip"
    }
}
