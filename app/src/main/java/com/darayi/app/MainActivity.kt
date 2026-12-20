@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.darayi.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private val Mint = Color(0xFF75E0B8)
private val NegativeRed = Color(0xFFFF93A2)
private val palette = listOf(
    Color(0xFFEAC76E),
    Color(0xFF8FC9FF),
    Mint,
    Color(0xFFC1AAFF),
    Color(0xFFB7C3D7)
)
private val colors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF175443),
    secondary = Color(0xFFB8CCC2),
    tertiary = Color(0xFFC1AAFF),
    background = Color(0xFF0C1424),
    surface = Color(0xFF111D30),
    surfaceContainer = Color(0xFF18263B),
    surfaceContainerHigh = Color(0xFF233149),
    onSurface = Color(0xFFF1F4FB),
    onSurfaceVariant = Color(0xFFB7C3D2)
)

private val presets: Map<String, List<Pair<String, String>>> = mapOf(
    CATEGORY_GOLD to listOf(
        "طلای ۱۸ عیار" to "IR_GOLD_18K",
        "طلای ۲۴ عیار" to "IR_GOLD_24K",
        "سکه امامی" to "IR_COIN_EMAMI",
        "سکه بهار آزادی" to "IR_COIN_BAHAR",
        "نیم سکه" to "IR_COIN_HALF",
        "ربع سکه" to "IR_COIN_QUARTER"
    ),
    CATEGORY_CURRENCY to listOf(
        "دلار آمریکا" to "USD",
        "یورو" to "EUR",
        "درهم" to "AED",
        "پوند" to "GBP"
    ),
    CATEGORY_CRYPTO to listOf(
        "بیت‌کوین" to "BTC",
        "اتریوم" to "ETH",
        "تتر" to "USDT",
        "سولانا" to "SOL",
        "دوج‌کوین" to "DOGE"
    )
)

private val allPresetKeys: Set<String> =
    presets.values.flatten().map { it.second }.toSet()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialExpressiveTheme(colorScheme = colors) {
                    PortfolioApp()
                }
            }
        }
    }
}

@Composable
fun PortfolioApp(vm: PortfolioViewModel = viewModel()) {
    var showNewEditor by rememberSaveable { mutableStateOf(false) }
    var editingHoldingId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    val currentMessage = vm.uiMessage
    LaunchedEffect(currentMessage?.id) {
        if (currentMessage != null) {
            snackbar.showSnackbar(currentMessage.text)
            vm.consumeMessage(currentMessage.id)
        }
    }

    val usdQuote = remember(vm.quotes) { activeUsdQuote(vm.quotes) }
    val fx = vm.fx
    val rows = remember(vm.holdings, vm.quotes, fx) { valued(vm.holdings, vm.quotes, fx) }
    val total = remember(rows) { rows.mapNotNull { it.toman }.fold(zero, BigDecimal::add) }
    val unknownCount = remember(rows) { rows.count { it.toman == null } }
    val categoryTotals = remember(rows) {
        categories.associateWith { category ->
            rows.filter { it.holding.type == category }
                .mapNotNull { it.toman }
                .fold(zero, BigDecimal::add)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("دارایی من", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "تنظیمات")
                    }
                },
                actions = {
                    IconButton(onClick = vm::refresh, enabled = !vm.busy && vm.initialized) {
                        if (vm.busy) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "دریافت قیمت روز")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 10.dp, bottom = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = {
                            editingHoldingId = null
                            showNewEditor = true
                        },
                        enabled = vm.initialized && !vm.loadFailed,
                        modifier = Modifier
                            .heightIn(min = 58.dp)
                            .widthIn(min = 228.dp),
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("افزودن دارایی", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (!vm.initialized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (vm.loadFailed) {
                    item {
                        LoadFailedCard(
                            errorText = vm.loadError
                                ?: "خواندن دارایی‌های ذخیره‌شده ناموفق بود.",
                            onRetry = vm::retryLoad,
                            onRequestReset = { showResetConfirm = true }
                        )
                    }
                }

                item {
                    PortfolioHeader(
                        total = total,
                        fx = fx,
                        usdQuote = usdQuote,
                        unknownCount = unknownCount
                    )
                }

                item {
                    AllocationCard(
                        categoryTotals = categoryTotals,
                        total = total,
                        unknownCount = unknownCount
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("دارایی‌ها", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "بیشترین ارزش",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (rows.isEmpty() && !vm.loadFailed) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("هنوز دارایی ثبت نکرده‌ای", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "با دکمهٔ پایین اولین دارایی را اضافه کن",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(rows, key = { it.holding.id }) { row ->
                    HoldingCard(row = row, fx = fx) {
                        showNewEditor = false
                        editingHoldingId = row.holding.id
                    }
                }
            }
        }
    }

    if (showNewEditor) {
        HoldingEditor(
            old = null,
            onDismiss = { showNewEditor = false },
            onSave = {
                vm.save(it)
                showNewEditor = false
            },
            onDelete = { showNewEditor = false }
        )
    }

    val editId = editingHoldingId
    if (editId != null) {
        val target = vm.holdings.find { it.id == editId }
        if (target != null) {
            HoldingEditor(
                old = target,
                onDismiss = { editingHoldingId = null },
                onSave = {
                    vm.save(it)
                    editingHoldingId = null
                },
                onDelete = {
                    vm.remove(it)
                    editingHoldingId = null
                }
            )
        } else {
            LaunchedEffect(editId) {
                editingHoldingId = null
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            savedKey = vm.apiKey,
            savedFx = vm.manualFx,
            hasCachedQuotes = vm.quotes.isNotEmpty(),
            onDismiss = { showSettings = false },
            onClearCache = { vm.clearCachedQuotes() },
            onSave = { key, rate ->
                vm.settings(key, rate)
                showSettings = false
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("بازنشانی داده‌های خراب") },
            text = {
                Text("فهرست دارایی‌های ذخیره‌شدهٔ فعلی پاک می‌شود تا بتوانی از نو دارایی ثبت کنی. این کار برگشت‌پذیر نیست.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        vm.resetCorruptedHoldings()
                    }
                ) {
                    Text("بازنشانی", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun LoadFailedCard(
    errorText: String,
    onRetry: () -> Unit,
    onRequestReset: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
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
                    Text("شروع تازه", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun PortfolioHeader(
    total: BigDecimal,
    fx: BigDecimal,
    usdQuote: Quote?,
    unknownCount: Int
) {
    val fxSubtitle = when {
        usdQuote != null -> {
            val stampSuffix = if (usdQuote.stamp.isNotBlank()) usdQuote.stamp else "قیمت دریافتی"
            "هر دلار ${money(fx)} تومان · $stampSuffix"
        }
        fx > zero -> "هر دلار ${money(fx)} تومان · نرخ دستی"
        else -> "نرخ دلار برای تبدیل موجود نیست"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ارزش کل دارایی‌ها",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "${money(total)} تومان",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (fx > zero) {
                "${usdAmount(total.divide(fx, 4, RoundingMode.HALF_UP))} دلار"
            } else {
                "— دلار"
            },
            style = MaterialTheme.typography.titleLarge,
            color = Mint
        )
        Spacer(Modifier.height(12.dp))
        if (unknownCount > 0) {
            Text(
                text = "جمع ناقص · $unknownCount دارایی بدون قیمت یا نرخ تبدیل",
                fontSize = 12.sp,
                color = palette[0],
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = fxSubtitle,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AllocationCard(
    categoryTotals: Map<String, BigDecimal>,
    total: BigDecimal,
    unknownCount: Int
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ترکیب دارایی‌ها", style = MaterialTheme.typography.titleMedium)
            categories.forEachIndexed { index, category ->
                val value = categoryTotals[category] ?: zero
                val percent = share(value, total)
                val fraction by animateFloatAsState(
                    targetValue = (percent.toFloat() / 100f).coerceIn(0f, 1f),
                    label = "allocation_$index"
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (total > zero) "${format(percent)}٪" else "—",
                            fontSize = 12.sp,
                            color = palette[index]
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette[index].copy(alpha = 0.13f))
                            .semantics {
                                contentDescription = "$category، ${format(percent)} درصد"
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette[index])
                        )
                    }
                }
            }
            if (unknownCount > 0) {
                Text(
                    text = "درصدها از دارایی‌های دارای ارزش مشخص محاسبه شده‌اند",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HoldingCard(
    row: Valued,
    fx: BigDecimal,
    onClick: () -> Unit
) {
    val h = row.holding
    val q = row.quote
    val change = q?.change

    val subtitleText = when {
        h.manual -> "قیمت دستی"
        q == null -> "بدون قیمت دریافتی"
        change == null -> "${q.period}: —"
        else -> {
            val sign = if (change > zero) "+" else ""
            val formatted = format(change.setScale(2, RoundingMode.HALF_UP))
            "\u2066$sign$formatted٪\u2069 · ${q.period}"
        }
    }

    val subtitleColor = when {
        h.manual || change == null || change.compareTo(zero) == 0 ->
            MaterialTheme.colorScheme.onSurfaceVariant
        change > zero -> Mint
        else -> NegativeRed
    }

    val missingReason = if (q?.unit == UNIT_USD && fx <= zero) {
        "نیاز به نرخ دلار"
    } else {
        "بدون قیمت"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetLogo(h)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = h.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        fontSize = 11.sp,
                        color = subtitleColor
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.widthIn(max = 176.dp)
                ) {
                    Text(
                        text = row.toman?.let(::money) ?: "نامشخص",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (row.toman != null) UNIT_TOMAN else missingReason,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${format(h.qty)} ${h.measure}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (q != null && q.unit == UNIT_USD && q.price > zero) {
                    Text(
                        text = "${usdAmount(q.price * h.qty)} دلار",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!h.manual && q != null && q.stamp.isNotBlank()) {
                Text(
                    text = "آخرین داده: ${q.stamp}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AssetLogo(h: Holding) {
    val categoryIndex = categories.indexOf(h.type).coerceAtLeast(0)
    val accent = if (h.key == "BTC") Color(0xFFF7931A) else palette[categoryIndex]
    val label = when (h.key) {
        "BTC" -> "₿"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "USDT" -> "₮"
        else -> when (categoryIndex) {
            0 -> "Au"
            2 -> "▥"
            else -> {
                val raw = h.key.ifBlank { h.name }.trim()
                val isAscii = raw.isNotEmpty() && raw.all { it.code < 128 }
                if (isAscii) raw.take(4) else raw.take(2)
            }
        }
    }
    val fontSize = when {
        label.length <= 1 -> 22.sp
        label.length == 2 -> 16.sp
        label.length == 3 -> 13.sp
        else -> 11.sp
    }

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        if (h.key == "ETH") {
            Canvas(Modifier.size(28.dp)) {
                val w = size.width
                val height = size.height
                val path = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w * 0.83f, height * 0.53f)
                    lineTo(w * 0.5f, height * 0.69f)
                    lineTo(w * 0.17f, height * 0.53f)
                    close()
                    moveTo(w * 0.17f, height * 0.6f)
                    lineTo(w * 0.5f, height)
                    lineTo(w * 0.83f, height * 0.6f)
                    lineTo(w * 0.5f, height * 0.77f)
                    close()
                }
                drawPath(path, accent)
            }
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun Choice(
    label: String,
    value: String,
    choices: List<String>,
    select: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = open,
        onExpandedChange = { open = it }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = open,
            onDismissRequest = { open = false }
        ) {
            choices.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        select(option)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
fun HoldingEditor(
    old: Holding?,
    onDismiss: () -> Unit,
    onSave: (Holding) -> Unit,
    onDelete: (Holding) -> Unit
) {
    var name by rememberSaveable(old?.id) { mutableStateOf(old?.name ?: "") }
    var key by rememberSaveable(old?.id) { mutableStateOf(old?.key ?: "") }
    var qty by rememberSaveable(old?.id) { mutableStateOf(old?.qty?.toPlainString() ?: "") }
    var category by rememberSaveable(old?.id) { mutableStateOf(old?.type ?: CATEGORY_GOLD) }
    var measure by rememberSaveable(old?.id) {
        mutableStateOf(old?.measure ?: defaultMeasureFor(old?.type ?: CATEGORY_GOLD))
    }
    var measureEdited by rememberSaveable(old?.id) { mutableStateOf(old != null) }
    var manual by rememberSaveable(old?.id) { mutableStateOf(old?.manual ?: false) }
    var price by rememberSaveable(old?.id) {
        mutableStateOf(old?.price?.takeIf { it > zero }?.toPlainString() ?: "")
    }
    var unit by rememberSaveable(old?.id) { mutableStateOf(old?.unit ?: UNIT_TOMAN) }
    var error by rememberSaveable(old?.id) { mutableStateOf<String?>(null) }
    var deleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (old == null) "افزودن دارایی" else "ویرایش دارایی",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن")
                }
            }

            Choice("نوع دارایی", category, categories) { newCategory ->
                if (newCategory != category) {
                    category = newCategory
                    error = null
                    if (!measureEdited) {
                        measure = defaultMeasureFor(newCategory)
                    }
                    if (old == null) {
                        if (newCategory == CATEGORY_OTHER) {
                            manual = true
                        } else if (manual && key.isBlank()) {
                            manual = false
                        }
                    }
                    val normalizedCurrentKey = symbol(key)
                    val belongsToNewCategory = presets[newCategory]
                        .orEmpty()
                        .any { it.second == normalizedCurrentKey }
                    if (!belongsToNewCategory && normalizedCurrentKey in allPresetKeys) {
                        key = ""
                    }
                }
            }

            val options = presets[category].orEmpty()
            if (options.isNotEmpty()) {
                val matchedLabel = options
                    .firstOrNull { it.second == symbol(key) }
                    ?.first
                    ?: "انتخاب دارایی"
                Choice("انتخاب سریع", matchedLabel, options.map { it.first }) { selected ->
                    val preset = options.first { it.first == selected }
                    name = preset.first
                    key = preset.second
                    measure = when {
                        category == CATEGORY_GOLD && preset.second.startsWith("IR_GOLD") -> "گرم"
                        category == CATEGORY_CURRENCY -> preset.first
                        category == CATEGORY_CRYPTO -> preset.second
                        else -> "عدد"
                    }
                    measureEdited = false
                    error = null
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                label = { Text("نام دارایی") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!manual) {
                OutlinedTextField(
                    value = key,
                    onValueChange = {
                        key = it
                        error = null
                    },
                    label = { Text("نماد منبع") },
                    supportingText = {
                        Text(
                            if (category == CATEGORY_STOCKS) {
                                "مثل رمپنا؛ قیمت آخرین معامله (و در نبود آن، پایانی) استفاده می‌شود"
                            } else {
                                "نماد با انتخاب سریع پر می‌شود"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = qty,
                    onValueChange = {
                        qty = it
                        error = null
                    },
                    label = { Text("مقدار / تعداد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = measure,
                    onValueChange = {
                        measure = it
                        measureEdited = true
                        error = null
                    },
                    label = { Text("واحد مقدار") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("قیمت را دستی وارد می‌کنم", modifier = Modifier.weight(1f))
                Switch(
                    checked = manual,
                    onCheckedChange = {
                        manual = it
                        error = null
                    }
                )
            }

            if (manual) {
                Choice("واحد قیمت", unit, listOf(UNIT_TOMAN, UNIT_USD)) {
                    unit = it
                    error = null
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = {
                        price = it
                        error = null
                    },
                    label = { Text("قیمت هر واحد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (category == CATEGORY_GOLD) {
                Text(
                    text = "طلا را بر حسب گرم ثبت کن. ارزش طلا بدون اجرت، مالیات و کارمزد محاسبه می‌شود.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    val parsedQty = number(qty)
                    val parsedPrice = if (manual) number(price) else zero
                    val normalizedKey = symbol(key)
                    if (
                        name.isBlank() ||
                        measure.isBlank() ||
                        parsedQty == null ||
                        parsedQty <= zero ||
                        (!manual && normalizedKey.isBlank()) ||
                        parsedPrice == null ||
                        (manual && parsedPrice <= zero)
                    ) {
                        error = "نام، مقدار مثبت و مشخصات قیمت را کامل کن."
                    } else {
                        onSave(
                            Holding(
                                id = old?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                key = normalizedKey,
                                qty = parsedQty,
                                measure = measure.trim(),
                                type = category,
                                manual = manual,
                                price = parsedPrice,
                                unit = unit
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("ذخیرهٔ دارایی")
            }

            if (old != null) {
                TextButton(
                    onClick = { deleteConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حذف دارایی", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (deleteConfirm && old != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            title = { Text("حذف دارایی") },
            text = { Text("${old.name} از فهرست حذف شود؟") },
            confirmButton = {
                TextButton(onClick = { onDelete(old) }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun SettingsDialog(
    savedKey: String,
    savedFx: String,
    hasCachedQuotes: Boolean,
    onDismiss: () -> Unit,
    onClearCache: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var key by rememberSaveable { mutableStateOf(savedKey) }
    var showKey by remember { mutableStateOf(false) }
    var fx by rememberSaveable { mutableStateOf(savedFx) }
    var fxError by remember { mutableStateOf(false) }
    var browserError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تنظیمات",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن")
                }
            }

            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("کلید رایگان BRSAPI") },
                visualTransformation = if (showKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(if (showKey) "مخفی" else "نمایش", fontSize = 12.sp)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = fx,
                onValueChange = {
                    fx = it
                    fxError = false
                },
                label = { Text("نرخ دستی دلار به تومان") },
                supportingText = {
                    Text(
                        if (fxError) {
                            "عدد مثبت معتبر وارد کن یا این کادر را خالی بگذار."
                        } else {
                            "اختیاری؛ نرخ دریافتی دلار در صورت وجود در کش اولویت دارد"
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = fxError,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "دارایی‌ها روی همین گوشی ذخیره می‌شوند. فقط قیمت‌های بازار از منبع دریافت می‌شوند و فهرست دارایی‌ها ارسال نمی‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = {
                    val opened = runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://brsapi.ir"))
                        )
                    }.isSuccess
                    browserError = if (opened) null else "مرورگری برای باز کردن سایت یافت نشد."
                }
            ) {
                Text("دریافت کلید از سایت منبع قیمت")
            }

            browserError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    val rate = number(fx)
                    if (fx.isNotBlank() && (rate == null || rate <= zero)) {
                        fxError = true
                    } else {
                        onSave(key, rate?.toPlainString() ?: "")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("ذخیرهٔ تنظیمات")
            }

            if (hasCachedQuotes) {
                HorizontalDivider()
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک کردن کش قیمت‌های دریافتی")
                }
            }

            Text(
                text = "دارایی من · نسخهٔ ۲.۰",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
