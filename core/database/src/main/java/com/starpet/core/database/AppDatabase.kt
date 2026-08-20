package com.starpet.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 星伴本地数据库（Room）。
 *
 * 全部数据保存在本地 SQLite，无任何网络访问。
 * 版本 4：v2 角色 / v3 形态 / v4 自定义台词表。
 */
@Database(
    entities = [PetEntity::class, CustomPhraseEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun petDao(): PetDao

    abstract fun customPhraseDao(): CustomPhraseDao

    companion object {

        /** v1 → v2：新增 character 列（默认 boy） */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pets ADD COLUMN character TEXT NOT NULL DEFAULT 'boy'")
            }
        }

        /** v2 → v3：新增 form 列（默认 form1） */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pets ADD COLUMN form TEXT NOT NULL DEFAULT 'form1'")
            }
        }

        /** v3 → v4：新增自定义台词表 */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS custom_phrases (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "event TEXT NOT NULL, " +
                        "phraseText TEXT NOT NULL, " +
                        "weight INTEGER NOT NULL DEFAULT 1, " +
                        "minLevel INTEGER NOT NULL DEFAULT 1, " +
                        "tagsJson TEXT NOT NULL DEFAULT '{}', " +
                        "createdAt INTEGER NOT NULL)",
                )
            }
        }
    }
}
