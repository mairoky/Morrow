package com.example

import android.app.Application
import com.example.diagnostics.LocalCrashReporter

class MorrowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LocalCrashReporter.install(this)
    }
}
