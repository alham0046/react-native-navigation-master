package com.navigationmaster

import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewGroupManager
import com.facebook.react.uimanager.annotations.ReactProp
// import com.facebook.react.common.MapBuilder
import android.util.Log

class FocusRouteViewManager : ViewGroupManager<FocusRouteView>() {

    override fun getName(): String = "FocusRouteView"

    override fun createViewInstance(reactContext: ThemedReactContext): FocusRouteView {
        return FocusRouteView(reactContext)
    }

    @ReactProp(name = "initialSection")
    fun setInitialSection(view: FocusRouteView, sectionId: String?) {
        // Log.d("NavMaster", "setInitialSection: sectionId=$sectionId")
        view.initialSectionId = sectionId
    }

    @ReactProp(name = "initialItem")
    fun setInitialItem(view: FocusRouteView, itemId: String?) {
        view.initialItemId = itemId
    }

    //Runs immediately after all the props have been set
    override fun onAfterUpdateTransaction(view: FocusRouteView) {
        super.onAfterUpdateTransaction(view)
        if (!view.isPushed) {
            view.pushIfReady()
        }
    }

    // override fun getExportedCustomDirectEventTypeConstants(): Map<String, Any> {
    //     return MapBuilder.builder<String, Any>()
    //         .put(
    //             "topInit",
    //             MapBuilder.of("registrationName", "onInit")
    //         )
    //         .build()
    // }
}











// package com.navigationmaster

// import com.facebook.react.uimanager.ThemedReactContext
// import com.facebook.react.uimanager.ViewGroupManager
// import com.facebook.react.uimanager.annotations.ReactProp

// class FocusRouteViewManager : ViewGroupManager<FocusRouteView>() {

//     override fun getName(): String = "FocusRouteView"

//     override fun createViewInstance(reactContext: ThemedReactContext): FocusRouteView {
//         return FocusRouteView(reactContext)
//     }

//     @ReactProp(name = "initialSection")
//     fun setInitialSection(view: FocusRouteView, sectionId: String?) {
//         view.initialSectionId = sectionId
//     }

//     @ReactProp(name = "initialItem")
//     fun setInitialItem(view: FocusRouteView, itemId: String?) {
//         view.initialItemId = itemId
//     }
// }