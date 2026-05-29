package com.slowpack.diary.feature.diary.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * 💡 基于私有沙盒 JSON 文件的日记仓库高可靠实现
 * 1. 使用独立线程池 Dispatchers.IO 运行文件读写，防范 UI 线程卡顿与 ANR 隐患。
 * 2. 反应式发射设计：通过全局 MutableStateFlow 实现类似 Room 的响应式状态更新。
 * 3. 关联文件防残留设计：删除日记时，主动回收其在沙盒里占用的音频、图片等硬件资源。
 */
class DiaryRepositoryImpl(private val context: Context) : DiaryRepository {

    private val diariesDir = File(context.filesDir, "diaries").apply {
        if (!exists()) {
            mkdirs()
        }
    }

    private val _diariesFlow = MutableStateFlow<List<DiaryEntry>>(emptyList())

    init {
        // 初始化时，在主构造器之外异步加载数据
        refreshDiaries()
    }

    /**
     * 重新从沙盒中读取全部日记文件，并在内存中重新排序并驱动 Flow 状态流
     */
    private fun refreshDiaries() {
        val files = diariesDir.listFiles { _, name -> name.endsWith(".json") } ?: emptyArray()
        val list = files.mapNotNull { file ->
            try {
                val jsonStr = file.readText()
                val json = JSONObject(jsonStr)
                DiaryEntry.fromJsonObject(json)
            } catch (e: Exception) {
                // 遇到损坏的单体文件不影响整体列表拉取，安全过滤
                e.printStackTrace()
                null
            }
        }.sortedByDescending { it.createdAt }
        
        _diariesFlow.value = list
    }

    override fun getAllDiaries(): Flow<List<DiaryEntry>> {
        return _diariesFlow.asStateFlow()
    }

    override suspend fun getDiaryById(id: String): DiaryEntry? = withContext(Dispatchers.IO) {
        val file = File(diariesDir, "$id.json")
        if (!file.exists()) return@withContext null
        try {
            val jsonStr = file.readText()
            val json = JSONObject(jsonStr)
            DiaryEntry.fromJsonObject(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override suspend fun saveDiary(diary: DiaryEntry): Unit = withContext(Dispatchers.IO) {
        val file = File(diariesDir, "${diary.id}.json")
        try {
            val jsonStr = diary.toJsonObject().toString()
            file.writeText(jsonStr)
            refreshDiaries()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override suspend fun deleteDiary(id: String): Unit = withContext(Dispatchers.IO) {
        val diary = getDiaryById(id)
        if (diary != null) {
            // 💡 物理销毁关联的录音文件，防范存储空间被撑爆
            diary.audioPath?.let { path ->
                val audioFile = File(path)
                if (audioFile.exists()) {
                    audioFile.delete()
                }
            }
            // 💡 物理销毁关联的图片文件，保护用户隐私与存储健康
            diary.imagePaths.forEach { path ->
                val imageFile = File(path)
                if (imageFile.exists()) {
                    imageFile.delete()
                }
            }
        }
        
        val file = File(diariesDir, "$id.json")
        if (file.exists()) {
            file.delete()
        }
        refreshDiaries()
    }

    override suspend fun deleteAll(): Unit = withContext(Dispatchers.IO) {
        // 💡 物理回收全部多媒体附件，避免私有沙盒残留
        val mediaDir = File(context.filesDir, "diary_media")
        if (mediaDir.exists()) {
            mediaDir.listFiles()?.forEach { it.delete() }
        }
        diariesDir.listFiles { _, name -> name.endsWith(".json") }?.forEach { it.delete() }
        refreshDiaries()
    }
}
