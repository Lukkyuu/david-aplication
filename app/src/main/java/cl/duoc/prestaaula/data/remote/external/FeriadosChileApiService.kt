package cl.duoc.prestaaula.data.remote.external

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

data class FeriadoChileDto(
    @SerializedName("date") val date: String,
    @SerializedName("localName") val localName: String,
    @SerializedName("name") val name: String = "",
    @SerializedName("countryCode") val countryCode: String = "CL",
    @SerializedName("global") val global: Boolean = true
)

/**
 * API externa pública (Nager.Date Public Holidays) consumida vía Retrofit.
 * Permite consultar feriados oficiales de Chile para el calendario escolar del CRA
 * sin interferir con Room ni con los microservicios propios.
 */
interface FeriadosChileApiService {

    @GET("api/v3/PublicHolidays/{year}/CL")
    suspend fun getFeriadosChile(@Path("year") year: Int): List<FeriadoChileDto>

    companion object {
        const val BASE_URL = "https://date.nager.at/"

        fun create(baseUrl: String = BASE_URL): FeriadosChileApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FeriadosChileApiService::class.java)
        }
    }
}
