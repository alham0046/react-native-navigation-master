package com.navigationmaster

import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewGroupManager
import com.facebook.react.uimanager.annotations.ReactProp
import com.facebook.react.views.scroll.ReactScrollViewManager
import com.facebook.react.views.scroll.ReactScrollView
import com.facebook.react.uimanager.PixelUtil

class FocusScrollViewManager : ReactScrollViewManager() {

    override fun getName(): String = "FocusScrollView"

    override fun createViewInstance(context: ThemedReactContext): ReactScrollView {
        return FocusScrollView(context)
    }

    @ReactProp(name = "scrollAlign")
    fun setScrollAlign(view: FocusScrollView, align: String?) {
        view.scrollAlign = align ?: "snap-start"
    }

    @ReactProp(name = "focusOffset")
    fun setFocusOffset(view: FocusScrollView, offsetDp: Float) {
        view.focusOffsetPx = PixelUtil.toPixelFromDIP(offsetDp).toInt()
    }

    @ReactProp(name = "bottomInset")
    fun setBottomInset(view: FocusScrollView, insetDp: Float) {
        view.bottomInsetPx = PixelUtil.toPixelFromDIP(insetDp).toInt()
    }
}