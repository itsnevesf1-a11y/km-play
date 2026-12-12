package pt.kmplay.app.core.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object KmApiFactory {
    fun create(baseUrl: String): KmApi {
        val normalized = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        require(normalized.startsWith("https://") || normalized.startsWith("http://")) {
            "Configura o endereço do servidor KM Play."
        }
        val http = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(KmApi::class.java)
    }
}
