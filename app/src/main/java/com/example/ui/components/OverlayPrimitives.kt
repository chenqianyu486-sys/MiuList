package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertRedText
import com.example.ui.theme.ChipSurfaceNeutral
import com.example.ui.theme.LimeGreenOnLight
import com.example.ui.theme.LimeGreenOnPrimary
import com.example.ui.theme.LimeGreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * 专为毛玻璃弹层设计的「浅在深上」表面色。
 *
 * 弹层本身是一块冷调雾白玻璃（`#EDF1F5` 左右），里面的卡片、输入框与胶囊
 * 不靠描边和阴影切边界，而是用不同透明度的纯白轻盈地托起来。
 */
val OverlaySurfaceLight: Color = Color.White.copy(alpha = 0.62f)
val OverlaySurfaceSubtle: Color = Color.White.copy(alpha = 0.42f)
val OverlaySurfaceFocused: Color = Color.White.copy(alpha = 0.88f)
val OverlayPillInnerSurface: Color = Color(0xFFF2F5F3)

private val OverlayFieldShape = RoundedCornerShape(12.dp)
private val OverlayChipShape = RoundedCornerShape(10.dp)
private val OverlayButtonShape = RoundedCornerShape(12.dp)

/**
 * 毛玻璃弹层里的轻量无边框输入框（基于 `BasicTextField`）。
 *
 * 静止态不描边，只靠半透明白面从雾白玻璃上托起；
 * 聚焦态平滑提亮底色并浮出一道细柔环，避免 M3 `OutlinedTextField` 的厚重感与冗余高度。
 *
 * `testTag` 挂在 `BasicTextField` 本身上，确保 `performTextInput` / `SetText` 与原控件一致。
 */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false,
    textStyle: TextStyle = TextStyle(fontSize = 14.sp, color = TextPrimary),
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null,
) {
    var focused by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> OverlaySurfaceSubtle
            focused -> OverlaySurfaceFocused
            else -> OverlaySurfaceLight
        },
        animationSpec = tween(durationMillis = 150),
        label = "glass_field_bg",
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
            focused -> LimeGreenOnLight.copy(alpha = 0.45f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "glass_field_ring",
    )
    val showRing = isError || focused

    Column(modifier = modifier) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isError) MaterialTheme.colorScheme.error else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = if (singleLine) 1 else maxLines,
            textStyle = textStyle.copy(
                color = if (enabled) textStyle.color else TextMuted,
            ),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            cursorBrush = SolidColor(LimeGreenOnLight),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .then(fieldModifier)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(OverlayFieldShape)
                        .background(containerColor)
                        .then(
                            if (showRing) {
                                Modifier.border(1.dp, ringColor, OverlayFieldShape)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                ) {
                    if (leadingIcon != null) {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            leadingIcon()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 20.dp),
                        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                    ) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = TextMuted.copy(alpha = 0.78f)),
                                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (trailingIcon != null) {
                        Box(modifier = Modifier.padding(start = 4.dp)) {
                            trailingIcon()
                        }
                    }
                }
            },
        )
    }
}

/**
 * 毛玻璃弹层里的轻量选择胶囊（替代厚重的 M3 `FilterChip`）。
 */
@Composable
fun GlassChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentDotColor: Color? = null,
    subtle: Boolean = false,
    testTag: String? = null,
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> LimeGreenPrimary
            subtle -> OverlaySurfaceSubtle
            else -> OverlaySurfaceLight
        },
        animationSpec = tween(durationMillis = 140),
        label = "glass_chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> TextMuted.copy(alpha = 0.6f)
            selected -> LimeGreenOnPrimary
            else -> TextSecondary
        },
        animationSpec = tween(durationMillis = 140),
        label = "glass_chip_fg",
    )

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(OverlayChipShape)
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                this.selected = selected
                this.role = Role.Tab
            }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (accentDotColor != null && !selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentDotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 弹层主按钮：平涂主题绿 `#BCE472` + 深墨炭字 `#1E2D0E`，无阴影。
 */
@Composable
fun GlassPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = OverlayButtonShape,
    leadingIcon: ImageVector? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    testTag: String? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = LimeGreenPrimary,
            contentColor = LimeGreenOnPrimary,
            disabledContainerColor = ChipSurfaceNeutral,
            disabledContentColor = TextMuted,
        ),
        contentPadding = contentPadding,
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 弹层轻 tonal 次按钮（替代玻璃面上的硬描边 `OutlinedButton`）。
 */
@Composable
fun GlassTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    leadingIcon: ImageVector? = null,
    shape: Shape = OverlayButtonShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    testTag: String? = null,
) {
    val bgColor = when {
        !enabled -> OverlaySurfaceSubtle
        destructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        else -> OverlaySurfaceLight
    }
    val fgColor = when {
        !enabled -> TextMuted
        destructive -> AlertRedText
        else -> TextPrimary
    }

    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(bgColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = if (destructive) FontWeight.SemiBold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 弹层安静文字按钮：显式指定高对比前景，杜绝默认继承浅底不可读的 `#BCE472`。
 */
@Composable
fun GlassQuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = TextSecondary,
    fontWeight: FontWeight = FontWeight.Medium,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    testTag: String? = null,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = OverlayButtonShape,
        colors = ButtonDefaults.textButtonColors(
            contentColor = color,
            disabledContentColor = TextMuted.copy(alpha = 0.6f),
        ),
        contentPadding = contentPadding,
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * 弹层内的 0.5dp 轻量分隔线。
 *
 * [accented] 为 true 时用浅抹茶绿标示固定区/滚动区边界（与 `CoursesTodoDetailDialog` 同语言）。
 */
@Composable
fun GlassOverlayDivider(
    modifier: Modifier = Modifier,
    accented: Boolean = false,
) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = if (accented) {
            LimeGreenPrimary.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
    )
}
