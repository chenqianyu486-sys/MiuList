package com.example

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.theme.HorizontalSwipeState
import com.example.ui.theme.horizontalSwipe
import com.example.ui.theme.rememberHorizontalSwipeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HorizontalSwipeTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var state: HorizontalSwipeState
    private val steps = mutableListOf<Int>()

    private fun showSwipe(back: Boolean = true, forward: Boolean = true, enabled: Boolean = true) {
        compose.setContent {
            state = rememberHorizontalSwipeState(back, forward) { steps += it }
            Box(Modifier.size(300.dp, 400.dp).horizontalSwipe(state, enabled).testTag("swipe"))
        }
    }

    @Test
    fun swipesBothWaysAndSettlesAtOrigin() {
        showSwipe()
        repeat(3) {
            compose.onNodeWithTag("swipe").performTouchInput { swipeLeft() }
            compose.onNodeWithTag("swipe").performTouchInput { swipeRight() }
        }
        compose.runOnIdle {
            assertEquals(listOf(1, -1, 1, -1, 1, -1), steps)
            assertEquals(0f, state.shownPx, 0.5f)
        }
    }

    @Test
    fun cancelledDragNeverChangesPage() {
        showSwipe()
        compose.onNodeWithTag("swipe").performTouchInput {
            down(Offset(width * 0.9f, centerY))
            moveTo(Offset(width * 0.1f, centerY), 400)
            cancel()
        }
        compose.runOnIdle {
            assertTrue(steps.isEmpty())
            assertEquals(0f, state.shownPx, 0.5f)
        }
    }

    @Test
    fun shortSlowDragReturnsWithoutChangingPage() {
        showSwipe()
        compose.onNodeWithTag("swipe").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.12f, 0f), 400)
            advanceEventTime(200)
            up()
        }
        compose.runOnIdle {
            assertTrue(steps.isEmpty())
            assertEquals(0f, state.shownPx, 0.5f)
        }
    }

    @Test
    fun crossingSlopAlreadyMovesTheContent() {
        showSwipe()
        compose.onNodeWithTag("swipe").performTouchInput {
            down(center)
            moveBy(Offset(-width * 0.12f, 0f), 100)
        }
        compose.runOnIdle { assertTrue(state.shownPx < 0f) }
        compose.onNodeWithTag("swipe").performTouchInput { cancel() }
    }

    @Test
    fun takingOverAReboundDoesNotInheritItsSwipeDistance() {
        showSwipe()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            state.begin()
            state.dragBy(-state.widthPx * 0.7f)
            state.release(0f, completed = false)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle {
            val before = state.shownPx
            assertTrue(before < 0f)
            state.begin()
            assertEquals(before, state.shownPx, 0f)
            state.dragBy(0f)
            assertEquals(before, state.shownPx, 0f)
            state.release(0f)
            assertTrue(steps.isEmpty())
        }
        compose.mainClock.autoAdvance = true
        compose.runOnIdle { assertEquals(0f, state.shownPx, 0.5f) }
    }

    @Test
    fun blockedEdgesReboundWithoutNavigation() {
        showSwipe(back = false, forward = false)
        compose.onNodeWithTag("swipe").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("swipe").performTouchInput { swipeRight() }
        compose.runOnIdle {
            assertTrue(steps.isEmpty())
            assertEquals(0f, state.shownPx, 0.5f)
        }
    }

    @Test
    fun disabledSwipeDoesNotMoveOrNavigate() {
        showSwipe(enabled = false)
        compose.onNodeWithTag("swipe").performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertTrue(steps.isEmpty())
            assertEquals(0f, state.shownPx, 0f)
        }
    }

    @Test
    fun nestedWeekSwipeWinsOverPageSwipe() {
        val innerSteps = mutableListOf<Int>()
        compose.setContent {
            state = rememberHorizontalSwipeState(true, true) { steps += it }
            val inner = rememberHorizontalSwipeState(true, true) { innerSteps += it }
            Box(Modifier.size(300.dp, 400.dp).horizontalSwipe(state)) {
                Box(Modifier.fillMaxSize().horizontalSwipe(inner).testTag("inner"))
            }
        }
        compose.onNodeWithTag("inner").performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertEquals(listOf(1), innerSteps)
            assertTrue(steps.isEmpty())
        }
    }

    @Test
    fun outgoingNestedPageCancelsItsDragAndYieldsToParent() {
        val innerSteps = mutableListOf<Int>()
        val innerEnabled = mutableStateOf(true)
        lateinit var inner: HorizontalSwipeState
        compose.setContent {
            state = rememberHorizontalSwipeState(true, true) { steps += it }
            inner = rememberHorizontalSwipeState(true, true) { innerSteps += it }
            Box(Modifier.size(300.dp, 400.dp).horizontalSwipe(state)) {
                Box(Modifier.fillMaxSize().horizontalSwipe(inner, innerEnabled.value).testTag("inner"))
            }
        }
        compose.onNodeWithTag("inner").performTouchInput {
            down(Offset(width * 0.9f, centerY))
            moveTo(Offset(width * 0.3f, centerY), 200)
        }
        compose.runOnIdle { innerEnabled.value = false }
        compose.onNodeWithTag("inner").performTouchInput { up() }
        compose.runOnIdle {
            assertTrue(innerSteps.isEmpty())
            assertTrue(steps.isEmpty())
            assertEquals(0f, inner.shownPx, 0.5f)
        }
        compose.onNodeWithTag("inner").performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertEquals(listOf(1), steps)
            assertTrue(innerSteps.isEmpty())
        }
    }

    @Test
    fun verticalScrollingDoesNotChangePage() {
        lateinit var scroll: ScrollState
        compose.setContent {
            state = rememberHorizontalSwipeState(true, true) { steps += it }
            scroll = rememberScrollState()
            Box(Modifier.size(300.dp, 400.dp).horizontalSwipe(state)) {
                Box(Modifier.fillMaxSize().verticalScroll(scroll).testTag("scroll")) {
                    Box(Modifier.size(300.dp, 1200.dp))
                }
            }
        }
        compose.onNodeWithTag("scroll").performTouchInput { swipeUp() }
        compose.runOnIdle {
            assertTrue(scroll.value > 0)
            assertTrue(steps.isEmpty())
        }
    }

    @Test
    fun horizontalListsKeepTheirOwnGesture() {
        lateinit var scroll: ScrollState
        compose.setContent {
            state = rememberHorizontalSwipeState(true, true) { steps += it }
            scroll = rememberScrollState()
            Box(Modifier.size(300.dp, 400.dp).horizontalSwipe(state)) {
                Box(Modifier.fillMaxSize().horizontalScroll(scroll).testTag("scroll")) {
                    Box(Modifier.size(1200.dp, 400.dp))
                }
            }
        }
        compose.onNodeWithTag("scroll").performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertTrue(scroll.value > 0)
            assertTrue(steps.isEmpty())
        }
    }
}
