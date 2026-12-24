package com.wm.wearmail.ui.kit

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Text
import com.wm.wearmail.core.RotaryBus
import kotlinx.coroutines.flow.collectLatest

/**
 * 方屏安全滚动列表（AOSP 方屏 / 320dpi 适配版）。
 *
 * 由原圆形表盘列表演化而来：方屏没有圆弧裁切，列表项统一施加
 * [SquareContentPadding]（8dp = 16px @320dpi）水平安全边距，内容铺满矩形屏幕。
 *
 * 保留原能力：
 * - [rotaryBus]：把表冠旋转事件路由到本列表（仅在 [active] 为 true 时生效）；
 * - [onPullToRefresh]：基于 NestedScroll 的下拉刷新（列表已在顶部时才触发）。
 */
@Composable
fun CircularSafeLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    safeRadiusPx: Float = CircularMetrics.SAFE_RADIUS_PX,
    /** 方屏默认上下留白 12dp；各页面可按顶部栏/底部操作区高度覆盖 */
    contentPadding: PaddingValues = PaddingValues(top = 12.dp, bottom = 12.dp),
    /** 当前页面是否处于活动状态（决定是否响应该页面的表冠事件） */
    active: Boolean = true,
    rotaryBus: RotaryBus? = null,
    /** 非空时启用下拉刷新 */
    onPullToRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { PullThreshold.toPx() }
    val maxPullPx = with(density) { MaxPull.toPx() }

    // 下拉位移（px）。用普通 state 即可，位移变化频率低且只影响顶部指示器。
    var pullOffset by remember { mutableFloatStateOf(0f) }

    // 刷新结束后收起指示器
    LaunchedEffect(isRefreshing) {
        if (!isRefreshing) pullOffset = 0f
    }

    // ---------------- 表冠滚动 ----------------
    if (rotaryBus != null && active) {
        LaunchedEffect(rotaryBus, state) {
            rotaryBus.events.collectLatest { delta ->
                val step = delta.coerceIn(-RotaryBus.MAX_STEP_PX, RotaryBus.MAX_STEP_PX)
                state.scrollBy(step)
            }
        }
    }

    // ---------------- 下拉刷新 ----------------
    val nestedScrollConnection = remember(onPullToRefresh, thresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (onPullToRefresh == null) return Offset.Zero
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y <= 0f) return Offset.Zero
                val room = (maxPullPx - pullOffset).coerceAtLeast(0f)
                val consumedByPull = available.y.coerceAtMost(room)
                if (consumedByPull <= 0f) return Offset.Zero
                pullOffset += consumedByPull
                return Offset(0f, consumedByPull)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (onPullToRefresh == null) return Offset.Zero
                if (available.y < 0f && pullOffset > 0f) {
                    val consumed = (-available.y).coerceAtMost(pullOffset)
                    pullOffset -= consumed
                    return Offset(0f, -consumed)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (onPullToRefresh != null && pullOffset >= thresholdPx) {
                    onPullToRefresh.invoke()
                }
                pullOffset = 0f
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = state,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection),
            contentPadding = contentPadding,
            content = content,
        )

        if (onPullToRefresh != null && (pullOffset > 0f || isRefreshing)) {
            PullRefreshIndicator(
                pullOffset = pullOffset,
                thresholdPx = thresholdPx,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

/** 方屏统一水平安全内边距：8dp（320dpi 下 16px，与 [CircularMetrics.SQUARE_SAFE_INSET_PX] 一致） */
val SquareContentPadding: Dp = 8.dp

/**
 * 方屏列表项容器：统一施加水平安全内边距，不再按圆弧弦长收窄。
 *
 * 保留 [index] / [state] 等参数以保持所有页面 `circularSlot` 调用点兼容；
 * 方屏下内容宽度恒定，无需订阅 LazyList 滚动状态，滚动性能也更好。
 */
@Composable
fun CircularItem(
    index: Int,
    state: LazyListState,
    safeRadiusPx: Float = CircularMetrics.SAFE_RADIUS_PX,
    minContentWidthPx: Float = 260f,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    content(modifier.padding(horizontal = SquareContentPadding))
}

/** 下拉刷新指示器：贴在方屏上沿 */
@Composable
private fun PullRefreshIndicator(
    pullOffset: Float,
    thresholdPx: Float,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val height: Dp = with(density) { pullOffset.coerceIn(0f, thresholdPx * 2f).toDp() }

    Box(
        modifier = modifier.height(height.coerceAtLeast(if (isRefreshing) 24.dp else 0.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (isRefreshing) {
            LoadingIndicator(size = 20.dp)
        } else if (pullOffset > 0f) {
            Text(
                text = if (pullOffset >= thresholdPx) "松开刷新" else "下拉刷新",
                style = androidx.wear.compose.material3.MaterialTheme.typography.labelSmall,
            )
        }
    }
}

/** 下拉刷新触发阈值 */
private val PullThreshold: Dp = 48.dp

/** 下拉位移上限 */
private val MaxPull: Dp = 96.dp
