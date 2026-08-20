package com.starpet.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 自定义台词数据访问对象。
 */
@Dao
interface CustomPhraseDao {

    /** 观察全部自定义台词 */
    @Query("SELECT * FROM custom_phrases ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomPhraseEntity>>

    /** 一次性获取全部（语言加载时合并用） */
    @Query("SELECT * FROM custom_phrases")
    suspend fun getAll(): List<CustomPhraseEntity>

    /** 新增 */
    @Insert
    suspend fun insert(phrase: CustomPhraseEntity): Long

    /** 删除 */
    @Delete
    suspend fun delete(phrase: CustomPhraseEntity)

    /** 清空 */
    @Query("DELETE FROM custom_phrases")
    suspend fun clear()
}
