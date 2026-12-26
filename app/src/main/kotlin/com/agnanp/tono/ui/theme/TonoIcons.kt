package com.agnanp.tono.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight 24dp vector icons replacing `material-icons-extended` (~65 MB debug DEX savings).
 */
object TonoIcons {

  private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
      name = name,
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply(block).build()

  val Mic: ImageVector by lazy {
    icon("Mic") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(12f, 14f)
        curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
        verticalLineTo(5f)
        curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
        reflectiveCurveTo(9f, 3.34f, 9f, 5f)
        verticalLineToRelative(6f)
        curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
        close()
        moveTo(17f, 11f)
        curveToRelative(0f, 2.76f, -2.24f, 5f, -5f, 5f)
        reflectiveCurveToRelative(-5f, -2.24f, -5f, -5f)
        horizontalLineTo(5f)
        curveToRelative(0f, 3.53f, 2.61f, 6.43f, 6f, 6.92f)
        verticalLineTo(21f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(-3.08f)
        curveToRelative(3.39f, -0.49f, 6f, -3.39f, 6f, -6.92f)
        horizontalLineToRelative(-2f)
        close()
      }
    }
  }

  val Stop: ImageVector by lazy {
    icon("Stop") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 7f)
        horizontalLineToRelative(10f)
        verticalLineToRelative(10f)
        horizontalLineTo(7f)
        close()
      }
    }
  }

  val Pause: ImageVector by lazy {
    icon("Pause") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(6f, 5f)
        horizontalLineToRelative(4f)
        verticalLineToRelative(14f)
        horizontalLineTo(6f)
        close()
        moveTo(14f, 5f)
        horizontalLineToRelative(4f)
        verticalLineToRelative(14f)
        horizontalLineToRelative(-4f)
        close()
      }
    }
  }

  val GraphicEq: ImageVector by lazy {
    icon("GraphicEq") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 18f); horizontalLineToRelative(2f); verticalLineTo(6f); horizontalLineTo(7f); close()
        moveTo(11f, 22f); horizontalLineToRelative(2f); verticalLineTo(2f); horizontalLineToRelative(-2f); close()
        moveTo(3f, 14f); horizontalLineToRelative(2f); verticalLineToRelative(-4f); horizontalLineTo(3f); close()
        moveTo(15f, 18f); horizontalLineToRelative(2f); verticalLineTo(6f); horizontalLineToRelative(-2f); close()
        moveTo(19f, 10f); verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineToRelative(-4f); close()
      }
    }
  }

  val Download: ImageVector by lazy {
    icon("Download") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(19f, 9f); horizontalLineToRelative(-4f); verticalLineTo(3f); horizontalLineTo(9f)
        verticalLineToRelative(6f); horizontalLineTo(5f); lineToRelative(7f, 7f); lineToRelative(7f, -7f); close()
        moveTo(5f, 18f); verticalLineToRelative(2f); horizontalLineToRelative(14f); verticalLineToRelative(-2f); horizontalLineTo(5f); close()
      }
    }
  }

  val Alarm: ImageVector by lazy {
    icon("Alarm") {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 5f)
        arcTo(8f, 8f, 0f, true, true, 11.99f, 5f)
        moveTo(12f, 9f); lineTo(12f, 13f); lineTo(15f, 14.5f)
        moveTo(5f, 3f); lineTo(2.5f, 5.5f)
        moveTo(19f, 3f); lineTo(21.5f, 5.5f)
      }
    }
  }

  val Science: ImageVector by lazy {
    icon("Science") {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(9f, 3f); lineTo(15f, 3f)
        moveTo(10f, 3f); lineTo(10f, 9f); lineTo(5f, 19f)
        quadTo(4.4f, 20.5f, 6f, 20.5f); lineTo(18f, 20.5f)
        quadTo(19.6f, 20.5f, 19f, 19f); lineTo(14f, 9f); lineTo(14f, 3f)
        moveTo(7.5f, 15f); lineTo(16.5f, 15f)
      }
    }
  }

  val Tune: ImageVector by lazy {
    icon("Tune") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(3f, 17f); verticalLineToRelative(2f); horizontalLineToRelative(6f); verticalLineToRelative(-2f); horizontalLineTo(3f); close()
        moveTo(3f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(10f); verticalLineTo(5f); horizontalLineTo(3f); close()
        moveTo(13f, 21f); verticalLineToRelative(-2f); horizontalLineToRelative(8f); verticalLineToRelative(-2f); horizontalLineToRelative(-8f)
        verticalLineToRelative(-2f); horizontalLineToRelative(-2f); verticalLineToRelative(6f); horizontalLineToRelative(2f); close()
        moveTo(7f, 9f); verticalLineToRelative(2f); horizontalLineTo(3f); verticalLineToRelative(2f); horizontalLineToRelative(4f)
        verticalLineToRelative(2f); horizontalLineToRelative(2f); verticalLineTo(9f); horizontalLineTo(7f); close()
        moveTo(21f, 13f); verticalLineToRelative(-2f); horizontalLineTo(11f); verticalLineToRelative(2f); horizontalLineToRelative(10f); close()
        moveTo(15f, 9f); horizontalLineToRelative(2f); verticalLineTo(7f); horizontalLineToRelative(4f); verticalLineTo(5f)
        horizontalLineToRelative(-4f); verticalLineTo(3f); horizontalLineToRelative(-2f); verticalLineToRelative(6f); close()
      }
    }
  }

  val SwapVert: ImageVector by lazy {
    icon("SwapVert") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(16f, 17.01f); verticalLineTo(10f); horizontalLineToRelative(-2f); verticalLineToRelative(7.01f)
        horizontalLineToRelative(-3f); lineTo(15f, 21f); lineToRelative(4f, -3.99f); horizontalLineToRelative(-3f); close()
        moveTo(9f, 3f); lineTo(5f, 6.99f); horizontalLineToRelative(3f); verticalLineTo(14f); horizontalLineToRelative(2f)
        verticalLineTo(6.99f); horizontalLineToRelative(3f); lineTo(9f, 3f); close()
      }
    }
  }

  val Memory: ImageVector by lazy {
    icon("Memory") {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 17f); lineTo(7f, 17f); close()
        moveTo(10f, 10f); lineTo(14f, 10f); lineTo(14f, 14f); lineTo(10f, 14f); close()
        moveTo(9f, 4f); lineTo(9f, 7f); moveTo(15f, 4f); lineTo(15f, 7f)
        moveTo(9f, 17f); lineTo(9f, 20f); moveTo(15f, 17f); lineTo(15f, 20f)
        moveTo(4f, 9f); lineTo(7f, 9f); moveTo(4f, 15f); lineTo(7f, 15f)
        moveTo(17f, 9f); lineTo(20f, 9f); moveTo(17f, 15f); lineTo(20f, 15f)
      }
    }
  }

  val Storage: ImageVector by lazy {
    icon("Storage") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(2f, 20f); horizontalLineToRelative(20f); verticalLineToRelative(-4f); horizontalLineTo(2f); close()
        moveTo(4f, 17f); horizontalLineToRelative(2f); verticalLineToRelative(2f); horizontalLineTo(4f); close()
        moveTo(2f, 4f); verticalLineToRelative(4f); horizontalLineToRelative(20f); verticalLineTo(4f); horizontalLineTo(2f); close()
        moveTo(6f, 7f); horizontalLineTo(4f); verticalLineTo(5f); horizontalLineToRelative(2f); close()
        moveTo(2f, 14f); horizontalLineToRelative(20f); verticalLineToRelative(-4f); horizontalLineTo(2f); close()
        moveTo(4f, 11f); horizontalLineToRelative(2f); verticalLineToRelative(2f); horizontalLineTo(4f); close()
      }
    }
  }

  val Lightbulb: ImageVector by lazy {
    icon("Lightbulb") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(9f, 21f); horizontalLineToRelative(6f); verticalLineToRelative(-1.5f); horizontalLineTo(9f); close()
        moveTo(12f, 2f); curveToRelative(-3.87f, 0f, -7f, 3.13f, -7f, 7f)
        curveToRelative(0f, 2.38f, 1.19f, 4.47f, 3f, 5.74f); verticalLineTo(17f)
        curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f); horizontalLineToRelative(6f)
        curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f); verticalLineToRelative(-2.26f)
        curveToRelative(1.81f, -1.27f, 3f, -3.36f, 3f, -5.74f)
        curveToRelative(0f, -3.87f, -3.13f, -7f, -7f, -7f); close()
      }
    }
  }

  val Event: ImageVector by lazy {
    icon("Event") {
      path(fill = SolidColor(Color.Black)) {
        moveTo(17f, 12f); horizontalLineToRelative(-5f); verticalLineToRelative(5f); horizontalLineToRelative(5f); close()
        moveTo(16f, 1f); verticalLineToRelative(2f); horizontalLineTo(8f); verticalLineTo(1f); horizontalLineTo(6f)
        verticalLineToRelative(2f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -1.99f, 0.9f, -1.99f, 2f)
        lineTo(3f, 19f); curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f)
        curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f)
        horizontalLineToRelative(-1f); verticalLineTo(1f); horizontalLineToRelative(-2f); close()
        moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(8f); horizontalLineToRelative(14f); close()
      }
    }
  }

  val RadioUnchecked: ImageVector by lazy {
    icon("RadioUnchecked") {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
      ) {
        moveTo(12f, 3f)
        arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
      }
    }
  }

  val ErrorOutline: ImageVector by lazy {
    icon("ErrorOutline") {
      path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
        moveTo(12f, 2f); curveToRelative(-5.52f, 0f, -10f, 4.48f, -10f, 10f)
        reflectiveCurveToRelative(4.48f, 10f, 10f, 10f); reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
        reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
        moveTo(12f, 4f); curveToRelative(4.41f, 0f, 8f, 3.59f, 8f, 8f)
        reflectiveCurveToRelative(-3.59f, 8f, -8f, 8f); reflectiveCurveToRelative(-8f, -3.59f, -8f, -8f)
        reflectiveCurveToRelative(3.59f, -8f, 8f, -8f); close()
        moveTo(11f, 7f); horizontalLineToRelative(2f); verticalLineToRelative(6f); horizontalLineToRelative(-2f); close()
        moveTo(11f, 15f); horizontalLineToRelative(2f); verticalLineToRelative(2f); horizontalLineToRelative(-2f); close()
      }
    }
  }
}
