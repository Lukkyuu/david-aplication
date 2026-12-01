package cl.duoc.prestaaula.data.remote.microservice

import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.PrestamoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.domain.model.EstadoDevolucion
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.EstadoReserva
import cl.duoc.prestaaula.domain.model.TipoEquipo
import com.google.gson.annotations.SerializedName

data class MicroserviceHealthDto(
    @SerializedName("service") val service: String = "",
    @SerializedName("status") val status: String = "DOWN",
    @SerializedName("totalEquipos") val totalEquipos: Long? = null,
    @SerializedName("totalReservas") val totalReservas: Long? = null,
    @SerializedName("totalPrestamos") val totalPrestamos: Long? = null
)

data class EquipoRemoteDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("tipo") val tipo: String,
    @SerializedName("marca") val marca: String,
    @SerializedName("modelo") val modelo: String,
    @SerializedName("codigoInterno") val codigoInterno: String,
    @SerializedName("estado") val estado: String = "DISPONIBLE",
    @SerializedName("observaciones") val observaciones: String = "",
    @SerializedName("fotoUri") val fotoUri: String? = null
) {
    fun toEntity(): EquipoEntity = EquipoEntity(
        id = id ?: 0L,
        tipo = runCatching { TipoEquipo.valueOf(tipo.uppercase()) }.getOrDefault(TipoEquipo.OTRO),
        marca = marca,
        modelo = modelo,
        codigoInterno = codigoInterno,
        estado = runCatching { EstadoEquipo.valueOf(estado.uppercase()) }.getOrDefault(EstadoEquipo.DISPONIBLE),
        observaciones = observaciones,
        fotoUri = fotoUri
    )

    companion object {
        fun fromEntity(entity: EquipoEntity): EquipoRemoteDto = EquipoRemoteDto(
            id = entity.id.takeIf { it > 0L },
            tipo = entity.tipo.name,
            marca = entity.marca,
            modelo = entity.modelo,
            codigoInterno = entity.codigoInterno,
            estado = entity.estado.name,
            observaciones = entity.observaciones,
            fotoUri = entity.fotoUri
        )
    }
}

data class EstadoUpdateRequest(
    @SerializedName("estado") val estado: String
)

data class ReservaRemoteDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("equipoId") val equipoId: Long,
    @SerializedName("docenteId") val docenteId: Long,
    @SerializedName("curso") val curso: String,
    @SerializedName("fecha") val fecha: String,
    @SerializedName("bloqueId") val bloqueId: Long,
    @SerializedName("estado") val estado: String = "ACTIVA",
    @SerializedName("fechaCreacion") val fechaCreacion: Long? = null,
    @SerializedName("observaciones") val observaciones: String = ""
) {
    fun toEntity(): ReservaEntity = ReservaEntity(
        id = id ?: 0L,
        equipoId = equipoId,
        docenteId = docenteId,
        curso = curso,
        fecha = fecha,
        bloqueId = bloqueId,
        estado = runCatching { EstadoReserva.valueOf(estado.uppercase()) }.getOrDefault(EstadoReserva.ACTIVA),
        fechaCreacion = fechaCreacion ?: System.currentTimeMillis(),
        observaciones = observaciones
    )

    companion object {
        fun fromEntity(entity: ReservaEntity): ReservaRemoteDto = ReservaRemoteDto(
            id = entity.id.takeIf { it > 0L },
            equipoId = entity.equipoId,
            docenteId = entity.docenteId,
            curso = entity.curso,
            fecha = entity.fecha,
            bloqueId = entity.bloqueId,
            estado = entity.estado.name,
            fechaCreacion = entity.fechaCreacion,
            observaciones = entity.observaciones
        )
    }
}

data class PrestamoRemoteDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("equipoId") val equipoId: Long,
    @SerializedName("docenteId") val docenteId: Long,
    @SerializedName("reservaId") val reservaId: Long? = null,
    @SerializedName("curso") val curso: String,
    @SerializedName("fechaHoraRetiro") val fechaHoraRetiro: Long? = null,
    @SerializedName("fechaHoraDevolucion") val fechaHoraDevolucion: Long? = null,
    @SerializedName("estadoAlDevolver") val estadoAlDevolver: String? = null,
    @SerializedName("observaciones") val observaciones: String = "",
    @SerializedName("rutaFotoEvidencia") val rutaFotoEvidencia: String? = null,
    @SerializedName("encargadoRecibioId") val encargadoRecibioId: Long? = null
) {
    fun toEntity(): PrestamoEntity = PrestamoEntity(
        id = id ?: 0L,
        equipoId = equipoId,
        docenteId = docenteId,
        reservaId = reservaId,
        curso = curso,
        fechaHoraRetiro = fechaHoraRetiro ?: System.currentTimeMillis(),
        fechaHoraDevolucion = fechaHoraDevolucion,
        estadoAlDevolver = estadoAlDevolver?.let { runCatching { EstadoDevolucion.valueOf(it.uppercase()) }.getOrNull() },
        observaciones = observaciones,
        rutaFotoEvidencia = rutaFotoEvidencia,
        encargadoRecibioId = encargadoRecibioId
    )

    companion object {
        fun fromEntity(entity: PrestamoEntity): PrestamoRemoteDto = PrestamoRemoteDto(
            id = entity.id.takeIf { it > 0L },
            equipoId = entity.equipoId,
            docenteId = entity.docenteId,
            reservaId = entity.reservaId,
            curso = entity.curso,
            fechaHoraRetiro = entity.fechaHoraRetiro,
            fechaHoraDevolucion = entity.fechaHoraDevolucion,
            estadoAlDevolver = entity.estadoAlDevolver?.name,
            observaciones = entity.observaciones,
            rutaFotoEvidencia = entity.rutaFotoEvidencia,
            encargadoRecibioId = entity.encargadoRecibioId
        )
    }
}

data class DevolucionRemoteRequest(
    @SerializedName("estadoAlDevolver") val estadoAlDevolver: String,
    @SerializedName("observaciones") val observaciones: String,
    @SerializedName("rutaFotoEvidencia") val rutaFotoEvidencia: String?,
    @SerializedName("encargadoRecibioId") val encargadoRecibioId: Long?
)
