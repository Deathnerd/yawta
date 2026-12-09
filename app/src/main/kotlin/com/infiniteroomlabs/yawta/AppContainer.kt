package com.infiniteroomlabs.yawta

/**
 * The app's dependency container (spec K-07): every long-lived object is built
 * here, once per process, and handed to its users through their constructors.
 *
 * It holds nothing yet; the stores and the alert scheduler join it in the
 * phases that add them.
 */
class AppContainer
