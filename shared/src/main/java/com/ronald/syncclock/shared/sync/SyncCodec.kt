package com.ronald.syncclock.shared.sync

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** JSON encoding for everything sent over the Data Layer. */
object SyncCodec {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    inline fun <reified T> encode(value: T): ByteArray =
        json.encodeToString(value).encodeToByteArray()

    inline fun <reified T> decode(bytes: ByteArray): T =
        json.decodeFromString(bytes.decodeToString())
}
