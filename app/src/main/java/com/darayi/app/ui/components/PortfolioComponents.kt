package com.darayi.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.darayi.app.HoldingSort
import com.darayi.app.Quote
import com.darayi.app.UNIT_TOMAN
import com.darayi.app.UNIT_USD
import com.darayi.app.Valued
import com.darayi.app.categories
import com.darayi.app.format
import com.darayi.app.formatPercent
import com.darayi.app.money
import com.darayi.app.persianDigits
import com.darayi.app.share
import com.darayi.app.ui.theme.DarayiColors
import com.darayi.app.usdAmount
import com.darayi.app.zero
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PortfolioHeroCard(
    total: BigDecimal,
    fx: BigDecimal,
    usdQuote: Quote?,
    dailyChange: BigDecimal?,
    unknownCount: Int,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val fxSubtitle = when {
        usdQuote != null -> {
            val stamp = if (usdQuote.stamp.isNotBlank()) {
                persianDigits(usdQuote.stamp)
            } else {
                "قیمت دریافتی"
            }
            "هر دلار ${money(fx)} تومان · $stamp"
        }
        fx > zero -> "هر دلار ${money(fx)} تومان · نرخ دستی"
        else -> "نرخ دلار برای تبدیل موجود نیست"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, DarayiColors.HeroBorder),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DarayiColors.HeroGradientTop,
                            DarayiColors.HeroGradientBottom
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ارزش کل دارایی‌ها",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarayiColors.TextSecondary
                )
                if (unknownCount > 0) {
                    StatusPill(
                        text = "${persianDigits(unknownCount.toString())} دارایی بدون قیمت",
                        textColor = DarayiColors.Warning,
                        backgroundColor = DarayiColors.WarningContainer
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (hideBalances) "••••••••" else money(total),
                    style = MaterialTheme.typography.displaySmall,
                    color = DarayiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = UNIT_TOMAN,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarayiColors.TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val usdText = when {
                    hideBalances -> "•••• دلار"
                    fx > zero -> "${usdAmount(total.divide(fx, 4, RoundingMode.HALF_UP))} دلار"
                    else -> "— دلار"
                }
                Text(
                    text = usdText,
                    style = MaterialTheme.typography.titleMedium,
                    color = DarayiColors.Mint
                )

                if (dailyChange != null) {
                    val isPositive = dailyChange > zero
                    val isZero = dailyChange.compareTo(zero) == 0
                    val arrow = when {
                        isPositive -> "▲ "
                        isZero -> ""
                        else -> "▼ "
                    }
                    val pillColor = when {
                        isPositive -> DarayiColors.MintContainer
                        isZero -> DarayiColors.SurfaceElevated
                        else -> DarayiColors.NegativeContainer
                    }
                    val textColor = when {
                        isPositive -> DarayiColors.Mint
                        isZero -> DarayiColors.TextSecondary
                        else -> DarayiColors.Negative
                    }
                    StatusPill(
                        text = "\u2066$arrow${formatPercent(dailyChange)}\u2069",
                        textColor = textColor,
                        backgroundColor = pillColor
                    )
                }
            }

            HorizontalDivider(color = DarayiColors.HeroBorder.copy(alpha = 0.6f))

            Text(
                text = fxSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = DarayiColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AllocationSummaryCard(
    categoryTotals: Map<String, BigDecimal>,
    total: BigDecimal,
    holdingCount: Int,
    unknownCount: Int,
    modifier: Modifier = Modifier
) {
    val activeSegments = categories.mapIndexedNotNull { index, category ->
        val value = categoryTotals[category] ?: zero
        if (value > zero) Triple(index, category, share(value, total)) else null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarayiColors.SurfaceCard),
        border = BorderStroke(1.dp, DarayiColors.CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ترکیب دارایی‌ها",
                    style = MaterialTheme.typography.titleMedium,
                    color = DarayiColors.TextPrimary
                )
                Text(
                    text = "${persianDigits(holdingCount.toString())} دارایی",
                    style = MaterialTheme.typography.labelMedium,
                    color = DarayiColors.TextSecondary
                )
            }

            // Single sleek horizontal stacked bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(DarayiColors.SurfaceElevated)
            ) {
                if (total > zero && activeSegments.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        activeSegments.forEach { (index, category, pct) ->
                            val weight by animateFloatAsState(
                                targetValue = pct.toFloat().coerceAtLeast(1.5f),
                                label = "segment_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(DarayiColors.CategoryPalette[index])
                                    .semantics {
                                        contentDescription = "$category، ${format(pct)} درصد"
                                    }
                            )
                        }
                    }
                }
            }

            // Compact 2-column legend
            val legendItems = if (activeSegments.isNotEmpty()) {
                activeSegments
            } else {
                categories.mapIndexed { index, category -> Triple(index, category, zero) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                legendItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (index, category, pct) ->
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DarayiColors.CategoryPalette[index])
                                )
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DarayiColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (total > zero) "${format(pct)}٪" else "—",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DarayiColors.TextPrimary
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (unknownCount > 0) {
                Text(
                    text = "درصدها فقط از دارایی‌های دارای ارزش مشخص محاسبه شده‌اند",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarayiColors.TextMuted
                )
            }
        }
    }
}

@Composable
fun CategoryFilterBar(
    selectedCategory: String?,
    categoryCounts: Map<String, Int>,
    sort: HoldingSort,
    onSelectCategory: (String?) -> Unit,
    onCycleSort: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCategories = categories.filter { (categoryCounts[it] ?: 0) > 0 }
    val totalCount = categoryCounts.values.sum()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "دارایی‌ها",
                style = MaterialTheme.typography.titleLarge,
                color = DarayiColors.TextPrimary
            )
            Surface(
                onClick = onCycleSort,
                shape = RoundedCornerShape(10.dp),
                color = DarayiColors.SurfaceElevated,
                border = BorderStroke(1.dp, DarayiColors.CardBorder)
            ) {
                Text(
                    text = "مرتب‌سازی: ${sort.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarayiColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (activeCategories.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    CategoryChip(
                        label = "همه (${persianDigits(totalCount.toString())})",
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) }
                    )
                }
                items(activeCategories) { category ->
                    val count = categoryCounts[category] ?: 0
                    CategoryChip(
                        label = "$category (${persianDigits(count.toString())})",
                        selected = selectedCategory == category,
                        onClick = {
                            onSelectCategory(if (selectedCategory == category) null else category)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = DarayiColors.SurfaceCard,
            labelColor = DarayiColors.TextSecondary,
            selectedContainerColor = DarayiColors.MintContainer,
            selectedLabelColor = DarayiColors.Mint
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = DarayiColors.CardBorder,
            selectedBorderColor = DarayiColors.Mint.copy(alpha = 0.4f)
        )
    )
}

@Composable
fun HoldingListItem(
    row: Valued,
    fx: BigDecimal,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val h = row.holding
    val q = row.quote
    val change = q?.change

    val quantitySubtitle = buildString {
        if (hideBalances) {
            append("••• ")
            append(h.measure)
        } else {
            append(format(h.qty))
            append(" ")
            append(h.measure)
            if (q != null && q.unit == UNIT_USD && q.price > zero) {
                append(" · ")
                append(usdAmount(q.price * h.qty))
                append(" دلار")
            }
        }
    }

    val badgeText: String
    val badgeColor: Color
    val badgeBg: Color

    when {
        row.toman == null -> {
            badgeText = if (q?.unit == UNIT_USD && fx <= zero) "نیاز به نرخ دلار" else "بدون قیمت"
            badgeColor = DarayiColors.Warning
            badgeBg = DarayiColors.WarningContainer
        }
        h.manual -> {
            badgeText = "قیمت دستی"
            badgeColor = DarayiColors.TextSecondary
            badgeBg = DarayiColors.SurfaceElevated
        }
        change == null -> {
            badgeText = "${q?.period ?: "روزانه"}: —"
            badgeColor = DarayiColors.TextSecondary
            badgeBg = DarayiColors.SurfaceElevated
        }
        change > zero -> {
            badgeText = "\u2066${formatPercent(change)}\u2069"
            badgeColor = DarayiColors.Mint
            badgeBg = DarayiColors.MintContainer
        }
        change < zero -> {
            badgeText = "\u2066${formatPercent(change)}\u2069"
            badgeColor = DarayiColors.Negative
            badgeBg = DarayiColors.NegativeContainer
        }
        else -> {
            badgeText = "\u2066۰٪\u2069"
            badgeColor = DarayiColors.TextSecondary
            badgeBg = DarayiColors.SurfaceElevated
        }
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarayiColors.SurfaceCard),
        border = BorderStroke(1.dp, DarayiColors.CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssetBadge(h)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = h.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = DarayiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = quantitySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarayiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.widthIn(max = 164.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = when {
                            row.toman == null -> "نامشخص"
                            hideBalances -> "••••••"
                            else -> money(row.toman)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (row.toman != null) DarayiColors.TextPrimary else DarayiColors.TextMuted,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (row.toman != null) {
                        Text(
                            text = UNIT_TOMAN,
                            style = MaterialTheme.typography.labelSmall,
                            color = DarayiColors.TextMuted,
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                    }
                }
                StatusPill(
                    text = badgeText,
                    textColor = badgeColor,
                    backgroundColor = badgeBg
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun LoadFailedCard(
    errorText: String,
    onRetry: () -> Unit,
    onRequestReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = DarayiColors.NegativeContainer),
        border = BorderStroke(1.dp, DarayiColors.Negative.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "خطا در خواندن داده‌های قبلی",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                    Text("تلاش مجدد")
                }
                TextButton(onClick = onRequestReset, modifier = Modifier.weight(1f)) {
                    Text("شروع تازه", color = DarayiColors.Negative)
                }
            }
        }
    }
}

@Composable
fun EmptyPortfolioState(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = DarayiColors.SurfaceCard),
        border = BorderStroke(1.dp, DarayiColors.CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmptyWalletIllustration(tint = DarayiColors.Mint)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "سبد دارایی تو هنوز خالی است",
                style = MaterialTheme.typography.titleMedium,
                color = DarayiColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "طلا، سکه، ارز، بورس یا رمزارزت را اضافه کن تا ارزش لحظه‌ای کل سبد را یکجا ببینی.",
                style = MaterialTheme.typography.bodySmall,
                color = DarayiColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
