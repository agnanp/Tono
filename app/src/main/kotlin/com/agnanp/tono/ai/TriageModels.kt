package com.agnanp.tono.ai

import kotlinx.serialization.Serializable

/**
 * Primary voice memo classification categories matching [TriageSchema.SCHEMA_JSON].
 */
@Serializable
enum class MemoCategory(
  val schemaKey: String,
  val displayName: String,
  val shortDescription: String,
) {
  ACTION_ITEM(
    schemaKey = "action_item",
    displayName = "Action Item",
    shortDescription = "Task to do, errand, follow-up, or work deliverable.",
  ),
  REMINDER(
    schemaKey = "reminder",
    displayName = "Reminder",
    shortDescription = "Date, appointment, bill, or time-sensitive reminder.",
  ),
  IDEA_NOTE(
    schemaKey = "idea_note",
    displayName = "Idea Note",
    shortDescription = "Brainstorming, creative thought, or general reflection.",
  ),
  ISSUE_ALERT(
    schemaKey = "issue_alert",
    displayName = "Issue Alert",
    shortDescription = "Problem report, complaint, or urgent blocker.",
  );

  companion object {
    fun fromKey(key: String?): MemoCategory {
      val normalized = key?.trim()?.lowercase() ?: return IDEA_NOTE
      return entries.firstOrNull { it.schemaKey == normalized || it.name.lowercase() == normalized }
        ?: IDEA_NOTE
    }
  }
}

enum class UrgencyBand(
  val rubricIndex: Int,
  val label: String,
  val description: String,
) {
  CALM(0, "Calm", "Calm, casual, or low-priority reflection."),
  FOCUSED(1, "Focused", "Focused and routine, normal conversational tone."),
  CONCERNED(2, "Concerned", "Concerned, rushed, or time-sensitive."),
  URGENT(3, "Urgent", "Stressed, frustrated, or immediately urgent.");

  companion object {
    fun fromExpectedScore(score: Float): UrgencyBand = when {
      score < 0.75f -> CALM
      score < 1.50f -> FOCUSED
      score < 2.25f -> CONCERNED
      else -> URGENT
    }
  }
}

enum class HardwareDelegate(val label: String) {
  CPU("CPU"),
  GPU("GPU"),
}

sealed interface DecisionEngineState {
  data object Uninitialized : DecisionEngineState
  data object Loading : DecisionEngineState
  data class Ready(
    val engineName: String,
    val delegate: HardwareDelegate,
    val prewarmMs: Long,
    val isSimulated: Boolean,
  ) : DecisionEngineState

  data class Error(val message: String) : DecisionEngineState
}

/**
 * Structured single-pass output of the multi-question triage schema.
 */
data class TriageResult(
  val category: MemoCategory,
  val categoryProbabilities: Map<MemoCategory, Float>,
  val expectedScore: Float,
  val urgencyProbabilities: List<Float>,
  val hasDeadline: Boolean,
  val deadlineProbability: Float,
  val categoryConfidence: Float,
  val deadlineConfidence: Float,
  val confidence: Float,
  val needsReview: Boolean,
  val inferenceLatencyMs: Long,
  val chunkCount: Int = 1,
  val engineName: String = "MediaPipe DecisionMaker",
) {
  companion object {
    const val REVIEW_CONFIDENCE_THRESHOLD: Float = 0.50f
    const val DEADLINE_THRESHOLD: Float = 0.55f
  }
}
