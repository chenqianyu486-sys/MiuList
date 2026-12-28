package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CourseEntity
import com.example.data.local.CourseSlotEntity
import com.example.data.local.CourseWithSlots
import com.example.data.model.COURSE_CATEGORIES
import com.example.data.model.COURSE_PALETTE
import com.example.data.model.CourseCategory
import com.example.data.model.DEFAULT_CATEGORY
import com.example.data.model.SlotWithWeeks
import com.example.data.timetable.PeriodTable
import com.example.data.timetable.WeekSet
import com.example.ui.theme.LimeGreenOnLight
import com.example.ui.theme.LimeGreenTileFaint
import com.example.ui.theme.LocalEffectiveFontScale
import com.example.ui.theme.withNoteLineHeight

val DAYS_OF_WEEK = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

/**
 * 开课周次的预设。全部归结成同一个集合形状 —— 没有「单双周枚举列」这种东西，
 * 「每周 / 单周 / 双周 / 第 a–b 周」只是集合的四种常见取值。
 */
enum class WeekPreset(val label: String) {
    EVERY("每周"),
    ODD("单周"),
    EVEN("双周");

    fun resolve(totalWeeks: Int): Set<Int> = when (this) {
        EVERY -> WeekSet.all(totalWeeks)
        ODD -> WeekSet.odd(totalWeeks)
        EVEN -> WeekSet.even(totalWeeks)
    }
}

data class SlotDraft(
    var dayOfWeek: Int = 1,
    var startPeriod: Int = 1,
    var endPeriod: Int = 2,
    var classroom: String = "",
    /** 开课周次。空集合 = 每周（与库里的「未指定」同义）。 */
    var weeks: Set<Int> = emptySet()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseEditDialog(
    initialCourseWithSlots: CourseWithSlots?,
    periodTable: PeriodTable = PeriodTable.DEFAULT,
    /** 已有时段 id → 开课周次，用于回填编辑态 */
    initialSlotWeeks: Map<Long, Set<Int>> = emptyMap(),
    totalWeeks: Int = 25,
    onDismiss: () -> Unit,
    onSave: (CourseEntity, List<SlotWithWeeks>) -> Unit
) {
    val initialCourse = initialCourseWithSlots?.course
    val initialSlots = initialCourseWithSlots?.slots ?: emptyList()

    var name by remember { mutableStateOf(initialCourse?.name ?: "") }
    var category by remember { mutableStateOf(initialCourse?.category ?: DEFAULT_CATEGORY) }
    var teacher by remember { mutableStateOf(initialCourse?.teacher ?: "") }
    var classroom by remember { mutableStateOf(initialCourse?.classroom ?: "") }
    var colorHex by remember { mutableStateOf(initialCourse?.colorHex ?: "#93C5FD") }
    var note by remember { mutableStateOf(initialCourse?.note ?: "") }

    // Multi-slot drafts
    val slotDrafts = remember {
        mutableStateListOf<SlotDraft>().apply {
            if (initialSlots.isNotEmpty()) {
                initialSlots.forEach { s ->
                    add(
                        SlotDraft(
                            dayOfWeek = s.dayOfWeek,
                            startPeriod = s.startPeriod,
                            endPeriod = s.endPeriod,
                            classroom = s.classroom,
                            weeks = initialSlotWeeks[s.id] ?: emptySet()
                        )
                    )
                }
            } else {
                // Default slot: 周一 第1-2节
                add(SlotDraft(dayOfWeek = 1, startPeriod = 1, endPeriod = 2))
            }
        }
    }

    // Automation rules
    var autoPreStudy by remember { mutableStateOf(initialCourse?.autoPreStudy ?: true) }
    var autoPostHomework by remember { mutableStateOf(initialCourse?.autoPostHomework ?: true) }
    var autoLabReport by remember { mutableStateOf(initialCourse?.autoLabReport ?: false) }
    var defaultPostDays by remember { mutableIntStateOf(initialCourse?.defaultPostDueDays ?: 3) }

    val scrollState = rememberScrollState()

    GlassOverlayHost(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCourse == null) "添加课程" else "编辑课程",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Course Name
                GlassTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "课程名称",
                    placeholder = "如：高等数学",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    testTag = "course_name_input"
                )

                // Category chips
                Text(
                    text = "课程类别",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                // 5 个类别一行放不下。必须用 FlowRow：普通 Row 既不换行也不滚动，
                // 「通识公共 / 专业选修」会被挤出弹窗边界外，渲染成空白残片且点不到
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COURSE_CATEGORIES.forEach { cat ->
                        GlassChoiceChip(
                            label = cat,
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (cat == CourseCategory.LAB) autoLabReport = true
                            }
                        )
                    }
                }

                // Teacher & Default Classroom
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassTextField(
                        value = teacher,
                        onValueChange = { teacher = it },
                        label = "任课教师",
                        placeholder = "王教授",
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    GlassTextField(
                        value = classroom,
                        onValueChange = { classroom = it },
                        label = "默认教室",
                        placeholder = "教二-301",
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // 课程备注：只有用户知道的那部分信息（期末开卷、教材版本、作业提交方式…）。
                GlassTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "课程备注（选填）",
                    placeholder = "如：期末开卷，教材第3版，作业交到学号邮箱",
                    // 备注类文字块一律 1.25 倍行高（见 [withNoteLineHeight]）。
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ).withNoteLineHeight(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 6,
                    testTag = "course_note_input"
                )

                // Color Theme Picker (8 Pastel Colors)
                Text(
                    text = "主题色",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    COURSE_PALETTE.forEach { hex ->
                        val color = parseColor(hex)
                        val isSelected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .padding(if (isSelected) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.9f))
                                )
                            }
                        }
                    }
                }

                // Multi-slot Schedule Management (一周多次上课，自定义1-13节，如3-5节、11-13节)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = LimeGreenOnLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "上课时段 · ${slotDrafts.size} 个",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = LimeGreenOnLight
                            )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LimeGreenTileFaint)
                            .clickable {
                                slotDrafts.add(SlotDraft(dayOfWeek = 4, startPeriod = 3, endPeriod = 5))
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("add_slot_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            tint = LimeGreenOnLight,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            "添加",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LimeGreenOnLight
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slotDrafts.forEachIndexed { index, draft ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(OverlaySurfaceLight)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${index + 1}. ${getDayName(draft.dayOfWeek)} ${formatPeriodRange(draft.startPeriod, draft.endPeriod)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = LimeGreenOnLight
                                )

                                if (slotDrafts.size > 1) {
                                    IconButton(
                                        onClick = { slotDrafts.removeAt(index) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "删除此时间段",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Select Day of Week
                            val singleCharWeekday = LocalEffectiveFontScale > 1.6f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DAYS_OF_WEEK.forEachIndexed { dIdx, dName ->
                                    val dayNum = dIdx + 1
                                    GlassChoiceChip(
                                        label = if (singleCharWeekday) dName.removePrefix("周") else dName,
                                        selected = draft.dayOfWeek == dayNum,
                                        subtle = true,
                                        onClick = {
                                            slotDrafts[index] = draft.copy(dayOfWeek = dayNum)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Period range selection: Start Period (1..13) and End Period (start..13)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Start period dropdown
                                var startExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = startExpanded,
                                    onExpandedChange = { startExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    GlassTextField(
                                        value = "第${draft.startPeriod}节",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = "起始节",
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startExpanded) },
                                        fieldModifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = startExpanded,
                                        onDismissRequest = { startExpanded = false }
                                    ) {
                                        (1..periodTable.periodsPerDay).forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text("第${p}节 (${periodTable.slotOf(p)?.startTime ?: "--"})") },
                                                onClick = {
                                                    val newEnd = draft.endPeriod.coerceAtLeast(p)
                                                    slotDrafts[index] = draft.copy(startPeriod = p, endPeriod = newEnd)
                                                    startExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // End period dropdown
                                var endExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = endExpanded,
                                    onExpandedChange = { endExpanded = it },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    GlassTextField(
                                        value = "第${draft.endPeriod}节",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = "结束节",
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = endExpanded) },
                                        fieldModifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = endExpanded,
                                        onDismissRequest = { endExpanded = false }
                                    ) {
                                        (draft.startPeriod..periodTable.periodsPerDay).forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text("第${p}节 (${periodTable.slotOf(p)?.endTime ?: "--"})") },
                                                onClick = {
                                                    slotDrafts[index] = draft.copy(endPeriod = p)
                                                    endExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            val timeText = periodTable.timeRangeText(draft.startPeriod, draft.endPeriod)
                            Text(
                                text = "$timeText · 共 ${draft.endPeriod - draft.startPeriod + 1} 节",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // 开课周次：每周 / 单周 / 双周 / 第 a–b 周 / 自定义
                            Text(
                                text = "开课周次",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                WeekPreset.entries.forEach { preset ->
                                    GlassChoiceChip(
                                        label = preset.label,
                                        selected = draft.weeks == preset.resolve(totalWeeks),
                                        subtle = true,
                                        onClick = {
                                            slotDrafts[index] = draft.copy(weeks = preset.resolve(totalWeeks))
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (draft.weeks.isEmpty()) "未指定（按每周处理）"
                                else WeekSet.describe(draft.weeks, totalWeeks),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            var customWeeks by remember(draft.weeks, totalWeeks) {
                                mutableStateOf(
                                    if (draft.weeks.isEmpty()) "" else draft.weeks.sorted().joinToString(",")
                                )
                            }
                            GlassTextField(
                                value = customWeeks,
                                onValueChange = {
                                    customWeeks = it
                                    val parsed = WeekSet.parse(it.ifBlank { null }, totalWeeks)
                                    if (parsed.issue == null) {
                                        slotDrafts[index] = draft.copy(weeks = parsed.weeks)
                                    }
                                },
                                label = "自定义周次（留空=每周）",
                                placeholder = "如 1,3,5 或 1-8",
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            GlassTextField(
                                value = draft.classroom,
                                onValueChange = { slotDrafts[index] = draft.copy(classroom = it) },
                                label = "本时段教室（留空用默认）",
                                placeholder = classroom.ifBlank { "如：信息楼304" },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }
                }

                // Automation Rules Section
                Text(
                    text = "待办联动",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = LimeGreenOnLight
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OverlaySurfaceLight)
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoPreStudy = !autoPreStudy }
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("课前预习", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text("上课前自动生成", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactSwitch(checked = autoPreStudy, onCheckedChange = { autoPreStudy = it })
                    }

                    GlassOverlayDivider()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoPostHomework = !autoPostHomework }
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("课后作业", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text("课后自动生成", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactSwitch(checked = autoPostHomework, onCheckedChange = { autoPostHomework = it })
                    }

                    GlassOverlayDivider()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { autoLabReport = !autoLabReport }
                            .padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("实验报告", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text("实验课自动生成", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CompactSwitch(checked = autoLabReport, onCheckedChange = { autoLabReport = it })
                    }
                }
            }
        },
        confirmButton = {
            GlassPrimaryButton(
                text = "保存课程",
                enabled = name.isNotBlank(),
                onClick = {
                    if (name.isBlank()) return@GlassPrimaryButton
                    val courseToSave = (initialCourse ?: CourseEntity(
                        name = name.trim(),
                        category = category,
                        teacher = teacher.trim().ifBlank { "任课教师" },
                        classroom = classroom.trim().ifBlank { "教学楼" },
                        colorHex = colorHex,
                        note = note.trim(),
                        autoPreStudy = autoPreStudy,
                        autoPostHomework = autoPostHomework,
                        autoLabReport = autoLabReport,
                        defaultPostDueDays = defaultPostDays
                    )).copy(
                        name = name.trim(),
                        category = category,
                        teacher = teacher.trim().ifBlank { "任课教师" },
                        classroom = classroom.trim().ifBlank { "教学楼" },
                        colorHex = colorHex,
                        // 备注照写，不做「空了就当没这条」的判断：
                        // 用户把备注删干净，本来就该真的删掉。
                        note = note.trim(),
                        autoPreStudy = autoPreStudy,
                        autoPostHomework = autoPostHomework,
                        autoLabReport = autoLabReport,
                        defaultPostDueDays = defaultPostDays
                    )

                    val slotsToSave = slotDrafts.map { draft ->
                        val resolved = if (draft.weeks.isEmpty()) WeekSet.all(totalWeeks) else draft.weeks
                        SlotWithWeeks(
                            slot = CourseSlotEntity(
                                courseId = courseToSave.id,
                                dayOfWeek = draft.dayOfWeek,
                                startPeriod = draft.startPeriod,
                                endPeriod = draft.endPeriod,
                                classroom = draft.classroom.trim().ifBlank { courseToSave.classroom }
                            ),
                            weeks = resolved.filter { it in 1..totalWeeks }.toSet()
                        )
                    }

                    onSave(courseToSave, slotsToSave)
                },
                testTag = "save_course_button"
            )
        },
        dismissButton = {
            GlassQuietButton(
                text = "取消",
                onClick = onDismiss
            )
        }
    )
}

/**
 * 删除课程的二次确认（形状照 [DeleteTaskTypeConfirmDialog] 那一套）。
 *
 * 删课是不可逆的，而入口有两条：课表格子底部的「删除课程」，以及更多抽屉里
 * 课程行上的删除图标 —— 尤其后者，手指在密集列表上滑过去就点了，没有回旋余地。
 *
 * 弹层**只确认、不预演后果**：确认之后才是真正落库，[MainViewModel.deleteCourse]
 * 才会把待办移入「未关联课程」。这里要替用户回答的是「待办会不会跟着没了」，
 * 答案是不没了 —— 但答案必须由界面主动给，光问「确定吗」等于把判断推回给用户。
 *
 * 挂在课程详情弹层/抽屉**之上**：取消后退回原来那一层，接着还能点下一门课。
 */
@Composable
fun DeleteCourseConfirmDialog(
    courseName: String,
    slotCount: Int,
    linkedTaskCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    GlassOverlayHost(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "删除课程「$courseName」？",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column {
                Text(
                    text = buildString {
                        append("课程和 ")
                        append(slotCount)
                        append(" 个上课时段会被删除，这个操作不能撤销。")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (linkedTaskCount > 0) {
                        "$linkedTaskCount 条关联待办不会被删除，会移入「未关联课程」。"
                    } else {
                        "这门课没有关联待办。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            GlassTonalButton(
                text = "删除",
                destructive = true,
                onClick = onConfirm,
                testTag = "delete_course_confirm_button"
            )
        },
        dismissButton = {
            GlassQuietButton(
                text = "取消",
                onClick = onDismiss,
                testTag = "delete_course_cancel_button"
            )
        }
    )
}
