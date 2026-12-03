package com.screenscape

import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.ErrorLoadingException
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.addActors
import com.lagradost.cloudstream3.LoadResponse.Companion.addTMDbId
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.Score
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.SeasonData
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.addDate
import com.lagradost.cloudstream3.amap
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.network.WebViewResolver
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.newSubtitleFile
import com.lagradost.cloudstream3.newTvSeriesLoadResponse
import com.lagradost.cloudstream3.newTvSeriesSearchResponse
import com.lagradost.cloudstream3.toNewSearchResponseList
import com.lagradost.cloudstream3.utils.AppUtils.toJson
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.StringUtils.encodeUri
import com.lagradost.cloudstream3.utils.newExtractorLink
import java.util.concurrent.ConcurrentHashMap

class ScreenScapeProvider : MainAPI() {

    override var mainUrl = "https://web.screenscape.fun"
    override var name = "ScreenScape"
    override var lang = "en"
    override val hasMainPage = true
    override val hasQuickSearch = false
    override val usesWebView = true
    override val getMainPageTimeoutMs: Long = 45_000L

    override val supportedTypes = setOf(
        TvType.Movie,
        TvType.TvSeries,
        TvType.Anime,
        TvType.AnimeMovie,
        TvType.AsianDrama
    )

    private val tmdbImageBase = "https://image.tmdb.org/t/p"
    private val itemCache = ConcurrentHashMap<String, ScreenScapeItem>()

    private val defaultHeaders by lazy {
        mapOf(
            "Referer" to "$mainUrl/",
            "Origin" to mainUrl,
            "Accept" to "application/json, text/plain, */*"
        )
    }

    private val genreMap = mapOf(
        28 to "Action",
        12 to "Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        14 to "Fantasy",
        36 to "History",
        27 to "Horror",
        10402 to "Music",
        9648 to "Mystery",
        10749 to "Romance",
        878 to "Sci-Fi",
        10770 to "TV Movie",
        53 to "Thriller",
        10752 to "War",
        37 to "Western",
        10759 to "Action & Adventure",
        10765 to "Sci-Fi & Fantasy",
        10768 to "War & Politics"
    )

    override val mainPage = mainPageOf(
        // Core Spotlight & Feeds
        "api/movies/trending" to "Trending Movies",
        "api/tv/trending" to "Trending TV Series",
        "api/movies/now-playing" to "Now Playing",
        "api/movies/upcoming" to "Upcoming & New Releases",
        "api/movies/popular" to "Popular Movies",
        "api/tv/popular" to "Popular TV Series",
        "api/movies/top-rated" to "Top Rated Movies",
        "api/tv/top-rated" to "Top Rated TV Series",

        // Curated Collections & Universes
        "api/lists/1" to "Anime Series",
        "api/languages/discover?lang=ja&type=movie" to "Anime & Japanese Movies",
        "api/lists/3" to "Korean Drama & Movies",
        "api/lists/2" to "The Marvel Universe",
        "api/lists/4" to "The DC Universe",

        // Indian Regional Cinema & Web Series
        "api/languages/discover?lang=hi&type=movie" to "Hindi Movies",
        "api/languages/discover?lang=hi&type=tv" to "Hindi Web Series",
        "api/languages/discover?lang=ta&type=movie" to "Tamil Movies",
        "api/languages/discover?lang=te&type=movie" to "Telugu Movies",
        "api/languages/discover?lang=ml&type=movie" to "Malayalam Movies",
        "api/languages/discover?lang=kn&type=movie" to "Kannada Movies",
        "api/languages/discover?lang=bn&type=movie" to "Bengali Movies",
        "api/languages/discover?lang=mr&type=movie" to "Marathi Movies",
        "api/languages/discover?lang=pa&type=movie" to "Punjabi Movies",

        // Movie Genres
        "api/genres/discover?id=28&type=movie" to "Action Movies",
        "api/genres/discover?id=35&type=movie" to "Comedy Movies",
        "api/genres/discover?id=27&type=movie" to "Horror Movies",
        "api/genres/discover?id=878&type=movie" to "Sci-Fi Movies",
        "api/genres/discover?id=10749&type=movie" to "Romance Movies",
        "api/genres/discover?id=53&type=movie" to "Thriller Movies",
        "api/genres/discover?id=16&type=movie" to "Animation Movies",
        "api/genres/discover?id=80&type=movie" to "Crime Movies",
        "api/genres/discover?id=18&type=movie" to "Drama Movies",

        // TV Series Genres
        "api/genres/discover?id=10759&type=tv" to "Action & Adventure TV",
        "api/genres/discover?id=10765&type=tv" to "Sci-Fi & Fantasy TV",
        "api/genres/discover?id=18&type=tv" to "Drama TV Series",
        "api/genres/discover?id=35&type=tv" to "Comedy TV Series",
        "api/genres/discover?id=80&type=tv" to "Crime TV Series",
        "api/genres/discover?id=16&type=tv" to "Animation & Anime TV",

        // International Cinema & TV Languages
        "api/languages/discover?lang=en&type=movie" to "English Movies",
        "api/languages/discover?lang=en&type=tv" to "English TV Series",
        "api/languages/discover?lang=ko&type=movie" to "Korean Movies",
        "api/languages/discover?lang=ko&type=tv" to "Korean TV Series",
        "api/languages/discover?lang=ja&type=tv" to "Japanese TV Series",
        "api/languages/discover?lang=es&type=movie" to "Spanish Movies",
        "api/languages/discover?lang=es&type=tv" to "Spanish TV Series",
        "api/languages/discover?lang=fr&type=movie" to "French Movies",
        "api/languages/discover?lang=fr&type=tv" to "French TV Series",
        "api/languages/discover?lang=de&type=movie" to "German Movies",
        "api/languages/discover?lang=de&type=tv" to "German TV Series",
        "api/languages/discover?lang=it&type=movie" to "Italian Movies",
        "api/languages/discover?lang=it&type=tv" to "Italian TV Series",
        "api/languages/discover?lang=zh&type=movie" to "Chinese Movies",
        "api/languages/discover?lang=zh&type=tv" to "Chinese TV Series",
        "api/languages/discover?lang=pt&type=movie" to "Portuguese Movies",
        "api/languages/discover?lang=pt&type=tv" to "Portuguese TV Series",
        "api/languages/discover?lang=ru&type=movie" to "Russian Movies",
        "api/languages/discover?lang=ru&type=tv" to "Russian TV Series",
        "api/languages/discover?lang=tr&type=movie" to "Turkish Movies",
        "api/languages/discover?lang=tr&type=tv" to "Turkish TV Series",
        "api/languages/discover?lang=ar&type=movie" to "Arabic Movies",
        "api/languages/discover?lang=ar&type=tv" to "Arabic TV Series"
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val separator = if (request.data.contains("?")) "&" else "?"
        val url = "$mainUrl/${request.data}${separator}page=$page"

        val parsed = runCatching {
            val responseText = app.get(url, headers = defaultHeaders).text
            tryParseJson<ScreenScapeListResponse>(responseText)
        }.onFailure { logError(it) }.getOrNull()
            ?: return newHomePageResponse(request, emptyList(), false)

        val isTvEndpoint = request.data.contains("/tv/") ||
            request.data == "api/lists/1" ||
            request.data.contains("type=tv")

        val items = parsed.results.orEmpty().mapNotNull { item ->
            item.toSearchResponse(defaultIsTv = isTvEndpoint, endpointHint = request.data)
        }
        val hasNext = (parsed.page ?: page) < (parsed.totalPages ?: 1) && items.isNotEmpty()
        return newHomePageResponse(request, items, hasNext)
    }

    override suspend fun search(query: String, page: Int): SearchResponseList? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList<SearchResponse>().toNewSearchResponseList(false)

        val url = "$mainUrl/api/search?q=${trimmed.encodeUri()}&page=$page"
        val responseText = app.get(url, headers = defaultHeaders).text
        val parsed = tryParseJson<ScreenScapeListResponse>(responseText) ?: return null

        val items = parsed.results.orEmpty().mapNotNull { it.toSearchResponse() }
        val hasNext = (parsed.page ?: page) < (parsed.totalPages ?: 1) && items.isNotEmpty()
        return items.toNewSearchResponseList(hasNext)
    }

    override suspend fun load(url: String): LoadResponse? {
        val tvMatch = Regex("""/tv/(\d+)""").find(url)
        val movieMatch = Regex("""/movie/(\d+)""").find(url)

        return when {
            tvMatch != null -> {
                val tmdbId = tvMatch.groupValues[1].toIntOrNull()
                    ?: throw ErrorLoadingException("Invalid TV ID")
                loadTvSeries(tmdbId, url)
            }
            movieMatch != null -> {
                val tmdbId = movieMatch.groupValues[1].toIntOrNull()
                    ?: throw ErrorLoadingException("Invalid Movie ID")
                loadMovie(tmdbId, url)
            }
            else -> throw ErrorLoadingException("Unsupported ScreenScape URL: $url")
        }
    }

    private suspend fun loadMovie(tmdbId: Int, url: String): LoadResponse {
        val cached = itemCache["movie-$tmdbId"]
        var title = cached?.title ?: cached?.originalTitle
        var overview = cached?.overview
        var posterUrl = cached?.posterPath?.let { "$tmdbImageBase/w500$it" }
        val backdropUrl = cached?.backdropPath?.let { "$tmdbImageBase/w1280$it" }
        var year = parseYear(cached?.releaseDate)
        val score = cached?.voteAverage?.takeIf { it > 0.0 }?.let { Score.from10(it) }
        val genres = cached?.genreIds.orEmpty().mapNotNull { genreMap[it] }

        // Fallback to public SSR HTML metadata if opened directly from bookmarks/history
        if (title.isNullOrBlank() || posterUrl.isNullOrBlank()) {
            runCatching {
                val doc = app.get("$mainUrl/movie/$tmdbId", headers = mapOf("Referer" to "$mainUrl/")).document
                val ogTitle = doc.selectFirst("meta[property=og:title]")?.attr("content")
                    ?: doc.selectFirst("title")?.text()?.substringBefore("|")?.trim()
                if (!ogTitle.isNullOrBlank()) {
                    val yearInTitle = Regex("""\((\d{4})\)\s*$""").find(ogTitle)?.groupValues?.get(1)?.toIntOrNull()
                    if (year == null && yearInTitle != null) year = yearInTitle
                    if (title.isNullOrBlank()) {
                        title = ogTitle.replace(Regex("""\s*\(\d{4}\)\s*$"""), "").trim()
                    }
                }
                if (overview.isNullOrBlank()) {
                    overview = doc.selectFirst("meta[property=og:description], meta[name=description]")
                        ?.attr("content")
                }
                if (posterUrl.isNullOrBlank()) {
                    posterUrl = doc.selectFirst("meta[property=og:image]")?.attr("content")
                }
            }.onFailure { logError(it) }
        }

        val resolvedTitle = title?.takeIf { it.isNotBlank() } ?: "Movie #$tmdbId"
        val isAnime = cached?.originalLanguage == "ja" && (cached.genreIds?.contains(16) == true)
        val tvType = if (isAnime) TvType.AnimeMovie else TvType.Movie
        val payload = ScreenScapeMediaPayload(tmdbId = tmdbId, type = "movie").toJson()

        return newMovieLoadResponse(
            name = resolvedTitle,
            url = url,
            type = tvType,
            dataUrl = payload
        ) {
            this.posterUrl = posterUrl
            this.backgroundPosterUrl = backdropUrl ?: posterUrl
            this.year = year
            this.plot = overview
            this.score = score
            if (genres.isNotEmpty()) this.tags = genres
            addTMDbId(tmdbId.toString())
        }
    }

    private suspend fun loadTvSeries(tmdbId: Int, url: String): LoadResponse {
        val detailText = app.get("$mainUrl/api/tv/$tmdbId", headers = defaultHeaders).text
        val detail = tryParseJson<ScreenScapeTvDetail>(detailText)
        val cached = itemCache["tv-$tmdbId"]

        val title = detail?.name?.takeIf { it.isNotBlank() }
            ?: cached?.name
            ?: cached?.originalName
            ?: "TV Series #$tmdbId"

        val seasons = detail?.seasons.orEmpty()
            .filter { (it.seasonNumber ?: 0) > 0 }
            .sortedBy { it.seasonNumber }

        val seasonNumbers = if (seasons.isNotEmpty()) {
            seasons.mapNotNull { it.seasonNumber }
        } else {
            listOf(1)
        }

        val episodes = seasonNumbers.amap { seasonNum ->
            val seasonDetail = runCatching {
                val sText = app.get("$mainUrl/api/tv/$tmdbId/season/$seasonNum", headers = defaultHeaders).text
                tryParseJson<ScreenScapeSeasonDetail>(sText)
            }.getOrNull()

            seasonDetail?.episodes.orEmpty().mapNotNull { ep ->
                val epNum = ep.episodeNumber ?: return@mapNotNull null
                val epSeason = ep.seasonNumber ?: seasonNum
                val payload = ScreenScapeMediaPayload(
                    tmdbId = tmdbId,
                    type = "tv",
                    season = epSeason,
                    episode = epNum
                ).toJson()

                newEpisode(payload) {
                    this.name = ep.name
                    this.season = epSeason
                    this.episode = epNum
                    this.description = ep.overview
                    this.posterUrl = ep.stillPath?.let { "$tmdbImageBase/w780$it" }
                    this.runTime = ep.runtime
                    this.score = ep.voteAverage?.takeIf { it > 0.0 }?.let { Score.from10(it) }
                    this.addDate(ep.airDate)
                }
            }
        }.flatten()

        val genreNames = detail?.genres.orEmpty().mapNotNull { it.name }
            .ifEmpty { cached?.genreIds.orEmpty().mapNotNull { genreMap[it] } }

        val isAnime = cached?.originalLanguage == "ja" &&
            (genreNames.any { it.equals("Animation", ignoreCase = true) } || cached.genreIds?.contains(16) == true)
        val isKorean = cached?.originalLanguage == "ko"
        val tvType = when {
            isAnime -> TvType.Anime
            isKorean -> TvType.AsianDrama
            else -> TvType.TvSeries
        }

        val actors = detail?.credits?.cast.orEmpty().take(12).mapNotNull { member ->
            val actorName = member.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Actor(actorName, member.profilePath?.let { "$tmdbImageBase/w185$it" }) to member.character
        }

        val recommendations = detail?.similar?.results.orEmpty()
            .mapNotNull { it.toSearchResponse(defaultIsTv = true) }

        val seasonNames = seasons.mapNotNull { s ->
            val num = s.seasonNumber ?: return@mapNotNull null
            SeasonData(season = num, name = s.name ?: "Season $num")
        }

        return newTvSeriesLoadResponse(
            name = title,
            url = url,
            type = tvType,
            episodes = episodes
        ) {
            this.posterUrl = (detail?.posterPath ?: cached?.posterPath)?.let { "$tmdbImageBase/w500$it" }
            this.backgroundPosterUrl = (detail?.backdropPath ?: cached?.backdropPath)?.let { "$tmdbImageBase/w1280$it" }
                ?: this.posterUrl
            this.year = parseYear(detail?.firstAirDate ?: cached?.firstAirDate)
            this.plot = detail?.overview ?: cached?.overview
            this.duration = detail?.episodeRunTime?.firstOrNull()
            this.score = (detail?.voteAverage ?: cached?.voteAverage)?.takeIf { it > 0.0 }?.let { Score.from10(it) }
            if (genreNames.isNotEmpty()) this.tags = genreNames
            if (actors.isNotEmpty()) addActors(actors)
            if (recommendations.isNotEmpty()) this.recommendations = recommendations
            if (seasonNames.isNotEmpty()) this.seasonNames = seasonNames
            addTMDbId(tmdbId.toString())
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val payload = parseMediaPayload(data) ?: return false

        fetchSubtitles(payload, subtitleCallback)

        val embedUrl = if (payload.type == "tv") {
            val s = payload.season ?: 1
            val e = payload.episode ?: 1
            "$mainUrl/embed?tmdb=${payload.tmdbId}&type=tv&s=$s&e=$e"
        } else {
            "$mainUrl/embed?tmdb=${payload.tmdbId}&type=movie"
        }

        val resolver = WebViewResolver(
            interceptUrl = Regex("""^$"""),
            additionalUrls = listOf(
                Regex("""(?i)(?:\.m3u8|%2em3u8|/m3u8|\.mpd|%2empd|/mp4-proxy|/api/servers/qsply/proxy|proxyss\.kuronix\.app/api/bisbek|\.workers\.dev/|\.(?:mp4|mkv)(?:\?|$))""")
            ),
            userAgent = null,
            useOkhttp = false,
            timeout = 25_000L
        )

        val (_, capturedRequests) = resolver.resolveUsingWebView(
            url = embedUrl,
            referer = "$mainUrl/",
            headers = mapOf("Referer" to "$mainUrl/"),
            requestCallBack = { req ->
                isPlayableStreamUrl(req.url.toString())
            }
        )

        var emittedAny = false
        val seenUrls = HashSet<String>()

        for (req in capturedRequests) {
            val streamUrl = req.url.toString()
            if (!isPlayableStreamUrl(streamUrl) || !seenUrls.add(streamUrl)) continue

            val lower = streamUrl.lowercase()
            val linkType = when {
                lower.contains(".mpd") || lower.contains("%2empd") ||
                    lower.contains("pussy.") || lower.contains("elite.") || lower.contains("vig.lovehate") ->
                    ExtractorLinkType.DASH
                lower.contains(".m3u8") || lower.contains("%2em3u8") || lower.contains("/m3u8") ||
                    lower.contains("/api/servers/qsply/proxy") || lower.contains("newnf.") || lower.contains("kuronix") ->
                    ExtractorLinkType.M3U8
                else -> null
            }

            val reqHeaders = buildMap {
                for (headerName in req.headers.names()) {
                    if (!headerName.equals("Host", ignoreCase = true) &&
                        !headerName.equals("Cookie", ignoreCase = true) &&
                        !headerName.equals("Content-Length", ignoreCase = true)
                    ) {
                        req.header(headerName)?.let { put(headerName, it) }
                    }
                }
            }

            callback.invoke(
                newExtractorLink(
                    source = name,
                    name = name,
                    url = streamUrl,
                    type = linkType
                ) {
                    this.referer = req.header("Referer") ?: "$mainUrl/"
                    this.quality = Qualities.Unknown.value
                    if (reqHeaders.isNotEmpty()) {
                        this.headers = reqHeaders
                    }
                }
            )
            emittedAny = true
        }

        return emittedAny
    }

    private suspend fun fetchSubtitles(
        payload: ScreenScapeMediaPayload,
        subtitleCallback: (SubtitleFile) -> Unit
    ) {
        val querySuffix = if (payload.type == "tv") {
            "tmdbId=${payload.tmdbId}&s=${payload.season ?: 1}&e=${payload.episode ?: 1}"
        } else {
            "tmdbId=${payload.tmdbId}"
        }

        val endpoints = listOf(
            "$mainUrl/api/servers/xprime/subs?$querySuffix",
            "$mainUrl/api/servers/rivestream/subs?$querySuffix"
        )

        val seenUrls = HashSet<String>()
        for (endpoint in endpoints) {
            runCatching {
                val resText = app.get(endpoint, headers = defaultHeaders).text
                val parsed = tryParseJson<ScreenScapeSubtitleResponse>(resText)
                parsed?.subtitles.orEmpty().forEach { sub ->
                    val subUrl = sub.url?.takeIf { it.startsWith("http") } ?: return@forEach
                    if (seenUrls.add(subUrl)) {
                        val subLang = sub.label?.takeIf { it.isNotBlank() }
                            ?: sub.srclang?.takeIf { it.isNotBlank() }
                            ?: "English"
                        subtitleCallback.invoke(newSubtitleFile(subLang, subUrl))
                    }
                }
            }.onFailure { logError(it) }
        }
    }

    private fun parseMediaPayload(data: String): ScreenScapeMediaPayload? {
        tryParseJson<ScreenScapeMediaPayload>(data)?.let { return it }

        val tvMatch = Regex("""tmdb=(\d+).*?[&?]type=tv(?:.*?[&?]s=(\d+))?(?:.*?[&?]e=(\d+))?""").find(data)
        if (tvMatch != null) {
            val id = tvMatch.groupValues[1].toIntOrNull() ?: return null
            val s = tvMatch.groupValues[2].toIntOrNull() ?: 1
            val e = tvMatch.groupValues[3].toIntOrNull() ?: 1
            return ScreenScapeMediaPayload(id, "tv", s, e)
        }

        val movieMatch = Regex("""tmdb=(\d+)|/movie/(\d+)""").find(data)
        val movieId = (movieMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: movieMatch?.groupValues?.getOrNull(2))?.toIntOrNull()
        return movieId?.let { ScreenScapeMediaPayload(it, "movie") }
    }

    private fun isPlayableStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        val ignoredFragments = listOf(
            ".js", ".css", ".png", ".jpg", ".jpeg", ".webp",
            ".woff", ".woff2", ".ttf", ".svg", ".ico", ".vtt", ".srt",
            ".ts", ".m4s", ".aac", ".key", "/_next/", "/api/ads"
        )
        if (ignoredFragments.any { lower.contains(it) }) {
            return false
        }
        return lower.contains(".m3u8") ||
            lower.contains("%2em3u8") ||
            lower.contains("/m3u8") ||
            lower.contains(".mpd") ||
            lower.contains("%2empd") ||
            lower.contains("/mp4-proxy") ||
            lower.contains("/api/servers/qsply/proxy") ||
            lower.contains("proxyss.kuronix.app/api/bisbek") ||
            lower.contains(".workers.dev/") ||
            Regex("""\.(?:mp4|mkv)(?:\?|$)""").containsMatchIn(lower)
    }

    private fun ScreenScapeItem.toSearchResponse(
        defaultIsTv: Boolean = false,
        endpointHint: String = ""
    ): SearchResponse? {
        if (mediaType == "person") return null

        val itemId = id ?: return null
        val displayTitle = title?.takeIf { it.isNotBlank() }
            ?: name?.takeIf { it.isNotBlank() }
            ?: originalTitle?.takeIf { it.isNotBlank() }
            ?: originalName?.takeIf { it.isNotBlank() }
            ?: return null

        val isTv = when {
            mediaType == "tv" -> true
            mediaType == "movie" -> false
            defaultIsTv -> true
            title.isNullOrBlank() && !name.isNullOrBlank() -> true
            else -> false
        }

        val cacheKey = "${if (isTv) "tv" else "movie"}-$itemId"
        itemCache[cacheKey] = this

        val isAnime = endpointHint == "api/lists/1" ||
            endpointHint.contains("lang=ja") ||
            (originalLanguage == "ja" && (genreIds?.contains(16) == true))
        val isKorean = endpointHint == "api/lists/3" ||
            endpointHint.contains("lang=ko") ||
            originalLanguage == "ko"

        val tvType = when {
            isAnime -> if (isTv) TvType.Anime else TvType.AnimeMovie
            isKorean -> if (isTv) TvType.AsianDrama else TvType.Movie
            isTv -> TvType.TvSeries
            else -> TvType.Movie
        }

        val itemPoster = posterPath?.let { "$tmdbImageBase/w500$it" }
        val itemYear = parseYear(releaseDate ?: firstAirDate)
        val itemScore = voteAverage?.takeIf { it > 0.0 }?.let { Score.from10(it) }

        return if (isTv) {
            newTvSeriesSearchResponse(
                name = displayTitle,
                url = "$mainUrl/tv/$itemId",
                type = tvType,
                fix = false
            ) {
                this.id = itemId
                this.posterUrl = itemPoster
                this.year = itemYear
                this.score = itemScore
            }
        } else {
            newMovieSearchResponse(
                name = displayTitle,
                url = "$mainUrl/movie/$itemId",
                type = tvType,
                fix = false
            ) {
                this.id = itemId
                this.posterUrl = itemPoster
                this.year = itemYear
                this.score = itemScore
            }
        }
    }

    private fun parseYear(date: String?): Int? {
        if (date.isNullOrBlank()) return null
        return date.substringBefore("-").toIntOrNull()
    }
}
