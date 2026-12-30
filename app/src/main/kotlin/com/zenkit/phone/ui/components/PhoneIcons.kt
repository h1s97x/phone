package com.zenkit.phone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PhoneIconKind {
    Keypad,
    Recents,
    Contacts,
    Backspace,
    Call,
    Search,
    Close,
    Incoming,
    Outgoing,
    Missed,
    Rejected,
    Blocked,
    AnsweredElsewhere,
    Voicemail,
    Check,
    Settings,
    Person,
    PersonAdd,
    Star,
    Copy,
    Clipboard,
    Message,
    ChevronRight,
    Edit,
}

/** 统一风格的 Canvas 图标集（24dp 网格、圆头线帽），避免引入额外图标库。 */
@Composable
fun AppIcon(
    kind: PhoneIconKind,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color,
    strokeWidth: Dp = 2.dp,
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .size(24.dp)
            .then(semanticsModifier),
    ) {
        val scale = size.minDimension / 24f
        val stroke = strokeWidth.toPx()
        fun pt(x: Float, y: Float) = Offset(x * scale, y * scale)
        val lineStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, pt(x1, y1), pt(x2, y2), stroke, StrokeCap.Round)
        }

        fun polyline(vararg points: Float) {
            val path = Path()
            path.moveTo(points[0] * scale, points[1] * scale)
            var i = 2
            while (i + 1 < points.size) {
                path.lineTo(points[i] * scale, points[i + 1] * scale)
                i += 2
            }
            drawPath(path, color = tint, style = lineStyle)
        }

        fun arrowDownLeft(tailX: Float, tailY: Float, headX: Float, headY: Float) {
            line(tailX, tailY, headX, headY)
            polyline(headX, headY - 5.5f, headX, headY, headX + 5.5f, headY)
        }

        when (kind) {
            PhoneIconKind.Keypad -> {
                val radius = 1.75f * scale
                val positions = listOf(5.8f, 12f, 18.2f)
                for (y in positions) {
                    for (x in positions) {
                        drawCircle(color = tint, radius = radius, center = pt(x, y))
                    }
                }
            }

            PhoneIconKind.Recents -> {
                drawCircle(color = tint, radius = 8.2f * scale, center = pt(12f, 12f), style = lineStyle)
                line(12f, 12f, 12f, 6.8f)
                line(12f, 12f, 16f, 14.2f)
            }

            PhoneIconKind.Contacts, PhoneIconKind.Person -> {
                drawCircle(color = tint, radius = 3.3f * scale, center = pt(12f, 8.2f), style = lineStyle)
                val body = Path().apply {
                    moveTo(5.2f * scale, 19.5f * scale)
                    cubicTo(5.2f * scale, 16.1f * scale, 8f * scale, 13.9f * scale, 12f * scale, 13.9f * scale)
                    cubicTo(16f * scale, 13.9f * scale, 18.8f * scale, 16.1f * scale, 18.8f * scale, 19.5f * scale)
                }
                drawPath(body, color = tint, style = lineStyle)
            }

            PhoneIconKind.Backspace -> {
                val outline = Path().apply {
                    moveTo(9f * scale, 5.5f * scale)
                    lineTo(20f * scale, 5.5f * scale)
                    lineTo(20f * scale, 18.5f * scale)
                    lineTo(9f * scale, 18.5f * scale)
                    lineTo(3.5f * scale, 12f * scale)
                    close()
                }
                drawPath(outline, color = tint, style = lineStyle)
                line(11.2f, 9.5f, 15.2f, 14.5f)
                line(15.2f, 9.5f, 11.2f, 14.5f)
            }

            PhoneIconKind.Call -> {
                val path = Path().apply {
                    moveTo(8.4f * scale, 3.8f * scale)
                    lineTo(5.6f * scale, 3.8f * scale)
                    cubicTo(4.6f * scale, 3.8f * scale, 3.8f * scale, 4.6f * scale, 3.8f * scale, 5.6f * scale)
                    cubicTo(3.8f * scale, 13.7f * scale, 10.3f * scale, 20.2f * scale, 18.4f * scale, 20.2f * scale)
                    cubicTo(19.4f * scale, 20.2f * scale, 20.2f * scale, 19.4f * scale, 20.2f * scale, 18.4f * scale)
                    lineTo(20.2f * scale, 15.6f * scale)
                    lineTo(16.0f * scale, 14.6f * scale)
                    lineTo(14.2f * scale, 16.4f * scale)
                    cubicTo(12.2f * scale, 15.4f * scale, 10.6f * scale, 13.8f * scale, 9.6f * scale, 11.8f * scale)
                    lineTo(11.4f * scale, 10.0f * scale)
                    close()
                }
                drawPath(path, color = tint)
            }

            PhoneIconKind.Search -> {
                drawCircle(color = tint, radius = 6f * scale, center = pt(10.5f, 10.5f), style = lineStyle)
                line(15.1f, 15.1f, 19.3f, 19.3f)
            }

            PhoneIconKind.Close -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }

            PhoneIconKind.Incoming -> {
                arrowDownLeft(16.5f, 7.5f, 7.5f, 16.5f)
            }

            PhoneIconKind.Outgoing -> {
                line(7.5f, 16.5f, 16.5f, 7.5f)
                polyline(11f, 7.5f, 16.5f, 7.5f, 16.5f, 13f)
            }

            PhoneIconKind.Missed -> {
                arrowDownLeft(15f, 8.8f, 6.6f, 17.2f)
                line(14.8f, 3.8f, 18.4f, 7.4f)
                line(18.4f, 3.8f, 14.8f, 7.4f)
            }

            PhoneIconKind.Rejected -> {
                drawCircle(color = tint, radius = 8f * scale, center = pt(12f, 12f), style = lineStyle)
                line(6.4f, 6.4f, 17.6f, 17.6f)
            }

            PhoneIconKind.Blocked -> {
                drawCircle(color = tint, radius = 8f * scale, center = pt(12f, 12f), style = lineStyle)
                line(7.6f, 12f, 16.4f, 12f)
            }

            PhoneIconKind.AnsweredElsewhere -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(6.5f, 3.8f),
                    size = Size(11f * scale, 16.4f * scale),
                    cornerRadius = CornerRadius(2f * scale, 2f * scale),
                    style = lineStyle,
                )
                polyline(9.4f, 12f, 11.2f, 13.8f, 14.8f, 10f)
            }

            PhoneIconKind.Voicemail -> {
                drawCircle(color = tint, radius = 3.4f * scale, center = pt(8.2f, 11.2f), style = lineStyle)
                drawCircle(color = tint, radius = 3.4f * scale, center = pt(15.8f, 11.2f), style = lineStyle)
                line(8.2f, 14.6f, 15.8f, 14.6f)
            }

            PhoneIconKind.Check -> {
                polyline(5f, 12.5f, 10f, 17.5f, 19f, 7.5f)
            }

            PhoneIconKind.Settings -> {
                drawCircle(color = tint, radius = 3f * scale, center = pt(12f, 12f), style = lineStyle)
                for (i in 0 until 8) {
                    val angle = i * (PI / 4)
                    val x1 = 12f + 5.6f * cos(angle).toFloat()
                    val y1 = 12f + 5.6f * sin(angle).toFloat()
                    val x2 = 12f + 8.4f * cos(angle).toFloat()
                    val y2 = 12f + 8.4f * sin(angle).toFloat()
                    line(x1, y1, x2, y2)
                }
            }

            PhoneIconKind.PersonAdd -> {
                drawCircle(color = tint, radius = 3.2f * scale, center = pt(10f, 8.2f), style = lineStyle)
                val body = Path().apply {
                    moveTo(4.2f * scale, 19.5f * scale)
                    cubicTo(4.2f * scale, 16.1f * scale, 6.8f * scale, 13.9f * scale, 10f * scale, 13.9f * scale)
                    cubicTo(13.2f * scale, 13.9f * scale, 15.8f * scale, 16.1f * scale, 15.8f * scale, 19.5f * scale)
                }
                drawPath(body, color = tint, style = lineStyle)
                line(18.5f, 6.5f, 18.5f, 12.5f)
                line(15.5f, 9.5f, 21.5f, 9.5f)
            }

            PhoneIconKind.Star -> {
                val star = Path()
                for (i in 0 until 10) {
                    val angle = -PI / 2 + i * (PI / 5)
                    val radius = if (i % 2 == 0) 8.4f else 3.9f
                    val x = (12f + radius * cos(angle).toFloat()) * scale
                    val y = (12f + radius * sin(angle).toFloat()) * scale
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                drawPath(star, color = tint, style = lineStyle)
            }

            PhoneIconKind.Copy -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(4.5f, 4.5f),
                    size = Size(11f * scale, 11f * scale),
                    cornerRadius = CornerRadius(2f * scale, 2f * scale),
                    style = lineStyle,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = pt(8.5f, 8.5f),
                    size = Size(11f * scale, 11f * scale),
                    cornerRadius = CornerRadius(2f * scale, 2f * scale),
                    style = lineStyle,
                )
            }

            PhoneIconKind.Clipboard -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(5f, 5.2f),
                    size = Size(14f * scale, 15f * scale),
                    cornerRadius = CornerRadius(2.4f * scale, 2.4f * scale),
                    style = lineStyle,
                )
                drawRoundRect(
                    color = tint,
                    topLeft = pt(8.6f, 3.2f),
                    size = Size(6.8f * scale, 4f * scale),
                    cornerRadius = CornerRadius(1.4f * scale, 1.4f * scale),
                    style = lineStyle,
                )
                line(8.6f, 11.2f, 15.4f, 11.2f)
                line(8.6f, 14.8f, 13.4f, 14.8f)
            }

            PhoneIconKind.Message -> {
                drawRoundRect(
                    color = tint,
                    topLeft = pt(4f, 5f),
                    size = Size(16f * scale, 12f * scale),
                    cornerRadius = CornerRadius(3f * scale, 3f * scale),
                    style = lineStyle,
                )
                polyline(7f, 17f, 7f, 20f, 10.5f, 17f)
            }

            PhoneIconKind.ChevronRight -> {
                polyline(9.5f, 5.5f, 16f, 12f, 9.5f, 18.5f)
            }

            PhoneIconKind.Edit -> {
                polyline(4.5f, 19.5f, 5.5f, 15.3f, 15.6f, 5.2f, 18.8f, 8.4f, 8.7f, 18.5f, 4.5f, 19.5f)
                line(13.4f, 7.4f, 16.6f, 10.6f)
            }
        }
    }
}
