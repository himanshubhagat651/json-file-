package com.screenscape

import com.fasterxml.jackson.annotation.JsonProperty

data class ScreenScapeListResponse(
    @JsonProperty("page") val page: Int? = null,
    @JsonProperty("total_pages") val totalPages: Int? = null,
    @JsonProperty("total_results") val totalResults: Int? = null,
    @JsonProperty("results") val results: List<ScreenScapeItem>? = null
)

data class ScreenScapeItem(
    @JsonProperty("id") val id: Int? = null,
    @JsonProperty("title") val title: String? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("original_title") val originalTitle: String? = null,
    @JsonProperty("original_name") val originalName: String? = null,
    @JsonProperty("overview") val overview: String? = null,
    @JsonProperty("poster_path") val posterPath: String? = null,
    @JsonProperty("backdrop_path") val backdropPath: String? = null,
    @JsonProperty("release_date") val releaseDate: String? = null,
    @JsonProperty("first_air_date") val firstAirDate: String? = null,
    @JsonProperty("vote_average") val voteAverage: Double? = null,
    @JsonProperty("genre_ids") val genreIds: List<Int>? = null,
    @JsonProperty("media_type") val mediaType: String? = null,
    @JsonProperty("original_language") val originalLanguage: String? = null,
    @JsonProperty("origin_country") val originCountry: List<String>? = null
)

data class ScreenScapeTvDetail(
    @JsonProperty("id") val id: Int? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("overview") val overview: String? = null,
    @JsonProperty("poster_path") val posterPath: String? = null,
    @JsonProperty("backdrop_path") val backdropPath: String? = null,
    @JsonProperty("first_air_date") val firstAirDate: String? = null,
    @JsonProperty("vote_average") val voteAverage: Double? = null,
    @JsonProperty("episode_run_time") val episodeRunTime: List<Int>? = null,
    @JsonProperty("genres") val genres: List<ScreenScapeGenre>? = null,
    @JsonProperty("seasons") val seasons: List<ScreenScapeSeasonSummary>? = null,
    @JsonProperty("credits") val credits: ScreenScapeCredits? = null,
    @JsonProperty("similar") val similar: ScreenScapeListResponse? = null,
    @JsonProperty("status") val status: String? = null
)

data class ScreenScapeGenre(
    @JsonProperty("id") val id: Int? = null,
    @JsonProperty("name") val name: String? = null
)

data class ScreenScapeSeasonSummary(
    @JsonProperty("season_number") val seasonNumber: Int? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("episode_count") val episodeCount: Int? = null,
    @JsonProperty("overview") val overview: String? = null,
    @JsonProperty("poster_path") val posterPath: String? = null,
    @JsonProperty("air_date") val airDate: String? = null
)

data class ScreenScapeSeasonDetail(
    @JsonProperty("season_number") val seasonNumber: Int? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("overview") val overview: String? = null,
    @JsonProperty("episodes") val episodes: List<ScreenScapeEpisode>? = null
)

data class ScreenScapeEpisode(
    @JsonProperty("episode_number") val episodeNumber: Int? = null,
    @JsonProperty("season_number") val seasonNumber: Int? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("overview") val overview: String? = null,
    @JsonProperty("runtime") val runtime: Int? = null,
    @JsonProperty("still_path") val stillPath: String? = null,
    @JsonProperty("air_date") val airDate: String? = null,
    @JsonProperty("vote_average") val voteAverage: Double? = null
)

data class ScreenScapeCredits(
    @JsonProperty("cast") val cast: List<ScreenScapeCastMember>? = null
)

data class ScreenScapeCastMember(
    @JsonProperty("id") val id: Int? = null,
    @JsonProperty("name") val name: String? = null,
    @JsonProperty("character") val character: String? = null,
    @JsonProperty("profile_path") val profilePath: String? = null
)

data class ScreenScapeSubtitleResponse(
    @JsonProperty("success") val success: Boolean? = null,
    @JsonProperty("subtitles") val subtitles: List<ScreenScapeSubtitle>? = null
)

data class ScreenScapeSubtitle(
    @JsonProperty("label") val label: String? = null,
    @JsonProperty("url") val url: String? = null,
    @JsonProperty("srclang") val srclang: String? = null
)

data class ScreenScapeMediaPayload(
    @JsonProperty("tmdbId") val tmdbId: Int,
    @JsonProperty("type") val type: String,
    @JsonProperty("season") val season: Int? = null,
    @JsonProperty("episode") val episode: Int? = null
)
