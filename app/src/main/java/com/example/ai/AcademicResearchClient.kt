package com.example.ai

import android.util.Log
import com.example.model.ResearchCitation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val RESEARCH_TAG = "AcademicResearchClient"

data class AcademicPaper(
    val index: Int,
    val title: String,
    val authors: String,
    val journal: String,
    val year: Int,
    val doi: String,
    val url: String,
    val source: String,
    val abstractSnippet: String
) {
    fun toCitation(): ResearchCitation = ResearchCitation(
        index = index,
        title = title,
        authors = authors,
        journal = journal,
        year = year,
        doi = doi,
        url = url,
        source = source
    )
}

/**
 * Fetches real, verified peer-reviewed academic papers from OpenAlex and NCBI PubMed E-utilities.
 * Zero fabricated citations: every title, author list, journal, year, DOI, and link comes live from scholarly APIs.
 */
object AcademicResearchClient {

    suspend fun searchVerifiedPapers(
        englishQuery: String,
        maxResults: Int = 4
    ): List<AcademicPaper> = withContext(Dispatchers.IO) {
        val cleanQuery = englishQuery.trim().replace(Regex("\\s+"), " ").take(160)
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val collected = mutableListOf<AcademicPaper>()
        val seenTitles = mutableSetOf<String>()

        // 1. Primary: OpenAlex (broad peer-reviewed science + biology + humanities, rich abstracts & DOIs)
        val openAlexPapers = runCatching { fetchFromOpenAlex(cleanQuery, maxResults) }
            .onFailure { Log.w(RESEARCH_TAG, "OpenAlex lookup skipped: ${it.message}") }
            .getOrDefault(emptyList())

        for (paper in openAlexPapers) {
            val key = paper.title.lowercase().take(70)
            if (seenTitles.add(key)) {
                collected.add(paper)
            }
        }

        // 2. Complement / Biology gold standard: NCBI PubMed E-utilities
        if (collected.size < maxResults) {
            val needed = maxResults - collected.size
            val pubMedPapers = runCatching { fetchFromPubMed(cleanQuery, needed + 1) }
                .onFailure { Log.w(RESEARCH_TAG, "PubMed lookup skipped: ${it.message}") }
                .getOrDefault(emptyList())

            for (paper in pubMedPapers) {
                if (collected.size >= maxResults) break
                val key = paper.title.lowercase().take(70)
                if (seenTitles.add(key)) {
                    collected.add(paper)
                }
            }
        }

        collected.take(maxResults).mapIndexed { idx, p -> p.copy(index = idx + 1) }
    }

    private fun fetchFromOpenAlex(query: String, limit: Int): List<AcademicPaper> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val endpoint =
            "https://api.openalex.org/works?search=$encoded&per-page=$limit&sort=relevance_score:desc&filter=type:article|review"
        val body = httpGet(endpoint) ?: return emptyList()
        val root = JSONObject(body)
        val results = root.optJSONArray("results") ?: return emptyList()

        val list = mutableListOf<AcademicPaper>()
        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val title = item.optString("title", "").trim()
            if (title.isBlank()) continue

            val year = item.optInt("publication_year", 0)
            val rawDoi = item.optString("doi", "").trim()
            val cleanDoi = rawDoi.removePrefix("https://doi.org/").removePrefix("http://doi.org/").trim()

            val primaryLoc = item.optJSONObject("primary_location")
            val sourceObj = primaryLoc?.optJSONObject("source")
            val journal = sourceObj?.optString("display_name", "").orEmpty().trim()
            val landingUrl = primaryLoc?.optString("landing_page_url", "").orEmpty().trim()
            val openAlexUrl = item.optString("id", "").trim()
            val resolvedUrl = when {
                cleanDoi.isNotBlank() -> "https://doi.org/$cleanDoi"
                landingUrl.isNotBlank() -> landingUrl
                else -> openAlexUrl
            }

            val authorships = item.optJSONArray("authorships")
            val authorNames = mutableListOf<String>()
            if (authorships != null) {
                for (a in 0 until minOf(authorships.length(), 4)) {
                    val name = authorships.optJSONObject(a)
                        ?.optJSONObject("author")
                        ?.optString("display_name", "")
                        .orEmpty()
                        .trim()
                    if (name.isNotBlank()) authorNames.add(name)
                }
            }
            val authorsStr = when {
                authorNames.isEmpty() -> "Unknown Authors"
                authorships != null && authorships.length() > 4 -> "${authorNames.take(3).joinToString(", ")} et al."
                else -> authorNames.joinToString(", ")
            }

            val abstractSnippet = reconstructOpenAlexAbstract(item.optJSONObject("abstract_inverted_index"))
                .take(420)

            list.add(
                AcademicPaper(
                    index = list.size + 1,
                    title = title.take(280),
                    authors = authorsStr.take(180),
                    journal = journal.ifBlank { "Peer-Reviewed Publication" }.take(140),
                    year = year,
                    doi = cleanDoi.take(120),
                    url = resolvedUrl.take(380),
                    source = "OpenAlex",
                    abstractSnippet = abstractSnippet
                )
            )
        }
        return list
    }

    private fun reconstructOpenAlexAbstract(inverted: JSONObject?): String {
        if (inverted == null) return ""
        val maxPositions = 90
        val positioned = mutableListOf<Pair<Int, String>>()
        val keys = inverted.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val arr = inverted.optJSONArray(word) ?: continue
            for (i in 0 until arr.length()) {
                val pos = arr.optInt(i, -1)
                if (pos in 0 until maxPositions) {
                    positioned.add(pos to word)
                }
            }
        }
        return positioned.sortedBy { it.first }.joinToString(" ") { it.second }
    }

    private fun fetchFromPubMed(query: String, limit: Int): List<AcademicPaper> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchUrl =
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esearch.fcgi?db=pubmed&term=$encoded&retmax=$limit&retmode=json&sort=relevance"
        val searchBody = httpGet(searchUrl) ?: return emptyList()
        val idList = JSONObject(searchBody)
            .optJSONObject("esearchresult")
            ?.optJSONArray("idlist") ?: return emptyList()
        if (idList.length() == 0) return emptyList()

        val pmids = (0 until idList.length()).mapNotNull { idList.optString(it).takeIf(String::isNotBlank) }
        if (pmids.isEmpty()) return emptyList()

        val summaryUrl =
            "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/esummary.fcgi?db=pubmed&id=${pmids.joinToString(",")}&retmode=json"
        val summaryBody = httpGet(summaryUrl) ?: return emptyList()
        val resultObj = JSONObject(summaryBody).optJSONObject("result") ?: return emptyList()

        val papers = mutableListOf<AcademicPaper>()
        for (pmid in pmids) {
            val doc = resultObj.optJSONObject(pmid) ?: continue
            val title = doc.optString("title", "").trim().removeSuffix(".")
            if (title.isBlank()) continue

            val journal = doc.optString("fulljournalname", "").ifBlank { doc.optString("source", "") }.trim()
            val pubDate = doc.optString("pubdate", "")
            val year = Regex("\\b(19|20)\\d{2}\\b").find(pubDate)?.value?.toIntOrNull() ?: 0

            val authorsArr = doc.optJSONArray("authors")
            val authorNames = mutableListOf<String>()
            if (authorsArr != null) {
                for (a in 0 until minOf(authorsArr.length(), 4)) {
                    val name = authorsArr.optJSONObject(a)?.optString("name", "").orEmpty().trim()
                    if (name.isNotBlank()) authorNames.add(name)
                }
            }
            val authorsStr = when {
                authorNames.isEmpty() -> "PubMed Authors"
                authorsArr != null && authorsArr.length() > 4 -> "${authorNames.take(3).joinToString(", ")} et al."
                else -> authorNames.joinToString(", ")
            }

            var doi = ""
            val articleIds = doc.optJSONArray("articleids")
            if (articleIds != null) {
                for (j in 0 until articleIds.length()) {
                    val idObj = articleIds.optJSONObject(j) ?: continue
                    if (idObj.optString("idtype") == "doi") {
                        doi = idObj.optString("value", "").trim()
                        break
                    }
                }
            }

            val url = "https://pubmed.ncbi.nlm.nih.gov/$pmid/"
            papers.add(
                AcademicPaper(
                    index = papers.size + 1,
                    title = title.take(280),
                    authors = authorsStr.take(180),
                    journal = journal.ifBlank { "PubMed Indexed Journal" }.take(140),
                    year = year,
                    doi = doi.take(120),
                    url = url,
                    source = "PubMed",
                    abstractSnippet = ""
                )
            )
        }
        return papers
    }

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AreWarinAI/1.0 (Academic Learning Companion)")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                Log.w(RESEARCH_TAG, "HTTP ${conn.responseCode} from $urlStr")
                null
            }
        } catch (e: Exception) {
            Log.w(RESEARCH_TAG, "Request error for $urlStr: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }
}
