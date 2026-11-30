package cl.duoc.prestaaula.data.remote

import com.google.gson.annotations.SerializedName

/**
 * DTO que representa un equipo disponible en el catálogo de práctica de la API de EduForal.
 */
data class CatalogoPracticaItemDto(
    @SerializedName("id") val id: Long,
    @SerializedName("codigo") val codigo: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("marca") val marca: String,
    @SerializedName("modelo") val modelo: String,
    @SerializedName("disponible") val disponible: Boolean = true
)
