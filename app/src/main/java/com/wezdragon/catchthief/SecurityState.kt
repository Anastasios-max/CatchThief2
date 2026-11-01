package com.wezdragon.catchthief

object SecurityState {
    var isPanicModeActive: Boolean = false
    var isAccessGranted: Boolean = false

    fun grantAccess() {
        isAccessGranted = true
    }
}
