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

interface PrestamosMicroserviceApi {

    @GET("api/prestamos/health")
    suspend fun health(): MicroserviceHealthDto

    @GET("api/reservas")
    suspend fun listarReservas(
        @Query("docenteId") docenteId: Long? = null,
        @Query("fecha") fecha: String? = null
    ): List<ReservaRemoteDto>

    @POST("api/reservas")
    suspend fun crearReserva(@Body reserva: ReservaRemoteDto): ReservaRemoteDto

    @PATCH("api/reservas/{id}/cancelar")
    suspend fun cancelarReserva(@Path("id") id: Long): ReservaRemoteDto

    @DELETE("api/reservas/{id}")
    suspend fun eliminarReserva(@Path("id") id: Long): Response<Unit>

    @GET("api/prestamos")
    suspend fun listarPrestamos(
        @Query("activos") activos: Boolean? = null,
        @Query("equipoId") equipoId: Long? = null,
        @Query("docenteId") docenteId: Long? = null
    ): List<PrestamoRemoteDto>

    @POST("api/prestamos")
    suspend fun registrarPrestamo(@Body prestamo: PrestamoRemoteDto): PrestamoRemoteDto

    @PUT("api/prestamos/{id}/devolucion")
    suspend fun registrarDevolucion(
        @Path("id") id: Long,
        @Body request: DevolucionRemoteRequest
    ): PrestamoRemoteDto

    companion object {
        const val DEFAULT_BASE_URL = "http://10.0.2.2:8082/"

        fun create(baseUrl: String = DEFAULT_BASE_URL): PrestamosMicroserviceApi {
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
                .create(PrestamosMicroserviceApi::class.java)
        }
    }
}
