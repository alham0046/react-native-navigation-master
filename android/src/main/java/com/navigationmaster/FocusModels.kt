package com.navigationmaster
import java.lang.ref.WeakReference

class SectionNode(
    val sectionId: String,
    val sectionView: WeakReference<FocusSectionView>? = null,
    var initialItemId: String? = null,
    var nextUp: String? = null,
    var nextDown: String? = null,
    var nextLeft: String? = null,
    var nextRight: String? = null,
    var lastFocusedItemId: String? = null,
    val items: LinkedHashMap<String, FocusItemView> = LinkedHashMap()
)

// class SectionNode(
//     val sectionId: String,
//     var initialItemId: String? = null,
//     var nextUp: String? = null,
//     var nextDown: String? = null,
//     var nextLeft: String? = null,
//     var nextRight: String? = null,
//     var lastFocusedItemId: String? = null,
//     val items: LinkedHashSet<String> = LinkedHashSet() // Just itemIds in insertion order
// )

class RouteNode(
    val routeId: String,
    val routeViewRef: WeakReference<FocusRouteView>? = null,
    val initialSectionId: String? = null,
    val initialItemId: String? = null,
    var activeSectionId: String? = null,
    var activeItemId: String? = null,
    val sections: HashMap<String, SectionNode> = HashMap() // sectionId -> SectionNode
)
















// package com.navigationmaster

// data class FocusableItem(
//     val itemId: String,
//     val sectionId: String,
//     val routeId: String,
//     val viewTag: Int,
//     // Optional spatial coordinates or explicit neighbor overrides
//     // val nextUp: String? = null,
//     // val nextDown: String? = null,
//     // val nextLeft: String? = null,
//     // val nextRight: String? = null
// )

// class SectionNode(
//     val sectionId: String,
//     var nextUp: String? = null,
//     var nextDown: String? = null,
//     var nextLeft: String? = null,
//     var nextRight: String? = null,
//     var lastFocusedItemId: String? = null,
//     val items: LinkedHashMap<String, FocusableItem> = LinkedHashMap()
// )

// class RouteNode(
//     val routeId: String,
//     val initialSectionId: String?,
//     val initialItemId: String?,
//     var activeSectionId: String? = null,
//     var activeItemId: String? = null,
//     val sections: HashMap<String, SectionNode> = HashMap()    ///// sectionId -> SectionNode
// )
















// package com.navigationmaster

// data class FocusableItem(
//     val itemId: String,
//     val sectionId: String,
//     val routeId: String,
//     val viewTag: Int,
//     // Optional spatial coordinates or explicit neighbor overrides
//     val nextUp: String? = null,
//     val nextDown: String? = null,
//     val nextLeft: String? = null,
//     val nextRight: String? = null
// )

// class SectionNode(
//     val sectionId: String,
//     var lastFocusedItemId: String? = null,
//     val items: LinkedHashMap<String, FocusableItem> = LinkedHashMap()
// )

// class RouteNode(
//     val routeId: String,
//     val initialSectionId: String?,
//     val initialItemId: String?,
//     var activeSectionId: String? = null,
//     var activeItemId: String? = null,
//     val sections: HashMap<String, SectionNode> = HashMap()
// )