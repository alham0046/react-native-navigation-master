package com.navigationmaster

import android.content.Context
import android.view.View
import com.facebook.react.views.view.ReactViewGroup
import android.util.Log

class FocusSectionView(context: Context) : ReactViewGroup(context) {

    private val TAG = "FocusSectionView"

    var routeId: String? = null
    var sectionId: String? = null
    var initialFocusItemId: String? = null
    var initialActive: Boolean = false
    var nextLeft: String? = null
    var nextRight: String? = null
    var nextUp: String? = null
    var nextDown: String? = null

    private val focusEngine = FocusEngine.getInstance()

    var isRegistered = false

    init {
        // Log.d("Section", "init: routeId=${findParentRouteId()}, sectionId=$sectionId")
        descendantFocusability = FOCUS_AFTER_DESCENDANTS
    }

    fun syncSection() {
        if (isRegistered) return
        val r = routeId ?: findParentRouteId()?.also { routeId = it } ?: focusEngine.getCurrentRouteId()?.also { routeId = it } ?: return
        // Log.d("Section", "syncSection: routeId=$r, sectionId=$sectionId")
        val s = sectionId ?: return


        FocusEngine.getInstance().registerSection(
            routeId = r,
            sectionId = s,
            sectionView = this,
            initialFocus = initialFocusItemId,
            left = nextLeft,
            right = nextRight,
            up = nextUp,
            down = nextDown
        )
        isRegistered = true
    }

    private fun findParentRouteId(): String? {
        var current = parent
        while (current != null) {
            if (current is FocusRouteView) return current.routeId
            current = current.parent
        }
        return null
    }

    fun updateActiveSection(active: Boolean) {
        if (active) {
            val r = routeId ?: findParentRouteId() ?: focusEngine.getCurrentRouteId()
            // Log.d("Section", "updateActiveSection: routeId=$r, sectionId=$sectionId")
            focusEngine.updateActiveSection(r ?: return, sectionId ?: return)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // syncSection()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (isRegistered) {
            isRegistered = false
            val r = routeId ?: return
            val s = sectionId ?: return
            FocusEngine.getInstance().unregisterSection(r, s)
        }
    }
}



// package com.navigationmaster

// import android.content.Context
// import android.view.View
// import com.facebook.react.views.view.ReactViewGroup
// import android.util.Log

// class FocusSectionView(context: Context) : ReactViewGroup(context) {

//     private val TAG = "FocusSectionView"

//     var routeId: String? = null
//     var sectionId: String? = null
//     var initialFocusItemId: String? = null
//     var initialActive: Boolean = false
//     var nextLeft: String? = null
//     var nextRight: String? = null
//     var nextUp: String? = null
//     var nextDown: String? = null

//     private val focusEngine = FocusEngine.getInstance()

//     var isRegistered = false

//     init {
//         descendantFocusability = FOCUS_AFTER_DESCENDANTS
//     }

//     fun syncSection() {
//         if (isRegistered) return
//         val r = routeId ?: findParentRouteId()?.also { routeId = it } ?: return
//         Log.d("Section", "syncSection: routeId=$r, sectionId=$sectionId")
//         val s = sectionId ?: return


//         FocusEngine.getInstance().registerSection(
//             routeId = r,
//             sectionId = s,
//             sectionView = this,
//             initialFocus = initialFocusItemId,
//             left = nextLeft,
//             right = nextRight,
//             up = nextUp,
//             down = nextDown
//         )
//         isRegistered = true
//         if (initialActive) updateActiveSection(true)
//     }

//     private fun findParentRouteId(): String? {
//         var current = parent
//         while (current != null) {
//             if (current is FocusRouteView) return current.routeId
//             current = current.parent
//         }
//         return null
//     }

//     fun updateActiveSection(active: Boolean) {
//         initialActive = active
//         if (active && isRegistered) {
//             val r = routeId ?: findParentRouteId()
//             Log.d("Section", "updateActiveSection: routeId=$r, sectionId=$sectionId")
//             focusEngine.updateActiveSection(r ?: return, sectionId ?: return)
//         }
//     }

//     override fun onAttachedToWindow() {
//         super.onAttachedToWindow()
//         syncSection()
//     }

//     override fun onDetachedFromWindow() {
//         super.onDetachedFromWindow()
//         if (isRegistered) {
//             isRegistered = false
//             val r = routeId ?: return
//             val s = sectionId ?: return
//             FocusEngine.getInstance().unregisterSection(r, s)
//         }
//     }
// }