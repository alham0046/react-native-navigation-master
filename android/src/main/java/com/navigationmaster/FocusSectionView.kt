package com.navigationmaster

import android.content.Context
import android.view.View
import com.facebook.react.views.view.ReactViewGroup
import android.util.Log

class FocusSectionView(context: Context) : ReactViewGroup(context) {

    private val TAG = "FocusSectionView"

    var routeId: String? = null
    var sectionId: String? = null
    var initialFocusId: String? = null
    var nextLeft: String? = null
    var nextRight: String? = null
    var nextUp: String? = null
    var nextDown: String? = null

    var isRegistered = false

    init {
        descendantFocusability = FOCUS_AFTER_DESCENDANTS
    }

    fun syncSection() {
        if (isRegistered) return
        val r = routeId ?: findParentRouteId()?.also { routeId = it } ?: return
        val s = sectionId ?: return


        FocusEngine.getInstance().registerSection(
            routeId = r,
            sectionId = s,
            sectionView = this,
            initialFocus = initialFocusId,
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

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncSection()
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