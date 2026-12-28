package com.example.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/**
 * 把后面那段修饰链的**可点范围**放大到至少 [minWidth] × [minHeight]，但**布局占位不变**。
 *
 * 必须接在 `size(...)` 之后：占位取的就是那一刻的固定约束。放大的那一圈向四周均匀溢出，
 * 后面的 `clickable` 与居中排布的内容都按放大后的盒子量，所以图标仍在原位。
 *
 * 溢出部分要落在没有 `clip` 的祖先范围内才点得到 —— 卡片内边距、行内留白都满足。
 */
fun Modifier.expandedTouchTarget(minWidth: Dp, minHeight: Dp = minWidth): Modifier =
    layout { measurable, constraints ->
        val visualWidth = constraints.minWidth
        val visualHeight = constraints.minHeight
        val touchWidth = maxOf(visualWidth, minWidth.roundToPx())
        val touchHeight = maxOf(visualHeight, minHeight.roundToPx())
        val placeable = measurable.measure(Constraints.fixed(touchWidth, touchHeight))
        layout(visualWidth, visualHeight) {
            placeable.place((visualWidth - touchWidth) / 2, (visualHeight - touchHeight) / 2)
        }
    }

/**
 * 给**按内容量尺寸**的东西（一行字）放大可点范围：后面那段链按「内容 + 溢出」量，
 * 这里只按内容报占位，多出来的那一圈向四周溢出。
 *
 * 用法：`touchOverflow(h, v).clickable { }.padding(horizontal = h, vertical = v)` ——
 * 后面那层 padding 必须和这里同值，点击区才正好是「字 + 一圈」，字的位置也不动。
 */
fun Modifier.touchOverflow(horizontal: Dp = 0.dp, vertical: Dp = 0.dp): Modifier =
    layout { measurable, constraints ->
        val h = horizontal.roundToPx()
        val v = vertical.roundToPx()
        val placeable = measurable.measure(constraints.offset(2 * h, 2 * v))
        layout(
            (placeable.width - 2 * h).coerceAtLeast(0),
            (placeable.height - 2 * v).coerceAtLeast(0)
        ) {
            placeable.place(-h, -v)
        }
    }
