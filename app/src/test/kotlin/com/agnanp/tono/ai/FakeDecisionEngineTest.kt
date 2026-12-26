package com.agnanp.tono.ai

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class FakeDecisionEngineTest {

  @Test
  fun deterministicClassificationAcrossFixtures() = runTest {
    val engine = FakeDecisionEngine(simulatedLatencyMs = 0L)
    engine.initialize("simulator://fake", HardwareDelegate.CPU)

    val urgentTone = FloatArray(16_000) { i -> 0.7f * sin(i * 0.09).toFloat() }
    val issueResult = engine.evaluateAudio(urgentTone, hintKey = "issue_urgent").getOrThrow()
    assertEquals(MemoCategory.ISSUE_ALERT, issueResult.category)
    assertTrue(issueResult.expectedScore >= 2.5f)
    assertTrue(issueResult.hasDeadline)
    assertFalse(issueResult.needsReview)

    val quietAmbiguous = FloatArray(16_000) { i -> 0.08f * sin(i * 0.04).toFloat() }
    val ambiguousResult = engine.evaluateAudio(quietAmbiguous, hintKey = "ambiguous_review").getOrThrow()
    assertTrue("Ambiguous clip must trigger Needs Review", ambiguousResult.needsReview)
    assertTrue(ambiguousResult.confidence < TriageResult.REVIEW_CONFIDENCE_THRESHOLD)

    val calmIdea = FloatArray(16_000) { i -> 0.16f * sin(i * 0.03).toFloat() }
    val ideaResult = engine.evaluateAudio(calmIdea, hintKey = "idea_calm").getOrThrow()
    assertEquals(MemoCategory.IDEA_NOTE, ideaResult.category)
    assertTrue(ideaResult.expectedScore < 1.0f)
    assertFalse(ideaResult.hasDeadline)
  }
}
