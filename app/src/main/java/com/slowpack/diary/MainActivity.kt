package com.slowpack.diary

import android.app.Application
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.slowpack.diary.core.crash.GlobalExceptionHandler
import com.slowpack.diary.core.settings.AppSettings
import com.slowpack.diary.core.theme.AppTheme
import com.slowpack.diary.core.updater.DownloadState
import com.slowpack.diary.core.updater.UpdateInfo
import com.slowpack.diary.core.updater.UpdateManager
import com.slowpack.diary.feature.diary.data.DiaryEntry
import com.slowpack.diary.feature.diary.data.DiaryRepositoryImpl
import com.slowpack.diary.feature.diary.ui.DiaryEditScreen
import com.slowpack.diary.feature.diary.ui.DiaryListScreen
import com.slowpack.diary.feature.diary.ui.DiaryViewModel
import com.slowpack.diary.feature.diary.utils.DiaryExporter
import com.slowpack.diary.feature.settings.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 💡 应用程序主入口 MainActivity
 * 1. 托管日记 App 的全生命周期状态控制与视图加载。
 * 2. 注入全局崩溃拦截，拦截所有未捕获异常并引导至 CrashActivity 展示堆栈。
 * 3. 采用响应式内存状态路由，极简流畅地在日记列表屏与编辑详情屏间进行瞬间流转。
 * 4. 🎛 完美召回升级系统：启动时后台自检更新，自动弹出高质感 M3 升级确认框与后台下载浮层。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 💡 注册全局崩溃拦截器，防范偶发性闪退，保障 App 在各种极限多媒体录制情况下绝对稳定
        GlobalExceptionHandler.register(this)

        setContent {
            val appSettings = remember { AppSettings.get(applicationContext) }
            val themeMode by appSettings.themeMode.collectAsState()
            val dynamicColor by appSettings.dynamicColor.collectAsState()
            val autoCheckUpdate by appSettings.autoCheckUpdate.collectAsState()

            AppTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val coroutineScope = rememberCoroutineScope()

                    // 💡 在本地安全初始化 JSON 物理读写存储实现
                    val repository = remember { DiaryRepositoryImpl(applicationContext) }

                    // 💡 利用 Factory 工厂设计模式注入 Repository 依赖，创建生命周期安全的 ViewModel
                    val diaryViewModel: DiaryViewModel = viewModel(
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return DiaryViewModel(application, repository) as T
                            }
                        }
                    )

                    // 💡 极简高可靠的状态机单页路由控制
                    var currentScreen by remember { mutableStateOf("list") }

                    // 💡 自动更新相关状态
                    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
                    var downloadState by remember { mutableStateOf<DownloadState>(DownloadState.Idle) }

                    // 💡 进入页面时后台默默检查更新（受配置开关控制）
                    LaunchedEffect(autoCheckUpdate) {
                        if (autoCheckUpdate) {
                            updateInfo = UpdateManager.checkForUpdate(context)
                        }
                    }

                    // 📤 待导出条目缓存 + SAF 启动器（导出为 ZIP 压缩包）
                    var pendingExport by remember { mutableStateOf<List<DiaryEntry>>(emptyList()) }
                    val exportLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.CreateDocument("application/zip")
                    ) { uri ->
                        val target = pendingExport
                        pendingExport = emptyList()
                        if (uri != null && target.isNotEmpty()) {
                            coroutineScope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    DiaryExporter.exportBatchAsZip(context, target, uri)
                                }
                                Toast.makeText(
                                    context,
                                    if (ok) "📦 已导出 ${target.size} 篇日记" else "❌ 导出失败，请重试",
                                    Toast.LENGTH_SHORT
                                ).show()
                                diaryViewModel.exitSelectionMode()
                            }
                        }
                    }

                    // 💡 渲染业务屏幕
                    when (currentScreen) {
                        "list" -> DiaryListScreen(
                            viewModel = diaryViewModel,
                            onNavigateToEdit = { currentScreen = "edit" },
                            onNavigateToSettings = { currentScreen = "settings" },
                            onRequestExport = { list ->
                                pendingExport = list
                                exportLauncher.launch(DiaryExporter.suggestBatchFileName())
                            }
                        )
                        "edit" -> DiaryEditScreen(
                            viewModel = diaryViewModel,
                            onNavigateBack = { currentScreen = "list" }
                        )
                        "settings" -> SettingsScreen(
                            viewModel = diaryViewModel,
                            onNavigateBack = { currentScreen = "list" }
                        )
                    }

                    // 💡 发现新版本时的优雅 M3 对话框
                    updateInfo?.let { info ->
                        AlertDialog(
                            onDismissRequest = { updateInfo = null },
                            icon = { Icon(Icons.Default.SystemUpdate, contentDescription = "新版本", tint = MaterialTheme.colorScheme.primary) },
                            title = { Text("发现新版本 v${info.version}", fontWeight = FontWeight.Bold) },
                            text = { 
                                Column {
                                    Text("检查到有可用的升级版本，建议立即更新以获得更佳的产品体验：", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("更新日志:\n${info.body.ifBlank { "优化整体多媒体录音与性能稳定性。" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val targetInfo = updateInfo
                                        updateInfo = null // 自动关闭弹窗
                                        if (targetInfo != null) {
                                            coroutineScope.launch {
                                                UpdateManager.downloadAndInstall(
                                                    context = context,
                                                    downloadUrl = targetInfo.downloadUrl,
                                                    version = targetInfo.version,
                                                    onStateChange = { state ->
                                                        downloadState = state
                                                    }
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Text("立即升级", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { updateInfo = null }) {
                                    Text("稍后")
                                }
                            }
                        )
                    }

                    // 💡 高颜值后台下载进度磨砂遮罩覆盖层
                    if (downloadState is DownloadState.Downloading || downloadState is DownloadState.Installing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.75f))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = "下载中",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    
                                    when (val state = downloadState) {
                                        is DownloadState.Downloading -> {
                                            Text("正在为您下载最新版本...", fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(16.dp))
                                            
                                            val progressFloat = if (state.progress >= 0) state.progress / 100f else 0f
                                            LinearProgressIndicator(
                                                progress = progressFloat,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(MaterialTheme.shapes.extraSmall)
                                            )
                                            
                                            Spacer(modifier = Modifier.height(12.dp))
                                            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("已下载: ${state.progress}%", style = MaterialTheme.typography.labelSmall)
                                                if (state.totalBytes > 0) {
                                                    val downloadedMB = String.format("%.2f", state.downloadedBytes / (1024f * 1024f))
                                                    val totalMB = String.format("%.2f", state.totalBytes / (1024f * 1024f))
                                                    Text("$downloadedMB MB / $totalMB MB", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                                }
                                            }
                                        }
                                        is DownloadState.Installing -> {
                                            Text("下载成功！准备调起包管理器...", fontWeight = FontWeight.Bold)
                                            Spacer(modifier = Modifier.height(16.dp))
                                            CircularProgressIndicator(modifier = Modifier.size(36.dp))
                                        }
                                        else -> {}
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
