package org.irena.xposedmodule

import android.util.Log

var logPrefix: String = ""
const val LOG_TAG = "XposedModule"

fun logD(msg: String, t: Throwable? = null) {
    //if (BuildConfig.DEBUG) {
        Log.d(LOG_TAG, "$logPrefix$msg", t)
    //}
}

fun logE(msg: String, t: Throwable? = null) {
    Log.e(LOG_TAG, "$logPrefix$msg", t)
}

fun logI(msg: String, t: Throwable? = null) {
    Log.i(LOG_TAG, "$logPrefix$msg", t)
}

fun logW(msg: String, t: Throwable? = null) {
    Log.w(LOG_TAG, "$logPrefix$msg", t)
}
