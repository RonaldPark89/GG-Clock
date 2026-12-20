package com.ronald.syncclock.shared.dnd

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.content.edit
import com.ronald.syncclock.shared.model.BedtimeState
import com.ronald.syncclock.shared.sync.DataLayer
import com.ronald.syncclock.shared.sync.SyncCodec
import com.ronald.syncclock.shared.sync.SyncPaths

/**
 * Two-way sync between the phone's Samsung sleep mode and the watch's bedtime mode.
 *
 * Phone (Samsung Modes & Routines, verified on v5.1):
 *  - Reads the running mode from Settings.Global "mode_enabled" / "mode_id";
 *    sleep mode is uuid 100.
 *  - Toggles sleep mode by launching the Routines app's home-screen shortcut
 *    activity with that uuid. Starting an activity from the background needs
 *    the "display over other apps" permission.
 *
 * Watch: reads and writes Settings.Global "bedtime_mode" (writing needs
 * WRITE_SECURE_SETTINGS, granted over adb).
 *
 * Each side remembers the last state it sent or applied, so a change made by
 * the other device is not echoed back.
 */
object BedtimeSync {
    private const val TAG = "SyncClock/Bedtime"
    private const val PREFS = "bedtime_sync"
    private const val KEY_LAST_KNOWN = "last_known"

    private const val GLOBAL_WATCH_BEDTIME = "bedtime_mode"
    private const val GLOBAL_SAMSUNG_MODE_ENABLED = "mode_enabled"
    private const val GLOBAL_SAMSUNG_MODE_ID = "mode_id"
    private const val SAMSUNG_SLEEP_MODE_UUID = 100L
    private val samsungShortcutActivity = ComponentName(
        "com.samsung.android.app.routines",
        "com.samsung.android.app.routines.ui.shortcut.ShortcutLaunchActivity",
    )

    /** Phone: changes when a Samsung mode starts or stops. */
    val samsungModeUri: Uri = Settings.Global.getUriFor(GLOBAL_SAMSUNG_MODE_ID)

    /** Watch: changes when bedtime mode turns on or off. */
    val watchBedtimeUri: Uri = Settings.Global.getUriFor(GLOBAL_WATCH_BEDTIME)

    fun isWatch(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

    /** This device's sleep/bedtime state; null if it can't be read here. */
    fun currentState(context: Context): Boolean? =
        if (isWatch(context)) isWatchBedtimeOn(context) else isPhoneSleepModeOn(context)

    /** Called when this device's sleep/bedtime state may have changed. */
    suspend fun onLocalChange(context: Context, force: Boolean = false) {
        val active = currentState(context) ?: return
        val prefs = prefs(context)
        val lastKnown = if (prefs.contains(KEY_LAST_KNOWN)) prefs.getBoolean(KEY_LAST_KNOWN, false) else null
        if (active == lastKnown && !force) return
        prefs.edit { putBoolean(KEY_LAST_KNOWN, active) }
        Log.i(TAG, "Local ${if (isWatch(context)) "bedtime" else "sleep"} mode ${if (active) "on" else "off"}; sending")
        DataLayer.sendToAll(
            context,
            SyncPaths.BEDTIME_CHANGED,
            SyncCodec.encode(BedtimeState(active = active, changedAt = System.currentTimeMillis())),
        )
    }

    /** The other device's sleep/bedtime state changed; follow it. */
    fun applyRemote(context: Context, state: BedtimeState) {
        val current = currentState(context) ?: return
        // Remember it first so the resulting local change isn't sent back.
        prefs(context).edit { putBoolean(KEY_LAST_KNOWN, state.active) }
        if (current == state.active) return
        if (isWatch(context)) setWatchBedtime(context, state.active) else togglePhoneSleepMode(context)
    }

    // ---- phone ----

    fun isPhoneSleepModeOn(context: Context): Boolean? = runCatching {
        val resolver = context.contentResolver
        Settings.Global.getInt(resolver, GLOBAL_SAMSUNG_MODE_ENABLED, 0) == 1 &&
            Settings.Global.getLong(resolver, GLOBAL_SAMSUNG_MODE_ID, 0L) == SAMSUNG_SLEEP_MODE_UUID
    }.onFailure { Log.w(TAG, "Cannot read Samsung mode state", it) }.getOrNull()

    /** Needed to start the Samsung activity while SyncClock is in the background. */
    fun canControlPhoneSleepMode(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** Starts or stops Samsung sleep mode (it's a toggle). */
    fun togglePhoneSleepMode(context: Context) {
        val intent = Intent()
            .setComponent(samsungShortcutActivity)
            .putExtra("EXTRA_KEY_ROUTINE_UUID", SAMSUNG_SLEEP_MODE_UUID)
            .putExtra("EXTRA_KEY_ROUTINE_NAME", "Sleep")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        runCatching { context.startActivity(intent) }
            .onSuccess { Log.i(TAG, "Toggled Samsung sleep mode") }
            .onFailure { Log.w(TAG, "Could not toggle Samsung sleep mode", it) }
    }

    // ---- watch ----

    fun canControlWatchBedtime(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isWatchBedtimeOn(context: Context): Boolean =
        runCatching { Settings.Global.getInt(context.contentResolver, GLOBAL_WATCH_BEDTIME, 0) == 1 }
            .getOrDefault(false)

    fun setWatchBedtime(context: Context, on: Boolean) {
        if (!canControlWatchBedtime(context)) {
            Log.w(TAG, "WRITE_SECURE_SETTINGS not granted; cannot set bedtime mode")
            return
        }
        runCatching { Settings.Global.putInt(context.contentResolver, GLOBAL_WATCH_BEDTIME, if (on) 1 else 0) }
            .onSuccess { Log.i(TAG, "Watch bedtime mode ${if (on) "on" else "off"}") }
            .onFailure { Log.w(TAG, "Setting bedtime mode failed", it) }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
