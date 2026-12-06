package com.navigationmaster

import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewGroupManager
import com.facebook.react.uimanager.annotations.ReactProp

class FocusItemViewManager : ViewGroupManager<FocusItemView>() {

    override fun getName(): String = "FocusItemView"

    override fun createViewInstance(reactContext: ThemedReactContext): FocusItemView {
        return FocusItemView(reactContext)
    }

    @ReactProp(name = "routeId")
    fun setRouteId(view: FocusItemView, routeId: String?) {
        view.routeId = routeId
        view.updateRegistration()
    }

    @ReactProp(name = "sectionId")
    fun setSectionId(view: FocusItemView, sectionId: String?) {
        view.sectionId = sectionId
        view.updateRegistration()
    }

    @ReactProp(name = "itemId")
    fun setItemId(view: FocusItemView, itemId: String?) {
        view.itemId = itemId
        view.updateRegistration()
    }

    @ReactProp(name = "disabled", defaultBoolean = false)
    fun setDisabled(view: FocusItemView, disabled: Boolean) {
        view.isItemDisabled = disabled
    }
}