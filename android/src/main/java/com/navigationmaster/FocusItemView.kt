package com.navigationmaster

import android.content.Context
import android.view.KeyEvent
import com.facebook.react.views.view.ReactViewGroup
import android.util.Log
import android.view.View

class FocusItemView(context: Context) : ReactViewGroup(context) {

    var routeId: String? = null
    var sectionId: String? = null
    var itemId: String? = null
    var isItemDisabled: Boolean = false
        set(value) {
            field = value
            isFocusable = !value
        }

    private var isRegistered = false

    init {
        isFocusable = true
        isFocusableInTouchMode = false

        // 1. Native Focus Sync (runs directly on UI thread, 0 bridge hops)
        setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                val r = routeId ?: return@setOnFocusChangeListener
                val s = sectionId ?: return@setOnFocusChangeListener
                val i = itemId ?: return@setOnFocusChangeListener
                FocusEngine.getInstance().onNativeItemFocused(r, s, i)
                post {
                    if (isAttachedToWindow && isFocused) {
                        requestScroll()
                    }
                }
            }
        }

        // 2. Native OK / Select Key Listener
        // setOnKeyListener { _, keyCode, event ->
        //     if (!isItemDisabled &&
        //         event.action == KeyEvent.ACTION_UP &&
        //         (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
        //          keyCode == KeyEvent.KEYCODE_ENTER ||
        //          keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
        //     ) {
        //         Log.d("Click", "onKeyDown: keyCode=$keyCode")
        //         val r = routeId
        //         val s = sectionId
        //         val i = itemId
        //         if (r != null && s != null && i != null) {
        //             FocusEngine.getInstance().emitItemPress(r, s, i)
        //             return@setOnKeyListener true
        //         }
        //     }
        //     false
        // }
    }

    // Try this if direct requestFocus() do not work on FocusEngine's restoreActiveItemFocus
    fun focusSelf() {
        if (!isFocusable || !isShown) return
        val prev = descendantFocusability
        descendantFocusability = FOCUS_BLOCK_DESCENDANTS
        requestFocus()
        descendantFocusability = prev
    }

    private fun requestScroll() {

        var current: View? = this

        while (current != null) {

            if (current is ScrollableView) {
                current.scrollFocusedItemIntoView(this)
                return
            }

            current = current.parent as? View
        }
    }

    fun updateRegistration() {
        val r = routeId
        val s = sectionId
        val i = itemId
        if (isAttachedToWindow && r != null && s != null && i != null && !isItemDisabled) {
            if (!isRegistered) {
                isRegistered = true
                // Passes direct `this` reference — no viewTag needed!
                FocusEngine.getInstance().registerItemView(r, s, i, this)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateRegistration()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (isRegistered) {
            isRegistered = false
            val r = routeId
            val s = sectionId
            val i = itemId
            if (r != null && s != null && i != null) {
                FocusEngine.getInstance().unregisterItemView(r, s, i)
            }
        }
    }
}