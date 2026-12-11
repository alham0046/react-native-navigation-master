package com.navigationmaster

import android.graphics.Rect
import android.view.View
import android.widget.HorizontalScrollView
import com.facebook.react.views.scroll.ReactScrollView
import android.view.ViewGroup

class ScrollableView(context: android.content.Context) :
    ReactScrollView(context) {

    /**
     * Called by FocusItemView when an item receives focus.
     */
    fun scrollFocusedItemIntoView(item: FocusItemView) {

        if (!isAttachedToWindow || !item.isAttachedToWindow) {
            return
        }

        // Find the horizontal FlatList containing this item.
        val horizontalList = findHorizontalList(item) ?: return

        // The View containing both the platform title and FlatList.
        val row = horizontalList.parent as? View ?: return

        // Make sure this row belongs to this ScrollableView.
        if (!isDescendant(row)) {
            return
        }

        // Find the direct child of this ScrollableView
        // that contains the row. It could be:
        //
        // 1. The row itself
        // 2. A normal View
        // 3. An Animated.View
        val directChild = findDirectChild(row) ?: return

        post {
            if (
                !isAttachedToWindow ||
                !item.isAttachedToWindow ||
                !item.isFocused
            ) {
                return@post
            }

            if (row.width == 0 || row.height == 0) {
                return@post
            }

            // Rectangle covering the COMPLETE ROW.
            val rect = Rect(
                0,
                0,
                row.width,
                row.height
            )

            // Convert row coordinates into directChild coordinates.
            if (directChild !== row) {
                (directChild as? ViewGroup)
                    ?.offsetDescendantRectToMyCoords(row, rect)
                    ?: return@post
            }
            // if (directChild !== row) {
            //     directChild.offsetDescendantRectToMyCoords(row, rect)
            // }

            // Request scrolling for the complete row.
            requestChildRectangleOnScreen(
                directChild,
                rect,
                false
            )
        }
    }

    /**
     * Find the horizontal FlatList native view.
     *
     * React Native's horizontal ScrollView/FlatList uses
     * ReactHorizontalScrollView, which extends HorizontalScrollView.
     */
    private fun findHorizontalList(item: View): HorizontalScrollView? {

        var current: View? = item

        while (current != null && current !== this) {

            if (current is HorizontalScrollView) {
                return current
            }

            current = current.parent as? View
        }

        return null
    }

    /**
     * Check whether a View belongs to this ScrollableView.
     */
    private fun isDescendant(view: View): Boolean {

        var current: View? = view

        while (current != null) {

            if (current === this) {
                return true
            }

            current = current.parent as? View
        }

        return false
    }

    /**
     * Find the direct child of this ScrollableView
     * that contains the given row.
     */
    private fun findDirectChild(row: View): View? {

        var current = row

        while (true) {

            val parent = current.parent as? View ?: return null

            if (parent === this) {
                return current
            }

            current = parent
        }
    }
}