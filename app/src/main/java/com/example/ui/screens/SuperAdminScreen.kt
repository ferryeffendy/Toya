package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.SuperAdminActivityFilter
import com.example.data.repository.SuperAdminDepotSortOption
import com.example.data.repository.SuperAdminRepository
import com.example.data.repository.SuperAdminRoleFilter
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.SuperAdminDepotCard
import com.example.ui.components.SuperAdminDepotDetailSheet
import com.example.ui.components.SuperAdminGlobalQuotaCard
import com.example.ui.components.SuperAdminHeroCard
import com.example.ui.components.SuperAdminLimitNoticeBanner
import com.example.ui.components.SuperAdminStatusStateCard
import com.example.ui.components.SuperAdminTopQuotaCard
import com.example.ui.components.SuperAdminUserCard
import com.example.ui.components.SuperAdminVersionAdoptionCard
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.ToyaSearchBar
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.icons.Analytics
import com.example.ui.icons.ErrorOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.People
import com.example.ui.icons.Sort
import com.example.ui.icons.Storefront
import com.example.ui.screens.settings.SettingsSectionTitle
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.viewmodel.SuperAdminViewModel
import com.example.viewmodel.ToyaViewModel

@Composable
fun SuperAdminScreen(
    toyaViewModel: ToyaViewModel,
    superAdminViewModel: SuperAdminViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by superAdminViewModel.uiState.collectAsStateWithLifecycle()
    val detailState by superAdminViewModel.detailState.collectAsStateWithLifecycle()
    val extendedColors = MaterialTheme.toyaColors

    val overviewTabLabel = stringResource(R.string.super_admin_tab_overview)
    val depotTabLabel = stringResource(R.string.super_admin_tab_depots)
    val userTabLabel = stringResource(R.string.super_admin_tab_users)

    val tabItems = remember(
        overviewTabLabel,
        depotTabLabel,
        userTabLabel,
        uiState.overview?.totalDepots,
        uiState.overview?.totalUsers
    ) {
        listOf(
            ToyaTabPillItem(
                label = overviewTabLabel,
                testTag = "tab_super_admin_overview",
                icon = IconixtoIcons.Linear.Analytics
            ),
            ToyaTabPillItem(
                label = depotTabLabel,
                badgeCount = uiState.overview?.totalDepots ?: 0,
                testTag = "tab_super_admin_depots",
                icon = IconixtoIcons.Linear.Storefront
            ),
            ToyaTabPillItem(
                label = userTabLabel,
                badgeCount = uiState.overview?.totalUsers ?: 0,
                testTag = "tab_super_admin_users",
                icon = IconixtoIcons.Linear.People
            )
        )
    }

    val activityFilters = listOf(
        SuperAdminActivityFilter.ALL to R.string.super_admin_filter_all,
        SuperAdminActivityFilter.ACTIVE_24H to R.string.super_admin_filter_active_24h,
        SuperAdminActivityFilter.ACTIVE_7D to R.string.super_admin_filter_active_7d,
        SuperAdminActivityFilter.INACTIVE to R.string.super_admin_filter_inactive
    )

    val depotSortOptions = listOf(
        SuperAdminDepotSortOption.LAST_ACTIVE to R.string.super_admin_sort_active,
        SuperAdminDepotSortOption.QUOTA_DESC to R.string.super_admin_sort_quota,
        SuperAdminDepotSortOption.NEWEST_REGISTERED to R.string.super_admin_sort_newest,
        SuperAdminDepotSortOption.MOST_STAFF to R.string.super_admin_sort_staff
    )

    val roleFilters = listOf(
        SuperAdminRoleFilter.ALL to R.string.super_admin_role_filter_all,
        SuperAdminRoleFilter.OWNER to R.string.super_admin_role_filter_owner,
        SuperAdminRoleFilter.STAFF to R.string.super_admin_role_filter_staff
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideLayout = maxWidth >= ToyaBreakpoint.mediumMax

        when {
            uiState.isLoading && uiState.overview == null -> {
                ListCardSkeletonColumn(
                    itemCount = 5,
                    message = stringResource(R.string.super_admin_loading_message),
                    modifier = Modifier
                        .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                        .testTag("super_admin_loading_skeleton")
                )
            }

            uiState.errorMessage != null && uiState.overview == null -> {
                Box(
                    modifier = Modifier
                        .widthIn(max = ToyaBreakpoint.mediumMax)
                        .fillMaxWidth()
                        .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 24.dp)
                ) {
                    SuperAdminStatusStateCard(
                        icon = IconixtoIcons.Linear.ErrorOutline,
                        iconTint = extendedColors.danger,
                        title = stringResource(R.string.super_admin_error_title),
                        subtitle = uiState.errorMessage.orEmpty(),
                        actionLabel = stringResource(R.string.super_admin_error_retry),
                        onAction = { superAdminViewModel.refresh(isManual = true) }
                    )
                }
            }

            else -> {
                val overview = uiState.overview
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                        .testTag("super_admin_list"),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = ToyaSpacing.pageTop,
                        bottom = ToyaSpacing.listBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                ) {
                    item(key = "super_admin_tabs") {
                        ToyaAdaptiveTabPillRow(
                            items = tabItems,
                            selectedIndex = uiState.selectedTabIndex,
                            onSelect = { superAdminViewModel.selectTab(it) },
                            horizontalPadding = 0.dp,
                            verticalPadding = 0.dp
                        )
                    }

                    if (uiState.errorMessage != null && overview != null) {
                        item(key = "super_admin_inline_error") {
                            SuperAdminStatusStateCard(
                                icon = IconixtoIcons.Linear.ErrorOutline,
                                iconTint = extendedColors.danger,
                                title = stringResource(R.string.super_admin_error_title),
                                subtitle = uiState.errorMessage.orEmpty(),
                                actionLabel = stringResource(R.string.super_admin_error_retry),
                                onAction = { superAdminViewModel.refresh(isManual = true) }
                            )
                        }
                    }

                    when (uiState.selectedTabIndex) {
                        // TAB 0: RINGKASAN (Hero Pure Azure + Kuota Spark Global + Adopsi Versi + Top Kuota)
                        0 -> {
                            if (overview != null) {
                                item(key = "super_admin_hero") {
                                    SuperAdminHeroCard(
                                        overview = overview,
                                        isRefreshing = uiState.isRefreshing,
                                        onRefresh = { superAdminViewModel.refresh(isManual = true) }
                                    )
                                }

                                if (overview.isTruncated) {
                                    item(key = "super_admin_limit_notice") {
                                        SuperAdminLimitNoticeBanner(
                                            depotLimit = SuperAdminRepository.MAX_DEPOTS_LIMIT,
                                            userLimit = SuperAdminRepository.MAX_USERS_LIMIT
                                        )
                                    }
                                }

                                item(key = "super_admin_section_telemetry") {
                                    SettingsSectionTitle(
                                        title = stringResource(R.string.super_admin_section_telemetry),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                if (isWideLayout) {
                                    item(key = "super_admin_overview_wide_grid") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                                            ) {
                                                SuperAdminGlobalQuotaCard(
                                                    globalQuota = uiState.globalQuota,
                                                    isScanning = uiState.isScanningAllQuotas,
                                                    scanDone = uiState.scanProgressDone,
                                                    scanTotal = uiState.scanProgressTotal,
                                                    sessionEstimatedReads = uiState.sessionEstimatedReads,
                                                    onScanAll = { force -> superAdminViewModel.scanAllDepotQuotas(force) }
                                                )
                                                SuperAdminVersionAdoptionCard(overview = overview)
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                                            ) {
                                                SuperAdminTopQuotaCard(
                                                    topQuotaDepots = uiState.topQuotaDepots,
                                                    onSelectDepot = { superAdminViewModel.openDepotDetail(it) },
                                                    onViewAllDepots = {
                                                        superAdminViewModel.selectDepotSortOption(SuperAdminDepotSortOption.QUOTA_DESC)
                                                        superAdminViewModel.selectTab(1)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    item(key = "super_admin_global_quota") {
                                        SuperAdminGlobalQuotaCard(
                                            globalQuota = uiState.globalQuota,
                                            isScanning = uiState.isScanningAllQuotas,
                                            scanDone = uiState.scanProgressDone,
                                            scanTotal = uiState.scanProgressTotal,
                                            sessionEstimatedReads = uiState.sessionEstimatedReads,
                                            onScanAll = { force -> superAdminViewModel.scanAllDepotQuotas(force) }
                                        )
                                    }
                                    item(key = "super_admin_section_release") {
                                        SettingsSectionTitle(
                                            title = stringResource(R.string.super_admin_section_release),
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                    item(key = "super_admin_version_adoption") {
                                        SuperAdminVersionAdoptionCard(overview = overview)
                                    }
                                    item(key = "super_admin_top_quota") {
                                        SuperAdminTopQuotaCard(
                                            topQuotaDepots = uiState.topQuotaDepots,
                                            onSelectDepot = { superAdminViewModel.openDepotDetail(it) },
                                            onViewAllDepots = {
                                                superAdminViewModel.selectDepotSortOption(SuperAdminDepotSortOption.QUOTA_DESC)
                                                superAdminViewModel.selectTab(1)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // TAB 1: DEPOT (Daftar Depot + Kuota Firestore Per Depot + Sortir)
                        1 -> {
                            item(key = "super_admin_depot_search") {
                                ToyaSearchBar(
                                    query = uiState.searchQuery,
                                    onQueryChange = { superAdminViewModel.updateSearchQuery(it) },
                                    placeholder = stringResource(R.string.super_admin_search_depots_placeholder),
                                    testTag = "input_super_admin_search",
                                    resultCount = if (uiState.searchQuery.isNotBlank()) uiState.filteredDepots.size else null
                                )
                            }

                            item(key = "super_admin_depot_filters_block") {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(activityFilters, key = { it.first.name }) { (filter, labelRes) ->
                                            ToyaFilterPill(
                                                label = stringResource(labelRes),
                                                selected = uiState.activityFilter == filter,
                                                onClick = { superAdminViewModel.selectActivityFilter(filter) },
                                                modifier = Modifier.testTag("filter_super_admin_${filter.name.lowercase()}")
                                            )
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(depotSortOptions, key = { it.first.name }) { (option, labelRes) ->
                                            ToyaFilterPill(
                                                label = stringResource(labelRes),
                                                selected = uiState.depotSortOption == option,
                                                leadingIcon = IconixtoIcons.Linear.Sort,
                                                selectedContainerColor = extendedColors.pastelBlueCard,
                                                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                                onClick = { superAdminViewModel.selectDepotSortOption(option) },
                                                modifier = Modifier.testTag("sort_super_admin_${option.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }

                            if (overview != null && uiState.filteredDepots.isNotEmpty()) {
                                item(key = "super_admin_depot_count_hint") {
                                    Text(
                                        text = stringResource(
                                            R.string.super_admin_results_count_depots,
                                            uiState.filteredDepots.size,
                                            overview.totalDepots
                                        ),
                                        style = ToyaOperationalTypography.metaLabel,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }

                            if (uiState.filteredDepots.isEmpty()) {
                                item(key = "super_admin_empty_depots") {
                                    ToyaEmptyState(
                                        emptyType = ToyaEmptyType.DEPOT,
                                        title = stringResource(R.string.super_admin_empty_depots_title),
                                        compact = true
                                    )
                                }
                            } else {
                                items(
                                    items = uiState.filteredDepots,
                                    key = { "depot_${it.depotId}" }
                                ) { depot ->
                                    SuperAdminDepotCard(
                                        item = depot,
                                        quotaSummary = uiState.depotQuotaMap[depot.depotId],
                                        isLoadingQuota = uiState.loadingQuotaDepotIds.contains(depot.depotId),
                                        searchQuery = uiState.searchQuery,
                                        onClick = { superAdminViewModel.openDepotDetail(depot) }
                                    )
                                }
                            }
                        }

                        // TAB 2: PENGGUNA (Owner & Staff + Filter Peran + Peringatan Versi Lama)
                        else -> {
                            item(key = "super_admin_user_search") {
                                ToyaSearchBar(
                                    query = uiState.searchQuery,
                                    onQueryChange = { superAdminViewModel.updateSearchQuery(it) },
                                    placeholder = stringResource(R.string.super_admin_search_users_placeholder),
                                    testTag = "input_super_admin_search",
                                    resultCount = if (uiState.searchQuery.isNotBlank()) uiState.filteredUsers.size else null
                                )
                            }

                            item(key = "super_admin_user_filters_block") {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(roleFilters, key = { it.first.name }) { (role, labelRes) ->
                                            ToyaFilterPill(
                                                label = stringResource(labelRes),
                                                selected = uiState.roleFilter == role,
                                                selectedContainerColor = extendedColors.pastelBlueCard,
                                                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                                onClick = { superAdminViewModel.selectRoleFilter(role) },
                                                modifier = Modifier.testTag("role_super_admin_${role.name.lowercase()}")
                                            )
                                        }
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(activityFilters, key = { it.first.name }) { (filter, labelRes) ->
                                            ToyaFilterPill(
                                                label = stringResource(labelRes),
                                                selected = uiState.activityFilter == filter,
                                                onClick = { superAdminViewModel.selectActivityFilter(filter) },
                                                modifier = Modifier.testTag("filter_super_admin_${filter.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }

                            if (overview != null && uiState.filteredUsers.isNotEmpty()) {
                                item(key = "super_admin_user_count_hint") {
                                    Text(
                                        text = stringResource(
                                            R.string.super_admin_results_count_users,
                                            uiState.filteredUsers.size,
                                            overview.totalUsers
                                        ),
                                        style = ToyaOperationalTypography.metaLabel,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }

                            if (uiState.filteredUsers.isEmpty()) {
                                item(key = "super_admin_empty_users") {
                                    ToyaEmptyState(
                                        emptyType = ToyaEmptyType.PELANGGAN,
                                        title = stringResource(R.string.super_admin_empty_users_title),
                                        compact = true
                                    )
                                }
                            } else {
                                val latestVersion = overview?.latestDetectedVersion.orEmpty()
                                items(
                                    items = uiState.filteredUsers,
                                    key = { "user_${it.uid}" }
                                ) { user ->
                                    SuperAdminUserCard(
                                        item = user,
                                        latestDetectedVersion = latestVersion,
                                        searchQuery = uiState.searchQuery
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (detailState.depot != null) {
        SuperAdminDepotDetailSheet(
            state = detailState,
            onRetryStats = { superAdminViewModel.retryDepotUsageStats() },
            onCopySummary = { depot ->
                val summaryText = superAdminViewModel.buildDepotSummaryText(depot, detailState.quotaSummary)
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (clipboard != null) {
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText(
                            context.getString(R.string.super_admin_detail_title),
                            summaryText
                        )
                    )
                    toyaViewModel.showSnackbar(context.getString(R.string.super_admin_summary_copied))
                }
            },
            onWhatsAppOwner = { rawPhone ->
                val normalized = normalizePhoneForWhatsApp(rawPhone)
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized"))
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    toyaViewModel.showSnackbar(context.getString(R.string.super_admin_whatsapp_intent_error))
                }
            },
            onEmailOwner = { email ->
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:${Uri.encode(email)}")
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    toyaViewModel.showSnackbar(context.getString(R.string.super_admin_email_intent_error))
                }
            },
            onDismiss = { superAdminViewModel.dismissDepotDetail() }
        )
    }
}

private fun normalizePhoneForWhatsApp(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}
