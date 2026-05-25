package com.slowpack.diary.feature.diary.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 💡 日记实体数据模型
 * 包含 ID、标题、文字正文、音频文件沙盒路径、图片文件沙盒路径列表及创建时间戳
 */
data class DiaryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val audioPath: String? = null,
    val imagePaths: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * 将实体转换为 JSONObject 方便持久化写入文件
     */
    fun toJsonObject(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        json.put("title", title)
        json.put("content", content)
        json.put("audioPath", audioPath ?: JSONObject.NULL)
        
        val imagesArray = JSONArray()
        imagePaths.forEach { imagesArray.put(it) }
        json.put("imagePaths", imagesArray)
        
        json.put("createdAt", createdAt)
        return json
    }

    companion object {
        /**
         * 从 JSONObject 反序列化为实体对象
         */
        fun fromJsonObject(json: JSONObject): DiaryEntry {
            val id = json.getString("id")
            val title = json.getString("title")
            val content = json.getString("content")
            val audioPath = if (json.isNull("audioPath")) null else json.getString("audioPath")
            
            val imagePaths = mutableListOf<String>()
            val imagesArray = json.optJSONArray("imagePaths")
            if (imagesArray != null) {
                for (i in 0 until imagesArray.length()) {
                    imagePaths.add(imagesArray.getString(i))
                }
            }
            val createdAt = json.getLong("createdAt")
            
            return DiaryEntry(id, title, content, audioPath, imagePaths, createdAt)
        }
    }
}
