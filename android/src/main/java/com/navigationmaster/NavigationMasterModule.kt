package com.navigationmaster

import com.facebook.react.bridge.ReactApplicationContext

class NavigationMasterModule(reactContext: ReactApplicationContext) :
  NativeNavigationMasterSpec(reactContext) {

  override fun multiply(a: Double, b: Double): Double {
    return a * b
  }

  companion object {
    const val NAME = NativeNavigationMasterSpec.NAME
  }
}
