package com.slowpack.diary.core.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 💡 主题显示模式枚举
 */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * 💡 应用配置中心：基于 SharedPreferences 的轻量级单例 + StateFlow 反应式驱动
 * 1. 统一管理用户偏好（主题、动态取色、各功能区开关、自动保存时长、检查更新）。
 * 2. 任意 UI 订阅 StateFlow 即可在用户切换设置时即时重组，不依赖事件总线。
 * 3. 单例懒加载，全应用共享同一份内存状态，无需额外注入框架。
 */
class AppSettings private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // 🎨 主题模式
    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    // 🌈 Android 12+ Material You 动态取色
    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_COLOR, true))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    // 🛠 编辑器底部快捷工具栏可见性
    private val _showEditorToolbar = MutableStateFlow(prefs.getBoolean(KEY_SHOW_EDITOR_TOOLBAR, true))
    val showEditorToolbar: StateFlow<Boolean> = _showEditorToolbar.asStateFlow()

    // ❓ 启发问题面板可见性
    private val _showPromptPanel = MutableStateFlow(prefs.getBoolean(KEY_SHOW_PROMPT_PANEL, true))
    val showPromptPanel: StateFlow<Boolean> = _showPromptPanel.asStateFlow()

    // 💾 自动保存防抖延迟（毫秒）
    private val _autoSaveDelayMs = MutableStateFlow(prefs.getLong(KEY_AUTO_SAVE_DELAY, 1500L))
    val autoSaveDelayMs: StateFlow<Long> = _autoSaveDelayMs.asStateFlow()

    // 🚀 启动时自动检查更新
    private val _autoCheckUpdate = MutableStateFlow(prefs.getBoolean(KEY_AUTO_CHECK_UPDATE, true))
    val autoCheckUpdate: StateFlow<Boolean> = _autoCheckUpdate.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setDynamicColor(enabled: Boolean) {
        _dynamicColor.value = enabled
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    fun setShowEditorToolbar(enabled: Boolean) {
        _showEditorToolbar.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_EDITOR_TOOLBAR, enabled).apply()
    }

    fun setShowPromptPanel(enabled: Boolean) {
        _showPromptPanel.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_PROMPT_PANEL, enabled).apply()
    }

    fun setAutoSaveDelayMs(delay: Long) {
        _autoSaveDelayMs.value = delay
        prefs.edit().putLong(KEY_AUTO_SAVE_DELAY, delay).apply()
    }

    fun setAutoCheckUpdate(enabled: Boolean) {
        _autoCheckUpdate.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATE, enabled).apply()
    }

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    companion object {
        private const val PREF_NAME = "diary_app_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_SHOW_EDITOR_TOOLBAR = "show_editor_toolbar"
        private const val KEY_SHOW_PROMPT_PANEL = "show_prompt_panel"
        private const val KEY_AUTO_SAVE_DELAY = "auto_save_delay_ms"
        private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update"

        @Volatile
        private var instance: AppSettings? = null

        fun get(context: Context): AppSettings {
            return instance ?: synchronized(this) {
                instance ?: AppSettings(context).also { instance = it }
            }
        }
    }
}
