package com.agnanp.tono.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [MemoEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class TonoDatabase : RoomDatabase() {
  abstract fun memoDao(): MemoDao

  companion object {
    const val DB_NAME = "tono_memos.db"

    fun create(context: Context): TonoDatabase =
      Room.databaseBuilder(context.applicationContext, TonoDatabase::class.java, DB_NAME)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    fun createInMemory(context: Context): TonoDatabase =
      Room.inMemoryDatabaseBuilder(context.applicationContext, TonoDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }
}
