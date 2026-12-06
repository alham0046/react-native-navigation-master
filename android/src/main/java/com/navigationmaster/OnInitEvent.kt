package com.navigationmaster

import com.facebook.react.bridge.WritableMap
import com.facebook.react.uimanager.events.Event

class OnInitEvent(
    surfaceId: Int,
    viewTag: Int,
    private val payload: WritableMap
) : Event<OnInitEvent>(surfaceId, viewTag) {

    override fun getEventName(): String = "topInit" // Maps to "onInit" in JS

    override fun getEventData(): WritableMap = payload
}
