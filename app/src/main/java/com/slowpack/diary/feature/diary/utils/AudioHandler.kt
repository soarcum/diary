package com.slowpack.diary.feature.diary.utils

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

/**
 * 💡 高内聚的原生音频录制与播放管理器
 * 1. 自动处理 Android 版本兼容性（如 API 31+ 中新引入的 MediaRecorder 实例化）。
 * 2. 强防错设计：在所有状态机切换中覆盖 try-catch 保护，绝对避免引发崩溃。
 * 3. 完美的资源生命周期管理，及时释放硬件音频占用，为系统减负。
 */
class AudioHandler(private val context: Context) {

    private val tag = "AudioHandler"
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null

    var isRecording = false
        private set

    var isPlaying = false
        private set

    /**
     * 🎙 开始录制音频，以高还原度标准（AAC 格式，采样率 44.1kHz，比特率 64kbps）封存用户声音
     */
    fun startRecording(outputFile: File): Boolean {
        if (isRecording) {
            stopRecording()
        }
        
        try {
            // Android 12 (API 31) 以上要求使用带 Context 的构造器，防止后台录音违规行为
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(64000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            isRecording = true
            Log.d(tag, "Recording started. Path: ${outputFile.absolutePath}")
            return true
        } catch (e: Exception) {
            Log.e(tag, "Failed to start recording: ${e.message}", e)
            releaseRecorder()
            return false
        }
    }

    /**
     * ⏹ 停止录制并释放录制硬件资源
     */
    fun stopRecording() {
        if (!isRecording) return
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to stop recording: ${e.message}", e)
        } finally {
            mediaRecorder = null
            isRecording = false
            Log.d(tag, "Recording stopped.")
        }
    }

    /**
     * ▶ 开始播放指定沙盒路径下的音频文件，播放结束时自动触发 onComplete 回调
     */
    fun startPlaying(audioFile: File, onComplete: () -> Unit): Boolean {
        if (isPlaying) {
            stopPlaying()
        }
        if (!audioFile.exists()) {
            Log.e(tag, "Play file does not exist: ${audioFile.absolutePath}")
            return false
        }
        
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    stopPlaying()
                    onComplete()
                }
                start()
            }
            isPlaying = true
            Log.d(tag, "Playing started: ${audioFile.absolutePath}")
            return true
        } catch (e: Exception) {
            Log.e(tag, "Failed to start playing: ${e.message}", e)
            releasePlayer()
            return false
        }
    }

    /**
     * ⏸ 停止当前音频播放并释放播放解码硬件资源
     */
    fun stopPlaying() {
        if (!isPlaying) return
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to stop playing: ${e.message}", e)
        } finally {
            mediaPlayer = null
            isPlaying = false
            Log.d(tag, "Playing stopped.")
        }
    }

    /**
     * 🧹 释放所有的硬件多媒体资源
     */
    fun release() {
        releaseRecorder()
        releasePlayer()
    }

    private fun releaseRecorder() {
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {
            Log.e(tag, "Error releasing recorder: ${e.message}")
        } finally {
            mediaRecorder = null
            isRecording = false
        }
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e(tag, "Error releasing player: ${e.message}")
        } finally {
            mediaPlayer = null
            isPlaying = false
        }
    }
}
