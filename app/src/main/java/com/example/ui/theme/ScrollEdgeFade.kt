package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * 滚动视口顶部的「模糊渐隐带」：滚动区与上方固定区之间的那道过渡。
 *
 * ## 要解决的问题
 *
 * 四个主页面的滚动内容都**止步于视口上缘**——卡片往上滚，到那条线就被一刀切平，
 * 上半截凭空消失。上面那层（顶栏 / 筛选 chip / 周几表头）是固定不动的，于是
 * 滚动区与非滚动区之间出现一条硬边：静止时看不出来，一滚动就像内容撞上了一堵墙。
 *
 * ## 做法
 *
 * 一条压在滚动视口顶部的窄带（[ScrollEdgeFadeHeight]）：
 *
 *   1. **渐进模糊**：haze 的 [HazeProgressive] 竖向梯度——上缘整段糊开、
 *      往下模糊量线性收到 0。内容不是「淡出」，而是「化开」：淡出会留下半透明的字
 *      和一层没盖住的硬边，糊开是整片一起虚掉，读起来是景深而不是残影。
 *   2. **白纱**（[ScrollEdgeWashStops]）：极轻的白，上缘最浓、往下化没。
 *      它压住模糊结果里仍偏深的那一片（正文被糊成灰条），同时让上缘的明度
 *      向顶栏那层浅底靠拢，接缝读起来是「一块磨砂边」而不是「一条切线」。
 *      强度刻意压得很低：要的是通透，不是一片雾。
 *   3. **随滚动淡入淡出**：只在视口**已经滚过**时出现
 *      （[LazyListState.canScrollBackward] / [ScrollState.canScrollBackward]），
 *      回到顶部就收干净——静止的页面不该头顶一直挂着一层纱。
 *
 * ## 为什么带子要自带一份 haze 源（[ScrollEdgeFadeSource]）
 *
 * haze 的源层要**先画完**，效果层才拿得到那帧完整的纹理。页面级的源
 * （MainActivity 内容 Box 上那份）在页面还在往下画的时候就还没合完——
 * 在它内部、和列表同层画出的效果节点读到的是半成品，实测**一点都糊不出来**
 * （只剩一条透明的带子）。浮岛与抽屉能糊，是因为它们排在整页内容**之后**。
 *
 * 所以这里照 haze 的标准用法来：滚动容器自己挂一份源（[scrollEdgeSource]），
 * 带子是它的**兄弟节点**、排在它后面，读到的就是「列表已画完、带子还没画」
 * 的那一刻。带子的效果再按 [ScrollEdgeFadeSource.key] 只认这一份源，
 * 不掺进页面上别的源（否则同一个位置的内容会被重复叠进模糊层）。
 *
 * ## 两个前提
 *
 * * 带子**不吃手势**：它只画不接触摸，下面的列表照常滚动、横滑翻周也不受影响。
 * * 拿不到 haze 状态时（独立窗口里的预览等）退化成只有白纱的渐隐：
 *   模糊没有，但硬边也被柔掉，功能不崩。
 */

/** 渐隐带的高度。40dp 与顶栏同高：上缘最浓的一段刚好落在「一行界面」的尺度里。 */
val ScrollEdgeFadeHeight: Dp = 40.dp

/**
 * 渐隐带的模糊半径。
 *
 * 比小控件那档（18dp）**再轻一档**：带子只有 40dp 高，且滚动时内容一直在它下面过，
 * 更深的核在浅色卡片上会糊出一条偏重的灰影，读起来是「脏」而不是「通透」；
 * 16dp 刚好让字认不出，又不留下明显的色块。别再往 28dp 的卡片档靠：
 * 那档的核会越过带子下缘，把本该清晰的坡脚也一起拉花。
 */
val ScrollEdgeFadeBlurRadius: Dp = 16.dp

/** 出现 / 消失的时长。和浮岛高亮（150ms）、卡片退场（220ms）同一个呼吸节奏。 */
private const val ScrollEdgeFadeMs = 200

/**
 * 白纱的竖向渐变。
 *
 * 0.30 是「能压住糊开的灰字、又不把壁纸洗白」的档位——默认壁纸本身就是近白的
 * 粉彩渐变，纱再浓一点就会和上下两片分不出来，反而露出带子的形状；
 * 再淡一点，模糊后的正文会以灰影的形式留在带子里，显得脏。
 */
private val ScrollEdgeWashStops = arrayOf(
    0f to Color.White.copy(alpha = 0.30f),
    0.5f to Color.White.copy(alpha = 0.12f),
    1f to Color.Transparent
)

/** 自定义壁纸可能偏深：大幅压低白纱，避免滚动时顶部泛出明显白雾横带。 */
private val ScrollEdgeWashStopsCustom = arrayOf(
    0f to Color.White.copy(alpha = 0.10f),
    0.5f to Color.White.copy(alpha = 0.04f),
    1f to Color.Transparent
)

/**
 * 「这条带子糊的是哪份源」的凭据。
 *
 * 滚动容器用 [scrollEdgeSource] 按同一份凭据挂源；带子按它的 [key] 只取那一份。
 * 每页（课表页的两种视图各算一页）一个实例，用 `remember` 建。
 */
class ScrollEdgeFadeSource internal constructor() {
    internal val key: Any = Any()
}

/** 建一份带子专用的源凭据。跟着页面实例走，切页时自然重建。 */
@Composable
fun rememberScrollEdgeFadeSource(): ScrollEdgeFadeSource =
    remember { ScrollEdgeFadeSource() }

/**
 * 给滚动容器挂上带子专用的 haze 源。
 *
 * 必须挂在**滚动容器自己**身上（而不是外面再包一层）：源的边界就是列表的视口，
 * 带子按这个边界取样、按这个边界对齐，接缝处不会多出一圈没被糊到的地方。
 */
fun Modifier.scrollEdgeSource(
    source: ScrollEdgeFadeSource,
    hazeState: HazeState?
): Modifier = if (hazeState != null) {
    this.hazeSource(state = hazeState, key = source.key)
} else {
    this
}

/**
 * 列表版：跟着 [LazyListState] 自己判断该不该出现。
 *
 * 放在滚动容器**外面**的 Box 里、`align(Alignment.TopCenter)`：
 * 带子必须和视口的上缘严格对齐，差几 dp 就会在接缝处露一条没盖住的硬边。
 */
@Composable
fun ScrollEdgeFade(
    listState: LazyListState,
    source: ScrollEdgeFadeSource,
    modifier: Modifier = Modifier
) {
    val scrolled by remember(listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    ScrollEdgeFade(visible = scrolled, source = source, modifier = modifier)
}

/** [ScrollState] 版：给「周课表」那种 `verticalScroll` 的滚动区用。 */
@Composable
fun ScrollEdgeFade(
    scrollState: ScrollState,
    source: ScrollEdgeFadeSource,
    modifier: Modifier = Modifier
) {
    val scrolled by remember(scrollState) {
        derivedStateOf { scrollState.canScrollBackward }
    }
    ScrollEdgeFade(visible = scrolled, source = source, modifier = modifier)
}

/**
 * 渐隐带本体。
 *
 * 用 [AnimatedVisibility] 而不是「一直在画、只改 alpha」：收起来之后整层从组合里
 * 移除，静止页面不为这层模糊付任何绘制开销（逐帧跑一次 haze pass 再乘 0，
 * 画面一模一样，代价却不是零）。
 */
@Composable
fun ScrollEdgeFade(
    visible: Boolean,
    source: ScrollEdgeFadeSource,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(ScrollEdgeFadeMs)),
        exit = fadeOut(tween(ScrollEdgeFadeMs))
    ) {
        ScrollEdgeFadeLayer(source)
    }
}

@Composable
private fun ScrollEdgeFadeLayer(source: ScrollEdgeFadeSource) {
    val hazeState = LocalGlassHazeState.current
    val washStops = if (LocalWallpaperIsCustom.current) ScrollEdgeWashStopsCustom else ScrollEdgeWashStops
    val blurModifier = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeDefaults.style(
                // 源层没覆盖到的像素拿页面底色填（与 Mica.kt 的 haze 兜底同一个口径）。
                backgroundColor = HazeFallbackBg,
                tint = HazeDefaults.tint(Color.Transparent),
                blurRadius = ScrollEdgeFadeBlurRadius,
                // 这里不要颗粒：带子是「糊开的空气」，不是一块磨砂面，
                // 一点点颗粒都会把它读成一张贴上去的膜。
                noiseFactor = 0f
            )
        ) {
            // 只糊滚动容器那一份源：页面上还有壁纸和整页两层源，不筛的话
            // 同一片内容会被叠着画进模糊层，糊出来的亮度对不上。
            canDrawArea = { area -> area.key === source.key }
            // 上缘满糊、下缘收干净——这就是「模糊渐变」本身。
            progressive = HazeProgressive.verticalGradient(
                startIntensity = 1f,
                endIntensity = 0f
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ScrollEdgeFadeHeight)
            .then(blurModifier)
            .drawWithContent {
                drawContent()
                // 白纱单独一条渐变：它不吃模糊的强度轴，只负责把明度往上带一点。
                drawRect(
                    brush = Brush.verticalGradient(
                        *washStops,
                        startY = 0f,
                        endY = size.height
                    )
                )
            }
    )
}
