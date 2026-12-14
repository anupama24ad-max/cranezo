package com.bookcranezo.utils

import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Crash reports (Firebase console > Crashlytics). Crashes are sent automatically; this adds who and where.
 * Never pass names, phone numbers, tokens or server responses here.
 */
object CrashReporter {
    /** The account id and role, so a user's crash can be found */
    fun setUser(userId: String, role: String) {
        FirebaseCrashlytics.getInstance().apply {
            setUserId(userId)
            setCustomKey("role", role)
        }
    }

    /** A step that led to a crash, e.g. the screen that was opened */
    fun log(message: String) {
        FirebaseCrashlytics.getInstance().log(message)
    }

    /** A handled error that should still be visible in Crashlytics */
    fun record(error: Throwable) {
        FirebaseCrashlytics.getInstance().recordException(error)
    }
}
