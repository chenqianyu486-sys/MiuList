package com.example.ui.theme

import kotlin.math.abs

/**
 * 越拉越沉的橡皮筋：小位移近似 1:1，之后渐近 [maxPx]，永远到不了。
 *
 * 负值按对称处理，方便左右两个方向共用。
 */
fun rubberBand(rawPx: Float, maxPx: Float): Float {
    if (maxPx <= 0f || rawPx == 0f) return 0f
    val magnitude = abs(rawPx)
    val banded = maxPx * (1f - 1f / (magnitude / maxPx + 1f))
    return if (rawPx < 0f) -banded else banded
}

/**
 * [rubberBand] 的反函数：将视觉位移还原为对应的原始位移。
 *
 * 用于上拉回弹中途被手指重新接住时无缝衔接，避免从当前视觉位置跳回 0。
 * 视觉位移越接近上限，反算值越大；这里钳制在 99.9% 上限以防除零。
 */
fun inverseRubberBand(bandedPx: Float, maxPx: Float): Float {
    if (maxPx <= 0f || bandedPx == 0f) return 0f
    val clamped = abs(bandedPx).coerceAtMost(maxPx * 0.999f)
    val raw = maxPx * clamped / (maxPx - clamped)
    return if (bandedPx < 0f) -raw else raw
}

/**
 * 嵌套 HorizontalPager 边界让路与回拉防抖的状态机（纯 Kotlin，无 Compose 依赖）。
 *
 * 约定坐标符号：
 * - `availableX` 为指针位移（向右滑为正，向左滑为负）
 * - `parentDisplacementPx` 为父 Pager 相对锚点页的带符号像素位移
 *   （向首页/左偏移为负，向末页/右偏移为正）
 * - 返回的 scroll-space 增量与 `HorizontalPager.dispatchRawDelta` 同号
 *   （左滑切下一页为正，右滑切上一页为负）
 */
class NestedPagerYieldController {
    var startedAtFirstEdge: Boolean = false
        private set
    var startedAtLastEdge: Boolean = false
        private set
    var yieldedToParent: Boolean = false
        private set
    private var active: Boolean = false

    fun onGestureStartIfNeeded(
        childSettledPage: Int,
        childOffsetFraction: Float,
        childPageCount: Int,
    ) {
        if (active) return
        active = true
        val atRest = abs(childOffsetFraction) < 0.01f
        startedAtFirstEdge = atRest && childSettledPage <= 0
        startedAtLastEdge = atRest && childPageCount > 0 && childSettledPage >= childPageCount - 1
    }

    /**
     * 若当前手势已让路给父 Pager，返回应立即派发给父 Pager 的 scroll-space delta；
     * 否则返回 null（不拦截）。
     *
     * 回拉到锚点页（displacement == 0）时钳制增量防止越界冲进另一侧邻居页；
     * 若已在锚点页继续向内层可滑方向拖动，则清除让路标志将控制权交还内层 Pager。
     */
    fun preScrollParentDelta(availableX: Float, parentDisplacementPx: Float): Float? {
        if (!yieldedToParent || availableX == 0f) return null
        val scrollDelta = -availableX
        val pullingBackToAnchor =
            (parentDisplacementPx < 0f && scrollDelta > 0f) ||
                (parentDisplacementPx > 0f && scrollDelta < 0f)
        if (pullingBackToAnchor) {
            val maxBack = -parentDisplacementPx
            return if (scrollDelta > 0f) {
                minOf(scrollDelta, maxBack)
            } else {
                maxOf(scrollDelta, maxBack)
            }
        }
        val returningIntoChildFromEdge =
            (abs(parentDisplacementPx) <= 0.5f) && (
                (startedAtFirstEdge && !startedAtLastEdge && scrollDelta > 0f) ||
                    (startedAtLastEdge && !startedAtFirstEdge && scrollDelta < 0f)
                )
        if (returningIntoChildFromEdge) {
            yieldedToParent = false
            return null
        }
        return scrollDelta
    }

    /**
     * 在内层未消费完的 `onPostScroll` 阶段决定是否拦截消费，防止误触父 Pager。
     *
     * @return true 表示消费拦截（不放行给父 Pager），false 表示放行并标记让路。
     */
    fun shouldBlockPostScroll(availableX: Float): Boolean {
        if (availableX == 0f) return false
        return if (availableX > 0f) {
            if (startedAtFirstEdge) {
                yieldedToParent = true
                false
            } else {
                true
            }
        } else {
            if (startedAtLastEdge) {
                yieldedToParent = true
                false
            } else {
                true
            }
        }
    }

    /**
     * 判断 `onPreFling` 时是否应由父 Pager 接管完成 snap/回弹。
     */
    fun shouldTakeOverPreFling(parentDisplacementPx: Float): Boolean {
        return yieldedToParent && abs(parentDisplacementPx) > 0.5f
    }

    /**
     * 判断 `onPostFling` 时是否应消费余速防止惯性穿透到父 Pager，并结束本次手势状态。
     */
    fun shouldBlockPostFling(availableVelocityX: Float): Boolean {
        val block = when {
            yieldedToParent -> false
            availableVelocityX > 0f -> !startedAtFirstEdge
            availableVelocityX < 0f -> !startedAtLastEdge
            else -> false
        }
        reset()
        return block
    }

    fun reset() {
        active = false
        startedAtFirstEdge = false
        startedAtLastEdge = false
        yieldedToParent = false
    }
}

/**
 * 底部弹层松手后要不要关闭。
 *
 * 方向优先于位移：拉过阈值后又往上甩，是「我不想关了」，必须回弹。
 *
 * @param offsetPx 当前下拉位移（向下为正）
 * @param velocityY 松手速度（向下为正，px/s）
 */
fun sheetReleaseShouldDismiss(
    offsetPx: Float,
    velocityY: Float,
    sheetHeightPx: Float,
    velocityThreshold: Float,
): Boolean {
    if (velocityY <= -velocityThreshold) return false
    if (velocityY >= velocityThreshold) return true
    val projected = offsetPx + velocityY * 0.1f
    return projected > sheetHeightPx * SheetDismissFraction
}

/** 下拉超过面板高度的这一比例就算「要关」。 */
const val SheetDismissFraction = 0.28f

/**
 * 横向滑动松手后翻到哪一侧：-1 上一项、+1 下一项、0 不动。
 *
 * 手指往左划（位移为负）是看「下一项」，与浮岛从左到右的顺序一致。
 * 翻周与翻页共用这一条判定，两种滑动的手感才是同一个。
 *
 * @param velocityPx 松手速度（向右为正，px/s）
 * @param velocityThreshold 速度阈值（px/s），超过即翻
 */
fun horizontalSwipeStep(
    offsetPx: Float,
    velocityPx: Float,
    widthPx: Float,
    velocityThreshold: Float,
    canBack: Boolean,
    canForward: Boolean,
): Int {
    if (widthPx <= 0f) return 0
    val distanceThreshold = widthPx * SwipeDistanceFraction
    val wantsForward = velocityPx <= -velocityThreshold ||
        (velocityPx < velocityThreshold && offsetPx <= -distanceThreshold)
    val wantsBack = velocityPx >= velocityThreshold ||
        (velocityPx > -velocityThreshold && offsetPx >= distanceThreshold)
    return when {
        wantsForward && canForward -> 1
        wantsBack && canBack -> -1
        else -> 0
    }
}

/** 手指位移超过可滑区宽度的这一比例就算「要翻」。 */
const val SwipeDistanceFraction = 0.22f

fun swipeFollowOffset(
    rawPx: Float,
    canBack: Boolean,
    canForward: Boolean,
    followMaxPx: Float,
    edgeMaxPx: Float,
    followFactor: Float = 0.45f,
): Float {
    val allowed = if (rawPx < 0f) canForward else canBack
    return rubberBand(rawPx * followFactor, if (allowed) followMaxPx else edgeMaxPx)
}
