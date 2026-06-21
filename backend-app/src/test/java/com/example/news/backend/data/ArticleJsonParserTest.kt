package com.example.news.backend.data

import com.example.news.ipc.RgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArticleJsonParserTest {

    @Test
    fun parsesHappyPathDocument() {
        val json = """
            {
              "articles": [
                {
                  "title": "T",
                  "description": "D",
                  "image_url": "https://example.com/x",
                  "rating": 4,
                  "placeholderColor": { "red": 1, "green": 2, "blue": 3 }
                }
              ]
            }
        """.trimIndent()

        val articles = ArticleJsonParser.parse(json.byteInputStream())

        assertEquals(1, articles.size)
        val a = articles[0]
        assertEquals("T", a.title)
        assertEquals("D", a.description)
        assertEquals("https://example.com/x", a.imageUrl)
        assertEquals(4, a.rating)
        assertEquals(RgbColor(1, 2, 3), a.placeholderColor)
    }

    @Test
    fun ignoresUnknownKeys_forwardCompat() {
        val json = """
            {
              "articles": [
                {
                  "title": "T",
                  "description": "D",
                  "image_url": "u",
                  "rating": 1,
                  "placeholderColor": { "red": 1, "green": 2, "blue": 3, "alpha": 99 },
                  "newField": 42
                }
              ],
              "version": "v999"
            }
        """.trimIndent()

        val articles = ArticleJsonParser.parse(json.byteInputStream())
        assertEquals(1, articles.size)
    }

    @Test
    fun throwsWhenArticlesArrayIsMissing() {
        assertThrows(ArticleParseException::class.java) {
            ArticleJsonParser.parse("""{"foo": []}""".byteInputStream())
        }
    }

    @Test
    fun throwsWhenRequiredFieldIsMissing() {
        val json = """
            {"articles":[{"title":"x","description":"y","image_url":"u","rating":1}]}
        """.trimIndent()
        val ex = assertThrows(ArticleParseException::class.java) {
            ArticleJsonParser.parse(json.byteInputStream())
        }
        assertTrue(
            "expected message to mention placeholderColor, was: ${ex.message}",
            ex.message?.contains("placeholderColor") == true,
        )
    }

    @Test
    fun throwsWhenRatingIsNotAnInt() {
        val json = """
            {"articles":[{
              "title":"x","description":"y","image_url":"u",
              "rating":"abc",
              "placeholderColor":{"red":1,"green":2,"blue":3}
            }]}
        """.trimIndent()
        assertThrows(ArticleParseException::class.java) {
            ArticleJsonParser.parse(json.byteInputStream())
        }
    }

    @Test
    fun throwsWhenColorChannelIsOutOfRange() {
        val json = """
            {"articles":[{
              "title":"x","description":"y","image_url":"u","rating":1,
              "placeholderColor":{"red":999,"green":2,"blue":3}
            }]}
        """.trimIndent()
        assertThrows(ArticleParseException::class.java) {
            ArticleJsonParser.parse(json.byteInputStream())
        }
    }

    @Test
    fun throwsWhenTopLevelIsNotJsonObject() {
        assertThrows(ArticleParseException::class.java) {
            ArticleJsonParser.parse("[]".byteInputStream())
        }
    }

    @Test
    fun parsesEmptyArticlesArray() {
        val articles = ArticleJsonParser.parse("""{"articles":[]}""".byteInputStream())
        assertTrue(articles.isEmpty())
    }
}
