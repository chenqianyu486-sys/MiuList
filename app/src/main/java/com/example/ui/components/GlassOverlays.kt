package com.example.ui.components

import android.view.WindowManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.ui.security.SecureWindowEffect
import com.example.ui.theme.GlassTintNeutral
import com.example.ui.theme.LocalEffectiveFontScale
import com.example.ui.theme.LocalLayoutScale
import com.example.ui.theme.OverlayHazeState
import com.example.ui.theme.SheetDismissFraction
import com.example.ui.theme.adaptivePanelPadding
import com.example.ui.theme.glassSurface
import com.example.ui.theme.inverseRubberBand
import com.example.ui.theme.panelSafeArea
import com.example.ui.theme.rememberContentMaxWidth
import com.example.ui.theme.rememberMiuHaptics
import com.example.ui.theme.rubberBand
import com.example.ui.theme.scaledWithText
import com.example.ui.theme.sheetReleaseShouldDismiss
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/** 弹层圆角。原来所有 AlertDialog 都写死 20.dp，页内卡片也是同一档。 */
val GlassDialogShape = RoundedCornerShape(20.dp)

/** 底部弹层的圆角：只圆上面两角，和 M3 底部抽屉的默认形状一致。 */
val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * 弹层玻璃面的取值。**和页内卡片那套不是同一组参数**，原因有三个：
 *
 * 1. 背后不是纯白页面底，而是**一整屏有字有色的内容**。页内卡片背后可能是空白，
 *    弹层背后永远有东西，所以模糊半径要大于页内卡片那一档，糊到只剩色块为止。
 *    但**居中弹窗和底部弹层不是同一个数**：前者 40.dp（背后是页面底，糊狠一点更稳），
 *    后者 24.dp（背后是满屏彩色格子，糊狠了就成了白板），见 [GlassSheetBlurRadius]。
 * 2. 必须叠一层洗白（wash）。玻璃面是半透明的，背后压暗过的文字会直接透上来，
 *    而弹层里全是 13~17sp 的正文，它扛不住。洗白是把背光整体往白拉，
 *    等于给正文重新铺了一层底。
 * 3. 要亮度地板（floor）。同 Mica.kt 里 HazeFloorColor 那条理由：背后内容滚动/刷新时，
 *    深色文字进出会让玻璃面一闪一闪，地板把这段动态钳平。
 *
 * 面不透明度也高于页内卡片（0.72 vs 0.48）：页内卡片要透，弹层要稳，
 * 这里的取舍是「透出颜色，不透出内容」。
 */
/**
 * 弹层遮罩的不透明度。给得很轻：遮罩是**压暗背后那层**的，压重了玻璃面就白做了——
 * 玻璃的意义就是「透」，背后被压成一片黑就没有可透的东西了。
 * M3 的 Dialog 默认给 0.32，这里砍掉一半还多。
 *
 * 提成文件级常量而不是只放在 [GlassOverlay] 里：还有几处弹窗因为嵌套关系
 * 仍然是独立窗口（独立窗口里的 haze 读不到页面那层源层，做不了毛玻璃），
 * 它们拿不到 [GlassOverlayHost]，但遮罩得跟全 App 对齐，只能直接引用这个数。
 */
const val GlassOverlayScrimAlpha = 0.14f

private object GlassOverlay {
    const val FACE_ALPHA = 0.72f
    val BLUR_RADIUS = 40.dp
    const val WASH = 0.42f
    const val FLOOR = 0.5f
}

/**
 * **底部弹层**的玻璃面参数，**和居中弹窗那一套刻意不同**。
 *
 * 底部弹层要满足一件居中弹窗不需要的事：**背后那一屏该透的透上来**。
 *
 * 上一版的实测把这件事卡得很死（`GlassOverlay` 那一套 0.72 / 0.42）：以周课表上打开课程弹层为例，
 * 弹层面板覆盖的那块区域里 **30.6% 的采样点背后本来就有彩色内容**（课表格子、FAB、底部浮岛），
 * 可面板一亮，那 30.6% 全都读成同一个 `(239,241,244)`——背后有东西，可一点都透不出来。
 *
 * 于是两件事必须分开记：
 *
 * 1. **背后有东西** 是打开位置决定的，不是参数决定的。课表下半屏本来就是空白网格，
 *    那个画面再怎么调参也透不出花来（见 [GlassSheetBlurRadius]）。
 * 2. **透不透得出来** 是这两个数决定的：`FACE_ALPHA` 是「不透明面盖住多少」，
 *    `WASH` 是「糊完之后往白拉多少」。0.72 + 0.42 叠起来只剩 28% 的背光，
 *    糊过一轮的低频颜色基本归零，于是无论背后有什么都读成一块白板。
 *
 * 0.72 → 0.55、0.42 → 0.30：留 45% 背光，把糊过的颜色放回来，又不至于让弹层里
 * 13~17sp 的正文直接坐在花底上（正文全是深色，落在最浅的一档粉彩上仍有 10:1 以上对比）。
 * 模糊半径仍走 [GlassSheetBlurRadius]，它管「透出多少结构」，这两个数管「透出多少对比」。
 */
private object GlassSheetFace {
    const val FACE_ALPHA = 0.55f
    const val WASH = 0.30f
    const val FLOOR = GlassOverlay.FLOOR
}

/**
 * **底部弹层**的模糊半径，24.dp。
 *
 * 它和居中弹窗那一档（[GlassOverlay.BLUR_RADIUS] 40.dp）不是同一个数，两个原因：
 *
 * 1. **弹层更高、背后更有结构**。居中弹窗只占屏幕中间一小块，两侧露出来的仍是页面底；
 *    底部弹层从屏幕底部一路铺上来，背后压着的通常是周课表那种满屏彩色格子。
 * 2. **同一个底不该配两个半径**。全 App 的弹层面只此两处（课程详情 / 待办详情），
 *    它们共用 [GlassBottomSheetHost]，所以这个数只需要一处真源。
 *
 * 别把它当「模糊强度的旋钮」用：2026-10-18 实测，40 → 24 在课表这一屏上面板区域
 * 取 18000 个采样点，**最大通道差 0**，两个构建逐像素一致——因为弹层底下多半是空白网格，
 * 糊白底等于没糊。改这个数之前先看背后有没有东西（见 [GlassSheetFace] 的注释）。
 */
val GlassSheetBlurRadius = 24.dp

/**
 * 弹层玻璃面。haze 状态必须显式给 [OverlayHazeState]——弹层虽然和页面同窗口了，
 * 但它是 MainApp 里独立的一段 Composition，拿不到页面那层挂的 CompositionLocal。
 *
 * @param blurRadius 背景模糊半径。居中弹窗走 [GlassOverlay.BLUR_RADIUS]，
 *   底部弹层走 [GlassSheetBlurRadius]。
 * @param faceAlpha / wash 不透明面与洗白的强度。居中弹窗走 [GlassOverlay] 那一档，
 *   底部弹层走 [GlassSheetFace] 那一档。
 */
@Composable
fun Modifier.glassOverlaySurface(
    shape: Shape,
    blurRadius: Dp = GlassOverlay.BLUR_RADIUS,
    faceAlpha: Float = GlassOverlay.FACE_ALPHA,
    wash: Float = GlassOverlay.WASH,
    hazeFloor: Float = GlassOverlay.FLOOR,
): Modifier = glassSurface(
    shape = shape,
    tint = GlassTintNeutral,
    tintAlpha = faceAlpha,
    blurRadius = blurRadius,
    hazeWash = wash,
    hazeFloor = hazeFloor,
    hazeState = OverlayHazeState,
)

/**
 * 把**当前这个独立窗口**的遮罩压暗程度对齐全 App 弹层（[GlassOverlayScrimAlpha]）。
 *
 * 给那些因为嵌套关系必须是独立窗口、拿不到 haze 因而做不了玻璃面的弹层用
 * （`DatePickerDialog`、包时间选择器的裸 `Dialog`）：玻璃做不到，**压暗至少要对齐**，
 * 否则同一个 App 里会同时存在 0.14 和 0.32 两种遮罩。
 *
 * 为什么不能靠 `DialogProperties`：当前 Compose（UI 1.7.x）的 `DialogProperties`
 * 只有 `dismissOnBackPress` / `dismissOnClickOutside` / `securePolicy` /
 * `usePlatformDefaultWidth` / `decorFitsSystemWindows`，**没有任何遮罩参数**——
 * 弹层遮罩是平台按主题给窗口的。只能自己拿到底层 `Window` 设 dimAmount。
 *
 * 必须在 `Dialog` 的**内容**里调用：那时 `LocalView.current.parent` 才是那个窗口。
 */
@Composable
fun AlignDialogWindowScrim() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.setDimAmount(GlassOverlayScrimAlpha)
        }
    }
}

/**
 * 毛玻璃弹层宿主，参数与 M3 的 `AlertDialog` 一致，替换时只需改函数名、删掉 containerColor。
 *
 * **为什么不用 M3 的 AlertDialog**（两条，都是实测出来的）：
 *
 * 1. 它的容器 Surface 由 M3 内部绘制，内容组件 `AlertDialogContent` 是 **internal** 的，
 *    外面拿不到，也就挂不上 `hazeEffect`。而毛玻璃要的恰恰是模糊，
 *    半透明不透明色块不叫毛玻璃。
 * 2. 更根本的一条：`Dialog` / `ModalBottomSheet` 跑在**独立窗口**里，而 haze 1.3.1
 *    读不到别的窗口的源层。实测把玻璃面挂进 Dialog 之后，背后的字清清楚楚透上来，
 *    一个像素都没糊。所以弹层改成和页面同窗口的 overlay，haze 才接得上——
 *    这条和 MoreDrawer 是同一个前提，只是那里本来就做对了。
 *
 * 代价是原来由 Dialog 窗口白送的三件事要自己补：返回键、点外面关闭、点击不穿透。
 * 三件都在下面实现了，缺一件的表现都是「像逻辑 bug 而不是渲染 bug」。
 */
@Composable
fun GlassOverlayHost(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * 挂在**面板**（那个 Column）上的 modifier。默认 no-op，不影响任何现有调用点。
     *
     * M3 `AlertDialog` 的 `modifier` 挂在面板上，所以从它迁移过来的调用点想挂
     * testTag 时要走这里，而不是上面的 `modifier`：后者挂在遮罩那个 fillMaxSize 的
     * Box 上，挂上去 bounds 会变成全屏，语义节点指向的是「点一下就关弹窗」的那一层。
     */
    panelModifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    /**
     * 内容区之后、按钮行之前的一小块**不滚动**区域。
     *
     * 给「保存被拦下时要说的话」这类东西用：表单内容一长就被推进滚动区看不见了，
     * 而用户点完保存正盯着按钮 —— 提示出现在视口外，表现就和「点了没反应」一样。
     * 默认 null，其它弹层不受影响。
     */
    belowContent: @Composable (() -> Unit)? = null,
    shape: Shape = GlassDialogShape,
    scrimAlpha: Float = GlassOverlayScrimAlpha,
    horizontalPadding: Dp = 40.dp,
    alignment: Alignment = Alignment.Center,
    /**
     * 弹层挂着期间禁止截屏 / 录屏（`FLAG_SECURE`）。
     *
     * **只有含密码的弹层才该打开它。** 开着的时候整个窗口都不能被截图，
     * 所以「给课表截张图」这种正常需求不受影响的前提是：它只在那两个
     * 弹层开着的时候生效。
     *
     * 开关本身的语义见 [com.example.ui.security.SecureWindowEffect]。
     */
    secure: Boolean = false,
) {
    // 标志加在**这个弹层所在的窗口**上：同窗口 overlay 就是 Activity 窗口，
    // 独立 Dialog 窗口则是它自己那个（由 SecureWindowEffect 内部判断）。
    SecureWindowEffect(enabled = secure)

    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val enterAnimatable = remember { Animatable(0f) }
    val density = LocalDensity.current

    val dismissWithAnimation: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                enterAnimatable.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing)
                )
                onDismissRequest()
            }
        }
    }

    LaunchedEffect(Unit) {
        enterAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = 450f
            )
        )
    }

    // 返回手势跟手：全部在 draw 阶段读取进度，避免逐帧重组整个弹窗子树。
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = true) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            dismissWithAnimation()
        } catch (e: CancellationException) {
            coroutineScope.launch {
                Animatable(backProgress).animateTo(0f, spring(dampingRatio = 0.9f)) {
                    backProgress = value
                }
            }
            throw e
        }
    }

    // 面板宽度上限跟着**内容列**走：宽屏上弹层比底下那一列还宽，
    // 看起来就像弹层不属于这个 App；而内容列本身现在会随窗口放宽
    // （手机 480dp、平板最高 680dp，见 Responsive.kt）。
    val contentMaxWidth = rememberContentMaxWidth()
    val effectiveFontScale = LocalEffectiveFontScale

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val p = enterAnimatable.value.coerceIn(0f, 1f)
                drawRect(Color.Black.copy(alpha = scrimAlpha * p))
            }
            // 遮罩层自己吃掉点击：外面那一大片空白就是「点外面关闭」的区域。
            // indication 置 null，只消费事件、不留涟漪。
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { dismissWithAnimation() },
        contentAlignment = alignment,
    ) {
        // 弹层面板只在**安全区**内排布。
        //
        // 之前 maxHeight 直接取整屏高度、面板垂直居中，于是高弹层（教务同步、
        // 课程编辑这些表单长的）会一头钻进状态栏、一头压住导航栏。异形屏上
        // 刘海/挖孔正好落在那儿，标题被系统图标压住，底部按钮被导航条切掉。
        //
        // 现在把面板整体放进安全区（状态栏 + 导航栏 + 刘海/挖孔 + 键盘），
        // 并用**安全区后的可用高度**作为上限。
        val safeInsets = panelSafeArea
        val layoutDirection = LocalLayoutDirection.current
        val safeTopPx = safeInsets.getTop(density)
        val safeBottomPx = safeInsets.getBottom(density)
        // 左右两侧要按布局方向取：RTL 下 getLeft 会变成右边。
        val safeLeftPx = safeInsets.getLeft(density, layoutDirection)
        val safeRightPx = safeInsets.getRight(density, layoutDirection)
        val safeTop = with(density) { safeTopPx.toDp() }
        val safeBottom = with(density) { safeBottomPx.toDp() }
        val safeLeft = with(density) { safeLeftPx.toDp() }
        val safeRight = with(density) { safeRightPx.toDp() }
        // 可用高度 = 整屏 - 上下安全区，再留 32dp 呼吸。
        val availableHeight =
            (maxHeight - safeTop - safeBottom - 32.dp).coerceAtLeast(0.dp)
        // 屏幕宽度在**外层**取：内层 Box 拿不到 BoxWithConstraints 的 scope。
        val screenWidth = maxWidth
        // 面板左右留白：基准屏 40dp；窄屏按屏宽收；
        // **大字号时再收到 16dp**——40dp 在系统字号 2.0 时会把 411dp 的屏
        // 压成 331dp 的面板，标题、按钮全被挤成两三行。
        // 调用点显式给了更小值的（长表单那三个）仍然照它自己的来。
        val horizontalMargin =
            if (effectiveFontScale > 1.3f) {
                minOf(horizontalPadding, 16.dp)
            } else {
                minOf(horizontalPadding, adaptivePanelPadding(screenWidth))
            }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = safeLeft, end = safeRight, top = safeTop, bottom = safeBottom),
            contentAlignment = alignment
        ) {
            // 把「这块面板还剩多少高度」告诉内容区：
            // 弹层里那些**写死高度**的可滚动区（课程详情的关联待办列表、
            // 快速生成的预览、导入预览）要按它封顶 ——
            // 写死的 dp 在大字号下装不下放大的内容，在矮屏上又白占一截。
            CompositionLocalProvider(LocalPanelAvailableHeight provides availableHeight) {
            Column(
                modifier = panelModifier
                    .padding(horizontal = horizontalMargin)
                    // 面板宽度上限跟着**内容列**走（见上面的 contentMaxWidth）：
                    // 宽屏上弹层比底下那一列还宽，看起来就像弹层不属于这个 App。
                    .widthIn(max = contentMaxWidth)
                    .heightIn(max = availableHeight)
                    .graphicsLayer {
                        val p = enterAnimatable.value.coerceIn(0f, 1f)
                        alpha = p
                        val backScale = 1f - (1f - DialogBackMinScale) * backProgress
                        val scale = (0.92f + 0.08f * p) * backScale
                        scaleX = scale
                        scaleY = scale
                    }
                    .glassOverlaySurface(shape)
                    // 面板根吃掉点击，否则点面板的空白会当成「点外面」把弹层关掉。
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {}
                    .selectableGroup()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                title?.let {
                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) { it() }
                }
                text?.let {
                    // 文本区**按内容高度占位**（fill = false）：
                    //
                    // - 内容短时面板跟着收，不留一大片空白（周次选择这种三行弹层
                    //   以前会被撑到整屏高，按钮孤零零贴在底部）；
                    // - 内容长时会被约束在剩余高度内，由内层的 verticalScroll 滚动，
                    //   按钮行始终在面板底部可见（这一条各表单弹层自己保证）。
                    //
                    // 直接写死 `fill = true` 会把「始终占满」和「按钮不被裁」
                    // 当成同一件事：前者其实只是让短内容的面板变高，不良观感。
                    Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) { it() }
                }
                belowContent?.let {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { it() }
                }
                // 按钮行：大字号时**竖排**。
                //
                // 横排时两个按钮各自按内容宽度量，字号 2.0 下「修改账号/学期」
                // 与「清除已存凭据」加起来超过面板宽，于是各自在按钮内部折成
                // 两三行（实测截图）。竖排让每个按钮独占一行、文字不折，
                // 顺序仍是「取消/次要 → 确认/主要」，和横排时从左到右一致。
                if (effectiveFontScale > 1.3f) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
            }
        }
    }
}

/**
 * 当前弹层面板的**可用高度**（dp）。
 *
 * 弹层里那些「写死高度的可滚动区」要按它封顶：
 * 写死的 dp 在大字号下装不下放大的内容，在矮屏上又会白占一截。
 *
 * 不在弹层里时是 [Dp.Unspecified] —— 调用方按「没有上限」处理。
 */
val LocalPanelAvailableHeight: ProvidableCompositionLocal<Dp> =
    staticCompositionLocalOf { Dp.Unspecified }

/**
 * 弹层内**可滚动区**的高度上限：跟着字号放大，但不许超过面板的可用高度。
 *
 * ## 为什么两个都要
 *
 * 只按字号放大：矮屏上这块区会顶出面板（面板自己会裁，裁掉的就是内容）。
 * 只按可用高度：大字号时字变高了、框没变，条目被挤得只剩半行。
 *
 * @param designHeight 基准字号下这块区的高度（dp）。
 */
@Composable
fun panelScrollMaxHeight(designHeight: Dp): Dp {
    val scaled = designHeight.scaledWithText()
    val panel = LocalPanelAvailableHeight.current
    return if (panel == Dp.Unspecified) scaled else minOf(scaled, panel)
}

/**
 * 毛玻璃底部弹层（替代 `ModalBottomSheet`）。
 *
 * 展开与收起动效设计：
 * 1. 物理弹簧展开：初始帧定位在屏幕底部之外（结合首帧兜底保证零闪烁），以物理阻尼弹簧平滑升起；
 * 2. 遮罩层（Scrim）与透明度渐变同步：随弹层升起同步淡入，随收起或拖拽平滑淡出；
 * 3. 拖拽胶囊指示条（Drag Handle）：顶部居中展示 36×4.5dp 圆角胶囊，直观表达弹层交互性；
 * 4. 下拉手势收起（Drag-to-dismiss）：支持顶部指示条直接拖拽；内容里下拉也能带着弹层一起走，
 *    但**只在内容整体已经在顶时**才接管（见参数 `contentAtTop`）——
 *    内容滚到头时那一下「滑不动」的剩余位移不属于「关闭弹层」，
 *    抢过来拖动弹层会让弹层沉下去并淡到 20% 不透明度，看着像「弹层突然变透」；
 * 5. 阻尼与弹性复位：在静止位置继续往上拉时，弹层从底边轻轻抻长一点（越拉越沉，上限 [SheetPullUpMax]），
 *    松手干脆收回；下拉未达阈值松手时自然回弹，超过阈值顺势滑出屏幕，但松手时往上甩一律回弹；
 * 6. 返回键/点击遮罩平滑退场：播放顺滑的下沉淡出动画后再触发销毁；返回手势跟手下沉一小段（[SheetBackSinkMax]）。
 */
@Composable
fun GlassBottomSheetHost(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = GlassSheetShape,
    scrimAlpha: Float = GlassOverlayScrimAlpha,
    showDragHandle: Boolean = true,
    /**
     * 面板的模糊半径，默认 [GlassSheetBlurRadius]（24.dp）。
     *
     * 这一层目前只有课程详情和待办详情两个弹层在用，所以默认值就是这两个弹层的值；
     * 参数留着是为了以后若有第三种弹层（比如更高的抽屉）需要另一档时，不必再改公共件。
     */
    blurRadius: Dp = GlassSheetBlurRadius,
    /**
     * 内容是否**整体**已经在顶部。
     *
     * 弹层只在这个条件成立时接管内容的下拉手势（把弹层一起往下带）。
     * 必须是**全局**判断，不能只看某一个滚动容器：
     * 待办编辑弹层里同时有「表单」和「课程滚筒」两个可滚区域，
     * 滚筒在顶但表单不在顶时，下拉应该滚表单，而不是把弹层整个拽下去。
     *
     * 内容**没有**可滚区域时传 `{ true }`：此时下拉拖走弹层正是想要的行为。
     */
    contentAtTop: () -> Boolean = { true },
    content: @Composable () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    // 屏幕高度要**物理**像素，不能拿缩放后的 density 去换算：
    // `screenHeightDp` 是物理 dp，而 density 现在带着版式缩放系数（窄屏 0.82），
    // 直接 `.dp.toPx()` 会得到「物理高度 × 系数」——比真实屏幕高一截，
    // 于是首帧起始位置偏低、拖拽阈值（屏高的 28%）也跟着偏。
    //
    // 物理密度 = 现在的 density ÷ 版式缩放系数。
    val layoutScale = LocalLayoutScale.current
    val screenHeightPx = configuration.screenHeightDp * (density.density / layoutScale)

    // 弹层高度（像素），测量完成后更新
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    // 展开动画进度：0f = 完全在屏幕底部外，1f = 完全展开就位
    val enterAnimatable = remember { Animatable(0f) }

    // 实时下拉拖拽偏移量（向下拖为正，永远 ≥ 0）
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    // 在静止位置继续往上拉的**原始**位移（≥ 0）与**视觉**位移（≥ 0）。
    // 视觉位移直接参与弹簧回弹，中途被手指再接住时用 inverseRubberBand 反算回原始位移。
    var pullUpRawPx by remember { mutableFloatStateOf(0f) }
    var pullUpVisualPx by remember { mutableFloatStateOf(0f) }

    // 系统返回手势的进度（0~1），弹层跟着往下沉一小段。
    var backProgress by remember { mutableFloatStateOf(0f) }

    // 防止多次触发关闭回调
    var isDismissing by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                enterAnimatable.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing)
                )
                onDismissRequest()
            }
        }
    }

    val pullUpMaxPx = with(density) { SheetPullUpMax.toPx() }
    val backSinkMaxPx = with(density) { SheetBackSinkMax.toPx() }

    val computeEffectiveHeight: () -> Float = {
        if (sheetHeightPx > 0f) sheetHeightPx else screenHeightPx
    }

    // 拖拽触发关闭：直接从当前 dragOffsetY 出发并继承松手初速度，无顿挫、无超程。
    val dismissFromDrag: (Float) -> Unit = { velocityY ->
        if (!isDismissing) {
            isDismissing = true
            val targetPx = computeEffectiveHeight()
            coroutineScope.launch {
                Animatable(dragOffsetY).animateTo(
                    targetValue = targetPx,
                    initialVelocity = velocityY.coerceAtLeast(0f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 460f
                    )
                ) {
                    dragOffsetY = value
                }
                onDismissRequest()
            }
        }
    }

    LaunchedEffect(Unit) {
        enterAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 380f
            )
        )
    }

    // 返回手势跟手：只沉一小段（[SheetBackSinkMax]），松手才真的收走；取消就干脆地收回。
    PredictiveBackHandler(enabled = true) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            dismissWithAnimation()
        } catch (e: CancellationException) {
            coroutineScope.launch {
                Animatable(backProgress).animateTo(0f, spring(dampingRatio = 0.9f)) {
                    backProgress = value
                }
            }
            throw e
        }
    }

    val velocityTracker = remember { VelocityTracker() }
    val haptics = rememberMiuHaptics()

    val defaultDismissThreshold = with(density) { 120.dp.toPx() }
    val dismissVelocityThreshold = with(density) { 1000.dp.toPx() }
    val dismissThresholdPx = if (sheetHeightPx > 0f) sheetHeightPx * SheetDismissFraction else defaultDismissThreshold

    // 回弹只有一个：手指再次按上来时先把它停掉，免得两路同时改位移、弹层发抖。
    var settleJob by remember { mutableStateOf<Job?>(null) }
    // 触感只在「刚跨过去」那一下给，回到线内才重新算。
    var pastDismissThreshold by remember { mutableStateOf(false) }
    var pullUpTicked by remember { mutableStateOf(false) }

    // 统一入口：delta 向下为正。先还掉反方向的那一份，再记到自己这一边，
    // 所以往上推过之后立刻往下拉，弹层马上就跟手，没有一段空走。
    val applyDrag: (Float) -> Unit = { delta ->
        if (settleJob?.isActive == true) {
            settleJob?.cancel()
            // 上拉回弹中途被手指再次接住：反算回原始位移以无缝衔接。
            if (pullUpVisualPx > 0f && pullUpRawPx == 0f) {
                pullUpRawPx = inverseRubberBand(pullUpVisualPx, pullUpMaxPx)
            }
        }
        if (delta > 0f) {
            val repay = minOf(pullUpRawPx, delta)
            pullUpRawPx -= repay
            dragOffsetY += delta - repay
        } else if (delta < 0f) {
            val repay = minOf(dragOffsetY, -delta)
            dragOffsetY -= repay
            pullUpRawPx += -delta - repay
        }
        pullUpVisualPx = rubberBand(pullUpRawPx, pullUpMaxPx)
        val past = dragOffsetY > dismissThresholdPx
        if (past && !pastDismissThreshold) haptics.tick()
        pastDismissThreshold = past
        if (pullUpRawPx == 0f) {
            pullUpTicked = false
        } else if (!pullUpTicked && pullUpVisualPx >= pullUpMaxPx * 0.8f) {
            pullUpTicked = true
            haptics.tick()
        }
    }

    val handleDragEnd: (Float) -> Unit = { velocityY ->
        val thresholdHeight = dismissThresholdPx / SheetDismissFraction
        when {
            pullUpRawPx > 0f || pullUpVisualPx > 0f -> {
                pullUpRawPx = 0f
                settleJob = coroutineScope.launch {
                    // 上拉只是反馈：直接对视觉位移做临界阻尼弹簧回收，无滞顿。
                    Animatable(pullUpVisualPx).animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 700f
                        )
                    ) { pullUpVisualPx = value }
                    pullUpTicked = false
                }
            }
            sheetReleaseShouldDismiss(dragOffsetY, velocityY, thresholdHeight, dismissVelocityThreshold) ->
                dismissFromDrag(velocityY)
            else -> settleJob = coroutineScope.launch {
                Animatable(dragOffsetY).animateTo(
                    targetValue = 0f,
                    initialVelocity = velocityY,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = 460f
                    )
                ) { dragOffsetY = value }
                pastDismissThreshold = false
            }
        }
    }

    // 连接对象是 remember 出来的，捕获的是**第一次**组合时的那份 lambda。
    // 内容侧每次重组传进来的 lambda 都是新的，直接捕获会读到过期的判断。
    // rememberUpdatedState 保证回调里读到的一定是最新的一份。
    val currentContentAtTop by rememberUpdatedState(contentAtTop)
    val currentApplyDrag by rememberUpdatedState(applyDrag)
    val currentHandleDragEnd by rememberUpdatedState(handleDragEnd)

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // 弹层已经被拉开（往下或往上）时，反方向的手势先把弹层收回原位，
                // 收完之前内容不动。
                if (delta < 0 && dragOffsetY > 0f) {
                    val consumed = delta.coerceAtLeast(-dragOffsetY)
                    currentApplyDrag(consumed)
                    return Offset(0f, consumed)
                }
                if (delta > 0 && pullUpRawPx > 0f) {
                    val consumed = delta.coerceAtMost(pullUpRawPx)
                    currentApplyDrag(consumed)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val delta = available.y
                // **只有内容整体已经在顶时**，剩下的下拉位移才是「把弹层往下带」。
                //
                // 这里拿到的 available 是「内容没吃掉的剩余位移」，而它在两种情形下
                // 长得**一模一样**：
                //   1. 内容还能往回滚（滚到头了）；
                //   2. 内容本来就滚不动（比如只剩课程滚筒一个滚动容器，且它已经在顶）。
                // 分不出来的时候一律拖动弹层，后果是：用户只是在弹层里滑一下，
                // 弹层却被整个拽下去，并且一路淡到 20% 不透明度 ——
                // 看着就是「弹层突然变透」。
                //
                // 所以判断权交给内容：[contentAtTop] 只有内容自己知道。
                if (delta > 0 && currentContentAtTop()) {
                    currentApplyDrag(delta)
                    return Offset(0f, delta)
                }
                // 内容推到底（或本来就推不动）之后剩下的上推，交给弹层做那一点抵抗。
                // 弹层吃掉它，内容自己的越界拉伸就不会再叠一层。
                if (delta < 0 && dragOffsetY == 0f) {
                    currentApplyDrag(delta)
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY > 0f || pullUpRawPx > 0f) {
                    currentHandleDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // 只有弹层真的被拖动过，惯性收尾才轮到它做决定。
                // 内容自己的快速滚动（长备注一甩到底）也会走到这里并带着大速度，
                // 不加这个判断，甩一下内容就把整个弹层甩关了。
                if (dragOffsetY > 0f || pullUpRawPx > 0f) {
                    currentHandleDragEnd(available.y)
                }
                return available
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val h = computeEffectiveHeight()
                val offset = h * (1f - enterAnimatable.value) + dragOffsetY + backSinkMaxPx * backProgress
                val fraction = if (h > 0f) (1f - (offset / h)).coerceIn(0f, 1f) else enterAnimatable.value
                drawRect(Color.Black.copy(alpha = scrimAlpha * fraction))
            }
            // 遮罩层自己吃掉点击：外面那一大片空白就是「点外面关闭」的区域。
            //
            // 和面板一样用 pointerInput 而不是 clickable：clickable 是语义合并边界，
            // 会把弹层里滚动容器的 ScrollBy 语义并到这块全屏节点上 ——
            // 无障碍/测试工具拿到的滚动视口就成了整块屏幕。
            .pointerInput(Unit) {
                detectTapGestures {
                    dismissWithAnimation()
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(top = 24.dp)
                // Haze 按布局定位缓存采样坐标，纯图层平移会让入场后的坐标滞留在屏幕外。
                .offset {
                    val h = computeEffectiveHeight()
                    val offsetY = h * (1f - enterAnimatable.value) + dragOffsetY + backSinkMaxPx * backProgress
                    IntOffset(0, offsetY.roundToInt())
                }
                .graphicsLayer {
                    val h = computeEffectiveHeight()
                    val offsetY = h * (1f - enterAnimatable.value) + dragOffsetY + backSinkMaxPx * backProgress
                    val fraction = if (h > 0f) (1f - (offsetY / h)).coerceIn(0f, 1f) else enterAnimatable.value
                    alpha = (0.2f + 0.8f * fraction).coerceIn(0f, 1f)
                    // 上拉抵抗：从底边往上轻轻抻长一点（最多 [SheetPullUpMax]）。
                    // 不平移：玻璃面铺到窗口底，平移会在底边露出一条缝。
                    val pullPx = pullUpVisualPx
                    if (pullPx > 0f && size.height > 0f) {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleY = 1f + pullPx / size.height
                    }
                }
                .glassOverlaySurface(
                    shape = shape,
                    blurRadius = blurRadius,
                    // 底部弹层走自己那一档面参数（比居中弹窗透），理由见 [GlassSheetFace]。
                    faceAlpha = GlassSheetFace.FACE_ALPHA,
                    wash = GlassSheetFace.WASH,
                    hazeFloor = GlassSheetFace.FLOOR,
                )
                .nestedScroll(nestedScrollConnection)
                // 面板根吃掉点击，否则点面板的空白会当成「点外面」把弹层关掉。
                //
                // 用 pointerInput 而不是 clickable：clickable 会带一个空的 onClick 语义，
                // 而它又是 mergeDescendants 的合并边界，会把内容里的滚动语义
                // （ScrollBy / ScrollAxisRange）并进「整个面板」这个节点 ——
                // 无障碍与测试工具拿到的滚动视口就成了整块面板（连固定操作栏都算进去），
                // 按它去滚内容会少滚一截，目标行停在视口外。吃掉点击不需要语义。
                .pointerInput(Unit) {
                    detectTapGestures { }
                }
        ) {
            // 安全区留白放在玻璃面**里面**，不是外面。
            //
            // 留白加在外面时，这一圈**不属于弹层**：玻璃面只画到内容为止，
            // 留白那一段露出的是底下的页面。键盘弹起时这段正好是
            // 「弹层底边到键盘顶边」之间的空档 —— 实测 110px，
            // 底下的清单页（"换个筛选条件，或点右下角添加"）整句透上来，
            // 看着像弹层没画完。导航栏那一档也一样：弹层玻璃到屏幕底之间有条缝。
            //
            // 挪进面里之后，玻璃一路铺到窗口底（键盘后面），内容照旧被抬到
            // 键盘上方 —— 内容与面各归各位。
            Box(
                modifier = Modifier
                    // 底部弹层原来只避让导航栏。异形屏横过来时，刘海/挖孔在**左右两侧**，
                    // 导航栏 inset 管不到那儿，弹层的内容会压在挖孔下面。
                    // 改用完整安全区：底部仍是导航栏，左右补上挖孔。
                    .windowInsetsPadding(
                        // 用 safeDrawing 而不是只取导航栏：它 = 系统栏 ∪ 刘海/挖孔 ∪ **键盘**。
                        //
                        // 底部弹层现在**带输入框**（待办编辑弹层），键盘弹起时必须把内容
                        // 抬到键盘上方 —— edge-to-edge 下窗口不会自己 resize，
                        // 键盘是以 inset 形式给出的，不接这一项，内容就正好压在键盘底下，
                        // 而这时候用户正要往标题里打字。
                        //
                        // 底边取的是**最大值**（导航栏与键盘不叠），所以键盘在时是键盘高、
                        // 不在时是导航栏高，与居中弹窗那套 panelSafeArea 是同一个口径。
                        WindowInsets.safeDrawing
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
                    // 量的是**内容高**（留白之外）：进场动画的位移与下拉关闭的阈值
                    // 都按内容高算，跟以前一致；留白只是把内容顶上去，不参与。
                    .onGloballyPositioned { coordinates ->
                        if (coordinates.size.height > 0) {
                            sheetHeightPx = coordinates.size.height.toFloat()
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (showDragHandle) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    var handleDragY = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            settleJob?.cancel()
                                            handleDragY = 0f
                                            velocityTracker.resetTracking()
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            // 手柄挂在会 .offset 下移的面板内，change.position 是局部坐标导致测速失真；
                                            // 改用累计位移还原真实的屏幕空间甩动速度。
                                            handleDragY += dragAmount
                                            velocityTracker.addPosition(change.uptimeMillis, Offset(0f, handleDragY))
                                            currentApplyDrag(dragAmount)
                                        },
                                        onDragEnd = {
                                            currentHandleDragEnd(velocityTracker.calculateVelocity().y)
                                        },
                                        onDragCancel = {
                                            currentHandleDragEnd(0f)
                                        }
                                    )
                                }
                                .padding(top = 10.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 34.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f))
                            )
                        }
                    }
                    content()
                }
            }
        }
    }
}

/** 底部弹层上拉抵抗的上限：只是「拉不动」的暗示，抻得再多就重了。 */
private val SheetPullUpMax = 12.dp

/** 返回手势进行中，底部弹层最多跟着沉下去这么多；松手才真正收走。 */
private val SheetBackSinkMax = 48.dp

/** 返回手势进行中，居中弹窗最多缩到这一档。 */
private const val DialogBackMinScale = 0.96f

/** 底部弹层里的标准内容块：留出底部呼吸、左右对齐，支持内容超出时优雅滚动。 */
@Composable
fun SheetContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 28.dp)
    ) {
        content()
    }
}

/** 两个内容块之间的一行呼吸。 */
@Composable
fun SheetGap(height: Dp) {
    Spacer(modifier = Modifier.height(height))
}