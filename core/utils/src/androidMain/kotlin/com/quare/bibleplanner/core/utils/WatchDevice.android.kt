package com.quare.bibleplanner.core.utils

import android.content.res.Configuration
import android.content.res.Resources

/*
 * Why: the Wear OS app (flow 11) will run this same Android code, and only it reports itself as a watch. The system's
 * configuration answers without a Context, which the platform values are read without, and the system fills it from
 * PackageManager.FEATURE_WATCH before any code of the app runs.
 */
val isRunningOnWatch: Boolean
    get() = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_TYPE_MASK ==
        Configuration.UI_MODE_TYPE_WATCH
