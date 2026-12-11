package com.navigationmaster

import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.views.scroll.ReactScrollView
import com.facebook.react.views.scroll.ReactScrollViewManager

class ScrollableViewManager : ReactScrollViewManager() {

    override fun getName(): String {
        return "ScrollableView"
    }

    override fun createViewInstance(
        reactContext: ThemedReactContext
    ): ReactScrollView {
        return ScrollableView(reactContext)
    }
}