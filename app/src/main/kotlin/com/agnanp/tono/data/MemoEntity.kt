package com.agnanp.tono.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence model for a triaged voice memo.
 * Persists audio path, duration, category, serialized probability distribution, continuous
 * urgency/tone expected score (0.0-3.0), deadline flag, confidence metrics, review/override
 * state, completion status, and creation timestamp.
 */
@Entity(tableName = "memos")
data class MemoEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  val title: String,
  val audioFilePath: String,
  val durationMs: Long,
  val category: String,
  val probabilitiesJson: String,
  val expectedScore: Float,
  val urgencyProbabilitiesJson: String,
  val hasDeadline: Boolean,
  val deadlineProbability: Float,
  val confidence: Float,
  val needsReview: Boolean,
  val userOverridden: Boolean,
  val isCompleted: Boolean,
  val createdAt: Long,
  val inferenceLatencyMs: Long,
  val chunkCount: Int,
  val engineName: String,
  val sourceType: String,
)
