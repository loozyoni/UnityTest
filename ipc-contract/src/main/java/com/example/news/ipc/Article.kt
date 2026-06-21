package com.example.news.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Wire model for a single news article shipped from the backend app to a
 * caller. Mirrors the JSON shape documented in the exercise brief.
 *
 * `title`, `description`, and `imageUrl` are caller-untrusted strings on the
 * UI side and must be rendered with appropriate escaping; this Parcelable
 * makes no claims about their HTML safety.
 */
data class Article(
    val title: String,
    val description: String,
    val imageUrl: String,
    val rating: Int,
    val placeholderColor: RgbColor,
) : Parcelable {

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(WIRE_VERSION)
        dest.writeString(title)
        dest.writeString(description)
        dest.writeString(imageUrl)
        dest.writeInt(rating)
        placeholderColor.writeToParcel(dest, flags)
    }

    companion object {
        private const val WIRE_VERSION = 1

        @JvmField
        val CREATOR: Parcelable.Creator<Article> = object : Parcelable.Creator<Article> {
            override fun createFromParcel(source: Parcel): Article {
                val version = source.readInt()
                check(version == WIRE_VERSION) {
                    "Unsupported Article wire version: $version (expected $WIRE_VERSION)"
                }
                val title = source.readString().orEmpty()
                val description = source.readString().orEmpty()
                val imageUrl = source.readString().orEmpty()
                val rating = source.readInt()
                val color = RgbColor.CREATOR.createFromParcel(source)
                return Article(title, description, imageUrl, rating, color)
            }

            override fun newArray(size: Int): Array<Article?> = arrayOfNulls(size)
        }
    }
}
