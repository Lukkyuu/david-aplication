package cl.duoc.prestaaula.data.repository

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import cl.duoc.prestaaula.data.local.dao.EquipoDao
import cl.duoc.prestaaula.data.local.dao.ReservaDao
import cl.duoc.prestaaula.data.local.dao.UsuarioDao
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.local.relation.ReservaConDetalle
import cl.duoc.prestaaula.data.local.transaction.TransactionRunner
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.data.worker.ReminderWorker
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.EstadoReserva
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class ReservaRepositoryImpl(
    private val reservaDao: ReservaDao,
    private val equipoDao: EquipoDao,
    private val transactionRunner: TransactionRunner,
    private val usuarioDao: UsuarioDao? = null,
    private val context: Context? = null,
    private val syncDataSource: MicroserviceSyncDataSource? = null
) : ReservaRepository {

    override suspend fun crearReserva(reserva: ReservaEntity): Result<Long> {
        // Regla de identidad: toda reserva debe registrarse asociada a un docente autenticado válido
        if (reserva.docenteId <= 0L) {
            return Result.failure(
                IllegalArgumentException("La reserva debe registrarse con una identidad de docente válida.")
            )
        }

        if (usuarioDao != null) {
            usuarioDao.getById(reserva.docenteId)
                ?: return Result.failure(
                    IllegalArgumentException("No existe un usuario registrado para la identidad de docente indicada (ID ${reserva.docenteId}).")
                )
        }

        if (reserva.equipoId <= 0L) {
            return Result.failure(IllegalArgumentException("Debe seleccionar un equipo válido para reservar."))
        }

        if (reserva.curso.trim().isBlank()) {
            return Result.failure(IllegalArgumentException("Debe ingresar el curso o asignatura para la reserva."))
        }

        return try {
            val id = transactionRunner.runInTransaction {
                val equipo = equipoDao.getById(reserva.equipoId)
                    ?: throw IllegalArgumentException("El equipo solicitado no existe.")

                if (equipo.estado != EstadoEquipo.DISPONIBLE) {
                    throw IllegalStateException("Este equipo está en estado '${equipo.estado.displayName}' y no se puede reservar.")
                }

                // Regla: No puede haber dos reservas activas del mismo equipo en la misma fecha y bloque
                val conflicto = reservaDao.getReservaConflicto(reserva.equipoId, reserva.fecha, reserva.bloqueId)
                if (conflicto != null) {
                    throw IllegalStateException("Este equipo ya está reservado para la fecha ${reserva.fecha} en el bloque seleccionado por otro docente.")
                }

                // Regla: Límite de reservas por bloque para la misma identidad de docente (máximo 2)
                val reservasActivasDocente = reservaDao.countReservasActivasDocenteEnBloque(
                    docenteId = reserva.docenteId,
                    fecha = reserva.fecha,
                    bloqueId = reserva.bloqueId
                )
                if (reservasActivasDocente >= 2) {
                    throw IllegalStateException("Has alcanzado el límite máximo de 2 reservas activas para el mismo bloque.")
                }

                val reservaNormalizada = reserva.copy(
                    curso = reserva.curso.trim(),
                    observaciones = reserva.observaciones.trim(),
                    estado = EstadoReserva.ACTIVA
                )
                reservaDao.insert(reservaNormalizada)
            }
            context?.let { ctx ->
                try {
                    val data = Data.Builder()
                        .putString("titulo", "Recordatorio Reserva CRA")
                        .putString("mensaje", "Tiene una reserva activa para el curso ${reserva.curso.trim()} el ${reserva.fecha}.")
                        .build()

                    val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
                        .setInitialDelay(10, TimeUnit.MINUTES)
                        .setInputData(data)
                        .build()

                    WorkManager.getInstance(ctx).enqueue(workRequest)
                } catch (e: Exception) {
                    // Ignorar en entornos de test unitario puro
                }
            }
            syncDataSource?.sincronizarCrearReserva(
                reserva.copy(
                    id = id,
                    curso = reserva.curso.trim(),
                    observaciones = reserva.observaciones.trim(),
                    estado = EstadoReserva.ACTIVA
                )
            )
            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun cancelarReserva(reservaId: Long): Result<Unit> {
        val reserva = reservaDao.getById(reservaId)
            ?: return Result.failure(IllegalArgumentException("La reserva no existe."))

        if (reserva.estado != EstadoReserva.ACTIVA) {
            return Result.failure(IllegalStateException("Solo se pueden cancelar reservas en estado ACTIVA."))
        }

        return try {
            reservaDao.updateEstado(reservaId, EstadoReserva.CANCELADA)
            syncDataSource?.sincronizarCancelarReserva(reservaId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getReservasPorDocente(docenteId: Long): Flow<List<ReservaConDetalle>> {
        return reservaDao.getReservasPorDocente(docenteId)
    }

    override fun getReservasActivasPorDocente(docenteId: Long): Flow<List<ReservaConDetalle>> {
        return reservaDao.getReservasActivasPorDocente(docenteId)
    }

    override fun getReservasHoyPorDocente(docenteId: Long, fechaHoy: String): Flow<List<ReservaConDetalle>> {
        return reservaDao.getReservasHoyPorDocente(docenteId, fechaHoy)
    }

    override fun getReservasActivasHoy(fechaHoy: String): Flow<List<ReservaConDetalle>> {
        return reservaDao.getReservasActivasHoy(fechaHoy)
    }

    override suspend fun verificarConflictoReserva(equipoId: Long, fecha: String, bloqueId: Long): Boolean {
        return reservaDao.getReservaConflicto(equipoId, fecha, bloqueId) != null
    }

    override suspend fun countReservasActivasDocenteEnBloque(docenteId: Long, fecha: String, bloqueId: Long): Int {
        return reservaDao.countReservasActivasDocenteEnBloque(docenteId, fecha, bloqueId)
    }

    override suspend fun revisarYVencerReservas(fechaHoy: String, horaActual: String): Int {
        return transactionRunner.runInTransaction {
            val vencidas = reservaDao.getReservasVencidas(fechaHoy, horaActual)
            for (reserva in vencidas) {
                reservaDao.updateEstado(reserva.id, EstadoReserva.VENCIDA)
            }
            vencidas.size
        }
    }
}
