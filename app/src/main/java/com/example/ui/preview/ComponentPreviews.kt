package com.example.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.source.weather.WeatherFailureKind
import com.example.data.source.weather.WeatherService
import com.example.ui.components.CourseTimetableCell
import com.example.ui.components.ExamTimetableCell
import com.example.ui.components.GlassChoiceChip
import com.example.ui.components.GlassOverlayDivider
import com.example.ui.components.GlassPrimaryButton
import com.example.ui.components.GlassQuietButton
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTonalButton
import com.example.ui.components.TaskItemCard
import com.example.ui.components.WeatherBlock
import com.example.ui.components.WeatherLayout

@Preview(name = "Overlay Primitives", widthDp = 380, heightDp = 380, showBackground = true)
@Composable
fun OverlayPrimitivesPreview() {
    MiuPreviewSurface {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFEDF1F5))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassTextField(
                value = "习题集 3.2 曲线积分",
                onValueChange = {},
                label = "待办标题",
                placeholder = "输入待办内容",
            )
            GlassTextField(
                value = "",
                onValueChange = {},
                label = "备注",
                placeholder = "可选补充说明",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChoiceChip(label = "课后作业", selected = true, onClick = {})
                GlassChoiceChip(
                    label = "课前预习",
                    selected = false,
                    onClick = {},
                    accentDotColor = Color(0xFF3F5F69),
                )
                GlassChoiceChip(label = "实验报告", selected = false, onClick = {}, subtle = true)
            }
            GlassOverlayDivider(accented = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPrimaryButton(text = "保存", onClick = {})
                GlassTonalButton(text = "暂存", onClick = {})
                GlassTonalButton(text = "删除", onClick = {}, destructive = true)
                GlassQuietButton(text = "取消", onClick = {})
            }
        }
    }
}

@Preview(name = "TaskItemCard States", widthDp = 411, heightDp = 520, showBackground = true)
@Composable
fun TaskItemCardPreview() {
    MiuPreviewSurface {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PreviewFixtures.sampleTasks.forEach { task ->
                TaskItemCard(
                    task = task,
                    customTypes = PreviewFixtures.customTypes,
                    onToggleComplete = {},
                    onToggleStar = {},
                    onOpenDetail = {},
                )
            }
            TaskItemCard(
                task = PreviewFixtures.sampleTasks.first(),
                customTypes = PreviewFixtures.customTypes,
                nestedInCourseCard = true,
                onToggleComplete = {},
                onToggleStar = {},
                onOpenDetail = {},
            )
        }
    }
}

@Preview(name = "WeatherBlock States", widthDp = 380, heightDp = 360, showBackground = true)
@Composable
fun WeatherBlockPreview() {
    MiuPreviewSurface {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WeatherBlock(
                    state = PreviewFixtures.weatherAvailable,
                    hourOfDay = 10,
                    layout = WeatherLayout.COLUMN,
                )
                WeatherBlock(
                    state = WeatherService.WeatherState.Loading,
                    hourOfDay = 10,
                    layout = WeatherLayout.COLUMN,
                )
                WeatherBlock(
                    state = WeatherService.WeatherState.Unavailable("network", WeatherFailureKind.OFFLINE),
                    hourOfDay = 10,
                    layout = WeatherLayout.COLUMN,
                )
            }
            WeatherBlock(
                state = PreviewFixtures.weatherAvailable,
                hourOfDay = 20,
                layout = WeatherLayout.STRIP,
            )
        }
    }
}

@Preview(name = "Timetable Cells", widthDp = 340, heightDp = 240, showBackground = true)
@Composable
fun TimetableCellsPreview() {
    MiuPreviewSurface {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.width(86.dp).height(132.dp)) {
                CourseTimetableCell(
                    course = PreviewFixtures.mathCourse,
                    slot = PreviewFixtures.allSlots.first(),
                    linkedTasks = listOf(PreviewFixtures.sampleTasks.first()),
                    onClick = {},
                )
            }
            Box(modifier = Modifier.width(86.dp).height(132.dp)) {
                CourseTimetableCell(
                    course = PreviewFixtures.csCourse,
                    slot = PreviewFixtures.allSlots[2],
                    linkedTasks = emptyList(),
                    onClick = {},
                )
            }
            Box(modifier = Modifier.width(86.dp).height(132.dp)) {
                ExamTimetableCell(
                    entry = PreviewFixtures.sampleExams.first(),
                    periodStart = 1,
                    periodEnd = 2,
                    onClick = {},
                )
            }
        }
    }
}
