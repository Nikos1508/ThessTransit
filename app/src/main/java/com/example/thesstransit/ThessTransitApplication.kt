package com.example.thesstransit

import android.app.Application
import android.util.Log

class ThessTransitApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isOsethSerializationError(throwable)) {
                Log.e("ThessTransitApp", "Oseth telematics error ignored", throwable)
            } else {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    // ΠΡΟΣΩΡΙΝΟ: να φύγει όταν διορθωθεί η βιβλιοθήκη
    private fun isOsethSerializationError(t: Throwable): Boolean {
        val isSerialization = generateSequence(t) { it.cause }.any {
            it is kotlinx.serialization.SerializationException ||
                    it.javaClass.name.contains("JsonConvertException")
        }
        return isSerialization &&
                t.stackTrace.any { it.className.startsWith("io.gitlab.mitsiosm.oseth") }
    }
}