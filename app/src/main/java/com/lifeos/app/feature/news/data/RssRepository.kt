package com.lifeos.app.feature.news.data

import com.lifeos.app.core.data.SecurePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RssRepository @Inject constructor(
    private val newsDao: NewsDao,
    private val okHttpClient: OkHttpClient,
    private val prefs: SecurePreferences
) {
    suspend fun refreshNews(language: String) = withContext(Dispatchers.IO) {
        val url = if (language == "fa") prefs.newsRssFa else prefs.newsRssTr
        try {
            val request = Request.Builder().url(url).build()
            val body = okHttpClient.newCall(request).execute().use { it.body?.string() ?: return@withContext }
            val items = parseRss(body, language)
            if (items.isNotEmpty()) {
                newsDao.insertAll(items)
                val cutoff = System.currentTimeMillis() - 3 * 24 * 60 * 60 * 1000L // 3 days
                newsDao.deleteOld(language, cutoff)
            }
        } catch (_: Exception) {
            // Network error — cached data remains available
        }
    }

    private fun parseRss(xml: String, language: String): List<NewsEntity> {
        return try {
            val doc = Jsoup.parse(xml, "", org.jsoup.parser.Parser.xmlParser())
            doc.select("item").map { item ->
                NewsEntity(
                    link = item.selectFirst("link")?.text()
                        ?: item.selectFirst("guid")?.text()
                        ?: item.hashCode().toString(),
                    title = item.selectFirst("title")?.text() ?: "",
                    description = item.selectFirst("description")?.text(),
                    pubDate = item.selectFirst("pubDate")?.text(),
                    language = language
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getNewsFeed(language: String) = newsDao.getByLanguage(language)
}
