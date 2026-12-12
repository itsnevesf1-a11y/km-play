package pt.kmplay.app.core.data

import pt.kmplay.app.core.model.*
import pt.kmplay.app.core.network.KmApi

class KmRepository(private val api: KmApi) {
    suspend fun movies(search: String? = null) = api.catalog(type = "movie", search = search)
    suspend fun series(search: String? = null) = api.catalog(type = "series", search = search)
    suspend fun details(item: MediaItem) = api.mediaDetail(item.type, item.imdbId)
    suspend fun streams(item: MediaItem, addons: List<AddonConfig> = emptyList()) =
        api.streams(StreamRequest(item.type, item.imdbId, addons))
    suspend fun validateAddon(url: String) = api.validateAddon(mapOf("url" to url)).addon
    suspend fun subtitles(item: MediaItem) = api.subtitles(item.type, item.imdbId)
    suspend fun music() = api.musicDiscover()
    suspend fun searchMusic(query: String) = api.musicSearch(query)
    suspend fun musicStream(track: MusicTrack) =
        api.musicStream(track.videoId, track.title, track.artist)
    suspend fun lyrics(track: MusicTrack) =
        api.lyrics(track.title, track.artist, track.album, track.durationSec)
    suspend fun tvRadio(refresh: Boolean = false) = api.tvRadio(if (refresh) 1 else null)
}
