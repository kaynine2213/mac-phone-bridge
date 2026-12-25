package io.github.anmirror.phone.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pocket's colours: the logo's blue and coral, and a set of tints that white icons read on. */
object PocketColors {
    val Blue = Color(0xFF1463D8)
    val DeepBlue = Color(0xFF0B3F94)
    val Coral = Color(0xFFDD5530)
    val Peach = Color(0xFFFFC9A8)
    val Plum = Color(0xFF7A45B0)
    val Teal = Color(0xFF0B7F7A)
    val Amber = Color(0xFFB06A00)
    val Rose = Color(0xFFC73A6C)
    val Green = Color(0xFF1F8748)
    val Indigo = Color(0xFF4A54CF)
    val Slate = Color(0xFF596475)

    /** In order, for things that only need to look different from their neighbours. */
    val cycle = listOf(Blue, Indigo, Plum, Rose, Coral, Amber, Green, Teal)
}

/** SVG path data on 24 × 24 grids, drawn as lines. */
object PocketIcons {
    const val HOME = "M4 11l8-7 8 7v9h-5v-6H9v6H4z"
    const val SLIDERS = "M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM9 15a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"
    const val GEAR = "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM12 3v3M12 18v3M3 12h3M18 12h3M5.600 5.600l2.100 2.100M16.300 16.300l2.100 2.100M5.600 18.400l2.100-2.100M16.300 7.700l2.100-2.100"
    const val TRACKPAD = "M5 4h14a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1zM4 15h16M12 15v5"
    const val CLIPBOARD = "M8 5H6a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V6a1 1 0 0 0-1-1h-2M9 3h6v4H9zM9 12h6M9 16h4"
    const val PHONE_SCREEN = "M8 3h8a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM10.500 18h3"
    const val BELL = "M6 16v-5a6 6 0 0 1 12 0v5l1.500 2h-15zM10 21h4"
    const val CALL = "M5 4h4l2 5-2.500 1.500a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A15 15 0 0 1 4 5a1 1 0 0 1 1-1z"
    const val PERSON = "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4.500 20a7.500 7.500 0 0 1 15 0"
    const val PHOTO = "M4 5h16v14H4zM4 16l5-5 4 4 2.500-2.500L20 17M15.500 9h.01"
    const val SCREENSHOT = "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M9 12h6M12 9v6"
    const val FOLDER = "M3.500 6h6l2 2.500h9V19h-17z"
    const val MUSIC = "M9 18V6l10-2v12M9 18a2.500 2.500 0 1 1-5 0 2.500 2.500 0 0 1 5 0zM19 16a2.500 2.500 0 1 1-5 0 2.500 2.500 0 0 1 5 0z"
    const val MOON = "M19 14.500A8 8 0 0 1 9.500 5a8 8 0 1 0 9.500 9.500z"
    const val LOCK = "M6 11h12v9H6zM8.500 11V8a3.500 3.500 0 0 1 7 0v3"
    const val FIND = "M12 21s7-6.500 7-11.500a7 7 0 0 0-14 0C5 14.500 12 21 12 21zM12 7.500a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"
}

/** SVG path data on a 24 × 24 grid, drawn as a round line. */
@Composable
fun PathIcon(data: String, color: Color, size: Dp, width: Float = 1.8f) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier = Modifier.size(size)) {
        val factor = this.size.minDimension / 24f
        scale(factor, factor, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** A white icon on a coloured rounded square. */
@Composable
fun IconBadge(icon: String, tint: Color, size: Dp = 36.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(tint),
        contentAlignment = Alignment.Center,
    ) { PathIcon(icon, Color.White, size * 0.6f, width = 2f) }
}

/** A titled white card of [SettingRow]s. */
@Composable
fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface),
            content = content,
        )
    }
}

@Composable
fun SettingRow(icon: String, tint: Color, last: Boolean = false, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon, tint)
            Box(modifier = Modifier.weight(1f)) { content() }
        }
        if (!last) HorizontalDivider(modifier = Modifier.padding(start = 50.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** The logo: a phone tucked in a pocket. [pocket] is the pocket's own colour. */
@Composable
fun PocketMark(modifier: Modifier, pocket: Color = PocketColors.DeepBlue) {
    val cloth = remember { PathParser().parsePathString("M42 94h124v42c0 26-20 40-62 40s-62-14-62-40z").toPath() }
    Canvas(modifier = modifier) {
        val factor = size.minDimension / 156f
        scale(factor, factor, pivot = Offset.Zero) {
            // The mark sits at 26..182 in the logo's 208 grid.
            drawContext.transform.translate(-26f, -22f)
            rotate(8f, pivot = Offset(104f, 90f)) {
                drawRoundRect(Color.White, Offset(72f, 32f), Size(64f, 118f), CornerRadius(15f))
                drawRoundRect(PocketColors.Peach, Offset(80f, 42f), Size(48f, 98f), CornerRadius(8f))
                drawRoundRect(PocketColors.Blue, Offset(95f, 48f), Size(18f, 5f), CornerRadius(2.5f))
            }
            drawPath(cloth, pocket)
            drawLine(
                Color(0xFF8FB9F7), Offset(56f, 107f), Offset(152f, 107f),
                strokeWidth = 4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 9f)),
            )
        }
    }
}
