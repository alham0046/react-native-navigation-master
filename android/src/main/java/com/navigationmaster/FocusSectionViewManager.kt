package com.navigationmaster

import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewGroupManager
import com.facebook.react.uimanager.annotations.ReactProp

class FocusSectionViewManager : ViewGroupManager<FocusSectionView>() {

    override fun getName(): String = "FocusSectionView"

    override fun createViewInstance(reactContext: ThemedReactContext): FocusSectionView {
        return FocusSectionView(reactContext)
    }

    @ReactProp(name = "name")
    fun setName(view: FocusSectionView, name: String?) {
        view.sectionId = name
    }

    @ReactProp(name = "initialFocus")
    fun setInitialFocus(view: FocusSectionView, initialFocus: String?) {
        view.initialFocusId = initialFocus
    }

    @ReactProp(name = "leftElement")
    fun setLeftElement(view: FocusSectionView, left: String?) {
        view.nextLeft = left
    }

    @ReactProp(name = "rightElement")
    fun setRightElement(view: FocusSectionView, right: String?) {
        view.nextRight = right
    }

    @ReactProp(name = "upElement")
    fun setUpElement(view: FocusSectionView, up: String?) {
        view.nextUp = up
    }

    @ReactProp(name = "downElement")
    fun setDownElement(view: FocusSectionView, down: String?) {
        view.nextDown = down
    }

    override fun onAfterUpdateTransaction(view: FocusSectionView) {
        super.onAfterUpdateTransaction(view)
        if (!view.isRegistered) {
            view.syncSection()
        }
    }
}