package com.darayi.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darayi.app.CATEGORY_GOLD
import com.darayi.app.CATEGORY_STOCKS
import com.darayi.app.Holding
import com.darayi.app.categories
import com.darayi.app.ui.theme.DarayiColors
import com.darayi.app.ui.theme.VazirmatnFontFamily

@Composable
fun AssetBadge(
    holding: Holding,
    modifier: Modifier = Modifier
) {
    val categoryIndex = categories.indexOf(holding.type).coerceAtLeast(0)
    val accent = when (holding.key) {
        "BTC" -> Color(0xFFF7931A)
        "ETH" -> Color(0xFF9BB4FF)
        "USDT" -> Color(0xFF26A17B)
        else -> DarayiColors.CategoryPalette[categoryIndex]
    }

    Surface(
        modifier = modifier.size(46.dp),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                holding.key == "ETH" -> EthereumGlyph(accent)
                holding.key.startsWith("IR_COIN") -> CoinGlyph(accent)
                holding.type == CATEGORY_GOLD && holding.key !in setOf("BTC", "USD", "EUR", "GBP", "USDT") ->
                    GoldBarGlyph(accent)
                holding.type == CATEGORY_STOCKS -> StockChartGlyph(accent)
                else -> {
                    val label = when (holding.key) {
                        "BTC" -> "₿"
                        "USD" -> "$"
                        "EUR" -> "€"
                        "GBP" -> "£"
                        "USDT" -> "₮"
                        else -> {
                            val raw = holding.key.ifBlank { holding.name }.trim()
                            val isAscii = raw.isNotEmpty() && raw.all { it.code < 128 }
                            if (isAscii) raw.take(4) else raw.take(2)
                        }
                    }
                    val fontSize = when {
                        label.length <= 1 -> 21.sp
                        label.length == 2 -> 15.sp
                        label.length == 3 -> 12.sp
                        else -> 10.sp
                    }
                    Text(
                        text = label,
                        fontFamily = VazirmatnFontFamily,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun EthereumGlyph(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.04f)
            lineTo(w * 0.82f, h * 0.52f)
            lineTo(w * 0.5f, h * 0.68f)
            lineTo(w * 0.18f, h * 0.52f)
            close()
            moveTo(w * 0.18f, h * 0.60f)
            lineTo(w * 0.5f, h * 0.96f)
            lineTo(w * 0.82f, h * 0.60f)
            lineTo(w * 0.5f, h * 0.76f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun CoinGlyph(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val r = size.minDimension * 0.44f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = color,
            radius = r,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = color.copy(alpha = 0.7f),
            radius = r * 0.56f,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = color,
            radius = r * 0.16f,
            center = center
        )
    }
}

@Composable
private fun GoldBarGlyph(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val bar = Path().apply {
            moveTo(w * 0.22f, h * 0.34f)
            lineTo(w * 0.78f, h * 0.34f)
            lineTo(w * 0.90f, h * 0.72f)
            lineTo(w * 0.10f, h * 0.72f)
            close()
        }
        drawPath(bar, color.copy(alpha = 0.25f))
        drawPath(
            path = bar,
            color = color,
            style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.32f, h * 0.48f),
            end = Offset(w * 0.68f, h * 0.48f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun StockChartGlyph(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val barW = w * 0.20f
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        drawRoundRect(
            color = color.copy(alpha = 0.6f),
            topLeft = Offset(w * 0.10f, h * 0.56f),
            size = Size(barW, h * 0.34f),
            cornerRadius = radius
        )
        drawRoundRect(
            color = color.copy(alpha = 0.82f),
            topLeft = Offset(w * 0.40f, h * 0.36f),
            size = Size(barW, h * 0.54f),
            cornerRadius = radius
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.70f, h * 0.14f),
            size = Size(barW, h * 0.76f),
            cornerRadius = radius
        )
    }
}

@Composable
fun PrivacyEyeIcon(
    hidden: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.10f, w * 0.92f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.90f, w * 0.08f, h * 0.5f)
        }
        drawPath(eyePath, tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = stroke
        )
        if (hidden) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.84f),
                end = Offset(w * 0.84f, h * 0.16f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun EmptyWalletIllustration(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(64.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint.copy(alpha = 0.12f),
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.58f, h * 0.42f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = stroke
        )
        drawCircle(
            color = tint,
            radius = 2.5.dp.toPx(),
            center = Offset(w * 0.69f, h * 0.51f)
        )
    }
}
