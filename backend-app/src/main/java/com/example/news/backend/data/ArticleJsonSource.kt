package com.example.news.backend.data

import android.content.Context
import java.io.InputStream

/**
 * Indirection between the [ArticleRepository] and "where the JSON lives". The
 * production binding is [AssetArticleJsonSource]; tests can supply a lambda
 * over a `ByteArrayInputStream` to avoid pulling in `AssetManager`.
 *
 * Each call to [openStream] must return a fresh, independently-positioned
 * stream that the caller is responsible for closing.
 */
fun interface ArticleJsonSource {
    fun openStream(): InputStream
}

/**
 * Reads the bundled `articles.json` asset from the backend APK.
 *
 * Holds an application [Context] and the asset name only; deliberately does
 * not pre-open the stream so the file descriptor lifecycle stays with the
 * caller (the repository), which `use {}`-closes it.
 */
class AssetArticleJsonSource(
    context: Context,
    private val assetName: String = DEFAULT_ASSET_NAME,
) : ArticleJsonSource {

    private val appContext: Context = context.applicationContext

    override fun openStream(): InputStream = appContext.assets.open(assetName)

    companion object {
        const val DEFAULT_ASSET_NAME: String = "articles.json"
    }
}
