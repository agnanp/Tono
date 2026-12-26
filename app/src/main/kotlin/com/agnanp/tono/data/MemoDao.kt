package com.agnanp.tono.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoDao {

  @Query("SELECT * FROM memos ORDER BY expectedScore DESC, createdAt DESC")
  fun observeAllByUrgency(): Flow<List<MemoEntity>>

  @Query("SELECT * FROM memos ORDER BY createdAt DESC")
  fun observeAllByNewest(): Flow<List<MemoEntity>>

  @Query("SELECT * FROM memos WHERE id = :id")
  suspend fun getById(id: Long): MemoEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: MemoEntity): Long

  @Query(
    """
    UPDATE memos
    SET category = :categoryKey,
        userOverridden = 1,
        needsReview = 0
    WHERE id = :memoId
    """,
  )
  suspend fun overrideCategory(memoId: Long, categoryKey: String)

  @Query(
    """
    UPDATE memos
    SET needsReview = 0
    WHERE id = :memoId
    """,
  )
  suspend fun confirmCategory(memoId: Long)

  @Query("UPDATE memos SET isCompleted = :completed WHERE id = :memoId")
  suspend fun setCompleted(memoId: Long, completed: Boolean)

  @Query("UPDATE memos SET title = :title WHERE id = :memoId")
  suspend fun updateTitle(memoId: Long, title: String)

  @Query("DELETE FROM memos WHERE id = :memoId")
  suspend fun deleteById(memoId: Long)

  @Query("DELETE FROM memos")
  suspend fun deleteAll()
}
