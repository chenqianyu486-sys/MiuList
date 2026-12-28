package com.example.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureMathTest {

    // ---------------------------------------------------------------- rubberBand

    @Test
    fun `橡皮筋 零位移映射到零`() {
        assertEquals(0f, rubberBand(0f, 30f), 0f)
    }

    @Test
    fun `橡皮筋 单调递增且永不超过上限`() {
        var last = 0f
        for (raw in listOf(1f, 5f, 20f, 80f, 400f, 5000f)) {
            val v = rubberBand(raw, 30f)
            assertTrue("应单调递增：raw=$raw", v > last)
            assertTrue("不应越过上限：raw=$raw v=$v", v < 30f)
            last = v
        }
    }

    @Test
    fun `橡皮筋 小位移时近似跟手`() {
        val v = rubberBand(2f, 30f)
        assertTrue("2px 应接近 2px，实际 $v", v > 1.8f && v <= 2f)
    }

    @Test
    fun `橡皮筋 负方向对称`() {
        assertEquals(-rubberBand(50f, 30f), rubberBand(-50f, 30f), 0.0001f)
    }

    // ---------------------------------------------------- sheetReleaseShouldDismiss

    private val height = 1000f
    private val velocity = 2500f

    @Test
    fun `弹层 慢慢拖过阈值后松手 关闭`() {
        assertTrue(sheetReleaseShouldDismiss(350f, 0f, height, velocity))
    }

    @Test
    fun `弹层 未过阈值慢放 回弹`() {
        assertFalse(sheetReleaseShouldDismiss(150f, 0f, height, velocity))
    }

    @Test
    fun `弹层 位移很小但快速下甩 关闭`() {
        assertTrue(sheetReleaseShouldDismiss(40f, 3000f, height, velocity))
    }

    @Test
    fun `弹层 拉过阈值后又往上甩 回弹`() {
        assertFalse(sheetReleaseShouldDismiss(600f, -3000f, height, velocity))
    }

    @Test
    fun `弹层 拉过阈值后轻轻往回带 速度投影拉回阈值内 回弹`() {
        // 300 + (-1000 × 0.1) = 200 < 280
        assertFalse(sheetReleaseShouldDismiss(300f, -1000f, height, velocity))
    }

    // ----------------------------------------------------------- horizontalSwipeStep

    private val width = 1000f
    private val swipeVelocity = 1500f

    private fun step(offset: Float, v: Float, back: Boolean = true, forward: Boolean = true) =
        horizontalSwipeStep(offset, v, width, swipeVelocity, back, forward)

    @Test
    fun `横滑 往左划过距离阈值 下一项`() {
        assertEquals(1, step(-260f, 0f))
    }

    @Test
    fun `横滑 往右划过距离阈值 上一项`() {
        assertEquals(-1, step(260f, 0f))
    }

    @Test
    fun `横滑 距离不够也不够快 不动`() {
        assertEquals(0, step(-150f, -500f))
    }

    @Test
    fun `横滑 距离很短但快速左甩 下一项`() {
        assertEquals(1, step(-40f, -2000f))
    }

    @Test
    fun `横滑 划过阈值后反向快甩 以速度为准`() {
        assertEquals(-1, step(-300f, 2000f))
    }

    @Test
    fun `横滑 已在最后一项再往左 不动`() {
        assertEquals(0, step(-400f, -2000f, forward = false))
    }

    @Test
    fun `横滑 已在第一项再往右 不动`() {
        assertEquals(0, step(400f, 2000f, back = false))
    }

    // ------------------------------------------------------------- swipeFollowOffset

    @Test
    fun `跟手 能翻的方向连续增大而不是撞到硬限位`() {
        var previous = 0f
        for (raw in listOf(1f, 20f, 100f, 300f, 1000f, 5000f)) {
            val shown = swipeFollowOffset(raw, true, true, 40f, 20f)
            assertTrue("应持续跟手：raw=$raw", shown > previous)
            assertTrue("不应超过上限：raw=$raw", shown < 40f)
            assertEquals(-shown, swipeFollowOffset(-raw, true, true, 40f, 20f), 0.001f)
            previous = shown
        }
    }

    @Test
    fun `跟手 小位移响应更直接`() {
        val shown = swipeFollowOffset(10f, true, true, 56f, 8f)
        assertTrue(shown > 4f && shown < 4.5f)
    }

    @Test
    fun `横滑 尚未测量宽度时不能翻页`() {
        assertEquals(0, horizontalSwipeStep(-100f, -2000f, 0f, swipeVelocity, true, true))
    }

    @Test
    fun `跟手 翻不过去的方向只给一点橡皮筋`() {
        val shown = swipeFollowOffset(-1000f, canBack = true, canForward = false, 40f, 20f)
        assertTrue("应往左一点：$shown", shown < 0f)
        assertTrue("不应越过边界上限：$shown", shown > -20f)
    }

    // ------------------------------------------------------------- inverseRubberBand

    @Test
    fun `反橡皮筋 正负值往返还原且不除零`() {
        val maxPx = 40f
        for (raw in listOf(-500f, -80f, -15f, -1f, 0f, 1f, 15f, 80f, 500f)) {
            val banded = rubberBand(raw, maxPx)
            val restored = inverseRubberBand(banded, maxPx)
            assertEquals("raw=$raw", raw, restored, 0.01f)
        }
        assertEquals(0f, inverseRubberBand(10f, 0f), 0f)
        assertTrue(inverseRubberBand(maxPx, maxPx).isFinite())
        assertTrue(inverseRubberBand(-maxPx, maxPx).isFinite())
    }

    // ------------------------------------------------------ NestedPagerYieldController

    @Test
    fun `嵌套Pager 第1周右滑让路给父Pager 且回拉不越界并交还控制权`() {
        val c = NestedPagerYieldController()
        c.onGestureStartIfNeeded(childSettledPage = 0, childOffsetFraction = 0f, childPageCount = 16)
        assertTrue(c.startedAtFirstEdge)
        assertFalse(c.startedAtLastEdge)

        // 内层未消费完的右滑放行给父 Pager
        assertFalse(c.shouldBlockPostScroll(availableX = 40f))
        assertTrue(c.yieldedToParent)

        // 父 Pager 已经左偏 -100px，此时反手左滑 availableX = -150px（scrollDelta = +150px）应钳制在 +100px
        assertEquals(100f, c.preScrollParentDelta(availableX = -150f, parentDisplacementPx = -100f))
        assertTrue(c.yieldedToParent)

        // 已经回到锚点页 0px 后继续左滑（向第2周方向），应交还控制权给内层 Pager
        assertEquals(null, c.preScrollParentDelta(availableX = -30f, parentDisplacementPx = 0f))
        assertFalse(c.yieldedToParent)
    }

    @Test
    fun `嵌套Pager 第2周右滑跨边界被拦截 不误切父Pager`() {
        val c = NestedPagerYieldController()
        c.onGestureStartIfNeeded(childSettledPage = 1, childOffsetFraction = 0f, childPageCount = 16)
        assertFalse(c.startedAtFirstEdge)

        // 中途滑到第1周后仍有剩余右滑位移，必须拦截
        assertTrue(c.shouldBlockPostScroll(availableX = 60f))
        assertFalse(c.yieldedToParent)
        assertFalse(c.shouldTakeOverPreFling(parentDisplacementPx = -20f))

        // 余速也必须拦截并复位
        assertTrue(c.shouldBlockPostFling(availableVelocityX = 800f))
        assertFalse(c.yieldedToParent)
    }

    @Test
    fun `嵌套Pager 末周左滑让路且preFling由父Pager接管`() {
        val c = NestedPagerYieldController()
        c.onGestureStartIfNeeded(childSettledPage = 15, childOffsetFraction = 0f, childPageCount = 16)
        assertTrue(c.startedAtLastEdge)

        // 末周左滑（availableX < 0）放行给父 Pager
        assertFalse(c.shouldBlockPostScroll(availableX = -50f))
        assertTrue(c.yieldedToParent)
        assertTrue(c.shouldTakeOverPreFling(parentDisplacementPx = 120f))
        // 非末周左滑应拦截
        val c2 = NestedPagerYieldController()
        c2.onGestureStartIfNeeded(childSettledPage = 14, childOffsetFraction = 0f, childPageCount = 16)
        assertTrue(c2.shouldBlockPostScroll(availableX = -50f))
        assertTrue(c2.shouldBlockPostFling(availableVelocityX = -600f))
    }

    @Test
    fun `嵌套Pager 让路后postFling放行并重置状态`() {
        val c = NestedPagerYieldController()
        c.onGestureStartIfNeeded(childSettledPage = 0, childOffsetFraction = 0f, childPageCount = 16)
        assertFalse(c.shouldBlockPostScroll(availableX = 40f))
        assertFalse(c.shouldBlockPostFling(availableVelocityX = 500f))
        assertFalse(c.startedAtFirstEdge)
        assertFalse(c.yieldedToParent)
    }

    @Test
    fun `嵌套Pager 单周课表两边边缘都可让路`() {
        val c = NestedPagerYieldController()
        c.onGestureStartIfNeeded(childSettledPage = 0, childOffsetFraction = 0f, childPageCount = 1)
        assertTrue(c.startedAtFirstEdge)
        assertTrue(c.startedAtLastEdge)
        assertFalse(c.shouldBlockPostScroll(availableX = 30f))
        c.reset()
        c.onGestureStartIfNeeded(childSettledPage = 0, childOffsetFraction = 0f, childPageCount = 1)
        assertFalse(c.shouldBlockPostScroll(availableX = -30f))
    }
}
