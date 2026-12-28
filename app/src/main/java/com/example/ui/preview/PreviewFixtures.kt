package com.example.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.calendar.AcademicCalendar
import com.example.data.calendar.EpochDays
import com.example.data.calendar.Semester
import com.example.data.local.CourseEntity
import com.example.data.local.CourseSlotEntity
import com.example.data.local.CourseWithSlots
import com.example.data.local.TaskEntity
import com.example.data.model.CustomTaskType
import com.example.data.model.ExamEntry
import com.example.data.model.ExamKind
import com.example.data.model.STAR_MARKED
import com.example.data.model.STAR_UNMARKED
import com.example.data.model.TASK_TYPE_NONE
import com.example.data.model.TaskType
import com.example.data.source.weather.DailyWeather
import com.example.data.source.weather.WeatherService
import com.example.data.source.zju.CoursesTodoItem
import com.example.data.timetable.PeriodTable
import com.example.ui.theme.AppBackgroundLayer
import com.example.ui.theme.LocalCardRevealProgress
import com.example.ui.theme.LocalGlassHazeState
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.ScheduleViewMode
import dev.chrisbanes.haze.HazeState

/**
 * 对齐 Responsive.kt 核心断点的多设备 MultiPreview 注解：
 * - 基准竖屏 411dp × 914dp（fontScale = 1.0）
 * - 真机窄屏大字 332dp × 743dp（fontScale = 1.16）
 * - 极限窄屏大字 320dp × 640dp（fontScale = 1.5）
 * - 平板宽屏 800dp × 1000dp（fontScale = 1.0）
 */
@Preview(name = "Base 411dp", widthDp = 411, heightDp = 914, fontScale = 1.0f, showBackground = true)
@Preview(name = "Phone 332dp 1.16x", widthDp = 332, heightDp = 743, fontScale = 1.16f, showBackground = true)
@Preview(name = "Compact 320dp 1.5x", widthDp = 320, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Preview(name = "Tablet 800dp", widthDp = 800, heightDp = 1000, fontScale = 1.0f, showBackground = true)
annotation class MiuDevicePreviews

/**
 * 预览通用包装器：套用主题、默认壁纸背景层、独立的 HazeState 与稳态卡片入场进度，
 * 确保 Renderlib 与真机玻璃层、比例缩放保持一致。
 */
@Composable
internal fun MiuPreviewSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val hazeState = remember { HazeState() }
    val revealProgress = remember { mutableStateOf(1f) }
    MyApplicationTheme {
        CompositionLocalProvider(
            LocalGlassHazeState provides hazeState,
            LocalCardRevealProgress provides revealProgress,
        ) {
            AppBackgroundLayer(
                hazeSourceState = hazeState,
                modifier = modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}

/**
 * 纯内存确定性预览数据，零网络、零数据库依赖。
 */
internal object PreviewFixtures {

    private val todayEpochDay: Long = EpochDays.today()
    private val thisMondayEpochDay: Long = EpochDays.mondayOf(todayEpochDay)
    private val todayDow: Int = EpochDays.dayOfWeek1To7(todayEpochDay)
    private val firstMondayEpochDay: Long = thisMondayEpochDay - 5L * 7L
    private val nowMillis: Long = System.currentTimeMillis()
    private const val HOUR_MS = 3_600_000L

    val semester = Semester(
        name = "2026-2027学年 秋季学期",
        yearSpan = "2026-2027",
        term = "秋冬",
        startEpochDay = firstMondayEpochDay,
        firstMondayEpochDay = firstMondayEpochDay,
        endEpochDay = firstMondayEpochDay + 16L * 7L - 1L,
        totalWeeks = 16,
        periodsPerDay = 13,
    )

    val calendar = AcademicCalendar(semester = semester)

    val mathCourse = CourseEntity(
        id = 1L,
        name = "高等数学（甲）Ⅰ",
        code = "MATH101",
        category = "公共基础",
        teacher = "张教授",
        classroom = "东二-201",
        colorHex = "#93C5FD",
    )

    val csCourse = CourseEntity(
        id = 2L,
        name = "数据结构基础",
        code = "CS201",
        category = "专业必修",
        teacher = "李老师",
        classroom = "曹光彪西-301",
        colorHex = "#A7F3D0",
        note = "上机实验提前 10 分钟签到",
    )

    val physicsCourse = CourseEntity(
        id = 3L,
        name = "大学物理实验",
        code = "PHYS102",
        category = "实验实践",
        teacher = "王老师",
        classroom = "教十一-112",
        colorHex = "#FDE68A",
    )

    val englishCourse = CourseEntity(
        id = 4L,
        name = "学术英语写作",
        code = "ENGL205",
        category = "通识公共",
        teacher = "Chen",
        classroom = "西一-108",
        colorHex = "#FBCFE8",
    )

    val allCourses: List<CourseEntity> = listOf(mathCourse, csCourse, physicsCourse, englishCourse)

    val allSlots: List<CourseSlotEntity> = listOf(
        CourseSlotEntity(id = 11L, courseId = 1L, dayOfWeek = todayDow, startPeriod = 1, endPeriod = 2, classroom = "东二-201"),
        CourseSlotEntity(id = 12L, courseId = 1L, dayOfWeek = 3, startPeriod = 3, endPeriod = 4, classroom = "东二-201"),
        CourseSlotEntity(id = 21L, courseId = 2L, dayOfWeek = todayDow, startPeriod = 6, endPeriod = 8, classroom = "曹光彪西-301"),
        CourseSlotEntity(id = 22L, courseId = 2L, dayOfWeek = 4, startPeriod = 1, endPeriod = 2, classroom = "曹光彪西-301"),
        CourseSlotEntity(id = 31L, courseId = 3L, dayOfWeek = 2, startPeriod = 6, endPeriod = 8, classroom = "教十一-112"),
        CourseSlotEntity(id = 41L, courseId = 4L, dayOfWeek = 5, startPeriod = 3, endPeriod = 4, classroom = "西一-108"),
    )

    val coursesWithSlots: List<CourseWithSlots> = allCourses.map { course ->
        CourseWithSlots(
            course = course,
            slots = allSlots.filter { it.courseId == course.id },
        )
    }

    val customTypes: List<CustomTaskType> = listOf(
        CustomTaskType(id = "quiz", label = "随堂小测", colorHex = "#FCE7F3", inkHex = "#9D174D", sortOrder = 0),
    )

    val sampleTasks: List<TaskEntity> = listOf(
        TaskEntity(
            id = 1L,
            courseId = 1L,
            courseName = mathCourse.name,
            courseCategory = mathCourse.category,
            courseColorHex = mathCourse.colorHex,
            title = "习题集 3.2 曲线积分",
            description = "重点完成第 4、7、9 题并整理步骤",
            taskType = TaskType.POST_CLASS.name,
            dueDateTimestamp = nowMillis + 6L * HOUR_MS,
            dueDateString = "今天 23:59",
            priority = STAR_MARKED,
            isCompleted = false,
            isAutoGenerated = true,
            week = 6,
            dayOfWeek = todayDow,
        ),
        TaskEntity(
            id = 2L,
            courseId = 2L,
            courseName = csCourse.name,
            courseCategory = csCourse.category,
            courseColorHex = csCourse.colorHex,
            title = "红黑树插入与旋转预习",
            description = "",
            taskType = TaskType.PRE_STUDY.name,
            dueDateTimestamp = nowMillis - 3L * HOUR_MS,
            dueDateString = "已超时",
            priority = STAR_UNMARKED,
            isCompleted = false,
            isAutoGenerated = true,
            week = 6,
            dayOfWeek = todayDow,
        ),
        TaskEntity(
            id = 3L,
            courseId = 3L,
            courseName = physicsCourse.name,
            courseCategory = physicsCourse.category,
            courseColorHex = physicsCourse.colorHex,
            title = "迈克尔逊干涉仪实验报告",
            description = "附误差分析与原始数据照片",
            taskType = TaskType.LAB_REPORT.name,
            dueDateTimestamp = nowMillis + 36L * HOUR_MS,
            dueDateString = "后天 20:00",
            priority = STAR_UNMARKED,
            isCompleted = false,
            isAutoGenerated = false,
            week = 6,
            dayOfWeek = 2,
        ),
        TaskEntity(
            id = 4L,
            courseId = TaskEntity.UNLINKED_COURSE_ID,
            courseName = TaskEntity.UNLINKED_COURSE_NAME,
            courseCategory = "个人",
            courseColorHex = TaskEntity.UNLINKED_COLOR_HEX,
            title = "归还图书馆教材",
            description = "",
            taskType = TASK_TYPE_NONE,
            dueDateTimestamp = TaskEntity.NO_DUE_TIMESTAMP,
            dueDateString = "",
            priority = STAR_UNMARKED,
            isCompleted = false,
            isAutoGenerated = false,
        ),
        TaskEntity(
            id = 5L,
            courseId = 4L,
            courseName = englishCourse.name,
            courseCategory = englishCourse.category,
            courseColorHex = englishCourse.colorHex,
            title = "Literature Review Draft",
            description = "Completed first revision",
            taskType = customTypes.first().key,
            dueDateTimestamp = nowMillis + 72L * HOUR_MS,
            dueDateString = "3天后",
            priority = STAR_UNMARKED,
            isCompleted = true,
            completedAt = nowMillis - HOUR_MS,
            isAutoGenerated = false,
        ),
    )

    val sampleExams: List<ExamEntry> = listOf(
        ExamEntry(
            id = 1L,
            courseName = mathCourse.name,
            kind = ExamKind.MIDTERM,
            startAt = nowMillis + 48L * HOUR_MS,
            endAt = nowMillis + 50L * HOUR_MS,
            startMinute = 9 * 60,
            endMinute = 11 * 60,
            dateLabel = "第6周",
            classroom = "东二-101",
            seat = "24",
            credit = 4.5,
            termLabel = "秋冬",
            courseId = 1L,
            courseColorHex = mathCourse.colorHex,
        ),
        ExamEntry(
            id = 2L,
            courseName = csCourse.name,
            kind = ExamKind.FINAL,
            startAt = 0L,
            endAt = 0L,
            startMinute = 0,
            endMinute = 0,
            dateLabel = "考试周",
            classroom = "",
            seat = "",
            credit = 3.0,
            termLabel = "秋冬",
            courseId = 2L,
            courseColorHex = csCourse.colorHex,
        ),
    )

    val sampleCoursesTodos: List<CoursesTodoItem> = listOf(
        CoursesTodoItem(
            id = "todo-1",
            title = "Homework 4: Balanced BST",
            courseName = csCourse.name,
            dueTimestamp = nowMillis + 18L * HOUR_MS,
            dueFormatted = "明天 18:00",
            daysRemainingText = "1天后",
            isUrgent = true,
        ),
        CoursesTodoItem(
            id = "todo-2",
            title = "Lab Quiz #3",
            courseName = physicsCourse.name,
            dueTimestamp = nowMillis + 96L * HOUR_MS,
            dueFormatted = "4天后",
            daysRemainingText = "4天后",
            isUrgent = false,
        ),
    )

    val weatherAvailable = WeatherService.WeatherState.Available(
        weather = DailyWeather(
            cityName = "杭州",
            epochDay = todayEpochDay,
            textDay = "多云",
            textNight = "",
            high = 22,
            low = 14,
            aqi = 48,
            aqiQuality = "优",
            usAqi = 64,
            usAqiQuality = "良",
            updatedAtMillis = nowMillis,
        ),
        fromCache = true,
    )

    val uiState: MainUiState = MainUiState(
        currentWeek = 6,
        selectedWeek = 6,
        courses = allCourses,
        courseSlots = allSlots,
        coursesWithSlots = coursesWithSlots,
        exams = sampleExams,
        tasks = sampleTasks,
        customTaskTypes = customTypes,
        calendar = calendar,
        periodTable = PeriodTable.DEFAULT,
        totalWeeks = semester.totalWeeks,
        scheduleViewMode = ScheduleViewMode.WEEK_GRID,
        weather = weatherAvailable,
        coursesTodoList = sampleCoursesTodos,
        boundStudentId = "3220100001",
        isRememberCredentials = true,
        isQuickGenerateEnabled = true,
    )
}
