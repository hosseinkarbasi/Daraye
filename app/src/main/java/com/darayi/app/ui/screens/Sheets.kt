@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.darayi.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.darayi.app.CATEGORY_CRYPTO
import com.darayi.app.CATEGORY_CURRENCY
import com.darayi.app.CATEGORY_GOLD
import com.darayi.app.CATEGORY_OTHER
import com.darayi.app.CATEGORY_STOCKS
import com.darayi.app.Holding
import com.darayi.app.Quote
import com.darayi.app.UNIT_TOMAN
import com.darayi.app.UNIT_USD
import com.darayi.app.categories
import com.darayi.app.defaultMeasureFor
import com.darayi.app.money
import com.darayi.app.number
import com.darayi.app.persianDigits
import com.darayi.app.symbol
import com.darayi.app.ui.theme.DarayiColors
import com.darayi.app.usdAmount
import com.darayi.app.zero
import java.util.UUID

private val FieldShape = RoundedCornerShape(14.dp)

private val Presets: Map<String, List<Pair<String, String>>> = mapOf(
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

private val AllPresetKeys: Set<String> =
    Presets.values.flatten().map { it.second }.toSet()

@Composable
private fun ChoiceField(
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
            shape = FieldShape,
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
fun HoldingEditorSheet(
    old: Holding?,
    quote: Quote?,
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
        containerColor = DarayiColors.Surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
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

            if (old != null && !old.manual && quote != null && quote.price > zero) {
                val unitPriceText = if (quote.unit == UNIT_USD) {
                    "${usdAmount(quote.price)} دلار"
                } else {
                    "${money(quote.price)} تومان"
                }
                val stampPart = if (quote.stamp.isNotBlank()) {
                    " · ${persianDigits(quote.stamp)}"
                } else {
                    ""
                }
                Surface(
                    shape = FieldShape,
                    color = DarayiColors.SurfaceCard,
                    border = BorderStroke(1.dp, DarayiColors.CardBorder)
                ) {
                    Text(
                        text = "قیمت هر واحد: $unitPriceText$stampPart",
                        style = MaterialTheme.typography.labelMedium,
                        color = DarayiColors.TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            ChoiceField("نوع دارایی", category, categories) { newCategory ->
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
                    val belongsToNewCategory = Presets[newCategory]
                        .orEmpty()
                        .any { it.second == normalizedCurrentKey }
                    if (!belongsToNewCategory && normalizedCurrentKey in AllPresetKeys) {
                        key = ""
                    }
                }
            }

            val options = Presets[category].orEmpty()
            if (options.isNotEmpty()) {
                val matchedLabel = options
                    .firstOrNull { it.second == symbol(key) }
                    ?.first
                    ?: "انتخاب سریع دارایی"
                ChoiceField("انتخاب سریع", matchedLabel, options.map { it.first }) { selected ->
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
                shape = FieldShape,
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
                    shape = FieldShape,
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
                    shape = FieldShape,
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
                    shape = FieldShape,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = FieldShape,
                color = DarayiColors.SurfaceCard,
                border = BorderStroke(1.dp, DarayiColors.CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "قیمت را دستی وارد می‌کنم",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = manual,
                        onCheckedChange = {
                            manual = it
                            error = null
                        }
                    )
                }
            }

            if (manual) {
                ChoiceField("واحد قیمت", unit, listOf(UNIT_TOMAN, UNIT_USD)) {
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
                    shape = FieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (category == CATEGORY_GOLD) {
                Text(
                    text = "طلا را بر حسب گرم ثبت کن. ارزش طلا بدون اجرت، مالیات و کارمزد محاسبه می‌شود.",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarayiColors.TextSecondary
                )
            }

            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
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
                    .heightIn(min = 54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("ذخیرهٔ دارایی", style = MaterialTheme.typography.titleSmall)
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
            containerColor = DarayiColors.SurfaceElevated,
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
fun SettingsSheet(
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
        containerColor = DarayiColors.Surface,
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
                shape = FieldShape,
                visualTransformation = if (showKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(
                            text = if (showKey) "مخفی" else "نمایش",
                            style = MaterialTheme.typography.labelMedium
                        )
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
                shape = FieldShape,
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

            Surface(
                shape = FieldShape,
                color = DarayiColors.SurfaceCard,
                border = BorderStroke(1.dp, DarayiColors.CardBorder)
            ) {
                Text(
                    text = "دارایی‌ها فقط روی همین گوشی ذخیره می‌شوند. تنها قیمت‌های بازار از منبع دریافت می‌شوند و هیچ اطلاعاتی از سبد تو ارسال نمی‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarayiColors.TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }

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
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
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
                    .heightIn(min = 54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("ذخیرهٔ تنظیمات", style = MaterialTheme.typography.titleSmall)
            }

            if (hasCachedQuotes) {
                HorizontalDivider(color = DarayiColors.CardBorder)
                OutlinedButton(
                    onClick = onClearCache,
                    shape = FieldShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک کردن کش قیمت‌های دریافتی")
                }
            }

            Text(
                text = "دارایی من · نسخهٔ ۲.۱",
                style = MaterialTheme.typography.labelSmall,
                color = DarayiColors.TextMuted
            )
        }
    }
}
