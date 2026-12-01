package cl.duoc.prestaaula.data.repository

import cl.duoc.prestaaula.data.datastore.UserSession
import cl.duoc.prestaaula.data.datastore.UserSessionDataStore
import cl.duoc.prestaaula.data.local.dao.BloqueHorarioDao
import cl.duoc.prestaaula.data.local.dao.DisponibilidadDocenteDao
import cl.duoc.prestaaula.data.local.dao.EquipoDao
import cl.duoc.prestaaula.data.local.dao.UsuarioDao
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.DisponibilidadDocenteEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.UsuarioEntity
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncStatus
import cl.duoc.prestaaula.data.seed.PasswordHasher
import cl.duoc.prestaaula.domain.model.DiaSemana
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.RolUsuario
import cl.duoc.prestaaula.domain.model.TipoEquipo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoriesMockKTest {

    @Test
    fun `AuthRepositoryImpl login y register validan credenciales, duplicados y sesion`() = runTest {
        val usuarioDao = mockk<UsuarioDao>(relaxed = true)
        val sessionStore = mockk<UserSessionDataStore>(relaxed = true)
        every { sessionStore.userSession } returns flowOf(UserSession(0L, "", "", "", "", null, false))

        val hashed = PasswordHasher.hash("Docente2026!")
        val user = UsuarioEntity(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, hashed)

        coEvery { usuarioDao.getByEmail("carlos@marcelapaz.cl") } returns user
        coEvery { usuarioDao.getByEmail("noexiste@marcelapaz.cl") } returns null

        val repo = AuthRepositoryImpl(usuarioDao, sessionStore)

        // Login exitoso
        val ok = repo.login("  CARLOS@marcelapaz.cl ", "Docente2026!")
        assertTrue(ok.isSuccess)
        coVerify { sessionStore.saveSession(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE) }

        // Contraseña incorrecta
        assertTrue(repo.login("carlos@marcelapaz.cl", "WrongPass1!").isFailure)

        // Email inexistente
        assertTrue(repo.login("noexiste@marcelapaz.cl", "Docente2026!").isFailure)

        // Register email duplicado
        assertTrue(repo.register(user, "Docente2026!").isFailure)

        // Register rut duplicado
        val nuevo = user.copy(id = 0L, email = "nuevo@marcelapaz.cl")
        coEvery { usuarioDao.getByEmail("nuevo@marcelapaz.cl") } returns null
        coEvery { usuarioDao.getByRut("14.567.890-2") } returns user
        assertTrue(repo.register(nuevo, "Docente2026!").isFailure)

        // Register exitoso
        coEvery { usuarioDao.getByRut("16.234.567-8") } returns null
        coEvery { usuarioDao.insert(any()) } returns 9L
        val regOk = repo.register(nuevo.copy(rut = "16.234.567-8"), "Docente2026!")
        assertEquals(9L, regOk.getOrThrow())

        // Logout y consultas
        repo.logout()
        coVerify { sessionStore.clearSession() }
        every { usuarioDao.getByIdFlow(1L) } returns flowOf(user)
        every { usuarioDao.getUsuariosPorRol(RolUsuario.DOCENTE) } returns flowOf(listOf(user))
        assertNotNull(repo.getUsuarioById(1L).first())
        assertEquals(1, repo.getDocentes().first().size)
        assertNotNull(repo.getUsuarioByRut("14.567.890-2"))
    }

    @Test
    fun `EquipoRepositoryImpl realiza CRUD local y sincroniza con microservicio`() = runTest {
        val dao = mockk<EquipoDao>(relaxed = true)
        val sync = mockk<MicroserviceSyncDataSource>(relaxed = true)
        val repo = EquipoRepositoryImpl(dao, sync)

        val eq1 = EquipoEntity(1L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad", "NB-001", EstadoEquipo.DISPONIBLE)
        val eq2 = EquipoEntity(2L, TipoEquipo.PROYECTOR, "Epson", "X49", "PROY-001", EstadoEquipo.DISPONIBLE)

        every { dao.filtrarEquipos("NB", TipoEquipo.NOTEBOOK, EstadoEquipo.DISPONIBLE) } returns flowOf(listOf(eq1))
        every { dao.getByIdFlow(1L) } returns flowOf(eq1)
        coEvery { dao.getById(1L) } returns eq1
        coEvery { dao.getByCodigo("NB-001") } returns eq1
        every { dao.getDisponiblesParaFechaYBloque("2026-12-01", 1L, null, "ThinkPad") } returns flowOf(listOf(eq1, eq2))
        every { dao.countPorEstadoFlow(EstadoEquipo.DISPONIBLE) } returns flowOf(2)

        assertEquals(1, repo.getEquipos(" NB ", TipoEquipo.NOTEBOOK, EstadoEquipo.DISPONIBLE).first().size)
        assertEquals(eq1, repo.getEquipoById(1L).first())
        assertEquals(eq1, repo.getEquipoByIdSync(1L))
        assertEquals(eq1, repo.getEquipoByCodigo(" NB-001 "))
        assertEquals(1, repo.getDisponiblesParaFechaYBloque("2026-12-01", 1L, null, "ThinkPad").first().size)
        assertEquals(2, repo.countPorEstadoFlow(EstadoEquipo.DISPONIBLE).first())

        // Insert duplicado lanza IllegalArgumentException
        var threw = false
        try {
            repo.insertEquipo(eq1)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)

        // Insert nuevo sincroniza con ms-equipos
        coEvery { dao.getByCodigo("PROY-001") } returns null
        coEvery { dao.insert(any()) } returns 2L
        assertEquals(2L, repo.insertEquipo(eq2))
        coVerify { sync.sincronizarCrearEquipo(match { it.id == 2L }) }

        // Update, updateEstado, delete
        repo.updateEquipo(eq1)
        coVerify { sync.sincronizarActualizarEquipo(eq1) }
        repo.updateEstado(1L, EstadoEquipo.EN_MANTENCION)
        coVerify { sync.sincronizarEstadoEquipo(1L, EstadoEquipo.EN_MANTENCION) }
        repo.deleteEquipo(eq1)
        coVerify { sync.sincronizarEliminarEquipo(1L) }

        // Sincronizar desde microservicio (1 existente actualizado + 1 nuevo insertado)
        coEvery { sync.verificarSaludMicroservicios() } returns MicroserviceSyncStatus(true, true)
        coEvery { sync.obtenerEquiposRemotos() } returns Result.success(listOf(eq1, eq2))
        val synced = repo.sincronizarConMicroservicio()
        assertEquals(2, synced.getOrThrow())
        coVerify { dao.update(any()) }
        coVerify { dao.insert(match { it.codigoInterno == "PROY-001" }) }
    }

    @Test
    fun `BloqueHorarioRepositoryImpl consulta bloques y guarda horario docente`() = runTest {
        val bloqueDao = mockk<BloqueHorarioDao>(relaxed = true)
        val dispDao = mockk<DisponibilidadDocenteDao>(relaxed = true)
        val bloque = BloqueHorarioEntity(1L, 1, "08:00", "08:45", "B1")
        every { bloqueDao.getAll() } returns flowOf(listOf(bloque))
        coEvery { bloqueDao.getAllSync() } returns listOf(bloque)
        coEvery { bloqueDao.getById(1L) } returns bloque
        every { dispDao.getHorarioDocente(1L) } returns flowOf(emptyList())
        every { dispDao.getBloquesDocentePorDia(1L, DiaSemana.LUNES) } returns flowOf(emptyList())

        val repo = BloqueHorarioRepositoryImpl(bloqueDao, dispDao)
        assertEquals(1, repo.getBloques().first().size)
        assertEquals(1, repo.getBloquesSync().size)
        assertEquals(bloque, repo.getBloqueById(1L))
        assertTrue(repo.getHorarioDocente(1L).first().isEmpty())
        assertTrue(repo.getBloquesDocentePorDia(1L, DiaSemana.LUNES).first().isEmpty())

        val nuevos = listOf(DisponibilidadDocenteEntity(0L, 1L, DiaSemana.LUNES, 1L))
        repo.guardarHorarioDocente(1L, nuevos)
        coVerify { dispDao.setHorarioDocente(1L, nuevos) }
    }
}
