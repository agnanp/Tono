package com.agnanp.tono.ai

/**
 * Multi-Question Triage Schema in TypeSafe Jev JSON format evaluated in a single forward pass
 * by MediaPipe DecisionMaker + EmbeddingGemma 2 (740M).
 *
 * Calibration parameters:
 * - temperature = 0.0 (auto-calibrated ~0.045 for EmbeddingGemma)
 * - normalize_prior = true on choice questions so generic categories do not dominate borderline clips
 */
object TriageSchema {

  const val KEY_MEMO_CATEGORY = "memo_category"
  const val KEY_URGENCY_TONE = "urgency_tone"
  const val KEY_HAS_DEADLINE = "has_deadline"

  val SCHEMA_JSON: String = """
    {
      "questions": {
        "memo_category": {
          "type": "choice",
          "instructions": "Classify the primary purpose of this voice memo.",
          "normalize_prior": true,
          "temperature": 0.0,
          "criteria": {
            "action_item": "Task to do, errand, follow-up, or work deliverable.",
            "reminder": "Date, appointment, bill, or time-sensitive reminder.",
            "idea_note": "Brainstorming, creative thought, or general reflection.",
            "issue_alert": "Problem report, complaint, or urgent blocker."
          }
        },
        "urgency_tone": {
          "type": "score",
          "instructions": "Rate the speaker's urgency and emotional intensity.",
          "temperature": 0.0,
          "rubric": [
            "Calm, casual, or low-priority reflection.",
            "Focused and routine, normal conversational tone.",
            "Concerned, rushed, or time-sensitive.",
            "Stressed, frustrated, or immediately urgent."
          ]
        },
        "has_deadline": {
          "type": "noul",
          "condition": "The speaker mentions a specific deadline, meeting time, or urgent due date.",
          "threshold": 0.55,
          "temperature": 0.0
        }
      }
    }
  """.trimIndent()
}
