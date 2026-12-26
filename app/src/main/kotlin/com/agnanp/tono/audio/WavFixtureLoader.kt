package com.agnanp.tono.audio

import android.content.Context
import java.io.File

data class AudioFixtureSpec(
  val id: String,
  val assetPath: String,
  val displayTitle: String,
  val scenarioSummary: String,
)

/**
 * Loads bundled 16 kHz mono .wav fixture clips in debug/test builds, allowing QA and
 * apksim.dev instrumented tests to inject audio directly into the triage pipeline without
 * live microphone hardware.
 */
class WavFixtureLoader(private val context: Context) {

  val availableFixtures: List<AudioFixtureSpec> = listOf(
    AudioFixtureSpec(
      id = "issue_urgent",
      assetPath = "fixtures/fixture_issue_urgent_deadline.wav",
      displayTitle = "Checkout API outage before 5 PM",
      scenarioSummary = "High-urgency Issue Alert with explicit deadline",
    ),
    AudioFixtureSpec(
      id = "action_item",
      assetPath = "fixtures/fixture_action_item_deliverable.wav",
      displayTitle = "Send Q4 roadmap slides to Maya",
      scenarioSummary = "Focused Action Item work deliverable",
    ),
    AudioFixtureSpec(
      id = "reminder",
      assetPath = "fixtures/fixture_reminder_appointment.wav",
      displayTitle = "Renew car insurance on Friday",
      scenarioSummary = "Time-sensitive Reminder with due date",
    ),
    AudioFixtureSpec(
      id = "idea_calm",
      assetPath = "fixtures/fixture_idea_calm_reflection.wav",
      displayTitle = "Offline voice journal clustering idea",
      scenarioSummary = "Calm, low-urgency Idea Note reflection",
    ),
    AudioFixtureSpec(
      id = "ambiguous_review",
      assetPath = "fixtures/fixture_ambiguous_needs_review.wav",
      displayTitle = "Mumbled note in noisy cafe",
      scenarioSummary = "Low-confidence (< 0.50) clip triggering Needs Review pill",
    ),
  )

  fun loadFixture(spec: AudioFixtureSpec, targetWavFile: File): DecodedWav {
    targetWavFile.parentFile?.mkdirs()
    val decoded = context.assets.open(spec.assetPath).use { stream ->
      val bytes = stream.readBytes()
      targetWavFile.writeBytes(bytes)
      WavFileWriter.readWavStream(bytes.inputStream())
    }
    return decoded
  }

  fun hasBundledFixtures(): Boolean {
    return try {
      val list = context.assets.list("fixtures")
      !list.isNullOrEmpty()
    } catch (_: Throwable) {
      false
    }
  }
}
