package com.navigationmaster

import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import android.util.Log
import com.facebook.react.bridge.LifecycleEventListener
import com.facebook.react.bridge.UiThreadUtil

class NavigationMasterModule(reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext), LifecycleEventListener {

    companion object {
        const val NAME = "NavigationMaster"
    }

    private val focusEngine = FocusEngine.getInstance(reactContext)
    private val keyEngine = KeyEventEngine.getInstance(reactContext)
    private val activityKeyInterceptor = ActivityKeyInterceptor.getInstance()

    // init {
    //     reactContext.addLifecycleEventListener(this)
    //     // Attach immediately if Activity is already created
    //     reactContext.currentActivity?.let { activity ->
    //         activity.runOnUiThread {
    //             ActivityKeyInterceptor.getInstance().attach(activity)
    //         }
    //     }
    // }

    init {
        reactApplicationContext.addLifecycleEventListener(this)
        reactApplicationContext.currentActivity?.let { activity ->
            activity.runOnUiThread {
                // ActivityKeyInterceptor.getInstance().attach(activity)
                activityKeyInterceptor.attach(activity)
            }
        }
    }

    override fun getName(): String = NAME

    //Runs on app start
    override fun onHostResume() {
        reactApplicationContext.currentActivity?.let { activity ->
            // ActivityKeyInterceptor.getInstance().attach(activity)
            activityKeyInterceptor.attach(activity)
        }
        // reactContext.currentActivity?.let { activity ->
        //     ActivityKeyInterceptor.getInstance().attach(activity)
        // }
    }

    override fun onHostPause() {
        // Log.d("backKey", "onHostPause")
        // Keep attached across brief pauses; detach on destroy
    }

    override fun onHostDestroy() {
        // Log.d("backKey", "onHostDestroy")
        focusEngine.reset()
        ActivityKeyInterceptor.lockSpatialNavigation = false
        // ActivityKeyInterceptor.getInstance().detach()
        activityKeyInterceptor.detach()
    }

    //Runs on reload of Metro
    override fun invalidate() {
        super.invalidate()
        ActivityKeyInterceptor.lockSpatialNavigation = false
        keyEngine.clearAllSuppression()
        keyEngine.resetBackState()
        // Optional: clear stale routeStack if Metro reloaded mid-navigation
        // focusEngine.reset()
    }

    // private val focusEngine = FocusEngine(reactContext)

    // override fun getName(): String = "NavigationMaster"

    // @ReactMethod
    // fun pushRoute(routeId: String, initialSectionId: String?, initialItemId: String?) {
    //     focusEngine.pushRoute(routeId, initialSectionId, initialItemId)
    // }

    // @ReactMethod
    // fun popRoute() {
    //     focusEngine.popRoute()
    // }

    // @ReactMethod
    // fun registerSection(routeId: String, sectionId: String, initialFocus: String?, left: String?, right: String?, up: String?, down: String?) {
    //     Log.d("NavigationMaster", "registerSection: routeId=$routeId, sectionId=$sectionId, initialFocus=$initialFocus, left=$left, right=$right, up=$up, down=$down")
    //     focusEngine.registerSection(routeId, sectionId, initialFocus, left, right, up, down)
    // }

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun getCurrentRouteId(): String? = focusEngine.getCurrentRouteId()

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun getRouteStackLength(): Int = focusEngine.routeSize()

    @ReactMethod
    fun setFocus(routeId: String, sectionId: String, itemId: String) {
        focusEngine.onNativeItemFocused(routeId, sectionId, itemId)
    }

    @ReactMethod
    fun focusSection(routeId: String, targetSectionId: String) {
        focusEngine.focusSection(routeId, targetSectionId)
    }

    // @ReactMethod
    // fun setNextSection(leftElement: String?, rightElement: String?, upElement: String?, downElement: String?) {
    //     focusEngine.setNextSection(leftElement, rightElement, upElement, downElement) // focusEngine.setNextSection(routeId, sectionId, itemId)
    // }

    @ReactMethod
    fun setNextSection(nextElement: ReadableMap) {
        UiThreadUtil.runOnUiThread {
            focusEngine.setNextSection(nextElement)
        }
    }

    // dynamically focuses the item if any of the child takes the focus. Usefull with textinput onblur. dont do onblur. do this istead
    @ReactMethod
    fun restoreFocus() {
        UiThreadUtil.runOnUiThread {
            focusEngine.restoreActiveItemFocus()
        }
    }

    @ReactMethod
    fun suppressAction(actionMask: Int) = keyEngine.suppressAction(actionMask)

    @ReactMethod
    fun unsuppressAction(actionMask: Int) = keyEngine.unsuppressAction(actionMask)

    @ReactMethod
    fun suppressKeyAction(keyCode: Int, actionMask: Int) =
        keyEngine.suppressKeyAction(keyCode, actionMask)

    @ReactMethod
    fun unsuppressKeyAction(keyCode: Int, actionMask: Int) =
        keyEngine.unsuppressKeyAction(keyCode, actionMask)

    @ReactMethod
    fun clearAllSuppression() = keyEngine.clearAllSuppression()

    @ReactMethod
    fun goBack() {
        // Log.d("backKey", "goBack native method called")
        keyEngine.goBackOnce()
    }
    // fun goBack() = keyEngine.goBackOnce()

    @ReactMethod
    fun lockNavigation() {
        ActivityKeyInterceptor.lockSpatialNavigation = true
    }

    @ReactMethod
    fun unlockNavigation() {
        ActivityKeyInterceptor.lockSpatialNavigation = false
    }

    @ReactMethod
    fun exitApp() {
        UiThreadUtil.runOnUiThread {
            focusEngine.reset()
            reactApplicationContext.currentActivity?.finish()
        }
    }
}











// package com.navigationmaster

// import com.facebook.react.bridge.ReactApplicationContext
// import com.facebook.react.bridge.ReactContextBaseJavaModule
// import com.facebook.react.bridge.ReactMethod
// import com.facebook.react.bridge.ReadableMap

// class NavigationMasterModule(reactContext: ReactApplicationContext) :
//     ReactContextBaseJavaModule(reactContext) {

//     private val focusEngine = FocusEngine(reactContext)

//     override fun getName(): String = "NavigationMaster"

//     @ReactMethod
//     fun pushRoute(routeId: String, initialSectionId: String?, initialItemId: String?) {
//         focusEngine.pushRoute(routeId, initialSectionId, initialItemId)
//     }

//     @ReactMethod
//     fun popRoute() {
//         focusEngine.popRoute()
//     }

//     @ReactMethod
//     fun registerItem(
//         routeId: String,
//         sectionId: String,
//         itemId: String,
//         viewTag: Int,
//         neighbors: ReadableMap?
//     ) {
//         focusEngine.registerItem(
//             routeId = routeId,
//             sectionId = sectionId,
//             itemId = itemId,
//             viewTag = viewTag,
//             nextUp = neighbors?.getString("up"),
//             nextDown = neighbors?.getString("down"),
//             nextLeft = neighbors?.getString("left"),
//             nextRight = neighbors?.getString("right")
//         )
//     }

//     @ReactMethod
//     fun unregisterItem(routeId: String, sectionId: String, itemId: String) {
//         focusEngine.unregisterItem(routeId, sectionId, itemId)
//     }

//     @ReactMethod
//     fun setFocus(routeId: String, sectionId: String, itemId: String) {
//         focusEngine.setFocus(routeId, sectionId, itemId)
//     }

//     @ReactMethod
//     fun focusSection(routeId: String, targetSectionId: String) {
//         focusEngine.focusSection(routeId, targetSectionId)
//     }
// }















// package com.navigationmaster

// import com.facebook.react.bridge.ReactApplicationContext

// class NavigationMasterModule(reactContext: ReactApplicationContext) :
//   NativeNavigationMasterSpec(reactContext) {

//   override fun multiply(a: Double, b: Double): Double {
//     return a * b
//   }

//   companion object {
//     const val NAME = NativeNavigationMasterSpec.NAME
//   }
// }
