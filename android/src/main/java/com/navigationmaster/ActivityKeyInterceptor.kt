package com.navigationmaster

import android.app.Activity
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.view.WindowCallbackWrapper
import java.lang.ref.WeakReference
import android.util.Log

class ActivityKeyInterceptor private constructor() {

    companion object {
        @Volatile
        private var instance: ActivityKeyInterceptor? = null

        var lockSpatialNavigation = false

        fun getInstance(): ActivityKeyInterceptor {
            return instance ?: synchronized(this) {
                instance ?: ActivityKeyInterceptor().also { instance = it }
            }
        }
    }

    private var attachedActivityRef = WeakReference<Activity>(null)
    private var backCallback: OnBackPressedCallback? = null

    fun attach(activity: Activity?) {
        if (activity == null) return
        if (attachedActivityRef.get() === activity) return

        detach()
        attachedActivityRef = WeakReference(activity)

        // 1. Wrap Window.Callback ONCE for the entire Activity (0 extra Views)
        val window: Window = activity.window ?: return
        val existingCallback = window.callback ?: return

        // Log.d("backKey", "handleOnBackPressed00: emitBackFromSystem()")

        // window.callback = object : WindowCallbackWrapper(existingCallback) {
        //     override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        //         // Step A: Track DOWN / UP / LONG_DOWN / LONG_UP / REPEAT & emit TVKeyEvent
        //         if (KeyEventEngine.getInstance().processKeyEvent(event)) {
        //             Log.d("keypress", "dispatchKeyEvent1: event=$event, and lock status is $lockSpatialNavigation")
        //             return true
        //         }
        //         // Step B: Lock spatial navigation
        //         // if (lockSpatialNavigation) return super.dispatchKeyEvent(event)
        //         // Step C: Handle spatial D-pad section boundaries via FocusEngine
        //         if (event.action == KeyEvent.ACTION_DOWN) {
        //             // if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                        
        //             // }
        //             when (event.keyCode) {
        //                 KeyEvent.KEYCODE_DPAD_UP,
        //                 KeyEvent.KEYCODE_DPAD_DOWN,
        //                 KeyEvent.KEYCODE_DPAD_LEFT,
        //                 KeyEvent.KEYCODE_DPAD_RIGHT -> {
        //                     // val rootGroup = window.decorView as? ViewGroup
        //                     // if (rootGroup != null &&
        //                     //     FocusEngine.getInstance().handleKeyEvent(rootGroup, event.keyCode)
        //                     if (lockSpatialNavigation) {
        //                         return true
        //                     }
        //                     if (FocusEngine.getInstance().handleKeyEvent(event.keyCode)) {
        //                         Log.d("keypress", "dispatchKeyEvent2: event=$event")
        //                         return true
        //                     }
        //                 }
        //                 KeyEvent.KEYCODE_DPAD_CENTER -> {
        //                     // val rootGroup = window.decorView as? ViewGroup
        //                     // if (rootGroup != null &&
        //                     //     FocusEngine.getInstance().handleKeyEvent(rootGroup, event.keyCode)
        //                     if (lockSpatialNavigation) {
        //                         return true
        //                     }
        //                     if (FocusEngine.getInstance().handleOkPress()) {
        //                         Log.d("keypress", "dispatchKeyEvent3: event=$event")
        //                         return true
        //                     }
        //                 }
        //             }
        //         }

        //         return super.dispatchKeyEvent(event)
        //     }
        // }

        window.callback = object : WindowCallbackWrapper(existingCallback) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                val packed = KeyEventEngine.getInstance().processKeyEvent(event)

                // 1. Fast-path exit for LONG_DOWN, LONG_UP, and REPEAT (already handled & consumed)
                if ((packed and KeyEventEngine.KeyBitAction.CONSUMED) != 0) {
                    // Trigger item onLongPress if LONG_DOWN happened on OK/Enter
                    if ((packed and KeyEventEngine.KeyBitAction.LONG_DOWN) != 0 &&
                        !lockSpatialNavigation &&
                        isOkKey(event.keyCode)
                    ) {
                        FocusEngine.getInstance().handleOkPress(isLongPress = true)
                    }
                    return true
                }

                // 2. When locked, swallow all remaining key events without running FocusEngine
                if (lockSpatialNavigation) {
                    return true
                }

                // 3. Spatial D-pad runs ONLY on ACTION_DOWN; OK short-press runs ONLY on KeyBitAction.DOWN (ACTION_UP)
                if (event.action == KeyEvent.ACTION_DOWN) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (FocusEngine.getInstance().handleKeyEvent(event.keyCode, packed)) {
                                return true
                            }
                        }
                    }
                } else if (packed == KeyEventEngine.KeyBitAction.DOWN && isOkKey(event.keyCode)) {
                    if (FocusEngine.getInstance().handleOkPress(isLongPress = false)) {
                        return true
                    }
                }

                return super.dispatchKeyEvent(event)
            }
        }

        // 2. Register a SINGLE OnBackPressedCallback on the Activity
        // 2. Register a SINGLE OnBackPressedCallback on the Activity
        if (activity is ComponentActivity) {
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val keyEngine = KeyEventEngine.getInstance()

                    // Log.d("backKey", "handleOnBackPressed51: emitBackFromSystem(), keyEngine.allowSystemBack=${keyEngine.allowSystemBack}")
                    if (keyEngine.allowSystemBack) {
                        keyEngine.resetBackState()
                        
                        // Temporarily disable THIS callback so the dispatcher passes
                        // the back event down to Fragments or finishes the Activity
                        isEnabled = false
                        // Log.d("backKey", "handleOnBackPressed51: emitBackFromSystem()")
                        activity.onBackPressedDispatcher.onBackPressed()
                        
                        // Only re-enable if the Activity wasn't destroyed/finished by the back press
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            isEnabled = true
                        }
                    } else {
                        // Log.d("backKey", "handleOnBackPressed: emitBackFromSystem()")
                        keyEngine.emitBackFromSystem()
                    }
                }
            }
            backCallback = callback
            activity.onBackPressedDispatcher.addCallback(activity, callback)
        }

        // if (activity is ComponentActivity) {
        //     val callback = object : OnBackPressedCallback(true) {
        //         override fun handleOnBackPressed() {
        //             val keyEngine = KeyEventEngine.getInstance()
        //             if (keyEngine.allowSystemBack) {
        //                 keyEngine.resetBackState()
        //                 isEnabled = false
        //                 activity.onBackPressedDispatcher.onBackPressed()
        //                 isEnabled = true
        //             } else {
        //                 Log.d("backKey", "handleOnBackPressed: emitBackFromSystem()")
        //                 keyEngine.emitBackFromSystem()
        //             }
        //         }
        //     }
        //     Log.d("backKey", "handleOnBackPressed11: emitBackFromSystem()")
        //     backCallback = callback
        //     activity.onBackPressedDispatcher.addCallback(activity, callback)
        // }
    }

    private fun isOkKey(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
    }

    fun detach() {
        backCallback?.remove()
        backCallback = null
        attachedActivityRef.clear()
    }
}

























// package com.navigationmaster

// import android.app.Activity
// import android.view.KeyEvent
// import android.view.ViewGroup
// import android.view.Window
// import androidx.activity.ComponentActivity
// import androidx.activity.OnBackPressedCallback
// import androidx.appcompat.view.WindowCallbackWrapper
// import java.lang.ref.WeakReference
// import android.util.Log

// class ActivityKeyInterceptor private constructor() {

//     companion object {
//         @Volatile
//         private var instance: ActivityKeyInterceptor? = null

//         var lockSpatialNavigation = false

//         fun getInstance(): ActivityKeyInterceptor {
//             return instance ?: synchronized(this) {
//                 instance ?: ActivityKeyInterceptor().also { instance = it }
//             }
//         }
//     }

//     private var attachedActivityRef = WeakReference<Activity>(null)
//     private var backCallback: OnBackPressedCallback? = null

//     fun attach(activity: Activity?) {
//         if (activity == null) return
//         if (attachedActivityRef.get() === activity) return

//         detach()
//         attachedActivityRef = WeakReference(activity)

//         // 1. Wrap Window.Callback ONCE for the entire Activity (0 extra Views)
//         val window: Window = activity.window ?: return
//         val existingCallback = window.callback ?: return

//         window.callback = object : WindowCallbackWrapper(existingCallback) {
//             override fun dispatchKeyEvent(event: KeyEvent): Boolean {
//                 // Step A: Track DOWN / UP / LONG_DOWN / LONG_UP / REPEAT & emit TVKeyEvent
//                 if (KeyEventEngine.getInstance().processKeyEvent(event)) {
//                     Log.d("keypress", "dispatchKeyEvent1: event=$event, and lock status is $lockSpatialNavigation")
//                     return true
//                 }
//                 // Step B: Lock spatial navigation
//                 // if (lockSpatialNavigation) return super.dispatchKeyEvent(event)
//                 // Step C: Handle spatial D-pad section boundaries via FocusEngine
//                 if (event.action == KeyEvent.ACTION_DOWN) {
//                     // if (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                        
//                     // }
//                     when (event.keyCode) {
//                         KeyEvent.KEYCODE_DPAD_UP,
//                         KeyEvent.KEYCODE_DPAD_DOWN,
//                         KeyEvent.KEYCODE_DPAD_LEFT,
//                         KeyEvent.KEYCODE_DPAD_RIGHT -> {
//                             // val rootGroup = window.decorView as? ViewGroup
//                             // if (rootGroup != null &&
//                             //     FocusEngine.getInstance().handleKeyEvent(rootGroup, event.keyCode)
//                             if (lockSpatialNavigation) {
//                                 return true
//                             }
//                             if (FocusEngine.getInstance().handleKeyEvent(event.keyCode)) {
//                                 Log.d("keypress", "dispatchKeyEvent2: event=$event")
//                                 return true
//                             }
//                         }
//                         KeyEvent.KEYCODE_DPAD_CENTER -> {
//                             // val rootGroup = window.decorView as? ViewGroup
//                             // if (rootGroup != null &&
//                             //     FocusEngine.getInstance().handleKeyEvent(rootGroup, event.keyCode)
//                             if (lockSpatialNavigation) {
//                                 return true
//                             }
//                             if (FocusEngine.getInstance().handleOkPress()) {
//                                 Log.d("keypress", "dispatchKeyEvent3: event=$event")
//                                 return true
//                             }
//                         }
//                     }
//                 }

//                 return super.dispatchKeyEvent(event)
//             }
//         }

//         // 2. Register a SINGLE OnBackPressedCallback on the Activity
//         if (activity is ComponentActivity) {
//             val callback = object : OnBackPressedCallback(true) {
//                 override fun handleOnBackPressed() {
//                     val keyEngine = KeyEventEngine.getInstance()
//                     if (keyEngine.allowSystemBack) {
//                         keyEngine.resetBackState()
//                         isEnabled = false
//                         activity.onBackPressedDispatcher.onBackPressed()
//                         isEnabled = true
//                     } else {
//                         keyEngine.emitBackFromSystem()
//                     }
//                 }
//             }
//             backCallback = callback
//             activity.onBackPressedDispatcher.addCallback(activity, callback)
//         }
//     }

//     fun detach() {
//         backCallback?.remove()
//         backCallback = null
//         attachedActivityRef.clear()
//     }
// }