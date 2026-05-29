package com.slowpack.diary.feature.diary.data

import kotlinx.coroutines.flow.Flow

/**
 * 💡 日记数据仓库接口
 * 采用 SOLID 单一职责与依赖倒置原则，定义日记的增删改查核心规范
 */
interface DiaryRepository {
    
    /**
     * 获取全部日记的 Flow 数据流，支持反应式数据订阅
     */
    fun getAllDiaries(): Flow<List<DiaryEntry>>
    
    /**
     * 根据日记唯一 ID 获取单条日记
     */
    suspend fun getDiaryById(id: String): DiaryEntry?
    
    /**
     * 保存或更新日记
     */
    suspend fun saveDiary(diary: DiaryEntry)
    
    /**
     * 根据 ID 删除单条日记，并联动清除其沙盒中的多媒体文件（图片及音频）
     */
    suspend fun deleteDiary(id: String)

    /**
     * 一键清空全部日记及其多媒体附件
     */
    suspend fun deleteAll()
}
