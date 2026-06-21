package com.example.news.backend.data

import com.example.news.ipc.Article
import com.example.news.ipc.RgbColor
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.InputStream

/**
 * Deserializes the bundled `articles.json` payload into a list of
 * [Article]s.
 *
 * Implementation notes:
 *  - We use the platform `org.json` API rather than a third-party library:
 *    the brief forbids network libraries, the dataset is small and local,
 *    and `org.json` is on every Android release we target (minSdk 24).
 *  - Unknown JSON keys are ignored (forward-compat); missing required keys
 *    or wrong types raise [ArticleParseException] with a path that points
 *    at the offending element so the failure is debuggable.
 *  - The parser is stateless and pure; one allocation of the resulting
 *    `List<Article>` per call, no shared mutable state.
 */
internal object ArticleJsonParser {

    private const val ROOT_KEY_ARTICLES = "articles"

    private const val FIELD_TITLE = "title"
    private const val FIELD_DESCRIPTION = "description"
    private const val FIELD_IMAGE_URL = "image_url"
    private const val FIELD_RATING = "rating"
    private const val FIELD_PLACEHOLDER_COLOR = "placeholderColor"
    private const val FIELD_RED = "red"
    private const val FIELD_GREEN = "green"
    private const val FIELD_BLUE = "blue"

    /**
     * Parses the entire JSON document from [input]. Caller owns the stream
     * and must close it; this function does not.
     */
    @Throws(ArticleParseException::class)
    fun parse(input: InputStream): List<Article> {
        val root = try {
            val text = input.bufferedReader(Charsets.UTF_8).readText()
            JSONTokener(text).nextValue() as? JSONObject
                ?: throw ArticleParseException("Top-level JSON value must be an object")
        } catch (e: JSONException) {
            throw ArticleParseException("Malformed JSON document", e)
        }

        val array = root.optJSONArray(ROOT_KEY_ARTICLES)
            ?: throw ArticleParseException("Missing required '$ROOT_KEY_ARTICLES' array at root")

        val out = ArrayList<Article>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
                ?: throw ArticleParseException("articles[$i] is not a JSON object")
            out += parseArticle(obj, i)
        }
        return out
    }

    private fun parseArticle(obj: JSONObject, index: Int): Article {
        val title = obj.requireString(FIELD_TITLE, "articles[$index]")
        val description = obj.requireString(FIELD_DESCRIPTION, "articles[$index]")
        val imageUrl = obj.requireString(FIELD_IMAGE_URL, "articles[$index]")
        val rating = obj.requireInt(FIELD_RATING, "articles[$index]")

        val colorObj = obj.optJSONObject(FIELD_PLACEHOLDER_COLOR)
            ?: throw ArticleParseException(
                "Missing required '$FIELD_PLACEHOLDER_COLOR' object at articles[$index]"
            )
        val color = parseColor(colorObj, "articles[$index].$FIELD_PLACEHOLDER_COLOR")

        return try {
            Article(
                title = title,
                description = description,
                imageUrl = imageUrl,
                rating = rating,
                placeholderColor = color,
            )
        } catch (e: IllegalArgumentException) {
            throw ArticleParseException("Invalid article at articles[$index]: ${e.message}", e)
        }
    }

    private fun parseColor(obj: JSONObject, path: String): RgbColor {
        val r = obj.requireInt(FIELD_RED, path)
        val g = obj.requireInt(FIELD_GREEN, path)
        val b = obj.requireInt(FIELD_BLUE, path)
        return try {
            RgbColor(r, g, b)
        } catch (e: IllegalArgumentException) {
            throw ArticleParseException("Invalid color at $path: ${e.message}", e)
        }
    }

    private fun JSONObject.requireString(key: String, path: String): String {
        if (!has(key) || isNull(key)) {
            throw ArticleParseException("Missing required '$key' at $path")
        }
        return try {
            getString(key)
        } catch (e: JSONException) {
            throw ArticleParseException("'$key' at $path must be a string", e)
        }
    }

    private fun JSONObject.requireInt(key: String, path: String): Int {
        if (!has(key) || isNull(key)) {
            throw ArticleParseException("Missing required '$key' at $path")
        }
        return try {
            getInt(key)
        } catch (e: JSONException) {
            throw ArticleParseException("'$key' at $path must be an int", e)
        }
    }
}

/**
 * Thrown when `articles.json` cannot be parsed into a valid list of
 * [Article]s. Always includes a path pointing at the offending element.
 */
class ArticleParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
