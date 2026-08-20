package com.starpet.core.database

import android.content.Context
import androidx.room.Room

/**
 * 数据库单例持有者。
 *
 * 提供 [closeAndReset] 以便"恢复备份"后安全重建连接。
 */
object AppDatabaseProvider {

    @Volatile
    private var instance: AppDatabase? = null

    /** 获取（懒加载）数据库实例 */
    fun get(context: Context): AppDatabase {
        return instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "starpet.db",
            )
                // 本地单宠应用 + JSON 备份机制，破坏性迁移兜底
                .fallbackToDestructiveMigration()
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                )
                .build()
                .also { instance = it }
        }
    }

    /** 关闭并清空实例（备份恢复后调用，下次访问自动重建） */
    fun closeAndReset() {
        synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}
