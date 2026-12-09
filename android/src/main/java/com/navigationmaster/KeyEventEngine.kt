package com.navigationmaster

import android.view.KeyEvent
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.modules.core.DeviceEventManagerModule
import androidx.activity.ComponentActivity

import android.util.Log

class KeyEventEngine private constructor() {

    companion object {
        @Volatile
        private var instance: KeyEventEngine? = null

        fun getInstance(context: ReactApplicationContext? = null): KeyEventEngine {
            return instance ?: synchronized(this) {
                instance ?: KeyEventEngine().also {
                    if (context != null) it.reactContext = context
                    instance = it
                }
            }.apply {
                if (context != null) this.reactContext = context
            }
        }
    }

    object KeyBitAction {
        const val NONE      = 0
        const val DOWN      = 1 shl 0 // 1
        const val UP        = 1 shl 1 // 2
        const val LONG_DOWN = 1 shl 2 // 4
        const val LONG_UP   = 1 shl 3 // 8
        const val REPEAT    = 1 shl 4 // 16
        const val CONSUMED  = 1 shl 16 // 65536 (consume event immediately)
    }

    private var reactContext: ReactApplicationContext? = null
    private val longPressThreshold = 2
    private val longPressedKeys = HashSet<Int>()

    @Volatile
    private var globalSuppressedActions = 0
    private val keySuppressedActions = HashMap<Int, Int>()

    @Volatile
    var allowSystemBack = false
        private set

    fun suppressAction(actionMask: Int) {
        globalSuppressedActions = globalSuppressedActions or actionMask
    }

    fun unsuppressAction(actionMask: Int) {
        globalSuppressedActions = globalSuppressedActions and actionMask.inv()
    }

    fun suppressKeyAction(keyCode: Int, actionMask: Int) {
        val current = keySuppressedActions[keyCode] ?: 0
        keySuppressedActions[keyCode] = current or actionMask
    }

    fun unsuppressKeyAction(keyCode: Int, actionMask: Int) {
        val current = keySuppressedActions[keyCode] ?: return
        val updated = current and actionMask.inv()
        if (updated == 0) keySuppressedActions.remove(keyCode)
        else keySuppressedActions[keyCode] = updated
    }

    fun clearAllSuppression() {
        globalSuppressedActions = 0
        keySuppressedActions.clear()
    }

    private fun isSuppressed(keyCode: Int, action: Int): Boolean {
        if ((globalSuppressedActions and action) != 0) return true
        val keyMask = keySuppressedActions[keyCode] ?: 0
        return (keyMask and action) != 0
    }

    fun goBackOnce() {
        allowSystemBack = true
        val activity = reactContext?.currentActivity ?: return
        activity.runOnUiThread {
            // Log.d("backKey", "goBackOnce01: emitBackFromSystem()")
            activity.onBackPressed()
        }
    }
    // fun goBackOnce() {
    //     allowSystemBack = true
    //     val activity = reactContext?.currentActivity ?: return
    //     activity.runOnUiThread {
    //         // activity.onBackPressedDispatcher.onBackPressed()
    //         if (activity is ComponentActivity) {
    //             activity.onBackPressedDispatcher.onBackPressed()
    //         } else {
    //             @Suppress("DEPRECATION")
    //             activity.onBackPressed()
    //         }
    //     }
    // }

    fun resetBackState() {
        allowSystemBack = false
    }

    fun emitBackFromSystem() {
        allowSystemBack = false
        if (!isSuppressed(KeyEvent.KEYCODE_BACK, KeyBitAction.DOWN)) {
            sendEvent(KeyEvent.KEYCODE_BACK, KeyBitAction.DOWN, 0)
        }
    }

    /**
     * Tracks short/long/repeat key states and emits TVKeyEvent to JS.
     * Note: Does NOT swallow D-pad keys so FocusEngine & native focus still work.
     */
    // fun processKeyEvent(event: KeyEvent): Boolean {
    //     val keyCode = event.keyCode
    //     val repeatCount = event.repeatCount

    //     // Back button is handled by OnBackPressedCallback
    //     if (keyCode == KeyEvent.KEYCODE_BACK) {
    //         return false
    //     }

    //     when (event.action) {
    //         KeyEvent.ACTION_DOWN -> {
    //             if (repeatCount == 0) {
    //                 longPressedKeys.remove(keyCode)
    //                 return false
    //             }

    //             if (repeatCount >= longPressThreshold && !longPressedKeys.contains(keyCode)) {
    //                 // Log.d("NavMaster", "processKeyEvent: longPressThreshold=$longPressThreshold, repeatCount=$repeatCount, keyCode=$keyCode, longPressedKeys=$longPressedKeys, longpresscontains=${longPressedKeys.contains(keyCode)}")
    //                 longPressedKeys.add(keyCode)
    //                 if (!isSuppressed(keyCode, KeyBitAction.LONG_DOWN)) {
    //                     sendEvent(keyCode, KeyBitAction.LONG_DOWN, repeatCount)
    //                 }
    //                 return true
    //             }

    //             if (longPressedKeys.contains(keyCode)) {
    //                 if (!isSuppressed(keyCode, KeyBitAction.REPEAT)) {
    //                     sendEvent(keyCode, KeyBitAction.REPEAT, repeatCount)
    //                 }
    //                 return false
    //             }
    //         }

    //         KeyEvent.ACTION_UP -> {
    //             val wasLong = longPressedKeys.remove(keyCode)
    //             if (!wasLong) {
    //                 if (!isSuppressed(keyCode, KeyBitAction.DOWN)) {
    //                     sendEvent(keyCode, KeyBitAction.DOWN, repeatCount)
    //                 }
    //             } else {
    //                 if (!isSuppressed(keyCode, KeyBitAction.LONG_UP)) {
    //                     sendEvent(keyCode, KeyBitAction.LONG_UP, repeatCount)
    //                 }
    //             }
    //             // Return true only if it was a long-press release so FocusItemView
    //             // doesn't fire a normal short onPress after a long press
    //             return true
    //             // return wasLong
    //         }
    //     }
    //     return false
    // }

    /**
     * Processes key state, emits TVKeyEvent (unless suppressed),
     * and returns the resolved KeyBitAction (0 if none / pending).
     * Return {keyCode, isDownAction, isArrowKey, isOkKey, isLongPress, consume(dont block)}
     */
    fun processKeyEvent(event: KeyEvent): Int {
        val keyCode = event.keyCode
        val repeatCount = event.repeatCount

        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Log.d("backKey", "processKeyEvent: BACK event=$event")
            return KeyBitAction.NONE
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (repeatCount == 0) {
                longPressedKeys.remove(keyCode)
                return KeyBitAction.NONE
            }

            if (repeatCount >= longPressThreshold && !longPressedKeys.contains(keyCode)) {
                longPressedKeys.add(keyCode)
                if (!isSuppressed(keyCode, KeyBitAction.LONG_DOWN)) {
                    sendEvent(keyCode, KeyBitAction.LONG_DOWN, repeatCount)
                }
                return KeyBitAction.LONG_DOWN or KeyBitAction.CONSUMED
            }

            if (longPressedKeys.contains(keyCode)) {
                if (!isSuppressed(keyCode, KeyBitAction.REPEAT)) {
                    sendEvent(keyCode, KeyBitAction.REPEAT, repeatCount)
                }
                if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                    return KeyBitAction.REPEAT or KeyBitAction.CONSUMED
                }
                return KeyBitAction.REPEAT
                // return KeyBitAction.REPEAT or KeyBitAction.CONSUMED
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            val wasLong = longPressedKeys.remove(keyCode)
            if (!wasLong) {
                if (!isSuppressed(keyCode, KeyBitAction.DOWN)) {
                    sendEvent(keyCode, KeyBitAction.DOWN, repeatCount)
                }
                return KeyBitAction.DOWN
            } else {
                if (!isSuppressed(keyCode, KeyBitAction.LONG_UP)) {
                    sendEvent(keyCode, KeyBitAction.LONG_UP, repeatCount)
                }
                return KeyBitAction.LONG_UP or KeyBitAction.CONSUMED
            }
        }

        return KeyBitAction.NONE
    }

    private fun sendEvent(keyCode: Int, action: Int, repeat: Int) {
        val ctx = reactContext ?: return
        val map = Arguments.createMap().apply {
            putInt("key", keyCode)
            putInt("action", action)
            putInt("repeatCount", repeat)
        }
        ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit("TVKeyEvent", map)
    }
}




// KeyEvent.ACTION_UP -> {
//                 val wasLong = longPressedKeys.remove(keyCode)
//                 if (!wasLong) {
//                     if (!isSuppressed(keyCode, KeyBitAction.DOWN)) {
//                         sendEvent(keyCode, KeyBitAction.DOWN, repeatCount)
//                     }
//                     return false
//                 } else {
//                     if (!isSuppressed(keyCode, KeyBitAction.LONG_UP)) {
//                         sendEvent(keyCode, KeyBitAction.LONG_UP, repeatCount)
//                     }
//                 return true
//                 }
//                 // Return true only if it was a long-press release so FocusItemView
//                 // doesn't fire a normal short onPress after a long press
//                 // return wasLong
//             }