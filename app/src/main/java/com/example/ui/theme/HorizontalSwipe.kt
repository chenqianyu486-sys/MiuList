package com.example.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * 全 App 统一的翻页 / 翻周临界阻尼弹簧：无回弹抖动，起步利落、收尾柔和。
 */
val MiuPageSnapSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 460f,
)

/**
 * 统一的 Pager fling 行为：单次最多翻 1 页，慢拖过 25% 即可翻页，自动继承松手初速度。
 */
@Composable
fun rememberMiuPagerFlingBehavior(
    state: PagerState,
    snapPositionalThreshold: Float = 0.25f,
): TargetedFlingBehavior = PagerDefaults.flingBehavior(
    state = state,
    pagerSnapDistance = PagerSnapDistance.atMost(1),
    snapPositionalThreshold = snapPositionalThreshold,
    snapAnimationSpec = MiuPageSnapSpring,
)

/**
 * 外层主 Tab Pager 的上下文，供内层周课表 Pager 在边缘处无缝让路。
 */
data class ParentPagerContext(
    val pagerState: PagerState,
    val anchorPage: Int,
    val flingBehavior: TargetedFlingBehavior,
)

val LocalParentPagerContext = staticCompositionLocalOf<ParentPagerContext?> { null }

/**
 * 返回 Pager 相对 [anchorPage] 的带符号像素位移（向首页/左偏移为负，向末页/右偏移为正）。
 */
fun PagerState.displacementFromPagePx(anchorPage: Int): Float {
    val step = (layoutInfo.pageSize + layoutInfo.pageSpacing).toFloat()
    if (step <= 0f) return 0f
    return (currentPage - anchorPage + currentPageOffsetFraction) * step
}

/**
 * 让内层横向 Pager（如周课表翻周）只在「起手就已经停在首页/末页边缘」时
 * 把越界手势让路给外层主 Tab Pager，避免翻周中途误切页；让路后回拉到锚点页
 * 也会自动钳制并无缝把控制权交还内层 Pager。
 *
 * 符号说明：Compose `HorizontalPager` 内部为 `reverseDirection = true`，
 * 手指左滑（`available.x < 0`）对应 `dispatchRawDelta` / `performFling` 的正方向。
 */
@Composable
fun Modifier.nestedPagerEdgeYield(
    childState: PagerState,
    parent: ParentPagerContext,
): Modifier {
    val controller = remember { NestedPagerYieldController() }
    val currentChild by rememberUpdatedState(childState)
    val currentParent by rememberUpdatedState(parent)

    LaunchedEffect(childState.isScrollInProgress, parent.pagerState.isScrollInProgress) {
        if (!childState.isScrollInProgress && !parent.pagerState.isScrollInProgress) {
            controller.reset()
        }
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.x == 0f) {
                    return Offset.Zero
                }
                val child = currentChild
                val parentCtx = currentParent
                controller.onGestureStartIfNeeded(
                    childSettledPage = child.settledPage,
                    childOffsetFraction = child.currentPageOffsetFraction,
                    childPageCount = child.pageCount,
                )
                val parentDisp = parentCtx.pagerState.displacementFromPagePx(parentCtx.anchorPage)
                val scrollDelta = controller.preScrollParentDelta(available.x, parentDisp)
                    ?: return Offset.Zero
                val consumed = parentCtx.pagerState.dispatchRawDelta(scrollDelta)
                return Offset(-consumed, 0f)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.x == 0f) {
                    return Offset.Zero
                }
                val child = currentChild
                controller.onGestureStartIfNeeded(
                    childSettledPage = child.settledPage,
                    childOffsetFraction = child.currentPageOffsetFraction,
                    childPageCount = child.pageCount,
                )
                return if (controller.shouldBlockPostScroll(available.x)) {
                    Offset(available.x, 0f)
                } else {
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val parentCtx = currentParent
                val parentDisp = parentCtx.pagerState.displacementFromPagePx(parentCtx.anchorPage)
                if (controller.shouldTakeOverPreFling(parentDisp)) {
                    controller.reset()
                    parentCtx.pagerState.scroll {
                        with(parentCtx.flingBehavior) {
                            performFling(-available.x)
                        }
                    }
                    return Velocity(available.x, 0f)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return if (controller.shouldBlockPostFling(available.x)) {
                    Velocity(available.x, 0f)
                } else {
                    Velocity.Zero
                }
            }
        }
    }

    return this.nestedScroll(connection)
}

private val SwipeFollowMax = 56.dp
private val SwipeEdgeMax = 8.dp
private val SwipeVelocityThreshold = 600.dp
private const val SwipeSettleMs = 240

fun <S> AnimatedContentTransitionScope<S>.horizontalSwipeChangeSpec(
    forward: Boolean,
    slidePx: Int,
): ContentTransform {
    val direction = if (forward) 1 else -1
    val motion = tween<IntOffset>(SwipeSettleMs, easing = LinearOutSlowInEasing)
    val enter = slideInHorizontally(motion) { slidePx * direction } +
        fadeIn(tween(SwipeSettleMs, easing = LinearOutSlowInEasing))
    val exit = slideOutHorizontally(motion) { -slidePx * direction } +
        fadeOut(tween(SwipeSettleMs, easing = LinearOutSlowInEasing))
    return (enter togetherWith exit).using(null)
}

@Stable
class HorizontalSwipeState internal constructor(
    private val scope: CoroutineScope,
    internal val followMaxPx: Float,
    private val edgeMaxPx: Float,
    internal val velocityThresholdPx: Float,
) {
    internal var rawPx = 0f
        private set
    internal var widthPx = 0f
    internal var canBack = true
    internal var canForward = true
    internal var onStep: (Int) -> Unit = {}
    private var settleJob: Job? = null
    private var dragStartPx = 0f

    var shownPx by mutableFloatStateOf(0f)
        private set

    internal fun begin() {
        settleJob?.cancel()
        rawPx = 0f
        dragStartPx = shownPx
    }

    internal fun dragBy(deltaPx: Float) {
        rawPx += deltaPx
        val offset = swipeFollowOffset(rawPx, canBack, canForward, followMaxPx, edgeMaxPx)
        val allowed = if (rawPx < 0f) canForward else canBack
        val limit = if (allowed) followMaxPx else edgeMaxPx
        // 接住尚未结束的回弹，但翻页判定只计算本次手势的距离。
        shownPx = offset + dragStartPx * (1f - abs(offset) / limit)
    }

    internal fun release(velocityPx: Float, completed: Boolean = true) {
        val step = if (completed) horizontalSwipeStep(
            rawPx, velocityPx, widthPx, velocityThresholdPx, canBack, canForward
        ) else 0
        settleJob?.cancel()
        if (step != 0) {
            onStep(step)
            shownPx = 0f
            return
        }
        settleJob = scope.launch {
            val settleSpec = spring<Float>(dampingRatio = 1f, stiffness = 550f)
            // 对实际位移动画，避免原始拖动距离很大时先在限位处停顿。
            Animatable(shownPx).animateTo(0f, settleSpec) { shownPx = value }
        }
    }
}

/**
 * @param onStep -1 = 上一项，+1 = 下一项。只在真的能翻时才会被调用。
 */
@Composable
fun rememberHorizontalSwipeState(
    canBack: Boolean,
    canForward: Boolean,
    onStep: (Int) -> Unit,
): HorizontalSwipeState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val state = remember(scope, density) {
        with(density) {
            HorizontalSwipeState(
                scope = scope,
                followMaxPx = SwipeFollowMax.toPx(),
                edgeMaxPx = SwipeEdgeMax.toPx(),
                velocityThresholdPx = SwipeVelocityThreshold.toPx(),
            )
        }
    }
    val currentOnStep by rememberUpdatedState(onStep)
    SideEffect {
        state.canBack = canBack
        state.canForward = canForward
        state.onStep = { currentOnStep(it) }
    }
    return state
}

// Main 阶段由子到父分发：内层翻周、横向列表和纵向滚动优先。
fun Modifier.horizontalSwipe(
    state: HorizontalSwipeState,
    enabled: Boolean = true,
    yieldAtEdge: Boolean = false,
): Modifier = this
    .onSizeChanged { state.widthPx = it.width.toFloat() }
    .pointerInput(state, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val pointerId = down.id
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var total = Offset.Zero
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == pointerId } ?: return@awaitEachGesture
                if (change.changedToUpIgnoreConsumed() || change.isConsumed) return@awaitEachGesture
                tracker.addPosition(change.uptimeMillis, change.position)
                total += change.positionChange()
                if (total.getDistance() >= viewConfiguration.touchSlop) {
                    if (abs(total.x) < 2f * abs(total.y)) return@awaitEachGesture
                    val edgeBlocked = (total.x > 0f && !state.canBack) || (total.x < 0f && !state.canForward)
                    if (yieldAtEdge && edgeBlocked) return@awaitEachGesture
                    change.consume()
                    break
                }
            }
            state.begin()
            val slop = viewConfiguration.touchSlop
            val initialDrag = if (abs(total.x) > slop) total.x - sign(total.x) * slop else 0f
            state.dragBy(initialDrag)
            var released = false
            try {
                val completed = horizontalDrag(pointerId) { change ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    state.dragBy(change.positionChange().x)
                    change.consume()
                }
                currentEvent.changes.firstOrNull { it.id == pointerId }?.let { up ->
                    tracker.addPosition(up.uptimeMillis, up.position)
                }
                state.release(if (completed) tracker.calculateVelocity().x else 0f, completed)
                released = true
            } finally {
                if (!released) state.release(0f, completed = false)
            }
        }
    }
    .graphicsLayer { translationX = state.shownPx }

/**
 * 「再点一次当前标签 = 回顶部」的接收端。
 *
 * 只认**进页面之后**的变化：页面是切过来时才组合的，那一刻的值是旧的，不能当成一次请求。
 */
@Composable
fun ScrollToTopEffect(request: Int, scrollToTop: suspend () -> Unit) {
    val initial = remember { request }
    val currentScroll by rememberUpdatedState(scrollToTop)
    LaunchedEffect(request) {
        if (request != initial) currentScroll()
    }
}
