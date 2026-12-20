package com.ronald.syncclock.shared.alarm

import android.content.Context
import android.net.Uri
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.ronald.syncclock.shared.R

/**
 * Alarm sounds: the device's own alarm sound, or one of the bundled frog
 * recordings (edited from Pixabay; see tools/sounds/CREDITS.md).
 */
object AlarmSounds {
    const val SYSTEM = "system"

    /** New alarms start with this one. */
    const val DEFAULT_FOR_NEW = "frog_croak"

    data class Sound(val id: String, @StringRes val name: Int, @RawRes val raw: Int?)

    val all = listOf(
        Sound(SYSTEM, R.string.sound_system, null),
        Sound("frog_croak", R.string.sound_frog_croak, R.raw.frog_croak),
        Sound("frog_ribbit", R.string.sound_frog_ribbit, R.raw.frog_ribbit),
        Sound("frog_loud", R.string.sound_frog_loud, R.raw.frog_loud),
        Sound("frog_river", R.string.sound_frog_river, R.raw.frog_river),
        Sound("frog_paddy", R.string.sound_frog_paddy, R.raw.frog_paddy),
        Sound("frog_forest", R.string.sound_frog_forest, R.raw.frog_forest),
    )

    /** Unknown ids fall back sensibly: earlier frog sounds map to the default frog. */
    fun find(id: String): Sound = all.firstOrNull { it.id == id }
        ?: if (id.startsWith("frog_")) all.first { it.id == DEFAULT_FOR_NEW } else all.first()

    /** The bundled sound's URI, or null for the device's alarm sound. */
    fun uri(context: Context, id: String): Uri? =
        find(id).raw?.let { "android.resource://${context.packageName}/$it".toUri() }
}
