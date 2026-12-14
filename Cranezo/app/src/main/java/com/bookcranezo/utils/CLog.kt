package com.bookcranezo.utils

import android.util.Log
import com.bookcranezo.BuildConfig

object CLog {
   // release builds log nothing: messages include server addresses and responses
   private val isLoggingAvailable = BuildConfig.DEBUG
   @JvmStatic fun d(TAG: String, msg: String) {
       if (isLoggingAvailable) {
           Log.d(TAG, msg)
       }
   }
   @JvmStatic fun e(TAG: String, msg: String) {
       if (isLoggingAvailable) {
           Log.e(TAG, msg)
       }
   }
   @JvmStatic fun i(TAG: String, msg: String) {
       if (isLoggingAvailable) {
           Log.i(TAG, msg)
       }
   }
   @JvmStatic fun w(TAG: String, msg: String) {
       if (isLoggingAvailable) {
           Log.w(TAG, msg)
       }
   }
}
