package com.starpet.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 宠物数据访问对象。
 *
 * 当前 MVP 为单宠设计：始终操作"第一只"宠物；
 * 查询以 Flow 暴露，UI 层可响应式刷新。
 */
@Dao
interface PetDao {

    /** 观察当前宠物（不存在时为 null） */
    @Query("SELECT * FROM pets ORDER BY id ASC LIMIT 1")
    fun observePet(): Flow<PetEntity?>

    /** 一次性获取当前宠物 */
    @Query("SELECT * FROM pets ORDER BY id ASC LIMIT 1")
    suspend fun getPet(): PetEntity?

    /** 插入新宠物，返回主键 */
    @Insert
    suspend fun insert(pet: PetEntity): Long

    /** 更新宠物 */
    @Update
    suspend fun update(pet: PetEntity)

    /** 清空全部宠物（重新孵化） */
    @Query("DELETE FROM pets")
    suspend fun deleteAll()

    /** 宠物数量 */
    @Query("SELECT COUNT(*) FROM pets")
    suspend fun count(): Int
}
