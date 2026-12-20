@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.darayi.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.darayi.app.HoldingSort
import com.darayi.app.PortfolioViewModel
import com.darayi.app.activeUsdQuote
import com.darayi.app.categories
import com.darayi.app.portfolioDailyChange
import com.darayi.app.quoteFor
import com.darayi.app.ui.components.AllocationSummaryCard
import com.darayi.app.ui.components.CategoryFilterBar
import com.darayi.app.ui.components.EmptyPortfolioState
import com.darayi.app.ui.components.HoldingListItem
import com.darayi.app.ui.components.LoadFailedCard
import com.darayi.app.ui.components.PortfolioHeroCard
import com.darayi.app.ui.components.PrivacyEyeIcon
import com.darayi.app.ui.theme.DarayiColors
import com.darayi.app.valued
import com.darayi.app.zero
import java.math.BigDecimal

@Composable
fun PortfolioScreen(vm: PortfolioViewModel = viewModel()) {
    var showNewEditor by rememberSaveable { mutableStateOf(false) }
    var editingHoldingId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOrdinal by rememberSaveable { mutableStateOf(HoldingSort.VALUE_DESC.ordinal) }

    val sort = HoldingSort.entries.getOrElse(sortOrdinal) { HoldingSort.VALUE_DESC }
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    val isFabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80
        }
    }

    val currentMessage = vm.uiMessage
    LaunchedEffect(currentMessage?.id) {
        if (currentMessage != null) {
            snackbar.showSnackbar(currentMessage.text)
            vm.consumeMessage(currentMessage.id)
        }
    }

    val usdQuote = remember(vm.quotes) { activeUsdQuote(vm.quotes) }
    val fx = vm.fx
    val allRows = remember(vm.holdings, vm.quotes, fx, sort) {
        valued(vm.holdings, vm.quotes, fx, sort)
    }
    val total = remember(allRows) {
        allRows.mapNotNull { it.toman }.fold(zero, BigDecimal::add)
    }
    val unknownCount = remember(allRows) {
        allRows.count { it.toman == null }
    }
    val dailyChange = remember(allRows) {
        portfolioDailyChange(allRows)
    }
    val categoryTotals = remember(allRows) {
        categories.associateWith { category ->
            allRows.filter { it.holding.type == category }
                .mapNotNull { it.toman }
                .fold(zero, BigDecimal::add)
        }
    }
    val categoryCounts = remember(allRows) {
        categories.associateWith { category ->
            allRows.count { it.holding.type == category }
        }
    }

    // Reset filter if the selected category no longer has any holdings
    LaunchedEffect(categoryCounts, selectedCategory) {
        val current = selectedCategory
        if (current != null && (categoryCounts[current] ?: 0) == 0) {
            selectedCategory = null
        }
    }

    val visibleRows = remember(allRows, selectedCategory) {
        val filter = selectedCategory
        if (filter == null) allRows else allRows.filter { it.holding.type == filter }
    }

    Scaffold(
        containerColor = DarayiColors.Background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "دارایی من",
                        style = MaterialTheme.typography.titleMedium,
                        color = DarayiColors.TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "تنظیمات",
                            tint = DarayiColors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.toggleHideBalances()
                        }
                    ) {
                        PrivacyEyeIcon(
                            hidden = vm.hideBalances,
                            tint = if (vm.hideBalances) DarayiColors.Mint else DarayiColors.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.refresh()
                        },
                        enabled = !vm.busy && vm.initialized
                    ) {
                        if (vm.busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = DarayiColors.Mint
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "دریافت قیمت روز",
                                tint = DarayiColors.TextSecondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarayiColors.Background
                )
            )
        },
        floatingActionButton = {
            if (vm.initialized && !vm.loadFailed) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingHoldingId = null
                        showNewEditor = true
                    },
                    expanded = isFabExpanded,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = "افزودن دارایی",
                            style = MaterialTheme.typography.titleSmall
                        )
                    },
                    containerColor = DarayiColors.Mint,
                    contentColor = DarayiColors.OnMint,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.navigationBarsPadding()
                )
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
                CircularProgressIndicator(color = DarayiColors.Mint)
            }
        } else {
            PullToRefreshBox(
                isRefreshing = vm.busy,
                onRefresh = vm::refresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                        bottom = 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (vm.loadFailed) {
                        item(key = "load_failed") {
                            LoadFailedCard(
                                errorText = vm.loadError
                                    ?: "خواندن دارایی‌های ذخیره‌شده ناموفق بود.",
                                onRetry = vm::retryLoad,
                                onRequestReset = { showResetConfirm = true }
                            )
                        }
                    }

                    item(key = "hero") {
                        PortfolioHeroCard(
                            total = total,
                            fx = fx,
                            usdQuote = usdQuote,
                            dailyChange = dailyChange,
                            unknownCount = unknownCount,
                            hideBalances = vm.hideBalances
                        )
                    }

                    if (allRows.isNotEmpty()) {
                        item(key = "allocation") {
                            AllocationSummaryCard(
                                categoryTotals = categoryTotals,
                                total = total,
                                holdingCount = allRows.size,
                                unknownCount = unknownCount
                            )
                        }

                        item(key = "filter_bar") {
                            CategoryFilterBar(
                                selectedCategory = selectedCategory,
                                categoryCounts = categoryCounts,
                                sort = sort,
                                onSelectCategory = { selectedCategory = it },
                                onCycleSort = {
                                    sortOrdinal = (sortOrdinal + 1) % HoldingSort.entries.size
                                }
                            )
                        }
                    }

                    if (allRows.isEmpty() && !vm.loadFailed) {
                        item(key = "empty") {
                            EmptyPortfolioState()
                        }
                    }

                    items(visibleRows, key = { it.holding.id }) { row ->
                        HoldingListItem(
                            row = row,
                            fx = fx,
                            hideBalances = vm.hideBalances,
                            onClick = {
                                showNewEditor = false
                                editingHoldingId = row.holding.id
                            }
                        )
                    }
                }
            }
        }
    }

    if (showNewEditor) {
        HoldingEditorSheet(
            old = null,
            quote = null,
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
            HoldingEditorSheet(
                old = target,
                quote = quoteFor(target, vm.quotes),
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
        SettingsSheet(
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
            containerColor = DarayiColors.SurfaceElevated,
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
