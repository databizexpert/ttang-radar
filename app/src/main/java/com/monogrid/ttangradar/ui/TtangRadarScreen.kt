package com.monogrid.ttangradar.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.monogrid.ttangradar.BuildConfig
import com.monogrid.ttangradar.R
import com.monogrid.ttangradar.ads.InterstitialAdManager
import com.monogrid.ttangradar.data.CATEGORY_ALL
import com.monogrid.ttangradar.data.CATEGORY_ETC
import com.monogrid.ttangradar.data.CATEGORY_FLIGHT
import com.monogrid.ttangradar.data.CATEGORY_HOTEL
import com.monogrid.ttangradar.data.CATEGORY_OVERSEAS_HOTEL
import com.monogrid.ttangradar.data.CATEGORY_SAVED
import com.monogrid.ttangradar.data.CATEGORY_TICKET
import com.monogrid.ttangradar.data.Deal
import com.monogrid.ttangradar.data.DealRepository
import com.monogrid.ttangradar.data.FeedResult
import com.monogrid.ttangradar.data.SavedDealsStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TabSpec(val id: String, val label: String)

@Composable
fun TtangRadarScreen(activity: Activity) {
    val context = LocalContext.current
    val repository = remember { DealRepository(context.applicationContext) }
    val savedStore = remember { SavedDealsStore(context.applicationContext) }
    val adManager = remember { InterstitialAdManager() }
    val scope = rememberCoroutineScope()

    var deals by remember { mutableStateOf<List<Deal>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var fromRemote by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf(0L) }
    var selectedTab by remember { mutableStateOf(CATEGORY_ALL) }
    var savedIds by remember { mutableStateOf(savedStore.ids()) }
    var detailDeal by remember { mutableStateOf<Deal?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    fun load(forceRemote: Boolean, isRefresh: Boolean) {
        if (isRefresh) {
            if (refreshing || loading) return
            refreshing = true
            // 새로고침도 전면 광고 빈도 제한 이벤트(3회당 1회)에 포함된다.
            adManager.onUserEvent(activity)
        } else {
            loading = true
        }
        scope.launch {
            when (val result = repository.load(forceRemote = forceRemote)) {
                is FeedResult.Success -> {
                    deals = result.deals
                    fromRemote = result.fromRemote
                    notice = null
                }
                is FeedResult.Error -> {
                    if (result.fallback.isNotEmpty()) {
                        deals = result.fallback
                    }
                    fromRemote = false
                    notice = if (result.fallback.isEmpty()) {
                        result.message
                    } else {
                        "최신 피드를 불러오지 못해 저장된 목록을 표시합니다. (${result.message})"
                    }
                }
            }
            lastUpdated = repository.lastUpdated()
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(Unit) {
        adManager.preload(context.applicationContext)
        load(forceRemote = true, isRefresh = false)
    }

    val tabs = listOf(
        TabSpec(CATEGORY_ALL, stringResource(R.string.tab_all)),
        TabSpec(CATEGORY_OVERSEAS_HOTEL, stringResource(R.string.tab_overseas_hotel)),
        TabSpec(CATEGORY_HOTEL, stringResource(R.string.tab_hotel)),
        TabSpec(CATEGORY_FLIGHT, stringResource(R.string.tab_flight)),
        TabSpec(CATEGORY_TICKET, stringResource(R.string.tab_ticket)),
        TabSpec(CATEGORY_ETC, stringResource(R.string.tab_etc)),
        TabSpec(CATEGORY_SAVED, stringResource(R.string.tab_saved))
    )

    val visibleDeals = remember(deals, selectedTab, savedIds) {
        when (selectedTab) {
            CATEGORY_ALL -> deals
            CATEGORY_SAVED -> deals.filter { it.id in savedIds }
            else -> deals.filter { it.category == selectedTab && it.passesStarFilter }
        }
    }

    val tabCounts = remember(deals, savedIds) {
        mapOf(
            CATEGORY_ALL to deals.size,
            CATEGORY_OVERSEAS_HOTEL to deals.count { it.category == CATEGORY_OVERSEAS_HOTEL && it.passesStarFilter },
            CATEGORY_HOTEL to deals.count { it.category == CATEGORY_HOTEL && it.passesStarFilter },
            CATEGORY_FLIGHT to deals.count { it.category == CATEGORY_FLIGHT },
            CATEGORY_TICKET to deals.count { it.category == CATEGORY_TICKET },
            CATEGORY_ETC to deals.count { it.category == CATEGORY_ETC },
            CATEGORY_SAVED to deals.count { it.id in savedIds }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // ★ 하단 고정 배너 광고 (Google AdMob)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    BannerAd()
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Header(
                dealCount = deals.size,
                fromRemote = fromRemote,
                lastUpdated = lastUpdated,
                refreshing = refreshing,
                onRefresh = { load(forceRemote = true, isRefresh = true) },
                onOpenSettings = { showSettings = true }
            )
            TabsRow(
                tabs = tabs,
                selected = selectedTab,
                counts = tabCounts,
                onSelect = { selectedTab = it }
            )
            notice?.let { text ->
                NoticeBar(text)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    loading && deals.isEmpty() -> LoadingView()
                    visibleDeals.isEmpty() -> EmptyView(isSavedTab = selectedTab == CATEGORY_SAVED)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleDeals, key = { it.id }) { deal ->
                            DealCard(
                                deal = deal,
                                isSaved = deal.id in savedIds,
                                onOpen = {
                                    detailDeal = deal
                                    // 딜 상세 열기도 전면 광고 빈도 제한 이벤트에 포함된다.
                                    adManager.onUserEvent(activity)
                                },
                                onToggleSave = { savedIds = savedStore.toggle(deal.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    detailDeal?.let { deal ->
        DealDetailDialog(
            deal = deal,
            isSaved = deal.id in savedIds,
            onToggleSave = { savedIds = savedStore.toggle(deal.id) },
            onOpenLink = { openExternal(context, deal.url) },
            onDismiss = { detailDeal = null }
        )
    }

    if (showSettings) {
        NotificationSettingsSheet(onDismiss = { showSettings = false })
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 광고
// ─────────────────────────────────────────────────────────────────────────────

/**
 * 하단 고정 배너 광고.
 * 광고 단위 ID 는 BuildConfig.ADMOB_BANNER_ID (기본값: Google 공식 테스트 ID).
 */
@Composable
private fun BannerAd() {
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                setAdSize(AdSize.BANNER)
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// 상단 헤더 · 탭 · 안내
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun Header(
    dealCount: Int,
    fromRemote: Boolean,
    lastUpdated: Long,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF14181F), Color(0xFF232A35)))
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "해외·국내 숙소, 항공권, 입장권 핫딜을 한눈에" +
                        if (dealCount > 0) " · ${dealCount}개 딜" else "",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = feedStatusText(fromRemote, lastUpdated),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "알림 · 리포팅 설정",
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(8.dp))
            if (refreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

private fun feedStatusText(fromRemote: Boolean, lastUpdated: Long): String {
    if (lastUpdated <= 0L) {
        return "기본 번들 데이터 표시 중"
    }
    val time = SimpleDateFormat("M월 d일 HH:mm", Locale.KOREA).format(Date(lastUpdated))
    return if (fromRemote) "실시간 피드 · $time 업데이트" else "오프라인 캐시 · $time 기준"
}

@Composable
private fun TabsRow(
    tabs: List<TabSpec>,
    selected: String,
    counts: Map<String, Int>,
    onSelect: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs, key = { it.id }) { tab ->
            val active = tab.id == selected
            val background = if (active) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.surface
            }
            val foreground = if (active) {
                MaterialTheme.colorScheme.onSecondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(background)
                    .clickable { onSelect(tab.id) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tab.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = foreground
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${counts[tab.id] ?: 0}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = foreground.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun NoticeBar(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun LoadingView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "땡처리 딜을 불러오는 중…",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyView(isSavedTab: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(if (isSavedTab) R.string.empty_saved else R.string.empty_deals),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 딜 카드
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DealCard(
    deal: Deal,
    isSaved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onOpen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Badge(
                            text = deal.categoryLabel,
                            background = MaterialTheme.colorScheme.surfaceVariant,
                            foreground = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (deal.stars.isNotBlank()) {
                            Badge(
                                text = "★ ${deal.stars}",
                                background = MaterialTheme.colorScheme.surfaceVariant,
                                foreground = Color(0xFFC97A00)
                            )
                        }
                        if (deal.source.isNotBlank()) {
                            Badge(
                                text = deal.source,
                                background = MaterialTheme.colorScheme.surfaceVariant,
                                foreground = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = deal.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (deal.location.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = deal.location,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(
                            if (isSaved) R.string.action_unsave else R.string.action_save
                        ),
                        tint = if (isSaved) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            PriceBox(deal = deal)

            if (deal.note.isNotBlank()) {
                Text(
                    text = deal.note,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.action_detail),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "→",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PriceBox(deal: Deal) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = deal.dealPrice,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (deal.origPrice.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = deal.origPrice,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
            if (deal.schedule.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = deal.schedule,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (deal.discount.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = deal.discount,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
        }
    }
}

@Composable
private fun Badge(text: String, background: Color, foreground: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = foreground,
            maxLines = 1
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 딜 상세 (바텀시트 형태 다이얼로그)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DealDetailDialog(
    deal: Deal,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenLink: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Badge(
                            text = deal.categoryLabel,
                            background = MaterialTheme.colorScheme.surfaceVariant,
                            foreground = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (deal.stars.isNotBlank()) {
                            Badge(
                                text = "★ ${deal.stars}",
                                background = MaterialTheme.colorScheme.surfaceVariant,
                                foreground = Color(0xFFC97A00)
                            )
                        }
                        if (deal.source.isNotBlank()) {
                            Badge(
                                text = "출처 · ${deal.source}",
                                background = MaterialTheme.colorScheme.surfaceVariant,
                                foreground = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = deal.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 27.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (deal.location.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = deal.location,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    PriceBox(deal = deal)

                    if (deal.discount.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "할인 · ${deal.discount}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (deal.schedule.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        DetailRow(label = "일정", value = deal.schedule)
                    }
                    if (deal.note.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        DetailRow(label = "상세 정보", value = deal.note)
                    }
                    if (deal.url.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        DetailRow(label = "링크", value = deal.url)
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onToggleSave,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (isSaved) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isSaved) R.string.action_unsave else R.string.action_save
                                ),
                                fontSize = 14.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = onOpenLink,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_open_deal),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.detail_external_notice),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 외부 링크 열기 (Chrome Custom Tabs → 실패 시 외부 브라우저)
// ─────────────────────────────────────────────────────────────────────────────

private fun openExternal(context: Context, url: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
    if (uri.scheme.isNullOrBlank()) return
    try {
        val customTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setUrlBarHidingEnabled(true)
            .build()
        customTabsIntent.launchUrl(context, uri)
    } catch (t: Throwable) {
        val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
