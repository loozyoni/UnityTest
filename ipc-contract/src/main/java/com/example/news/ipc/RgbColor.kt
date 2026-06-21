package com.example.news.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Placeholder color shipped alongside an [Article], used by the UI app to
 * paint a tile while the article image is loading.
 *
 * Channels are validated to the canonical 8-bit RGB range at construction so
 * that the backend never emits malformed colors across the binder boundary.
 *
 * The wire format prefixes a version int so future readers can detect (and
 * reject) unknown payloads instead of silently mis-parsing them.
 */
data class RgbColor(
    val red: Int,
    val green: Int,
    val blue: Int,
) : Parcelable {

    init {
        require(red in CHANNEL_RANGE) { "red must be in $CHANNEL_RANGE (got $red)" }
        require(green in CHANNEL_RANGE) { "green must be in $CHANNEL_RANGE (got $green)" }
        require(blue in CHANNEL_RANGE) { "blue must be in $CHANNEL_RANGE (got $blue)" }
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(WIRE_VERSION)
        dest.writeInt(red)
        dest.writeInt(green)
        dest.writeInt(blue)
    }

    companion object {
        private const val WIRE_VERSION = 1
        private val CHANNEL_RANGE = 0..255

        @JvmField
        val CREATOR: Parcelable.Creator<RgbColor> = object : Parcelable.Creator<RgbColor> {
            override fun createFromParcel(source: Parcel): RgbColor {
                val version = source.readInt()
                check(version == WIRE_VERSION) {
                    "Unsupported RgbColor wire version: $version (expected $WIRE_VERSION)"
                }
                val r = source.readInt()
                val g = source.readInt()
                val b = source.readInt()
                return RgbColor(r, g, b)
            }

            override fun newArray(size: Int): Array<RgbColor?> = arrayOfNulls(size)
        }
    }
}
