package com.example.news.ipc

import android.os.Parcel
import android.os.Parcelable

/**
 * Successful result of [com.example.news.ipc.IArticleService.getArticles].
 *
 * - [articles]   the filtered list, in the order the backend chose (currently
 *                source order; never assume stability across requests).
 * - [totalCount] the number of articles in the backend's dataset *before*
 *                any filter was applied. Useful for the UI to render
 *                "showing X of Y" without a second request.
 */
data class ArticlesResponse(
    val articles: List<Article>,
    val totalCount: Int,
) : Parcelable {

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(WIRE_VERSION)
        dest.writeInt(totalCount)
        dest.writeTypedList(articles)
    }

    companion object {
        private const val WIRE_VERSION = 1

        @JvmField
        val CREATOR: Parcelable.Creator<ArticlesResponse> = object : Parcelable.Creator<ArticlesResponse> {
            override fun createFromParcel(source: Parcel): ArticlesResponse {
                val version = source.readInt()
                check(version == WIRE_VERSION) {
                    "Unsupported ArticlesResponse wire version: $version (expected $WIRE_VERSION)"
                }
                val totalCount = source.readInt()
                val articles = source.createTypedArrayList(Article.CREATOR) ?: emptyList()
                return ArticlesResponse(articles, totalCount)
            }

            override fun newArray(size: Int): Array<ArticlesResponse?> = arrayOfNulls(size)
        }
    }
}
