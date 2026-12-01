package cl.duoc.prestaaula.data.remote.microservice

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface EquiposMicroserviceApi {

    @GET("api/equipos/health")
    suspend fun health(): MicroserviceHealthDto

    @GET("api/equipos")
    suspend fun listarEquipos(
        @Query("query") query: String? = null,
        @Query("tipo") tipo: String? = null,
        @Query("estado") estado: String? = null
    ): List<EquipoRemoteDto>

    @GET("api/equipos/{id}")
    suspend fun obtenerEquipo(@Path("id") id: Long): EquipoRemoteDto

    @POST("api/equipos")
    suspend fun crearEquipo(@Body equipo: EquipoRemoteDto): EquipoRemoteDto

    @PUT("api/equipos/{id}")
    suspend fun actualizarEquipo(@Path("id") id: Long, @Body equipo: EquipoRemoteDto): EquipoRemoteDto

    @PATCH("api/equipos/{id}/estado")
    suspend fun actualizarEstado(@Path("id") id: Long, @Body request: EstadoUpdateRequest): EquipoRemoteDto

    @DELETE("api/equipos/{id}")
    suspend fun eliminarEquipo(@Path("id") id: Long): Response<Unit>

    companion object {
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8081/"

        fun create(baseUrl: String = DEFAULT_BASE_URL): EquiposMicroserviceApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .writeTimeout(4, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(EquiposMicroserviceApi::class.java)
        }
    }
}
