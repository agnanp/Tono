package com.agnanp.tono.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DecisionJsonParserTest {

  @Test
  fun parseSnakeCaseJevResponse() {
    val raw = """
      {
        "results": {
          "memo_category": {
            "selected_key": "issue_alert",
            "probabilities": {
              "action_item": 0.08,
              "reminder": 0.04,
              "idea_note": 0.03,
              "issue_alert": 0.85
            },
            "confidence": 0.84
          },
          "urgency_tone": {
            "expected_score": 2.68,
            "probabilities": [0.02, 0.08, 0.20, 0.70],
            "confidence": 0.78
          },
          "has_deadline": {
            "value": true,
            "probability_true": 0.91,
            "confidence": 0.82
          }
        }
      }
    """.trimIndent()

    val result = DecisionJsonParser.parseEvaluateJson(raw, inferenceLatencyMs = 310L)

    assertEquals(MemoCategory.ISSUE_ALERT, result.category)
    assertEquals(0.85f, result.categoryProbabilities[MemoCategory.ISSUE_ALERT]!!, 0.01f)
    assertEquals(2.68f, result.expectedScore, 0.01f)
    assertTrue(result.hasDeadline)
    assertEquals(0.91f, result.deadlineProbability, 0.01f)
    assertFalse(result.needsReview)
    assertEquals(310L, result.inferenceLatencyMs)
  }

  @Test
  fun parseProto3CamelCaseArrayResultsAndLowConfidenceNeedsReview() {
    val raw = """
      {
        "results": [
          {
            "id": "memo_category",
            "choiceResult": {
              "selectedKey": "action_item",
              "probabilities": {
                "action_item": 0.42,
                "reminder": 0.37,
                "idea_note": 0.14,
                "issue_alert": 0.07
              },
              "confidence": 0.35
            }
          },
          {
            "id": "urgency_tone",
            "scoreResult": {
              "expectedScore": 1.45,
              "probabilities": [0.15, 0.35, 0.35, 0.15]
            }
          },
          {
            "id": "has_deadline",
            "booleanResult": {
              "isSatisfied": false,
              "probabilityTrue": 0.48,
              "confidence": 0.44
            }
          }
        ]
      }
    """.trimIndent()

    val result = DecisionJsonParser.parseEvaluateJson(raw, inferenceLatencyMs = 280L)

    assertEquals(MemoCategory.ACTION_ITEM, result.category)
    assertTrue("Confidence < 0.50 must set needsReview", result.needsReview)
    assertEquals(0.35f, result.confidence, 0.01f)
    assertFalse(result.hasDeadline)
  }

  @Test
  fun aggregateChunkResultsBiasesUrgencyTowardPeakAndPreservesDeadline() {
    val calmChunk = TriageResult(
      category = MemoCategory.IDEA_NOTE,
      categoryProbabilities = mapOf(
        MemoCategory.IDEA_NOTE to 0.50f,
        MemoCategory.ISSUE_ALERT to 0.30f,
        MemoCategory.ACTION_ITEM to 0.10f,
        MemoCategory.REMINDER to 0.10f,
      ),
      expectedScore = 0.50f,
      urgencyProbabilities = listOf(0.6f, 0.3f, 0.1f, 0.0f),
      hasDeadline = false,
      deadlineProbability = 0.12f,
      categoryConfidence = 0.72f,
      deadlineConfidence = 0.76f,
      confidence = 0.72f,
      needsReview = false,
      inferenceLatencyMs = 200L,
    )
    val urgentChunk = TriageResult(
      category = MemoCategory.ISSUE_ALERT,
      categoryProbabilities = mapOf(
        MemoCategory.ISSUE_ALERT to 0.80f,
        MemoCategory.IDEA_NOTE to 0.10f,
        MemoCategory.ACTION_ITEM to 0.05f,
        MemoCategory.REMINDER to 0.05f,
      ),
      expectedScore = 2.80f,
      urgencyProbabilities = listOf(0.0f, 0.05f, 0.15f, 0.80f),
      hasDeadline = true,
      deadlineProbability = 0.88f,
      categoryConfidence = 0.82f,
      deadlineConfidence = 0.76f,
      confidence = 0.76f,
      needsReview = false,
      inferenceLatencyMs = 210L,
    )

    val pooled = DecisionJsonParser.aggregateChunkResults(
      chunkResults = listOf(calmChunk, urgentChunk),
      totalLatencyMs = 410L,
    )

    assertEquals(MemoCategory.ISSUE_ALERT, pooled.category)
    assertEquals(2, pooled.chunkCount)
    assertTrue("Peak-biased urgency should exceed simple mean (1.65)", pooled.expectedScore > 2.2f)
    assertTrue(pooled.hasDeadline)
    assertEquals(410L, pooled.inferenceLatencyMs)
  }
}
