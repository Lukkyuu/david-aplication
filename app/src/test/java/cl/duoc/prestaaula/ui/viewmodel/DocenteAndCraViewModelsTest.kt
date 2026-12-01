package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.datastore.UserSession
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.DisponibilidadDocenteEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.PrestamoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.local.entity.UsuarioEntity
import cl.duoc.prestaaula.data.local.relation.DisponibilidadConBloque
import cl.duoc.prestaaula.data.local.relation.PrestamoConDetalle
import cl.duoc.prestaaula.data.local.relation.ReservaConDetalle
import cl.duoc.prestaaula.data.remote.external.FeriadoChileDto
import cl.duoc.prestaaula.data.remote.external.FeriadosChileDataSource
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncStatus
import cl.duoc.prestaaula.domain.model.DiaSemana
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.EstadoReserva
import cl.duoc.prestaaula.domain.model.RolUsuario
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.repository.PrestamoRepository
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocenteAndCraViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private val docente = UsuarioEntity(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, "h")
    private val equipo = EquipoEntity(1L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad", "NB-001", EstadoEquipo.DISPONIBLE)
    private val bloque = BloqueHorarioEntity(1L, 1, "08:00", "08:45", "Bloque 1")

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `DocenteHomeViewModel carga reservas, prestamos y feriados de API externa`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val resRepo = mockk<ReservaRepository>()
        val presRepo = mockk<PrestamoRepository>()
        val feriadosDs = mockk<FeriadosChileDataSource>()

        val session = UserSession(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, true)
        every { authRepo.currentSession } returns flowOf(session)
        every { resRepo.getReservasHoyPorDocente(1L, any()) } returns flowOf(emptyList())
        every { presRepo.getPrestamosActivosPorDocente(1L) } returns flowOf(emptyList())
        coEvery { feriadosDs.obtenerProximosFeriados(any(), any()) } returns Result.success(
            listOf(FeriadoChileDto("2026-12-25", "Navidad", "Christmas Day"))
        )

        val vm = DocenteHomeViewModel(authRepo, resRepo, presRepo, feriadosDs)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals("Carlos", vm.uiState.value.docenteNombre)
        assertEquals(1, vm.uiState.value.proximosFeriados.size)

        // Error en API externa no afecta flujo principal
        coEvery { feriadosDs.obtenerProximosFeriados(any(), any()) } returns Result.failure(RuntimeException("Offline"))
        vm.cargarFeriadosChile()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.feriadosMensaje)
        job.cancel()
    }

    @Test
    fun `MisReservasViewModel filtra por estado y cancela reserva`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val resRepo = mockk<ReservaRepository>(relaxed = true)
        val session = UserSession(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, true)

        val rActiva = ReservaConDetalle(ReservaEntity(1L, 1L, 1L, "2°A", "2026-12-01", 1L, EstadoReserva.ACTIVA), equipo, docente, bloque)
        val rCancelada = ReservaConDetalle(ReservaEntity(2L, 1L, 1L, "3°A", "2026-12-02", 1L, EstadoReserva.CANCELADA), equipo, docente, bloque)

        every { authRepo.currentSession } returns flowOf(session)
        every { resRepo.getReservasPorDocente(1L) } returns flowOf(listOf(rActiva, rCancelada))

        val vm = MisReservasViewModel(authRepo, resRepo)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.reservas.size)

        vm.setFiltro("ACTIVA")
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.reservas.size)

        vm.cancelarReserva(1L)
        advanceUntilIdle()
        coVerify { resRepo.cancelarReserva(1L) }
        job.cancel()
    }

    @Test
    fun `HorarioDocenteViewModel selecciona dia, alterna bloques y guarda horario`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val bloqueRepo = mockk<BloqueHorarioRepository>(relaxed = true)
        val session = UserSession(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, true)

        every { authRepo.currentSession } returns flowOf(session)
        every { bloqueRepo.getBloques() } returns flowOf(listOf(bloque))
        every { bloqueRepo.getHorarioDocente(1L) } returns flowOf(
            listOf(DisponibilidadConBloque(DisponibilidadDocenteEntity(1L, 1L, DiaSemana.LUNES, 1L), bloque))
        )

        val vm = HorarioDocenteViewModel(authRepo, bloqueRepo)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.bloques.size)
        vm.seleccionarDia(DiaSemana.MARTES)
        assertEquals(DiaSemana.MARTES, vm.uiState.value.diaSeleccionado)

        vm.toggleBloque(DiaSemana.MARTES, 1L)
        assertTrue(vm.uiState.value.bloquesDocentePorDia[DiaSemana.MARTES]?.contains(1L) == true)
        vm.toggleBloque(DiaSemana.MARTES, 1L)
        assertTrue(vm.uiState.value.bloquesDocentePorDia[DiaSemana.MARTES]?.contains(1L) == false)

        vm.guardarHorario()
        advanceUntilIdle()
        coVerify { bloqueRepo.guardarHorarioDocente(1L, any()) }
        assertNotNull(vm.uiState.value.mensaje)
        vm.clearMensaje()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun `CraDashboardViewModel muestra metricas y sincroniza microservicios`() = runTest {
        val eqRepo = mockk<EquipoRepository>(relaxed = true)
        val presRepo = mockk<PrestamoRepository>()
        val syncDs = mockk<MicroserviceSyncDataSource>(relaxed = true)
        val syncFlow = MutableStateFlow(MicroserviceSyncStatus(true, true, "Conectado"))

        every { eqRepo.countPorEstadoFlow(EstadoEquipo.DISPONIBLE) } returns flowOf(10)
        every { eqRepo.countPorEstadoFlow(EstadoEquipo.PRESTADO) } returns flowOf(3)
        every { eqRepo.countPorEstadoFlow(EstadoEquipo.EN_MANTENCION) } returns flowOf(1)
        every { presRepo.getPrestamosActivos() } returns flowOf(emptyList())
        every { syncDs.syncStatus } returns syncFlow

        val vm = CraDashboardViewModel(eqRepo, presRepo, syncDs)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(14, vm.uiState.value.totalEquiposCount)
        assertTrue(vm.uiState.value.syncStatus.msEquiposOnline)

        vm.sincronizarMicroservicios()
        advanceUntilIdle()
        coVerify { eqRepo.sincronizarConMicroservicio() }
        job.cancel()
    }

    @Test
    fun `InventarioViewModel aplica filtros de busqueda, tipo y estado`() = runTest {
        val eqRepo = mockk<EquipoRepository>()
        every { eqRepo.getEquipos(any(), any(), any()) } returns flowOf(listOf(equipo))

        val vm = InventarioViewModel(eqRepo)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onQueryChanged("ThinkPad")
        vm.onTipoChanged(TipoEquipo.NOTEBOOK)
        vm.onEstadoChanged(EstadoEquipo.DISPONIBLE)
        advanceUntilIdle()

        assertEquals("ThinkPad", vm.uiState.value.query)
        assertEquals(TipoEquipo.NOTEBOOK, vm.uiState.value.tipoFiltro)
        assertEquals(EstadoEquipo.DISPONIBLE, vm.uiState.value.estadoFiltro)
        assertEquals(1, vm.uiState.value.equipos.size)
        job.cancel()
    }

    @Test
    fun `EquipoDetalleViewModel carga detalle, historial y elimina equipo`() = runTest {
        val eqRepo = mockk<EquipoRepository>(relaxed = true)
        val presRepo = mockk<PrestamoRepository>()
        val hist = listOf(PrestamoConDetalle(PrestamoEntity(1L, 1L, 1L, null, "4°A"), equipo, docente))

        every { eqRepo.getEquipoById(1L) } returns flowOf(equipo)
        every { presRepo.getHistorialPorEquipo(1L) } returns flowOf(hist)

        val vm = EquipoDetalleViewModel(1L, eqRepo, presRepo)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(equipo, vm.uiState.value.equipo)
        assertNotNull(vm.uiState.value.ultimoResponsable)

        var deleted = false
        vm.eliminarEquipo { deleted = true }
        advanceUntilIdle()
        assertTrue(deleted)
        coVerify { eqRepo.deleteEquipo(equipo) }
        job.cancel()
    }

    @Test
    fun `EquipoFormViewModel valida, crea y edita equipos`() = runTest {
        val eqRepo = mockk<EquipoRepository>(relaxed = true)

        // Modo creacion
        val vmNew = EquipoFormViewModel(null, eqRepo)
        vmNew.guardarEquipo()
        assertNotNull(vmNew.uiState.value.errorMessage)
        vmNew.clearError()
        assertNull(vmNew.uiState.value.errorMessage)

        vmNew.onTipoChanged(TipoEquipo.PROYECTOR)
        vmNew.onMarcaChanged("Epson")
        vmNew.onModeloChanged("X49")
        vmNew.onCodigoChanged("PROY-099")
        vmNew.onEstadoChanged(EstadoEquipo.DISPONIBLE)
        vmNew.onObservacionesChanged("Nuevo")

        coEvery { eqRepo.insertEquipo(any()) } returns 99L
        vmNew.guardarEquipo()
        advanceUntilIdle()
        assertTrue(vmNew.uiState.value.isSuccess)

        // Modo edicion + fallo al guardar
        coEvery { eqRepo.getEquipoByIdSync(1L) } returns equipo
        coEvery { eqRepo.updateEquipo(any()) } throws IllegalStateException("Error remoto")
        val vmEdit = EquipoFormViewModel(1L, eqRepo)
        advanceUntilIdle()
        assertEquals("NB-001", vmEdit.uiState.value.codigoInterno)
        vmEdit.guardarEquipo()
        advanceUntilIdle()
        assertEquals("Error remoto", vmEdit.uiState.value.errorMessage)
    }
}
