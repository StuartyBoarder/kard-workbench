package io.github.stuartyboarder.kardworkbench.app.android

import android.app.Application

class KardWorkbenchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporting.init(this)
    }
}
