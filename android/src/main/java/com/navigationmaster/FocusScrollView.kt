package com.navigationmaster

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import com.facebook.react.uimanager.PixelUtil
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.annotations.ReactProp
import com.facebook.react.views.scroll.ReactScrollView
import com.facebook.react.views.scroll.ReactScrollViewManager

class FocusScrollView(context: Context) : ReactScrollView(context) {

    /**
     * "snap-start" -> aligns the focused row's top edge to the top of the ScrollView (+ paddingTop)
     * "center"     -> centers the focused row in the visible area
     * "nearest"    -> minimal scroll to keep the entire row (including its header) inside visible bounds
     */
    var scrollAlign: String = "snap-start"

    /** Extra top offset in px (e.g., to keep section headers or sticky bars clear) */
    var focusOffsetPx: Int = 0

    /** Optional bottom inset in px when the container is translated downward */
    var bottomInsetPx: Int = 0

    override fun requestChildFocus(child: View, focused: View?) {
        super.requestChildFocus(child, focused)
        if (focused != null) {
            scrollRowIntoView(focused)
        }
    }

    // override fun requestChildFocus(child: View, focused: View) {
    //     super.requestChildFocus(child, focused)
    //     scrollRowIntoView(focused)
    // }

    /**
     * Suppress Android's default partial-rect auto-scroll so it doesn't fight
     * our smoothScrollTo row alignment.
     */
    override fun computeScrollDeltaToGetChildRectOnScreen(rect: Rect?): Int {
        return 0
    }

    private fun scrollRowIntoView(focused: View) {
        val contentContainer = getChildAt(0) as? ViewGroup ?: return

        // Walk up from `focused` (`FocusItemView`) to find the direct row child
        // inside ScrollView's content container (e.g., the <View style={{ height: 240 }}> row)
        var rowView: View = focused
        while (rowView.parent != null && rowView.parent !== contentContainer) {
            rowView = rowView.parent as View
        }
        if (rowView.parent !== contentContainer) return

        val rowTop = rowView.top
        val rowHeight = rowView.height
        val visibleHeight = (height - bottomInsetPx).coerceAtLeast(rowHeight)
        val maxScrollY = (contentContainer.height - visibleHeight).coerceAtLeast(0)

        val targetY = when (scrollAlign) {
            "center" -> {
                (rowTop - (visibleHeight - rowHeight) / 2 - focusOffsetPx)
                    .coerceIn(0, maxScrollY)
            }
            "nearest" -> {
                val currentTop = scrollY + focusOffsetPx
                val currentBottom = scrollY + visibleHeight
                when {
                    rowTop < currentTop -> (rowTop - focusOffsetPx).coerceIn(0, maxScrollY)
                    rowTop + rowHeight > currentBottom ->
                        (rowTop + rowHeight - visibleHeight).coerceIn(0, maxScrollY)
                    else -> scrollY
                }
            }
            else -> { // "snap-start": Row 2 moves directly into Row 1's slot at the top
                (rowTop - focusOffsetPx).coerceIn(0, maxScrollY)
            }
        }

        if (targetY != scrollY) {
            smoothScrollTo(scrollX, targetY)
        }
    }
}