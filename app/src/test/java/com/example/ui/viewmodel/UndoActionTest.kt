package com.example.ui.viewmodel

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.di.AppContainer
import com.example.data.local.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UndoActionTest {

    private lateinit var scheduler: TestCoroutineScheduler
    private lateinit var mainDispatcher: kotlinx.coroutines.CoroutineDispatcher
    private lateinit var container: AppContainer
    private lateinit var viewModel: MainViewModel
    private var uiCollector: Job? = null

    @Before
    fun setUp() {
        scheduler = TestCoroutineScheduler()
        mainDispatcher = StandardTestDispatcher(scheduler)
        Dispatchers.setMain(mainDispatcher)
        container = AppContainer(ApplicationProvider.getApplicationContext<Context>())
        runBlocking {
            container.database.taskDao().clearTasks()
        }
        container.taskCompleteConfirmPreference.isEnabled = false
        viewModel = MainViewModel(container)
        uiCollector = kotlinx.coroutines.CoroutineScope(mainDispatcher).launch {
            viewModel.uiState.collect {}
        }
        scheduler.runCurrent()
    }

    @After
    fun tearDown() {
        uiCollector?.cancel()
        uiCollector = null
        scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
        runBlocking {
            container.database.taskDao().clearTasks()
        }
        container.taskCompleteConfirmPreference.isEnabled = true
    }

    private fun seedTask(title: String = "测试待办"): TaskEntity = runBlocking {
        val id = container.taskRepository.insertTask(
            TaskEntity(
                title = title,
                description = "备注",
                taskType = "",
                priority = "",
                isCompleted = false,
                dueDateTimestamp = TaskEntity.NO_DUE_TIMESTAMP,
                courseId = 0L,
                courseName = "",
                courseCategory = "",
                courseColorHex = ""
            )
        )
        container.taskRepository.getAllTasksOnce().first { it.id == id }
    }

    private fun awaitUntil(predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 3000L
        while (!predicate() && System.currentTimeMillis() < deadline) {
            scheduler.advanceUntilIdle()
            Thread.sleep(15L)
        }
        scheduler.advanceUntilIdle()
    }

    @Test
    fun `删除待办后点撤销会恢复任务`() {
        val task = seedTask("要删掉的待办")
        viewModel.deleteTask(task)
        awaitUntil { runBlocking { container.taskRepository.getAllTasksOnce().isEmpty() } }

        val deleted = runBlocking { container.taskRepository.getAllTasksOnce() }
        assertTrue(deleted.isEmpty())
        assertEquals("待办已删除", viewModel.uiState.value.userMessage)
        assertNotNull(viewModel.uiState.value.userMessageUndo)

        viewModel.performUndo()
        awaitUntil { runBlocking { container.taskRepository.getAllTasksOnce().size == 1 } }

        val restored = runBlocking { container.taskRepository.getAllTasksOnce() }
        assertEquals(1, restored.size)
        assertEquals("要删掉的待办", restored.first().title)
        assertNull(viewModel.uiState.value.userMessageUndo)
    }

    @Test
    fun `关闭完成确认后直接勾选可撤销回未完成`() {
        val task = seedTask("要完成的待办")
        viewModel.toggleTaskComplete(task)
        awaitUntil { runBlocking { container.taskRepository.getAllTasksOnce().firstOrNull()?.isCompleted == true } }

        val completed = runBlocking { container.taskRepository.getAllTasksOnce().first() }
        assertTrue(completed.isCompleted)
        assertNotNull(viewModel.uiState.value.userMessageUndo)

        viewModel.performUndo()
        awaitUntil { runBlocking { container.taskRepository.getAllTasksOnce().firstOrNull()?.isCompleted == false } }

        val reverted = runBlocking { container.taskRepository.getAllTasksOnce().first() }
        assertFalse(reverted.isCompleted)
        assertNull(viewModel.uiState.value.userMessageUndo)
    }
}
