package com.example.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.ui.screens.ChecklistScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.ScheduleViewMode

@MiuDevicePreviews
@Composable
fun DashboardScreenPreview() {
    MiuPreviewSurface {
        DashboardScreen(
            state = PreviewFixtures.uiState,
            onToggleTaskComplete = {},
            onToggleTaskStar = {},
            onInspectTask = {},
            onInspectCourse = {},
            onOpenWeekPicker = {},
        )
    }
}

@MiuDevicePreviews
@Composable
fun ScheduleWeekGridPreview() {
    MiuPreviewSurface {
        ScheduleScreen(
            state = PreviewFixtures.uiState.copy(scheduleViewMode = ScheduleViewMode.WEEK_GRID),
            onSelectViewMode = {},
            onSelectWeek = {},
            onOpenWeekPicker = {},
            onInspectCourse = {},
        )
    }
}

@Preview(name = "Schedule Timeline 411dp", widthDp = 411, heightDp = 914, showBackground = true)
@Composable
fun ScheduleTimelinePreview() {
    MiuPreviewSurface {
        ScheduleScreen(
            state = PreviewFixtures.uiState.copy(scheduleViewMode = ScheduleViewMode.DAY_TIMELINE),
            onSelectViewMode = {},
            onSelectWeek = {},
            onOpenWeekPicker = {},
            onInspectCourse = {},
        )
    }
}

@MiuDevicePreviews
@Composable
fun ChecklistScreenPreview() {
    MiuPreviewSurface {
        ChecklistScreen(
            state = PreviewFixtures.uiState,
            onSelectTaskTypeKey = {},
            onOpenNewTypeDialog = {},
            onConfirmDeleteType = {},
            onSelectGroupingMode = {},
            onToggleStatusFilter = {},
            onToggleTaskComplete = {},
            onToggleTaskStar = {},
            onInspectTask = {},
            onConsumeCompletions = {},
        )
    }
}

@Preview(name = "Settings Base 411dp", widthDp = 411, heightDp = 914, showBackground = true)
@Preview(name = "Settings Phone 332dp 1.16x", widthDp = 332, heightDp = 743, fontScale = 1.16f, showBackground = true)
@Composable
fun SettingsScreenPreview() {
    MiuPreviewSurface {
        SettingsScreen(
            onOpenTransferDialog = {},
            onOpenCategoryManageDialog = {},
            appVersion = "1.1.1",
        )
    }
}
