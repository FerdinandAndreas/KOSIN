package com.kosin.app.core.util

import android.util.Log
import com.kosin.app.BuildConfig

/**
 * Pembungkus logging terpusat yang hanya aktif pada build DEBUG (SEC-10).
 * Pada build release, `BuildConfig.DEBUG` bernilai false dan R8 menghapus panggilan log.
 */
object AppLogger {
    fun d(tag: String, msg: String): Int = if (BuildConfig.DEBUG) Log.d(tag, msg) else 0
    fun i(tag: String, msg: String): Int = if (BuildConfig.DEBUG) Log.i(tag, msg) else 0
    fun w(tag: String, msg: String): Int = if (BuildConfig.DEBUG) Log.w(tag, msg) else 0
    fun w(tag: String, msg: String, tr: Throwable?): Int = if (BuildConfig.DEBUG) Log.w(tag, msg, tr) else 0
    fun e(tag: String, msg: String): Int = if (BuildConfig.DEBUG) Log.e(tag, msg) else 0
    fun e(tag: String, msg: String, tr: Throwable?): Int = if (BuildConfig.DEBUG) Log.e(tag, msg, tr) else 0
}
