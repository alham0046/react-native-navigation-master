package com.navigationmaster

import android.content.Context
import android.view.View
import com.facebook.react.views.view.ReactViewGroup
// import com.facebook.react.bridge.Arguments
// import com.facebook.react.bridge.ReactContext
// import com.facebook.react.uimanager.UIManagerHelper
// import android.view.KeyEvent
import android.util.Log

class FocusRouteView(context: Context) : ReactViewGroup(context) {

    // Guaranteed unique per native screen instance (even if same screen opens twice)
    val routeId: String get() = "route_${this.id}"

    private val TAG = "FocusRouteView"

    var initialSectionId: String? = null
    var initialItemId: String? = null
    var isPushed = false

    // private var hasEmittedInit = false

    // override fun setId(id: Int) {
    //     super.setId(id)
    //     if (id == View.NO_ID) {
    //         hasEmittedInit = false // Reset for view recycling
    //     }
    // }

    // override fun setId(id: Int) {
    //     super.setId(id)
    //     val map = Arguments.createMap().apply {
    //         putString("routeId", "route_$id")
    //     }
    //     FocusEngine.getInstance().sendRandomEvent("onSetRouteId", map)
    //     Log.d(TAG, "setId: id=$id")
    // }

    fun pushIfReady() {
        if (!isPushed && id != View.NO_ID) {
            isPushed = true
            // Log.d("routeDetail", "pushIfReady: routeId=$routeId, initialSectionId=$initialSectionId, initialItemId=$initialItemId, routeView=$this")
            FocusEngine.getInstance().pushRoute(
                routeId = routeId,
                routeView = this,
                initialSectionId = initialSectionId,
                initialItemId = initialItemId
            )
        }
    }


    // override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    //     if (event.action == KeyEvent.ACTION_DOWN) {
    //         when (event.keyCode) {
    //             KeyEvent.KEYCODE_DPAD_UP,
    //             KeyEvent.KEYCODE_DPAD_DOWN,
    //             KeyEvent.KEYCODE_DPAD_LEFT,
    //             KeyEvent.KEYCODE_DPAD_RIGHT -> {
    //                 if (FocusEngine.getInstance().handleKeyEvent(this, event.keyCode)) {
    //                     return true
    //                 }
    //             }
    //         }
    //     }
    //     return super.dispatchKeyEvent(event)
    // }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        pushIfReady()
        // if (!hasEmittedInit && id != View.NO_ID) {
        //     hasEmittedInit = true
        //     emitInitEvent()
        // }
        // Log.d("NavMaster", "onAttachedToWindow2: routeId=$routeId, initialSectionId=$initialSectionId, initialItemId=$initialItemId")
        // if (!isPushed && id != View.NO_ID) {
        //     isPushed = true
        //     Log.d("NavMaster", "onAttachedToWindow2: routeId=$routeId, initialSectionId=$initialSectionId, initialItemId=$initialItemId")
        //     FocusEngine.getInstance().pushRoute(
        //         routeId = routeId,
        //         initialSectionId = initialSectionId,
        //         initialItemId = initialItemId
        //     )
        // }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (isPushed) {
            isPushed = false
            // Wipes route state and auto-focuses the previous screen in stack
            FocusEngine.getInstance().popRoute()
        }
    }

    /**
     * Handles navigators that keep background screens attached in the View hierarchy
     * but toggle visibility (e.g., react-native-screens ActivityState / View.GONE)
     */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (!isPushed) return

        if (isVisible) {
            FocusEngine.getInstance().bringRouteToFront(routeId)
        } else {
            FocusEngine.getInstance().blurRoute(routeId)
        }
    }

    // private fun emitInitEvent() {
    //     val reactContext = context as? ReactContext ?: return
    //     val surfaceId = UIManagerHelper.getSurfaceId(reactContext)
    //     val eventDispatcher = UIManagerHelper.getEventDispatcherForReactTag(reactContext, id)

    //     val payload = Arguments.createMap().apply {
    //         putInt("nativeTag", id)
    //     }

    //     eventDispatcher?.dispatchEvent(OnInitEvent(surfaceId, id, payload))
    // }
}












// package com.navigationmaster

// import android.content.Context
// import android.view.View
// import com.facebook.react.views.view.ReactViewGroup

// class FocusRouteView(context: Context) : ReactViewGroup(context) {

//     // Guaranteed unique per native screen instance (even if same screen opens twice)
//     val routeId: String get() = "route_${this.id}"

//     var initialSectionId: String? = null
//     var initialItemId: String? = null
//     private var isPushed = false

//     override fun onAttachedToWindow() {
//         super.onAttachedToWindow()
//         if (!isPushed && id != View.NO_ID) {
//             isPushed = true
//             FocusEngine.getInstance().pushRoute(
//                 routeId = routeId,
//                 initialSectionId = initialSectionId,
//                 initialItemId = initialItemId
//             )
//         }
//     }

//     override fun onDetachedFromWindow() {
//         super.onDetachedFromWindow()
//         if (isPushed) {
//             isPushed = false
//             // Wipes route state and auto-focuses the previous screen in stack
//             FocusEngine.getInstance().popRoute(routeId)
//         }
//     }

//     /**
//      * Handles navigators that keep background screens attached in the View hierarchy
//      * but toggle visibility (e.g., react-native-screens ActivityState / View.GONE)
//      */
//     override fun onVisibilityAggregated(isVisible: Boolean) {
//         super.onVisibilityAggregated(isVisible)
//         if (!isPushed) return

//         if (isVisible) {
//             FocusEngine.getInstance().bringRouteToFront(routeId)
//         } else {
//             FocusEngine.getInstance().blurRoute(routeId)
//         }
//     }
// }