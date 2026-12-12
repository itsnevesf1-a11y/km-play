package pt.kmplay.app.core.network

import pt.kmplay.app.core.model.*
import retrofit2.http.*

interface KmApi {
    @GET("api/nuvio/catalog")
    suspend fun catalog(
        @Query("addonUrl") addonUrl: String = "https://v3-cinemeta.strem.io",
        @Query("type") type: String,
        @Query("id") catalogId: String = "top",
        @Query("search") search: String? = null,
        @Query("genre") genre: String? = null
    ): CatalogResponse

    @GET("api/nuvio/meta")
    suspend fun mediaDetail(@Query("type") type: String, @Query("id") id: String): MediaResponse

    @POST("api/nuvio/streams")
    suspend fun streams(@Body request: StreamRequest): StreamGroupsResponse

    @POST("api/nuvio/validate-addon")
    suspend fun validateAddon(@Body request: Map<String, String>): AddonValidationResponse

    @GET("api/nuvio/subtitles")
    suspend fun subtitles(@Query("type") type: String, @Query("id") id: String): SubtitleResponse

    @GET("api/music/discover")
    suspend fun musicDiscover(): MusicDiscoverResponse

    @GET("api/music/search")
    suspend fun musicSearch(@Query("q") query: String): MusicSearchResponse

    @GET("api/music/stream")
    suspend fun musicStream(
        @Query("videoId") videoId: String,
        @Query("title") title: String,
        @Query("artist") artist: String
    ): MusicStreamResponse

    @GET("api/music/lyrics")
    suspend fun lyrics(
        @Query("title") title: String,
        @Query("artist") artist: String,
        @Query("album") album: String? = null,
        @Query("duration") duration: Int? = null
    ): LyricsResponse

    @GET("api/tv-radio")
    suspend fun tvRadio(@Query("refresh") refresh: Int? = null): LiveRadioResponse
}
