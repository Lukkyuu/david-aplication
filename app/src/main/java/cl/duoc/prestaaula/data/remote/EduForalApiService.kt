package cl.duoc.prestaaula.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Servicio Retrofit para consultar la disponibilidad del catálogo de práctica desde la API de EduForal.
 * Esta operación es únicamente de lectura y no crea ni asigna reservas.
 */
interface EduForalApiService {

    @GET("api/practica/catalogo/equipos")
    suspend fun consultarEquiposDisponiblesPorNombre(
        @Query("nombre") nombre: String = ""
    ): List<CatalogoPracticaItemDto>

    companion object {
        const val BASE_URL = "https://eduforal.com/"

        fun create(baseUrl: String = BASE_URL): EduForalApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(EduForalApiService::class.java)
        }
    }
}
