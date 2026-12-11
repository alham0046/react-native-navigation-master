package com.navigationmaster

import android.view.View
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableMap
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.facebook.react.uimanager.UIManagerHelper
import com.facebook.react.uimanager.common.UIManagerType
import java.util.ArrayDeque
import android.view.ViewGroup
import android.view.KeyEvent
import android.view.FocusFinder
import android.util.Log
import java.lang.ref.WeakReference
import com.facebook.react.bridge.ReadableMap

// class FocusEngine(private val reactContext: ReactApplicationContext) {
class FocusEngine private constructor() {

    private var reactContext: ReactApplicationContext? = null

    // LIFO stack for navigation routes
    private val routeStack = ArrayDeque<RouteNode>()

    companion object {
        @Volatile
        private var instance: FocusEngine? = null

        private const val TAG = "NavMaster"

        fun getInstance(context: ReactApplicationContext? = null): FocusEngine {
            return instance ?: synchronized(this) {
                instance ?: FocusEngine().also {
                    if (context != null) it.reactContext = context
                    instance = it
                }
            }.apply {
                if (context != null) this.reactContext = context
            }
        }
    }

    // Global $O(1)$ lookup map: "routeId:itemId" -> FocusableItem
    // private val itemRegistry = HashMap<String, FocusableItem>()

    private fun getCurrentRoute(): RouteNode? = routeStack.peekFirst()

    fun getCurrentRouteId(): String? = getCurrentRoute()?.routeId

    fun routeSize(): Int = routeStack.size

    /**
     * 1. Push a new Route (Stack)
     */
    fun pushRoute(routeId: String,routeView: FocusRouteView? = null, initialSectionId: String?, initialItemId: String?) {
        // Avoid duplicate push if re-attached
        if (routeStack.any { it.routeId == routeId }) {
            bringRouteToFront(routeId)
            return
        }

        val previousRoute = getCurrentRoute()
        
        // Unfocus previous route visually without deleting its state
        previousRoute?.let { prev ->
            emitFocusEvent(
                eventName = "onRouteBlur",
                routeId = prev.routeId,
                activeSectionId = prev.activeSectionId,
                activeItemId = prev.activeItemId,
                previousItemId = prev.activeItemId
            )
        }

        val newRoute = RouteNode(
            routeId = routeId,
            routeViewRef = routeView?.let { WeakReference(it) },
            initialSectionId = initialSectionId,
            initialItemId = initialItemId
        )
        routeStack.addFirst(newRoute)

        // emitFocusEvent(
        //     eventName = "onRouteFocus",
        //     routeId = routeId,
        //     activeSectionId = initialSectionId,
        //     activeItemId = initialItemId
        // )

        // Attempt immediate initial focus if items are already mounted
        if (initialSectionId != null && initialItemId != null) {
            // setFocus(routeId, initialSectionId, initialItemId)
            onNativeItemFocused(routeId, initialSectionId, initialItemId)
        }
    }

    /**
     * 3. Pop current Route (Back button pressed)
     * Deletes current route's focus details and auto-focuses previous route.
     */
    fun popRoute() {
        val poppedRoute = routeStack.pollFirst() ?: return

        // Restore focus to previous route in stack
        val restoredRoute = getCurrentRoute() ?: return
        val targetSection = restoredRoute.activeSectionId ?: restoredRoute.initialSectionId
        val targetItem = restoredRoute.activeItemId ?: restoredRoute.initialItemId

        if (targetSection != null && targetItem != null) {
            // setFocus(restoredRoute.routeId, targetSection, targetItem, forceRestore = true)
            onNativeItemFocused(restoredRoute.routeId, targetSection, targetItem, forceRestore = true)
        }
    }

    fun blurRoute(routeId: String) {
        val route = routeStack.find { it.routeId == routeId } ?: return
        if (getCurrentRoute()?.routeId == routeId) {
            emitFocusEvent(
                eventName = "onRouteBlur",
                routeId = route.routeId,
                activeSectionId = route.activeSectionId,
                activeItemId = route.activeItemId,
                previousItemId = route.activeItemId
            )
        }
    }

    fun bringRouteToFront(routeId: String) {
        val existing = routeStack.find { it.routeId == routeId } ?: return
        if (routeStack.peekFirst()?.routeId == routeId) return
    
        // Blur current top route
        routeStack.peekFirst()?.let { prev ->
            emitFocusEvent("onRouteBlur", prev.routeId, prev.activeSectionId, prev.activeItemId)
        }
    
        // Move target route to top of LIFO stack
        routeStack.remove(existing)
        routeStack.addFirst(existing)
    
        val targetSection = existing.activeSectionId ?: existing.initialSectionId
        val targetItem = existing.activeItemId ?: existing.initialItemId
        if (targetSection != null && targetItem != null) {
            // setFocus(routeId, targetSection, targetItem, forceRestore = true)
            onNativeItemFocused(routeId, targetSection, targetItem, forceRestore = true)
        }
    }

    fun registerSection(routeId: String, sectionId: String, sectionView: FocusSectionView? = null, initialFocus: String?, left: String?, right: String?, up: String?, down: String?) {
        val route = routeStack.find { it.routeId == routeId } ?: return
        val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId = sectionId, sectionView = sectionView?.let { WeakReference(it) }) }
        section.initialItemId = initialFocus
        section.nextLeft = left
        section.nextRight = right
        section.nextUp = up
        section.nextDown = down

        // Log.d(TAG, "registerSection1: routeId=$routeId, routeStack=$routeStack, sectionId=$sectionId, initialFocus=$initialFocus, left=$left, right=$right, up=$up, down=$down")
        // val route = routeStack.find { it.routeId == routeId } ?: return
        // val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }

        // section.initialItemId = initialFocus
        // section.nextLeft = left
        // section.nextRight = right
        // section.nextUp = up
        // section.nextDown = down
        // Log.d(TAG, "registerSection2: routeId=$routeId, sectionId=$sectionId, initialFocus=$initialFocus, left=$left, right=$right, up=$up, down=$down")
    }

    fun unregisterSection(routeId: String, sectionId: String) {
        routeStack.find { it.routeId == routeId }?.sections?.remove(sectionId)
    }

    fun registerItemView(routeId: String, sectionId: String, itemId: String, view: FocusItemView) {
        val route = routeStack.find { it.routeId == routeId } ?: return
        val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }
        section.items[itemId] = view
    
        // Auto-focus if this item matches pending initial focus
        if (route == getCurrentRoute() && route.activeItemId == null) {
            val isInitialMatch = (route.initialItemId == itemId) ||
                (route.initialItemId == null &&
                 (route.initialSectionId == null || route.initialSectionId == sectionId) &&
                 (section.initialItemId == itemId || section.initialItemId == null))
            // Log.d("Section", "registerItemView: routeId=$routeId, sectionId=$sectionId, itemId=$itemId, isInitialMatch=$isInitialMatch, initialItemId=${route.initialItemId}, initialSectionId=${route.initialSectionId}")
    
            if (isInitialMatch) {
                view.requestFocus()
                onNativeItemFocused(routeId, sectionId, itemId, false)
            }
        }
    }
    
    fun unregisterItemView(routeId: String, sectionId: String, itemId: String) {
        routeStack.find { it.routeId == routeId }
            ?.sections?.get(sectionId)
            ?.items?.remove(itemId)
    }

    fun restoreActiveItemFocus() {
        val route = getCurrentRoute() ?: return
        val sectionId = route.activeSectionId ?: return
        val itemId = route.activeItemId ?: return
        val itemView = route.sections[sectionId]?.items?.get(itemId) ?: return
        itemView.requestFocus()
        // itemView.focusSelf()
    }

    fun updateActiveSection(routeId: String, sectionId: String) {
        // val activeRoute = getCurrentRoute() ?: return
        // activeRoute.activeSectionId = sectionId
        // Log.d("Section", "updateActiveSection: routeId=$routeId, sectionId=$sectionId")
        routeStack.find { it.routeId == routeId }?.initialSectionId = sectionId
    // val route = routeStack.find { it.routeId == routeId } ?: return
    //     route.initialSectionId = sectionId

        // If items inside this section already mounted before the section attached, focus now
        // if (route == getCurrentRoute() && route.activeItemId == null) {
        //     val section = route.sections[sectionId] ?: return
        //     val targetItemId = route.initialItemId
        //         ?: section.initialItemId
        //         ?: section.items.keys.firstOrNull()
        //         ?: return

        //     val targetView = section.items[targetItemId] ?: return
        //     targetView.requestFocus()
        //     onNativeItemFocused(routeId, sectionId, targetItemId, false)
        // }
    }
    
    fun focusSection(routeId: String, targetSectionId: String) {
        val route = routeStack.find { it.routeId == routeId } ?: return
        val section = route.sections[targetSectionId] ?: return
        val prevSectionId = route.activeSectionId ?: null
        val prevItemId = route.activeItemId ?: null
    
        val targetItemId = section.lastFocusedItemId
            ?: section.initialItemId
            ?: section.items.keys.firstOrNull()
            ?: return
    
        // Direct native requestFocus() — zero viewTag, zero bridge hop!
        section.items[targetItemId]?.requestFocus()
        // emitFocusEvent(
        //     eventName = "onSectionFocusChange",
        //     routeId = routeId,
        //     activeSectionId = targetSectionId,
        //     activeItemId = targetItemId,
        //     previousSectionId = prevSectionId,
        //     previousItemId = prevItemId,
        //     // isInitialFocused
        // )

        // setFocus(routeId, targetSectionId, targetItemId, forceRestore = true)
        onNativeItemFocused(routeId, targetSectionId, targetItemId)
    }

    fun setNextSection(nextElement: ReadableMap) {
        val route = getCurrentRoute() ?: return
        val activeSectionId = route.activeSectionId ?: return
        val section = route.sections[activeSectionId] ?: return

        if (nextElement.hasKey("nextLeft")) {
            section.nextLeft = if (nextElement.isNull("nextLeft")) null else nextElement.getString("nextLeft")
        }
        if (nextElement.hasKey("nextRight")) {
            section.nextRight = if (nextElement.isNull("nextRight")) null else nextElement.getString("nextRight")
        }
        if (nextElement.hasKey("nextUp")) {
            section.nextUp = if (nextElement.isNull("nextUp")) null else nextElement.getString("nextUp")
        }
        if (nextElement.hasKey("nextDown")) {
            section.nextDown = if (nextElement.isNull("nextDown")) null else nextElement.getString("nextDown")
        }
    }

    fun focusItem(
        routeId: String,
        sectionId: String,
        itemId: String,
        forceRestore: Boolean = false
    ) {
        val route = routeStack.find { it.routeId == routeId } ?: return
        val section = route.sections[sectionId] ?: return
        val targetView = section.items[itemId]

        if (targetView != null) {
            targetView.post { targetView.requestFocus() }
        }
        onNativeItemFocused(routeId, sectionId, itemId, forceRestore)
    }

    fun onNativeItemFocused(
        routeId: String,
        sectionId: String,
        itemId: String,
        forceRestore: Boolean = false
        // isInitialFocused: Boolean = false
    ) {
        val currentRoute = getCurrentRoute() ?: return
        if (currentRoute.routeId != routeId) return  //// route has changed

        val section = currentRoute.sections[sectionId] ?: return
        val prevSectionId = currentRoute.activeSectionId
        val prevItemId = currentRoute.activeItemId

        if (!forceRestore && prevSectionId == sectionId && prevItemId == itemId) return

        currentRoute.activeSectionId = sectionId
        currentRoute.activeItemId = itemId
        section.lastFocusedItemId = itemId

        // 1. Emit section focus change ONLY when entering a different section (or force-restoring a route)
        if (prevSectionId != sectionId || forceRestore) {
            emitFocusEvent(
                eventName = "onSectionFocusChange",
                routeId = routeId,
                activeSectionId = sectionId,
                activeItemId = itemId,
                previousSectionId = prevSectionId,
                previousItemId = prevItemId
            )
        }

        emitFocusEvent(
            eventName = "onFocusChange",
            routeId = routeId,
            activeSectionId = sectionId,
            activeItemId = itemId,
            previousSectionId = prevSectionId,
            previousItemId = prevItemId,
            // isInitialFocused
        )
    }

    fun handleOkPress(isLongPress: Boolean): Boolean {
        val currentRoute = getCurrentRoute() ?: return true
        val routeId = currentRoute.routeId ?: return true
        val sectionId = currentRoute.activeSectionId ?: return true
        val itemId = currentRoute.activeItemId ?: return true
        // Log.d("keypress", "dispatchKeyEvent4: routeId=$routeId, sectionId=$sectionId, itemId=$itemId")
        emitItemPress(routeId, sectionId, itemId, isLongPress)
        return false
    }

    /**
     * Intercepts D-pad navigation inside FocusRouteView.
     * Lets Android focus natively within the same section, and jumps to
     * nextUp/nextDown/nextLeft/nextRight when reaching a section boundary.
     */
    // fun handleKeyEvent(routeView: ViewGroup, keyCode: Int): Boolean {
    fun handleKeyEvent(keyCode: Int, action: Int): Boolean {
        if (action == KeyEventEngine.KeyBitAction.REPEAT) {
            return false
        }

        val (directionName, focusDirection) = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> "UP" to View.FOCUS_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> "DOWN" to View.FOCUS_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> "LEFT" to View.FOCUS_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT" to View.FOCUS_RIGHT
            // KeyEvent.KEYCODE_DPAD_CENTER -> "CENTER" to View.FOCUS_CENTER
            else -> return false
        }

        

        val currentRoute = getCurrentRoute() ?: return false
        // val routeView = currentRoute.routeViewRef?.get() ?: return false  /// added new
        val currentSectionId = currentRoute.activeSectionId ?: return false
        val currentItemId = currentRoute.activeItemId ?: return false
        val currentSection = currentRoute.sections[currentSectionId] ?: return false
        val currentSectionView = currentSection.sectionView?.get() ?: return false
        val currentView = currentSection.items[currentItemId] ?: return false

        // Ask Android's FocusFinder what view would receive focus next
        val nextView = FocusFinder.getInstance().findNextFocus(currentSectionView, currentView, focusDirection)
        // val nextView = FocusFinder.getInstance().findNextFocus(routeView, currentView, focusDirection)
        // val nextFocusItem = findParentFocusItemView(nextView)


        // 1. Next view is inside the SAME section -> let Android move focus natively
        if (nextView != null) {
            // Another focusable view exists inside this exact section -> let Android move focus natively
            return false
        }
        // if (nextFocusItem != null &&
        //     nextFocusItem.routeId == currentRoute.routeId &&
        //     nextFocusItem.sectionId == currentSectionId
        // ) {
        //     return false
        // }

        // if (action == KeyEventEngine.KeyBitAction.REPEAT) {
        //     return false
        // }

        // 2. Extreme edge of section reached (or nextView belongs to another section)
        val targetSectionId = when (directionName) {
            "UP" -> currentSection.nextUp
            "DOWN" -> currentSection.nextDown
            "LEFT" -> currentSection.nextLeft
            "RIGHT" -> currentSection.nextRight
            else -> null
        }

        // Log.d("keypress", "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, nextFocusItem=$nextView")
        // Log.d(TAG, "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, targetSectionId=$targetSectionId")

        val hasValidTarget = targetSectionId != null && currentRoute.sections.containsKey(targetSectionId)
        val resolvedToSection = if (hasValidTarget) targetSectionId else null

        emitSectionBoundaryExit(
            routeId = currentRoute.routeId,
            direction = directionName,
            fromSection = currentSectionId,
            toSection = targetSectionId
        )

        // if (targetSectionId != null && currentRoute.sections.containsKey(targetSectionId)) {
        if (hasValidTarget) {
            // Log.d(TAG, "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, targetSectionId=$targetSectionId emiting section boundary exit")
            
            focusSection(currentRoute.routeId, targetSectionId)
            // return true
        }

        // 3. No neighbor section defined -> block focus from escaping unpredictably
        return true
    }

    private fun findParentFocusItemView(view: View?): FocusItemView? {
        var current: View? = view
        while (current != null) {
            if (current is FocusItemView) return current
            current = current.parent as? View
        }
        return null
    }

    fun emitItemPress(routeId: String, sectionId: String, itemId: String, isLongPress: Boolean) {
        val ctx = reactContext ?: return
        val eventName = if (isLongPress) "onItemLongPress" else "onItemPress"
        val params: WritableMap = Arguments.createMap().apply {
            putString("routeId", routeId)
            putString("sectionId", sectionId)
            putString("itemId", itemId)
        }
        ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, params)
            // .emit("onItemPress", params)
    }

    private fun emitSectionBoundaryExit(
        routeId: String,
        direction: String,
        fromSection: String,
        toSection: String?
    ) {
        val ctx = reactContext ?: return
        val params: WritableMap = Arguments.createMap().apply {
            putString("routeId", routeId)
            putString("direction", direction)
            putString("fromSection", fromSection)
            putString("toSection", toSection)
        }
        ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit("onSectionBoundaryExit", params)
    }

    private fun emitFocusEvent(
        eventName: String,
        routeId: String,
        activeSectionId: String?,
        activeItemId: String?,
        previousSectionId: String? = null,
        previousItemId: String? = null
    ) {
        val ctx = reactContext ?: return
        val params: WritableMap = Arguments.createMap().apply {
            putString("routeId", routeId)
            putString("activeSectionId", activeSectionId)
            putString("activeItemId", activeItemId)
            putString("previousSectionId", previousSectionId)
            putString("previousItemId", previousItemId)
        }
        ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, params)
    }

    fun sendRandomEvent(eventName: String, payload: WritableMap) {
        val ctx = reactContext ?: return
        val eventMap = Arguments.createMap().apply {
            putString("eventName", eventName)
            putMap("payload", payload)
        }
        ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit("RandomEvent", eventMap)
    }

    fun reset() {
        routeStack.clear()
    }
}























// fun handleKeyEvent(routeView: ViewGroup, keyCode: Int): Boolean {
//         val (directionName, focusDirection) = when (keyCode) {
//             KeyEvent.KEYCODE_DPAD_UP -> "UP" to View.FOCUS_UP
//             KeyEvent.KEYCODE_DPAD_DOWN -> "DOWN" to View.FOCUS_DOWN
//             KeyEvent.KEYCODE_DPAD_LEFT -> "LEFT" to View.FOCUS_LEFT
//             KeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT" to View.FOCUS_RIGHT
//             else -> return false
//         }

        

//         val currentRoute = getCurrentRoute() ?: return false
//         val currentSectionId = currentRoute.activeSectionId ?: return false
//         val currentItemId = currentRoute.activeItemId ?: return false
//         val currentSection = currentRoute.sections[currentSectionId] ?: return false
//         val currentView = currentSection.items[currentItemId] ?: return false

//         // Ask Android's FocusFinder what view would receive focus next
//         val nextView = FocusFinder.getInstance().findNextFocus(routeView, currentView, focusDirection)
//         val nextFocusItem = findParentFocusItemView(nextView)

//         Log.d(TAG, "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, nextFocusItem=$nextFocusItem")

//         // 1. Next view is inside the SAME section -> let Android move focus natively
//         if (nextFocusItem != null &&
//             nextFocusItem.routeId == currentRoute.routeId &&
//             nextFocusItem.sectionId == currentSectionId
//         ) {
//             return false
//         }

//         // 2. Extreme edge of section reached (or nextView belongs to another section)
//         val targetSectionId = when (directionName) {
//             "UP" -> currentSection.nextUp
//             "DOWN" -> currentSection.nextDown
//             "LEFT" -> currentSection.nextLeft
//             "RIGHT" -> currentSection.nextRight
//             else -> null
//         }

//         Log.d(TAG, "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, targetSectionId=$targetSectionId")

//         val hasValidTarget = targetSectionId != null && currentRoute.sections.containsKey(targetSectionId)
//         val resolvedToSection = if (hasValidTarget) targetSectionId else null


//         // if (targetSectionId != null && currentRoute.sections.containsKey(targetSectionId)) {
//         if (targetSectionId != null && currentRoute.sections.containsKey(targetSectionId)) {
//             Log.d(TAG, "handleKeyEvent: keyCode=$keyCode, currentRoute=${getCurrentRoute()?.routeId}, targetSectionId=$targetSectionId emiting section boundary exit")
//             emitSectionBoundaryExit(
//                 routeId = currentRoute.routeId,
//                 direction = directionName,
//                 fromSection = currentSectionId,
//                 toSection = targetSectionId
//             )
//             focusSection(currentRoute.routeId, targetSectionId)
//             return true
//         }

//         // 3. No neighbor section defined -> block focus from escaping unpredictably
//         return true
//     }













// package com.navigationmaster

// import android.view.View
// import com.facebook.react.bridge.Arguments
// import com.facebook.react.bridge.ReactApplicationContext
// import com.facebook.react.bridge.WritableMap
// import com.facebook.react.modules.core.DeviceEventManagerModule
// import com.facebook.react.uimanager.UIManagerHelper
// import com.facebook.react.uimanager.common.UIManagerType
// import java.util.ArrayDeque

// class FocusEngine(private val reactContext: ReactApplicationContext) {

//     // LIFO stack for navigation routes
//     private val routeStack = ArrayDeque<RouteNode>()

//     // Global $O(1)$ lookup map: "routeId:itemId" -> FocusableItem
//     private val itemRegistry = HashMap<String, FocusableItem>()

//     private fun getCurrentRoute(): RouteNode? = routeStack.peekFirst()

//     /**
//      * 1. Push a new Route (Stack)
//      */
//     fun pushRoute(routeId: String, initialSectionId: String?, initialItemId: String?) {
//         val previousRoute = getCurrentRoute()
        
//         // Unfocus previous route visually without deleting its state
//         previousRoute?.let { prev ->
//             emitFocusEvent(
//                 eventName = "onRouteBlur",
//                 routeId = prev.routeId,
//                 activeSectionId = prev.activeSectionId,
//                 activeItemId = prev.activeItemId,
//                 previousItemId = prev.activeItemId
//             )
//         }

//         val newRoute = RouteNode(
//             routeId = routeId,
//             initialSectionId = initialSectionId,
//             initialItemId = initialItemId
//         )
//         routeStack.addFirst(newRoute)

//         // Attempt immediate initial focus if items are already mounted
//         if (initialSectionId != null && initialItemId != null) {
//             setFocus(routeId, initialSectionId, initialItemId)
//         }
//     }

//     /**
//      * 3. Pop current Route (Back button pressed)
//      * Deletes current route's focus details and auto-focuses previous route.
//      */
//     fun popRoute() {
//         val poppedRoute = routeStack.pollFirst() ?: return

//         // Clean up all registered items belonging to the popped route
//         val prefix = "${poppedRoute.routeId}:"
//         val iterator = itemRegistry.keys.iterator()
//         while (iterator.hasNext()) {
//             if (iterator.next().startsWith(prefix)) {
//                 iterator.remove()
//             }
//         }

//         // Restore focus to previous route in stack
//         val restoredRoute = getCurrentRoute() ?: return
//         val targetSection = restoredRoute.activeSectionId ?: restoredRoute.initialSectionId
//         val targetItem = restoredRoute.activeItemId ?: restoredRoute.initialItemId

//         if (targetSection != null && targetItem != null) {
//             setFocus(restoredRoute.routeId, targetSection, targetItem, forceRestore = true)
//         }
//     }

//     fun registerSection(routeId: String, sectionId: String, initialFocus: String?, left: String?, right: String?, up: String?, down: String?) {
//         val route = routeStack.find { it.routeId == routeId } ?: return
//         val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }

//         section.initialFocus = initialFocus
//         section.left = left
//         section.right = right
//         section.up = up
//         section.down = down

//         // val items = mapOf(
//         //     "initialFocus" to initialFocus,
//         //     "left" to left,
//         //     "right" to right,
//         //     "up" to up,
//         //     "down" to down
//         // )
//         // val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }
//         // section.items.putAll(items.toHashMap())
//     }

//     /**
//      * Register a focusable view from React Native
//      */
//     fun registerItem(
//         routeId: String,
//         sectionId: String,
//         itemId: String,
//         viewTag: Int,
//         nextUp: String?,
//         nextDown: String?,
//         nextLeft: String?,
//         nextRight: String?
//     ) {
//         val route = routeStack.find { it.routeId == routeId } ?: return
//         val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }

//         val item = FocusableItem(
//             itemId = itemId,
//             sectionId = sectionId,
//             routeId = routeId,
//             viewTag = viewTag,
//             nextUp = nextUp,
//             nextDown = nextDown,
//             nextLeft = nextLeft,
//             nextRight = nextRight
//         )

//         section.items[itemId] = item
//         itemRegistry["$routeId:$itemId"] = item

//         // If this item matches the route's pending initialFocus and nothing is focused yet
//         if (route == getCurrentRoute() &&
//             route.activeItemId == null &&
//             route.initialItemId == itemId
//         ) {
//             setFocus(routeId, sectionId, itemId)
//         }
//     }

//     fun unregisterItem(routeId: String, sectionId: String, itemId: String) {
//         itemRegistry.remove("$routeId:$itemId")
//         val route = routeStack.find { it.routeId == routeId } ?: return
//         route.sections[sectionId]?.items?.remove(itemId)
//     }

//     /**
//      * 1 & 2. Move active focus & remember section focus
//      */
//     fun setFocus(
//         routeId: String,
//         sectionId: String,
//         itemId: String,
//         forceRestore: Boolean = false
//     ) {
//         val currentRoute = getCurrentRoute() ?: return
//         // Ignore focus requests from backgrounded routes
//         if (currentRoute.routeId != routeId) return

//         val targetSection = currentRoute.sections[sectionId] ?: return
//         val targetItem = targetSection.items[itemId] ?: return

//         val prevItemId = currentRoute.activeItemId
//         val prevSectionId = currentRoute.activeSectionId

//         if (!forceRestore && prevItemId == itemId && prevSectionId == sectionId) return

//         // Update active route focus
//         currentRoute.activeSectionId = sectionId
//         currentRoute.activeItemId = itemId

//         // Remember last focused item inside this specific section
//         targetSection.lastFocusedItemId = itemId

//         // Trigger native Android hardware focus on UI thread
//         requestNativeViewFocus(targetItem.viewTag)

//         // Emit single diff event to JS listeners
//         emitFocusEvent(
//             eventName = "onFocusChange",
//             routeId = routeId,
//             activeSectionId = sectionId,
//             activeItemId = itemId,
//             previousSectionId = prevSectionId,
//             previousItemId = prevItemId
//         )
//     }

//     /**
//      * Switch to a different section while automatically restoring that section's last remembered item
//      */
//     fun focusSection(routeId: String, targetSectionId: String) {
//         val currentRoute = getCurrentRoute() ?: return
//         if (currentRoute.routeId != routeId) return

//         val section = currentRoute.sections[targetSectionId] ?: return
//         val rememberedItemId = section.lastFocusedItemId ?: section.items.keys.firstOrNull() ?: return

//         setFocus(routeId, targetSectionId, rememberedItemId)
//     }

//     fun attachNativeListeners(view: View, item: FocusableItem) {
//         tagToItemMap[item.viewTag] = item
//         view.isFocusable = true
//         view.isFocusableInTouchMode = false

//         // 1. Native Focus Listener
//         view.setOnFocusChangeListener { _, hasFocus ->
//             if (hasFocus) {
//                 onNativeViewFocused(item)
//             }
//         }

//         // 2. Native Select / Press Listener (DPAD_CENTER / ENTER)
//         view.setOnKeyListener { _, keyCode, event ->
//             if (event.action == KeyEvent.ACTION_UP &&
//                 (keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
//                  keyCode == KeyEvent.KEYCODE_ENTER ||
//                  keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
//             ) {
//                 emitItemPress(item)
//                 true
//             } else {
//                 false
//             }
//         }
//     }

//     fun bringRouteToFront(routeId: String) {
//         val existing = routeStack.find { it.routeId == routeId } ?: return
//         if (routeStack.peekFirst()?.routeId == routeId) return
    
//         // Blur current top route
//         routeStack.peekFirst()?.let { prev ->
//             emitFocusEvent("onRouteBlur", prev.routeId, prev.activeSectionId, prev.activeItemId)
//         }
    
//         // Move target route to top of LIFO stack
//         routeStack.remove(existing)
//         routeStack.addFirst(existing)
    
//         val targetSection = existing.activeSectionId ?: existing.initialSectionId
//         val targetItem = existing.activeItemId ?: existing.initialItemId
//         if (targetSection != null && targetItem != null) {
//             setFocus(routeId, targetSection, targetItem, forceRestore = true)
//         }
//     }

//     private fun requestNativeViewFocus(viewTag: Int) {
//         reactContext.runOnUiQueueThread {
//             try {
//                 val uiManager = UIManagerHelper.getUIManager(reactContext, UIManagerType.FABRIC)
//                     ?: UIManagerHelper.getUIManager(reactContext, UIManagerType.DEFAULT)
//                 val view: View? = uiManager?.resolveView(viewTag)
//                 view?.let {
//                     if (!it.isFocusable) it.isFocusable = true
//                     it.requestFocus()
//                 }
//             } catch (_: Exception) {
//                 // View might be recycled in a VirtualizedList/FlashList
//             }
//         }
//     }

//     private fun emitItemPress(item: FocusableItem) {
//         val ctx = reactContext ?: return
//         val params: WritableMap = Arguments.createMap().apply {
//             putString("routeId", item.routeId)
//             putString("sectionId", item.sectionId)
//             putString("itemId", item.itemId)
//         }
//         ctx.getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
//             .emit("onItemPress", params)
//     }

//     private fun emitFocusEvent(
//         eventName: String,
//         routeId: String,
//         activeSectionId: String?,
//         activeItemId: String?,
//         previousSectionId: String? = null,
//         previousItemId: String? = null
//     ) {
//         val params: WritableMap = Arguments.createMap().apply {
//             putString("routeId", routeId)
//             putString("activeSectionId", activeSectionId)
//             putString("activeItemId", activeItemId)
//             putString("previousSectionId", previousSectionId)
//             putString("previousItemId", previousItemId)
//         }
//         reactContext
//             .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
//             .emit(eventName, params)
//     }
// }
























// package com.navigationmaster

// import android.view.View
// import com.facebook.react.bridge.Arguments
// import com.facebook.react.bridge.ReactApplicationContext
// import com.facebook.react.bridge.WritableMap
// import com.facebook.react.modules.core.DeviceEventManagerModule
// import com.facebook.react.uimanager.UIManagerHelper
// import com.facebook.react.uimanager.common.UIManagerType
// import java.util.ArrayDeque

// class FocusEngine(private val reactContext: ReactApplicationContext) {

//     // LIFO stack for navigation routes
//     private val routeStack = ArrayDeque<RouteNode>()

//     // Global $O(1)$ lookup map: "routeId:itemId" -> FocusableItem
//     private val itemRegistry = HashMap<String, FocusableItem>()

//     private fun getCurrentRoute(): RouteNode? = routeStack.peekFirst()

//     /**
//      * 1. Push a new Route (Stack)
//      */
//     fun pushRoute(routeId: String, initialSectionId: String?, initialItemId: String?) {
//         val previousRoute = getCurrentRoute()
        
//         // Unfocus previous route visually without deleting its state
//         previousRoute?.let { prev ->
//             emitFocusEvent(
//                 eventName = "onRouteBlur",
//                 routeId = prev.routeId,
//                 activeSectionId = prev.activeSectionId,
//                 activeItemId = prev.activeItemId,
//                 previousItemId = prev.activeItemId
//             )
//         }

//         val newRoute = RouteNode(
//             routeId = routeId,
//             initialSectionId = initialSectionId,
//             initialItemId = initialItemId
//         )
//         routeStack.addFirst(newRoute)

//         // Attempt immediate initial focus if items are already mounted
//         if (initialSectionId != null && initialItemId != null) {
//             setFocus(routeId, initialSectionId, initialItemId)
//         }
//     }

//     /**
//      * 3. Pop current Route (Back button pressed)
//      * Deletes current route's focus details and auto-focuses previous route.
//      */
//     fun popRoute() {
//         val poppedRoute = routeStack.pollFirst() ?: return

//         // Clean up all registered items belonging to the popped route
//         val prefix = "${poppedRoute.routeId}:"
//         val iterator = itemRegistry.keys.iterator()
//         while (iterator.hasNext()) {
//             if (iterator.next().startsWith(prefix)) {
//                 iterator.remove()
//             }
//         }

//         // Restore focus to previous route in stack
//         val restoredRoute = getCurrentRoute() ?: return
//         val targetSection = restoredRoute.activeSectionId ?: restoredRoute.initialSectionId
//         val targetItem = restoredRoute.activeItemId ?: restoredRoute.initialItemId

//         if (targetSection != null && targetItem != null) {
//             setFocus(restoredRoute.routeId, targetSection, targetItem, forceRestore = true)
//         }
//     }

//     /**
//      * Register a focusable view from React Native
//      */
//     fun registerItem(
//         routeId: String,
//         sectionId: String,
//         itemId: String,
//         viewTag: Int,
//         nextUp: String?,
//         nextDown: String?,
//         nextLeft: String?,
//         nextRight: String?
//     ) {
//         val route = routeStack.find { it.routeId == routeId } ?: return
//         val section = route.sections.getOrPut(sectionId) { SectionNode(sectionId) }

//         val item = FocusableItem(
//             itemId = itemId,
//             sectionId = sectionId,
//             routeId = routeId,
//             viewTag = viewTag,
//             nextUp = nextUp,
//             nextDown = nextDown,
//             nextLeft = nextLeft,
//             nextRight = nextRight
//         )

//         section.items[itemId] = item
//         itemRegistry["$routeId:$itemId"] = item

//         // If this item matches the route's pending initialFocus and nothing is focused yet
//         if (route == getCurrentRoute() &&
//             route.activeItemId == null &&
//             route.initialItemId == itemId
//         ) {
//             setFocus(routeId, sectionId, itemId)
//         }
//     }

//     fun unregisterItem(routeId: String, sectionId: String, itemId: String) {
//         itemRegistry.remove("$routeId:$itemId")
//         val route = routeStack.find { it.routeId == routeId } ?: return
//         route.sections[sectionId]?.items?.remove(itemId)
//     }

//     /**
//      * 1 & 2. Move active focus & remember section focus
//      */
//     fun setFocus(
//         routeId: String,
//         sectionId: String,
//         itemId: String,
//         forceRestore: Boolean = false
//     ) {
//         val currentRoute = getCurrentRoute() ?: return
//         // Ignore focus requests from backgrounded routes
//         if (currentRoute.routeId != routeId) return

//         val targetSection = currentRoute.sections[sectionId] ?: return
//         val targetItem = targetSection.items[itemId] ?: return

//         val prevItemId = currentRoute.activeItemId
//         val prevSectionId = currentRoute.activeSectionId

//         if (!forceRestore && prevItemId == itemId && prevSectionId == sectionId) return

//         // Update active route focus
//         currentRoute.activeSectionId = sectionId
//         currentRoute.activeItemId = itemId

//         // Remember last focused item inside this specific section
//         targetSection.lastFocusedItemId = itemId

//         // Trigger native Android hardware focus on UI thread
//         requestNativeViewFocus(targetItem.viewTag)

//         // Emit single diff event to JS listeners
//         emitFocusEvent(
//             eventName = "onFocusChange",
//             routeId = routeId,
//             activeSectionId = sectionId,
//             activeItemId = itemId,
//             previousSectionId = prevSectionId,
//             previousItemId = prevItemId
//         )
//     }

//     /**
//      * Switch to a different section while automatically restoring that section's last remembered item
//      */
//     fun focusSection(routeId: String, targetSectionId: String) {
//         val currentRoute = getCurrentRoute() ?: return
//         if (currentRoute.routeId != routeId) return

//         val section = currentRoute.sections[targetSectionId] ?: return
//         val rememberedItemId = section.lastFocusedItemId ?: section.items.keys.firstOrNull() ?: return

//         setFocus(routeId, targetSectionId, rememberedItemId)
//     }

//     fun bringRouteToFront(routeId: String) {
//         val existing = routeStack.find { it.routeId == routeId } ?: return
//         if (routeStack.peekFirst()?.routeId == routeId) return
    
//         // Blur current top route
//         routeStack.peekFirst()?.let { prev ->
//             emitFocusEvent("onRouteBlur", prev.routeId, prev.activeSectionId, prev.activeItemId)
//         }
    
//         // Move target route to top of LIFO stack
//         routeStack.remove(existing)
//         routeStack.addFirst(existing)
    
//         val targetSection = existing.activeSectionId ?: existing.initialSectionId
//         val targetItem = existing.activeItemId ?: existing.initialItemId
//         if (targetSection != null && targetItem != null) {
//             setFocus(routeId, targetSection, targetItem, forceRestore = true)
//         }
//     }

//     private fun requestNativeViewFocus(viewTag: Int) {
//         reactContext.runOnUiQueueThread {
//             try {
//                 val uiManager = UIManagerHelper.getUIManager(reactContext, UIManagerType.FABRIC)
//                     ?: UIManagerHelper.getUIManager(reactContext, UIManagerType.DEFAULT)
//                 val view: View? = uiManager?.resolveView(viewTag)
//                 view?.let {
//                     if (!it.isFocusable) it.isFocusable = true
//                     it.requestFocus()
//                 }
//             } catch (_: Exception) {
//                 // View might be recycled in a VirtualizedList/FlashList
//             }
//         }
//     }

//     private fun emitFocusEvent(
//         eventName: String,
//         routeId: String,
//         activeSectionId: String?,
//         activeItemId: String?,
//         previousSectionId: String? = null,
//         previousItemId: String? = null
//     ) {
//         val params: WritableMap = Arguments.createMap().apply {
//             putString("routeId", routeId)
//             putString("activeSectionId", activeSectionId)
//             putString("activeItemId", activeItemId)
//             putString("previousSectionId", previousSectionId)
//             putString("previousItemId", previousItemId)
//         }
//         reactContext
//             .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
//             .emit(eventName, params)
//     }
// }