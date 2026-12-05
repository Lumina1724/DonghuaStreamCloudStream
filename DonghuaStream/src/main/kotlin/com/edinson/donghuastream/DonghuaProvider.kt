package com.edinson.donghuastream

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URI
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.CancellationException

class DonghuaProvider : MainAPI() {
    override var mainUrl = "https://donghuastream.org"
    override var name = "DonghuaStream"
    override var lang = "en"
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.Anime)
    override val mainPage = mainPageOf(
        "$mainUrl/anime/" to "Todo el catálogo",
        "$mainUrl/genres/action/" to "Acción",
        "$mainUrl/genres/adventure/" to "Aventura",
        "$mainUrl/genres/fantasy/" to "Fantasía",
        "$mainUrl/genres/drama/" to "Drama"
    )

    private fun safeUrl(raw: String, base: String): String? = try {
        if (raw.isBlank()) null else URI(base).resolve(raw.trim()).takeIf {
            it.scheme in setOf("https", "http") && !it.host.isNullOrBlank() && it.userInfo == null
        }?.toString()
    } catch (_: Exception) { null }
    private fun onSite(url: String) = try { URI(url).host.equals(URI(mainUrl).host, true) } catch (_: Exception) { false }
    private suspend fun page(url: String): Document {
        val r = app.get(url, timeout = 20)
        if (r.code !in 200..299) throw ErrorLoadingException("DonghuaStream: HTTP ${r.code}")
        return Jsoup.parse(r.text, url)
    }
    private fun cards(doc: Document): List<SearchResponse> = doc.select("article.bs a.tip[href*=/anime/]").mapNotNull { a ->
        val url = safeUrl(a.attr("href"), doc.baseUri()) ?: return@mapNotNull null
        val title = a.attr("title").ifBlank { null }
            ?: a.attr("title").ifBlank { a.text().trim() }.ifBlank { null } ?: return@mapNotNull null
        newMovieSearchResponse(title, url, TvType.Anime) {
            val image: Element? = a.selectFirst("img")
            posterUrl = image?.let { safeUrl(it.attr("data-src").ifBlank { it.attr("src") }, doc.baseUri()) }
        }
    }.distinctBy { it.url }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val url = if (page == 1) request.data else request.data + "?page=$page"
        val doc = page(url)
        return newHomePageResponse(listOf(HomePageList(request.name, cards(doc))), doc.select("a.r[href*=?page=]").any { it.text().contains("Next", true) })
    }
    override suspend fun search(query: String): List<SearchResponse> =
        cards(page("$mainUrl/?s=${URLEncoder.encode(query, "UTF-8")}"))

    override suspend fun load(url: String): LoadResponse {
        if (!onSite(url) || !url.contains("/anime/")) throw ErrorLoadingException("Página de serie inválida")
        val doc = page(url)
        val title = doc.selectFirst("h1.entry-title, h1")?.text() ?: throw ErrorLoadingException("Título no encontrado")
        val episodes = doc.select(".eplister a[href]").mapNotNull { a ->
            val episodeUrl = safeUrl(a.attr("href"), url) ?: return@mapNotNull null
            if (!onSite(episodeUrl)) return@mapNotNull null
            val number = a.selectFirst(".epl-num")?.text()?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            newEpisode(episodeUrl) {
                name = a.selectFirst(".epl-title")?.text() ?: "Episodio ${number ?: "?"}"
                episode = number
                season = Regex("season-(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull()
            }
        }.distinctBy { it.data }.sortedBy { it.episode }
        if (episodes.isEmpty()) throw ErrorLoadingException("No se encontraron episodios")
        return newTvSeriesLoadResponse(title, url, TvType.Anime, episodes) {
            posterUrl = doc.selectFirst("meta[property=og:image]")?.attr("content")
            plot = doc.selectFirst(".entry-content p, .synp p")?.text()
        }
    }
    override suspend fun loadLinks(data: String, isCasting: Boolean, subtitleCallback: (SubtitleFile) -> Unit, callback: (ExtractorLink) -> Unit): Boolean {
        if (!onSite(data)) return false
        val doc = page(data)
        val sources = mutableListOf<Pair<String, String>>()
        doc.select("#pembed iframe").forEach { frame ->
            safeUrl(frame.attr("data-litespeed-src").ifBlank { frame.attr("data-src") }.ifBlank { frame.attr("src") }, data)?.let { sources.add("Principal" to it) }
        }
        doc.select("select.mirror option[value]").forEach { option ->
            try {
                val html = String(Base64.getDecoder().decode(option.attr("value")), Charsets.UTF_8)
                val frame = Jsoup.parse(html).selectFirst("iframe")
                val url = frame?.attr("src")?.let { safeUrl(it, data) }
                if (url != null) sources.add(option.text().ifBlank { "Servidor" } to url)
            } catch (_: IllegalArgumentException) { /* Invalid option, continue. */ }
        }
        var count = 0
        for ((label, url) in sources.distinctBy { it.second }) {
            if (onSite(url)) continue
            try {
                val links = mutableListOf<ExtractorLink>()
                loadExtractor(url, data, subtitleCallback) { links.add(it) }
                for (link in links) {
                    if (link is DrmExtractorLink) continue
                    callback(newExtractorLink(link.source, "[$label] ${link.name}", link.url, link.type) {
                        referer = link.referer; quality = link.quality; headers = link.headers
                        audioTracks = link.audioTracks; extractorData = link.extractorData
                    })
                    count++
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* Other servers may still work. */ }
        }
        return count > 0
    }
}



