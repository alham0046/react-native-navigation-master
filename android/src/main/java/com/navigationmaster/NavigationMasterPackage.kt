package com.navigationmaster

import com.facebook.react.ReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.uimanager.ViewManager

class NavigationMasterPackage : ReactPackage {
    override fun createNativeModules(reactContext: ReactApplicationContext): List<NativeModule> {
        return listOf(NavigationMasterModule(reactContext))
    }

    override fun createViewManagers(reactContext: ReactApplicationContext): List<ViewManager<*, *>> {
        return listOf(FocusRouteViewManager(), FocusItemViewManager(), FocusSectionViewManager(), ScrollableViewManager(), FocusScrollViewManager())
    }
}







// package com.navigationmaster

// import com.facebook.react.BaseReactPackage
// import com.facebook.react.bridge.NativeModule
// import com.facebook.react.bridge.ReactApplicationContext
// import com.facebook.react.module.model.ReactModuleInfo
// import com.facebook.react.module.model.ReactModuleInfoProvider
// import com.facebook.react.uimanager.ViewManager

// class NavigationMasterPackage : BaseReactPackage() {
//   override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? {
//     return if (name == NavigationMasterModule.NAME) {
//       NavigationMasterModule(reactContext)
//     } else {
//       null
//     }
//   }

//   override fun createViewManagers(reactContext: ReactApplicationContext): List<ViewManager<*, *>> {
//       return listOf(FocusRouteViewManager(), FocusItemViewManager())
//   }

//   override fun getReactModuleInfoProvider() = ReactModuleInfoProvider {
//     mapOf(
//       NavigationMasterModule.NAME to ReactModuleInfo(
//         name = NavigationMasterModule.NAME,
//         className = NavigationMasterModule.NAME,
//         canOverrideExistingModule = false,
//         needsEagerInit = false,
//         isCxxModule = false,
//         isTurboModule = true
//       )
//     )
//   }
// }
