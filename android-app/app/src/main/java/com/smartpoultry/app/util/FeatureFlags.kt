package com.smartpoultry.app.util

/**
 * Feature flags controlling visibility of modular features.
 * Setting [ENABLE_ENVIRONMENTAL_MONITORING] to false hides the environmental monitoring
 * telemetry UI from visible screens while fully preserving all underlying repositories,
 * Room/CSV parsing, ViewModels, PDF generators, and unit tests.
 */
object FeatureFlags {
    const val ENABLE_ENVIRONMENTAL_MONITORING: Boolean = false
}
