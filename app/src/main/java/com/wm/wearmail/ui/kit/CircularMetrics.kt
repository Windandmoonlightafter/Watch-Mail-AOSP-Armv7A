package com.wm.wearmail.ui.kit

import kotlin.math.abs

/**
 * 方屏安全区几何计算（纯函数，无 Android 依赖，可单元测试）。
 *
 * 适配目标：AOSP 方形屏幕手表、显示密度 320dpi、Android 8.1（API 27）、ARMv7A。
 * 与原圆形表盘版本的差异：
 * - 原版以「弦长」模型按纵向位置动态收窄列表项，防止内容被圆弧裁切；
 * - 方屏不存在圆弧裁切，内容区为矩形，因此所有列表项统一使用固定水平安全边距，
 *   可最大化利用方屏宽度与高度。
 *
 * 坐标与单位约定：
 * - 320dpi 下 1dp = 2px；
 * - 水平/垂直安全边距 16px = 8dp（@320dpi），触控热区下限 48px = 24dp；
 * - 保留原有 API 名称与签名，使各页面的 CircularItem / CircularSafeLazyColumn
 *   调用点无需逐处修改即可完成方屏适配。
 */
object CircularMetrics {

    /** 参考屏幕边长（px，仅用于向后兼容；实际布局由 Compose 屏幕尺寸决定） */
    const val SCREEN_SIZE_PX: Float = 466f

    /** 参考屏幕中心坐标（px） */
    const val CENTER_PX: Float = SCREEN_SIZE_PX / 2f

    /** 方屏安全内容区水平内边距（px）：320dpi 下 8dp = 16px */
    const val SQUARE_SAFE_INSET_PX: Float = 16f

    /** 保留原常量名以兼容既有调用与单元测试（方屏下不再表示圆半径） */
    const val SAFE_RADIUS_PX: Float = SCREEN_SIZE_PX / 2f - SQUARE_SAFE_INSET_PX

    /** 边缘缓冲区宽度（px） */
    const val EDGE_BUFFER_PX: Float = SQUARE_SAFE_INSET_PX

    /** 触控热区最小边长（px）：320dpi 下 24dp = 48px */
    const val MIN_TOUCH_TARGET_PX: Float = 48f

    /** 最小正文字号（sp 基准） */
    const val MIN_FONT_SIZE_SP: Float = 14f

    /** 方屏下任意纵向位置的可用半宽恒定，不再随 y 变化 */
    fun halfChordAt(y: Float, radius: Float = SAFE_RADIUS_PX): Float =
        SCREEN_SIZE_PX / 2f - SQUARE_SAFE_INSET_PX

    /** 方屏下任意纵向位置的可用宽度恒定 */
    fun chordWidthAt(y: Float, radius: Float = SAFE_RADIUS_PX): Float =
        SCREEN_SIZE_PX - 2f * SQUARE_SAFE_INSET_PX

    /** 方屏下任意纵向区间的可用宽度恒定 */
    fun availableWidthFor(
        top: Float,
        bottom: Float,
        radius: Float = SAFE_RADIUS_PX,
    ): Float = chordWidthAt(CENTER_PX, radius)

    /** 方屏统一水平安全内边距（px） */
    fun horizontalPaddingFor(
        top: Float,
        bottom: Float,
        radius: Float = SAFE_RADIUS_PX,
        minWidthPx: Float = 0f,
    ): Float = SQUARE_SAFE_INSET_PX

    /** 方屏列表项统一水平安全内边距（px），保留坐标系参数以兼容调用点 */
    fun horizontalPaddingForItem(
        contentOffset: Int,
        itemSize: Int,
        beforeContentPadding: Int,
        radius: Float = SAFE_RADIUS_PX,
        minWidthPx: Float = 0f,
    ): Float = SQUARE_SAFE_INSET_PX

    /** 判断某点是否落在方屏矩形安全区内 */
    fun isInsideSafeCircle(
        x: Float,
        y: Float,
        radius: Float = SAFE_RADIUS_PX,
    ): Boolean {
        val dx = abs(x - CENTER_PX)
        val dy = abs(y - CENTER_PX)
        return dx <= SCREEN_SIZE_PX / 2f - SQUARE_SAFE_INSET_PX &&
            dy <= SCREEN_SIZE_PX / 2f - SQUARE_SAFE_INSET_PX
    }

    /** 触控热区是否满足 48x48px 的下限（320dpi 下 24x24dp） */
    fun meetsTouchTarget(widthPx: Float, heightPx: Float): Boolean =
        widthPx >= MIN_TOUCH_TARGET_PX && heightPx >= MIN_TOUCH_TARGET_PX

    /** 顶部状态栏可用宽度：方屏为全宽减去安全边距 */
    fun topStatusBarWidth(radius: Float = SAFE_RADIUS_PX): Float =
        chordWidthAt(CENTER_PX, radius)
}
