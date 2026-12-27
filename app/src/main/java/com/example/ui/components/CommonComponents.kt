package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProjectOrigin
import com.example.ui.theme.AmberForge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonMint
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF64748B)): Color {
    return runCatching {
        val clean = hex?.trim().orEmpty()
        if (clean.isEmpty()) return fallback
        val normalized = if (clean.startsWith("#")) clean else "#$clean"
        Color(android.graphics.Color.parseColor(normalized))
    }.getOrDefault(fallback)
}

fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
    else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
}

fun formatRelativeTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val sec = diff / 1000L
    val min = sec / 60L
    val hr = min / 60L
    val days = hr / 24L
    return when {
        sec < 45L -> "Just now"
        min < 60L -> "${min}m ago"
        hr < 24L -> "${hr}h ago"
        days < 30L -> "${days}d ago"
        else -> "${days / 30L}mo ago"
    }
}

/**
 * Original GameForge Studio emblem: hexagonal prism with stylized forged diamond spark.
 */
@Composable
fun GameForgeLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.45f
        val hex = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 30).toDouble())
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            path = hex,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1C1638), Color(0xFF0E233A)),
                start = Offset(0f, 0f),
                end = Offset(this.size.width, this.size.height)
            )
        )
        drawPath(
            path = hex,
            brush = Brush.linearGradient(listOf(ElectricPurple, ElectricBlue)),
            style = Stroke(width = r * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Inner forged diamond spark
        val dr = r * 0.50f
        val diamond = Path().apply {
            moveTo(cx, cy - dr)
            lineTo(cx + dr * 0.78f, cy)
            lineTo(cx, cy + dr)
            lineTo(cx - dr * 0.78f, cy)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(listOf(ElectricBlue, ElectricPurple))
        )
        // Anvil cross-facets
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(cx - r * 0.48f, cy + r * 0.16f),
            end = Offset(cx + r * 0.48f, cy + r * 0.16f),
            strokeWidth = r * 0.08f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Procedural miniature preview thumbnail derived from actual project sky, ground, and type.
 */
@Composable
fun ProjectThumbnail(
    skyTopHex: String,
    skyBottomHex: String,
    groundHex: String,
    is3D: Boolean,
    modifier: Modifier = Modifier,
) {
    val top = parseHexColor(skyTopHex, Color(0xFF1E6FD9))
    val bot = parseHexColor(skyBottomHex, Color(0xFFBBE6FF))
    val gnd = parseHexColor(groundHex, Color(0xFF4D8C46))

    Canvas(modifier = modifier.clip(RoundedCornerShape(12.dp))) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(listOf(top, bot)))
        // Sun / celestial glow
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = h * 0.14f,
            center = Offset(w * 0.78f, h * 0.25f)
        )
        if (is3D) {
            // Mountain silhouettes
            val mtnBack = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.24f, h * 0.34f)
                lineTo(w * 0.48f, h * 0.68f)
                lineTo(w * 0.72f, h * 0.28f)
                lineTo(w, h * 0.68f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(mtnBack, color = gnd.copy(alpha = 0.75f))
            // Ground strip
            drawRect(gnd, topLeft = Offset(0f, h * 0.66f), size = Size(w, h * 0.34f))
            // River accent ribbon
            val river = Path().apply {
                moveTo(w * 0.45f, h * 0.66f)
                lineTo(w * 0.56f, h * 0.66f)
                lineTo(w * 0.66f, h)
                lineTo(w * 0.34f, h)
                close()
            }
            drawPath(river, color = ElectricBlue.copy(alpha = 0.78f))
            // Tiny pine trees
            listOf(0.16f to 0.69f, 0.26f to 0.75f, 0.78f to 0.71f, 0.88f to 0.78f).forEach { (fx, fy) ->
                val p = Path().apply {
                    moveTo(w * fx, h * (fy - 0.18f))
                    lineTo(w * (fx - 0.055f), h * fy)
                    lineTo(w * (fx + 0.055f), h * fy)
                    close()
                }
                drawPath(p, Color(0xFF1E4D37))
            }
        } else {
            // 2D platforms & collectible gems
            drawRect(gnd, topLeft = Offset(0f, h * 0.74f), size = Size(w, h * 0.26f))
            drawRoundRect(ElectricPurple, topLeft = Offset(w * 0.14f, h * 0.54f), size = Size(w * 0.28f, h * 0.10f))
            drawRoundRect(ElectricBlue, topLeft = Offset(w * 0.54f, h * 0.38f), size = Size(w * 0.30f, h * 0.10f))
            drawCircle(AmberForge, radius = h * 0.07f, center = Offset(w * 0.28f, h * 0.42f))
            drawCircle(AmberForge, radius = h * 0.07f, center = Offset(w * 0.69f, h * 0.26f))
        }
    }
}

@Composable
fun StudioBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OriginBadge(origin: ProjectOrigin, modifier: Modifier = Modifier) {
    val (label, color) = when (origin) {
        ProjectOrigin.SAMPLE_DEMO -> "OFFLINE DEMO" to NeonMint
        ProjectOrigin.AI_GENERATED -> "GEMINI AI" to ElectricPurple
        ProjectOrigin.DEMO_GENERATED -> "DEMO TEMPLATE" to AmberForge
        ProjectOrigin.TEMPLATE -> "TEMPLATE" to ElectricBlue
        ProjectOrigin.USER_CREATED -> "PROJECT" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    StudioBadge(text = label, color = color, modifier = modifier)
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(ElectricPurple, ElectricBlue))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF334155)))
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color.White.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontSize = 14.sp)
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            GradientActionButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
