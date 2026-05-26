package com.slowpack.diary

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.slowpack.diary.core.crash.GlobalExceptionHandler
import com.slowpack.diary.core.theme.AppTheme
import com.slowpack.diary.feature.diary.data.DiaryRepositoryImpl
import com.slowpack.diary.feature.diary.ui.DiaryEditScreen
import com.slowpack.diary.feature.diary.ui.DiaryListScreen
import com.slowpack.diary.feature.diary.ui.DiaryViewModel

/**
 * 💡 应用程序主入口 MainActivity
 * 1. 承载日记 App 的全生命周期状态控制与视图加载。
 * 2. 注入全局崩溃拦截，拦截所有未捕获异常并引导至 CrashActivity 展示堆栈。
 * 3. 采用响应式内存状态路由，极简流畅地在日记列表屏与编辑详情屏间进行瞬间流转。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 💡 注册全局崩溃拦截器，防范偶发性闪退，保障 App 在各种极限多媒体录制情况下绝对稳定
        GlobalExceptionHandler.register(this)

        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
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

                    // 💡 首次载入界面时，全自动异步加载今日日记（已存在则继续编辑，未存在则新建聚焦）
                    LaunchedEffect(Unit) {
                        diaryViewModel.loadOrCreateTodayDiary()
                    }

                    // 💡 极简高可靠的状态机单页路由控制，默认加载"edit"极简编辑屏
                    var currentScreen by remember { mutableStateOf("edit") }

                    if (currentScreen == "list") {
                        DiaryListScreen(
                            viewModel = diaryViewModel,
                            onNavigateToEdit = {
                                currentScreen = "edit"
                            }
                        )
                    } else if (currentScreen == "edit") {
                        DiaryEditScreen(
                            viewModel = diaryViewModel,
                            onNavigateBack = {
                                currentScreen = "list"
                            }
                        )
                    }
                }
            }
        }
    }
}
