package pt.kmplay.app.core.model

import com.google.gson.annotations.SerializedName

data class CatalogResponse(val metas: List<MediaItem> = emptyList())
data class MediaResponse(val meta: MediaDetail? = null)

data class MediaItem(
    val id: String,
    val imdbId: String = id,
    val type: String = "movie",
    val name: String,
    val poster: String = "",
    val background: String = "",
    val logo: String? = null,
    val description: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: String? = null,
    val genres: List<String> = emptyList(),
    val runtime: String? = null
)

data class MediaDetail(
    val id: String,
    val imdbId: String,
    val type: String,
    val name: String,
    val poster: String = "",
    val background: String = "",
    val logo: String? = null,
    val description: String = "",
    val releaseInfo: String = "",
    val imdbRating: String? = null,
    val genres: List<String> = emptyList(),
    val runtime: String? = null,
    val cast: List<String> = emptyList(),
    val director: List<String> = emptyList(),
    val videos: List<MediaEpisode> = emptyList(),
    val seasons: List<Int> = emptyList()
)

data class MediaEpisode(
    val id: String,
    val season: Int,
    val episode: Int,
    val title: String,
    val overview: String = "",
    val thumbnail: String = "",
    val released: String? = null
)

data class StreamRequest(
    val type: String,
    val id: String,
    val addons: List<AddonConfig> = emptyList()
)

data class AddonConfig(val id: String, val name: String, val endpoint: String)
data class StreamGroupsResponse(val groups: List<StreamGroup> = emptyList())
data class StreamGroup(
    val addonId: String,
    val addonName: String,
    val streams: List<MediaStream> = emptyList(),
    val error: String? = null
)
data class MediaStream(
    val addonId: String,
    val addonName: String,
    val title: String,
    val name: String,
    val quality: String = "AUTO",
    val kind: String,
    val url: String? = null,
    val playbackUrl: String? = null,
    val torrentStreamUrl: String? = null,
    val externalUrl: String? = null,
    val infoHash: String? = null,
    val magnetUri: String? = null,
    val fileIdx: Int? = null,
    val fileName: String? = null,
    val seeders: Int = 0
)
data class SubtitleResponse(val subtitles: List<SubtitleTrack> = emptyList())
data class SubtitleTrack(
    val id: String,
    val lang: String,
    val langLabel: String,
    val url: String,
    val vttUrl: String,
    val fileName: String
)

data class MusicDiscoverResponse(
    val playlists: List<MusicCollection> = emptyList(),
    val artists: List<MusicArtist> = emptyList(),
    val albums: List<MusicCollection> = emptyList(),
    val topTracks: List<MusicTrack> = emptyList()
)
data class MusicSearchResponse(
    val tracks: List<MusicTrack> = emptyList(),
    val playlists: List<MusicCollection> = emptyList(),
    val artists: List<MusicArtist> = emptyList(),
    val albums: List<MusicCollection> = emptyList()
)
data class MusicCollection(
    val id: String = "",
    val browseId: String,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String = ""
)
data class MusicArtist(
    val id: String = "",
    val browseId: String,
    val name: String,
    val artworkUrl: String = ""
)
data class MusicTrack(
    val id: String = "",
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Int? = null,
    val artworkUrl: String = ""
)
data class MusicStreamResponse(
    val streamUrl: String = "",
    val youtubeVideoId: String,
    val engine: String = ""
)
data class LyricsResponse(
    val found: Boolean = false,
    val synced: List<LyricsLine> = emptyList(),
    val plain: String = ""
)
data class LyricsLine(val time: Double = 0.0, val text: String = "")
data class LiveRadioResponse(
    val tv: List<LiveChannel> = emptyList(),
    val radio: List<LiveChannel> = emptyList()
)
data class LiveChannel(
    val id: String = "",
    val name: String,
    val mode: String = "tv",
    val streamUrl: String = "",
    val playbackUrl: String = "",
    val streamFormat: String = "hls",
    val logoUrl: String = "",
    val group: String = "",
    val priority: Int = 0
)

data class AddonValidationResponse(val addon: AddonConfig? = null)
