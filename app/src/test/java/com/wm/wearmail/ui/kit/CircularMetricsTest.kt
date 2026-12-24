package com.wm.wearmail.ui.kit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 方屏安全区几何计算单元测试（AOSP / 320dpi / Android 8.1 / ARMv7A）。
 *
 * 与圆形表盘版本不同：方屏内容区为矩形，所有纵向位置使用统一水平安全边距，
 * 不再按圆弧弦长收窄；这些断言保护「320dpi 下 8dp = 16px 安全边距、
 * 48px 最小触控热区」等适配约束。
 */
class CircularMetricsTest {

    private val delta = 0.01f

    @Test
    fun `方屏与320dpi安全区常量符合适配要求`() {
        assertEquals(466f, CircularMetrics.SCREEN_SIZE_PX, delta)
        assertEquals(233f, CircularMetrics.CENTER_PX, delta)
        // 320dpi 下 8dp = 16px 安全边距
        assertEquals(16f, CircularMetrics.SQUARE_SAFE_INSET_PX, delta)
        assertEquals(16f, CircularMetrics.EDGE_BUFFER_PX, delta)
        // 320dpi 下 24dp = 48px 触控热区下限
        assertEquals(48f, CircularMetrics.MIN_TOUCH_TARGET_PX, delta)
    }

    @Test
    fun `方屏任意纵向位置可用宽度恒定`() {
        val expected = 466f - 16f * 2f
        for (y in listOf(0f, 60f, 233f, 400f, 466f)) {
            assertEquals(expected, CircularMetrics.chordWidthAt(y), delta)
            assertEquals(expected / 2f, CircularMetrics.halfChordAt(y), delta)
        }
        assertEquals(expected, CircularMetrics.availableWidthFor(10f, 200f), delta)
    }

    @Test
    fun `水平内边距恒定且左右对称`() {
        for (top in listOf(0f, 60f, 200f)) {
            val padding = CircularMetrics.horizontalPaddingFor(top, top + 100f)
            assertEquals(16f, padding, delta)
            val width = CircularMetrics.availableWidthFor(top, top + 100f)
            assertEquals(466f, width + padding * 2f, delta)
        }
    }

    @Test
    fun `列表项水平内边距与滚动偏移无关`() {
        for (contentOffset in listOf(0, 123, 173, 400)) {
            val actual = CircularMetrics.horizontalPaddingForItem(
                contentOffset = contentOffset,
                itemSize = 100,
                beforeContentPadding = 60,
            )
            assertEquals(16f, actual, delta)
        }
    }

    @Test
    fun `矩形安全区内外判定正确`() {
        assertTrue(CircularMetrics.isInsideSafeCircle(233f, 233f))
        assertTrue(CircularMetrics.isInsideSafeCircle(16f, 16f))
        assertTrue(CircularMetrics.isInsideSafeCircle(450f, 450f))
        assertFalse(CircularMetrics.isInsideSafeCircle(8f, 233f))
        assertFalse(CircularMetrics.isInsideSafeCircle(233f, 460f))
    }

    @Test
    fun `触控热区下限校验`() {
        assertTrue(CircularMetrics.meetsTouchTarget(48f, 48f))
        assertTrue(CircularMetrics.meetsTouchTarget(60f, 50f))
        assertFalse(CircularMetrics.meetsTouchTarget(47.9f, 48f))
        assertFalse(CircularMetrics.meetsTouchTarget(48f, 40f))
    }

    @Test
    fun `顶部状态栏宽度与屏幕可用宽度一致`() {
        assertEquals(CircularMetrics.chordWidthAt(CircularMetrics.CENTER_PX), CircularMetrics.topStatusBarWidth(), delta)
    }
}
