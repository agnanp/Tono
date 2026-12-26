package com.agnanp.tono.audio

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Decoded 16 kHz mono PCM waveform with metadata.
 */
data class DecodedWav(
  val samples: FloatArray,
  val sampleRateHz: Int,
  val durationMs: Long,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is DecodedWav) return false
    return sampleRateHz == other.sampleRateHz &&
      durationMs == other.durationMs &&
      samples.contentEquals(other.samples)
  }

  override fun hashCode(): Int {
    var result = samples.contentHashCode()
    result = 31 * result + sampleRateHz
    result = 31 * result + durationMs.hashCode()
    return result
  }
}

/**
 * Persists and decodes standard RIFF/WAVE 16-bit signed PCM mono audio at 16 kHz.
 */
object WavFileWriter {

  private const val WAV_HEADER_SIZE = 44

  /**
   * Converts 16-bit signed PCM samples to normalized [-1.0, 1.0] floats for MediaPipe DecisionContext.
   */
  fun pcm16ToNormalizedFloats(pcm16: ShortArray, count: Int = pcm16.size): FloatArray {
    val result = FloatArray(count)
    for (i in 0 until count) {
      result[i] = (pcm16[i].toFloat() / 32768f).coerceIn(-1f, 1f)
    }
    return result
  }

  /**
   * Converts normalized [-1.0, 1.0] floats back to 16-bit signed PCM samples.
   */
  fun normalizedFloatsToPcm16(floats: FloatArray): ShortArray {
    val result = ShortArray(floats.size)
    for (i in floats.indices) {
      val clamped = floats[i].coerceIn(-1f, 1f)
      val scaled = (clamped * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
      result[i] = scaled.toShort()
    }
    return result
  }

  fun writeFloatSamples(
    file: File,
    samples: FloatArray,
    sampleRateHz: Int = AudioConfig.SAMPLE_RATE_HZ,
  ): File {
    val pcm16 = normalizedFloatsToPcm16(samples)
    return writePcm16(file, pcm16, sampleRateHz)
  }

  fun writePcm16(
    file: File,
    pcm16: ShortArray,
    sampleRateHz: Int = AudioConfig.SAMPLE_RATE_HZ,
  ): File {
    file.parentFile?.mkdirs()
    val dataByteCount = pcm16.size * 2
    val header = buildWavHeader(
      dataByteCount = dataByteCount,
      sampleRateHz = sampleRateHz,
      channels = AudioConfig.CHANNEL_COUNT,
      bitsPerSample = AudioConfig.BITS_PER_SAMPLE,
    )

    BufferedOutputStream(FileOutputStream(file)).use { out ->
      out.write(header)
      val buffer = ByteBuffer.allocate(minOf(dataByteCount, 16_384).coerceAtLeast(2))
        .order(ByteOrder.LITTLE_ENDIAN)
      var index = 0
      while (index < pcm16.size) {
        buffer.clear()
        val maxShorts = buffer.capacity() / 2
        val chunk = minOf(maxShorts, pcm16.size - index)
        for (j in 0 until chunk) {
          buffer.putShort(pcm16[index + j])
        }
        out.write(buffer.array(), 0, chunk * 2)
        index += chunk
      }
      out.flush()
    }
    return file
  }

  fun readWavFile(file: File): DecodedWav {
    FileInputStream(file).use { fis ->
      return readWavStream(BufferedInputStream(fis))
    }
  }

  fun readWavStream(inputStream: InputStream): DecodedWav {
    val bytes = inputStream.readBytes()
    require(bytes.size >= WAV_HEADER_SIZE) { "WAV stream too short (${bytes.size} bytes)" }

    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val riff = ByteArray(4).also { bb.get(it) }.decodeToString()
    require(riff == "RIFF") { "Invalid WAV RIFF header: $riff" }
    bb.int // chunk size
    val wave = ByteArray(4).also { bb.get(it) }.decodeToString()
    require(wave == "WAVE") { "Invalid WAV WAVE header: $wave" }

    var sampleRate = AudioConfig.SAMPLE_RATE_HZ
    var channels = AudioConfig.CHANNEL_COUNT
    var bitsPerSample = AudioConfig.BITS_PER_SAMPLE
    var pcmDataOffset = -1
    var pcmDataSize = 0

    while (bb.remaining() >= 8) {
      val chunkId = ByteArray(4).also { bb.get(it) }.decodeToString()
      val chunkSize = bb.int.coerceAtLeast(0)
      if (chunkId == "fmt " && chunkSize >= 16 && bb.remaining() >= chunkSize) {
        val fmtStart = bb.position()
        bb.short // audioFormat (1 = PCM)
        channels = bb.short.toInt().coerceAtLeast(1)
        sampleRate = bb.int.coerceAtLeast(8_000)
        bb.int // byteRate
        bb.short // blockAlign
        bitsPerSample = bb.short.toInt().coerceAtLeast(8)
        bb.position(fmtStart + chunkSize)
      } else if (chunkId == "data") {
        pcmDataOffset = bb.position()
        pcmDataSize = minOf(chunkSize, bb.remaining())
        break
      } else {
        val skip = minOf(chunkSize, bb.remaining())
        bb.position(bb.position() + skip)
      }
    }

    require(pcmDataOffset >= 0 && pcmDataSize > 0) { "WAV stream missing PCM data chunk" }
    require(bitsPerSample == 16) { "Unsupported WAV bit depth: $bitsPerSample (expected 16-bit PCM)" }

    val frameCount = pcmDataSize / (2 * channels)
    val samples = FloatArray(frameCount)
    val dataBuf = ByteBuffer.wrap(bytes, pcmDataOffset, pcmDataSize).order(ByteOrder.LITTLE_ENDIAN)

    for (frame in 0 until frameCount) {
      if (channels == 1) {
        samples[frame] = (dataBuf.short.toFloat() / 32768f).coerceIn(-1f, 1f)
      } else {
        var sum = 0f
        for (ch in 0 until channels) {
          sum += dataBuf.short.toFloat() / 32768f
        }
        samples[frame] = (sum / channels).coerceIn(-1f, 1f)
      }
    }

    val durationMs = ((frameCount.toLong() * 1000L) / sampleRate.toLong()).coerceAtLeast(1L)
    return DecodedWav(
      samples = samples,
      sampleRateHz = sampleRate,
      durationMs = durationMs,
    )
  }

  private fun buildWavHeader(
    dataByteCount: Int,
    sampleRateHz: Int,
    channels: Int,
    bitsPerSample: Int,
  ): ByteArray {
    val byteRate = sampleRateHz * channels * bitsPerSample / 8
    val blockAlign = (channels * bitsPerSample / 8).toShort()
    val totalDataLen = dataByteCount + 36

    return ByteBuffer.allocate(WAV_HEADER_SIZE)
      .order(ByteOrder.LITTLE_ENDIAN)
      .put("RIFF".toByteArray(Charsets.US_ASCII))
      .putInt(totalDataLen)
      .put("WAVE".toByteArray(Charsets.US_ASCII))
      .put("fmt ".toByteArray(Charsets.US_ASCII))
      .putInt(16) // PCM fmt chunk size
      .putShort(1) // AudioFormat = PCM
      .putShort(channels.toShort())
      .putInt(sampleRateHz)
      .putInt(byteRate)
      .putShort(blockAlign)
      .putShort(bitsPerSample.toShort())
      .put("data".toByteArray(Charsets.US_ASCII))
      .putInt(dataByteCount)
      .array()
  }
}
