package com.slowpack.diary.feature.diary.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.slowpack.diary.feature.diary.data.DiaryEntry
import com.slowpack.diary.feature.diary.data.DiaryRepository
import com.slowpack.diary.feature.diary.utils.AudioHandler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * 💡 日记核心业务逻辑状态控制器 (ViewModel)
 * 1. 托管编辑态属性、录音状态、播放状态等多媒体动态数据。
 * 2. 处理图片 Uri 转存私有沙盒 (filesDir/diary_media) 的逻辑，实现多媒体文件生命周期内聚管理。
 * 3. 完美结合 AndroidViewModel 提供 Application 上下文进行安全的硬件操控。
 */
class DiaryViewModel(
    application: Application,
    private val repository: DiaryRepository
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val audioHandler = AudioHandler(context)

    // 💡 反应式只读日记数据流，通过 StateFlow 向上层 UI 提供稳定重绘支撑
    val diaries = repository.getAllDiaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 💡 当前撰写与编辑日记页面的核心字段状态
    var editId by mutableStateOf<String?>(null)
    var editTitle by mutableStateOf("")
        private set
    
    var editContentValue by mutableStateOf(TextFieldValue(""))
        private set
        
    val editContent: String
        get() = editContentValue.text
        
    var editAudioPath by mutableStateOf<String?>(null)
    var editImagePaths by mutableStateOf<List<String>>(emptyList())
    var editAnswers by mutableStateOf<Map<String, String>>(emptyMap())
        private set
        
    var editCreatedAt by mutableStateOf(System.currentTimeMillis())
        private set
        
    // 💡 自动保存防抖控制协程任务
    private var autoSaveJob: kotlinx.coroutines.Job? = null

    // 🎙 录音进行时临时状态
    var isRecording by mutableStateOf(false)
    private var tempAudioFile: File? = null

    // ▶ 音频播发中全局状态
    var playingDiaryId by mutableStateOf<String?>(null)
    var isPlayingAudio by mutableStateOf(false)

    /**
     * 📅 自动定位或创建今天的日记
     */
    fun loadOrCreateTodayDiary() {
        viewModelScope.launch {
            val todayStart = getTodayStartTimestamp()
            val todayEnd = getTodayEndTimestamp()
            
            // 💡 从内存里的 diaries 状态流中寻找今天创建的日记
            val todayDiary = diaries.value.firstOrNull { it.createdAt in todayStart..todayEnd }
            if (todayDiary != null) {
                startEditing(todayDiary.id)
            } else {
                startEditing(null)
            }
        }
    }

    private fun getTodayStartTimestamp(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun getTodayEndTimestamp(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 23)
        cal.set(java.util.Calendar.MINUTE, 59)
        cal.set(java.util.Calendar.SECOND, 59)
        cal.set(java.util.Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    /**
     * 1. 🆕 开始日记的编辑或新建，并重置音频硬件状态防止串音
     */
    fun startEditing(diaryId: String?) {
        stopAllAudio()
        autoSaveJob?.cancel() // 取消可能正在运行的自动保存
        if (diaryId == null) {
            // 新增模式：自动预分配 UUID，使录音/图片从一开始就能写入唯一绑定的沙盒位置
            editId = UUID.randomUUID().toString()
            editTitle = ""
            editContentValue = TextFieldValue("")
            editAudioPath = null
            editImagePaths = emptyList()
            editAnswers = emptyMap()
            editCreatedAt = System.currentTimeMillis()
        } else {
            // 编辑模式：拉取仓库的持久化数据
            viewModelScope.launch {
                repository.getDiaryById(diaryId)?.let { entry ->
                    editId = entry.id
                    editTitle = entry.title
                    editContentValue = TextFieldValue(entry.content)
                    editAudioPath = entry.audioPath
                    editImagePaths = entry.imagePaths
                    editAnswers = entry.answers
                    editCreatedAt = entry.createdAt
                }
            }
        }
    }

    /**
     * 2. 🖼 将系统选图选择器的 Uri 安全拷贝至应用的私有沙盒媒体目录
     */
    /**
     * 2. 🖼 将系统选图选择器的 Uri 安全拷贝至应用的私有沙盒媒体目录，并在光标处插入标签
     */
    fun addImageFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val mediaDir = File(context.filesDir, "diary_media").apply {
                        if (!exists()) {
                            mkdirs()
                        }
                    }
                    // 以独占 UUID 命名防止重名覆盖
                    val filename = "img_${UUID.randomUUID()}.jpg"
                    val destFile = File(mediaDir, filename)
                    destFile.outputStream().use { output ->
                        inputStream.copyTo(output)
                    }
                    editImagePaths = editImagePaths + destFile.absolutePath
                    
                    // 💡 实现在当前光标选中处就地插入插图标签
                    insertImageTag(filename)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 💡 在当前光标处插入占位图片标签并推进自动保存
     */
    fun insertImageTag(filename: String) {
        val text = editContentValue.text
        val selection = editContentValue.selection
        val tag = "\n[image:$filename]\n"
        
        val newText = StringBuilder(text)
            .replace(selection.start, selection.end, tag)
            .toString()
            
        val newCursorPosition = selection.start + tag.length
        editContentValue = TextFieldValue(
            text = newText,
            selection = TextRange(newCursorPosition)
        )
        triggerAutoSave()
    }

    /**
     * 3. 🗑 在编辑态中剔除不需要的图片文件，并主动做物理删除释放空间
     */
    fun removeImage(path: String) {
        editImagePaths = editImagePaths.filter { it != path }
        try {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        triggerAutoSave()
    }

    /**
     * 4. 🎙 音频录制核心控制
     */
    fun startRecording() {
        stopAllAudio()
        val mediaDir = File(context.filesDir, "diary_media").apply {
            if (!exists()) {
                mkdirs()
            }
        }
        val file = File(mediaDir, "rec_${UUID.randomUUID()}.mp4")
        tempAudioFile = file
        
        val success = audioHandler.startRecording(file)
        if (success) {
            isRecording = true
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        audioHandler.stopRecording()
        isRecording = false
        tempAudioFile?.let { file ->
            if (file.exists() && file.length() > 0) {
                editAudioPath = file.absolutePath
            }
        }
        tempAudioFile = null
        triggerAutoSave()
    }

    fun deleteAudio() {
        stopAllAudio()
        editAudioPath?.let { path ->
            try {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        editAudioPath = null
        triggerAutoSave()
    }

    /**
     * 5. ▶ 音频播放核心控制，支持播放完成自动回置播放状态
     */
    fun togglePlayAudio(diaryId: String, path: String) {
        if (playingDiaryId == diaryId && isPlayingAudio) {
            stopAllAudio()
        } else {
            stopAllAudio()
            playingDiaryId = diaryId
            isPlayingAudio = true
            val success = audioHandler.startPlaying(File(path)) {
                playingDiaryId = null
                isPlayingAudio = false
            }
            if (!success) {
                playingDiaryId = null
                isPlayingAudio = false
            }
        }
    }

    /**
     * ⏹ 强力重置全部音频硬件占用（在页面切换、返回时必备）
     */
    fun stopAllAudio() {
        audioHandler.stopPlaying()
        audioHandler.stopRecording()
        isPlayingAudio = false
        playingDiaryId = null
        isRecording = false
    }

    /**
     * 6. 💾 封存并保存当前日记
     */
    /**
     * 💡 启动带 1.5 秒防抖（Debounce）的轻量级后台自动保存
     */
    fun triggerAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            kotlinx.coroutines.delay(1500)
            saveCurrentDiaryInternal(stopAudio = false)
        }
    }

    /**
     * 💡 提供外部供用户输入修改的封装接口并触发自动保存
     */
    fun updateTitle(title: String) {
        editTitle = title
        triggerAutoSave()
    }

    fun updateContentValue(value: TextFieldValue) {
        editContentValue = value
        triggerAutoSave()
    }

    fun updateAnswers(answers: Map<String, String>) {
        editAnswers = answers
        triggerAutoSave()
    }

    /**
     * 💡 后台静默保存底层，支持选择是否强力中断录音硬件占用
     */
    private suspend fun saveCurrentDiaryInternal(stopAudio: Boolean = false) {
        val id = editId ?: return
        val todayStr = java.text.SimpleDateFormat("yyyy年MM月dd日", java.util.Locale.getDefault()).format(java.util.Date())
        val finalTitle = editTitle.ifBlank { todayStr }
        
        val entry = DiaryEntry(
            id = id,
            title = finalTitle,
            content = editContent,
            audioPath = editAudioPath,
            imagePaths = editImagePaths,
            answers = editAnswers,
            createdAt = editCreatedAt
        )
        repository.saveDiary(entry)
        if (stopAudio) {
            stopAllAudio()
        }
    }

    /**
     * 6. 💾 强力同步物理存盘（用于点击保存按钮、退出页面兜底强制保存等）
     */
    fun saveCurrentDiary() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            saveCurrentDiaryInternal(stopAudio = true)
        }
    }

    /**
     * 7. ❌ 彻底移除指定日记，并在被删除日记处于当前编辑态时重置多媒体
     */
    fun deleteDiary(id: String) {
        viewModelScope.launch {
            repository.deleteDiary(id)
            if (editId == id) {
                stopAllAudio()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // 💡 ViewModel 销毁时，确保硬件底层多媒体驱动被全部完美释放
        audioHandler.release()
    }
}
