package cl.duoc.prestaaula.ui.viewmodel

import androidx.lifecycle.ViewModel
import cl.duoc.prestaaula.data.datastore.UserSession
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.PrestamoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.local.entity.UsuarioEntity
import cl.duoc.prestaaula.data.local.relation.DocenteIncidenciaStats
import cl.duoc.prestaaula.data.local.relation.EquipoUsoStats
import cl.duoc.prestaaula.data.local.relation.PrestamoConDetalle
import cl.duoc.prestaaula.data.local.relation.ReservaConDetalle
import cl.duoc.prestaaula.di.AppContainer
import cl.duoc.prestaaula.domain.model.EstadoDevolucion
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.RolUsuario
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.repository.PrestamoRepository
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import cl.duoc.prestaaula.domain.usecase.RegistrarDevolucionUseCase
import cl.duoc.prestaaula.domain.usecase.RegistrarPrestamoUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
class OperacionesYReportesViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private val docente = UsuarioEntity(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, "h")
    private val equipo = EquipoEntity(1L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad", "NB-001", EstadoEquipo.DISPONIBLE)
    private val bloque = BloqueHorarioEntity(1L, 1, "08:00", "08:45", "B1")
    private val prestamoDetalle = PrestamoConDetalle(PrestamoEntity(5L, 1L, 1L, null, "3°A"), equipo, docente)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `PrestamoViewModel busca equipo, valida curso, entrega reserva y confirma prestamo`() = runTest {
        val eqRepo = mockk<EquipoRepository>()
        val resRepo = mockk<ReservaRepository>()
        val authRepo = mockk<AuthRepository>()
        val useCase = mockk<RegistrarPrestamoUseCase>()

        every { eqRepo.getDisponiblesParaFechaYBloque(any(), any(), any(), any()) } returns flowOf(listOf(equipo))
        coEvery { eqRepo.getEquipoByCodigo("NB-001") } returns equipo

        val vm = PrestamoViewModel("NB-001", eqRepo, resRepo, authRepo, useCase)
        advanceUntilIdle()
        assertEquals(equipo, vm.uiState.value.equipoSeleccionado)

        // Curso vacio genera cursoError
        vm.confirmarPrestamo()
        assertNotNull(vm.uiState.value.cursoError)

        // Entregar reserva exitosa y fallida
        val reservaDetalle = ReservaConDetalle(ReservaEntity(2L, 1L, 1L, "2°B", "2026-12-01", 1L), equipo, docente, bloque)
        coEvery { useCase.invoke(any(), any(), any(), any(), any()) } returns Result.success(10L)
        vm.entregarReserva(reservaDetalle)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.successMessage)
        vm.clearMessage()
        assertNull(vm.uiState.value.successMessage)

        // Confirmar prestamo directo
        vm.onCodigoChanged("NB-001")
        vm.onEquipoSelected(equipo)
        vm.onDocenteRutChanged("14.567.890-2")
        vm.onDocenteSelected(docente)
        vm.onCursoChanged("4° Medio A")
        vm.onObservacionesChanged("Con cargador")
        vm.confirmarPrestamo()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.successMessage)

        // Sin equipo seleccionado muestra error
        vm.confirmarPrestamo()
        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `DevolucionViewModel valida observaciones y foto obligatoria en danado y registra devolucion`() = runTest {
        val presRepo = mockk<PrestamoRepository>()
        val eqRepo = mockk<EquipoRepository>()
        val authRepo = mockk<AuthRepository>()
        val useCase = mockk<RegistrarDevolucionUseCase>()

        every { presRepo.getPrestamosActivos() } returns flowOf(listOf(prestamoDetalle))
        every { authRepo.currentSession } returns flowOf(UserSession(3L, "13.987.654-K", "Marcela", "V.", "m@marcelapaz.cl", RolUsuario.ENCARGADO_CRA, true))

        val vm = DevolucionViewModel("NB-001", presRepo, eqRepo, authRepo, useCase)
        advanceUntilIdle()
        assertEquals(prestamoDetalle, vm.uiState.value.prestamoSeleccionado)

        // Estado DANADO sin observacion ni foto debe fallar validacion
        vm.onEstadoChanged(EstadoDevolucion.DANADO)
        vm.confirmarDevolucion()
        assertNotNull(vm.uiState.value.observacionesError)
        assertNotNull(vm.uiState.value.fotoError)

        // Completar observacion y foto -> exito
        vm.onObservacionesChanged("Pantalla trizada")
        vm.onFotoCaptured("content://evidencia/foto1.jpg")
        coEvery { useCase.invoke(5L, EstadoDevolucion.DANADO, "Pantalla trizada", "content://evidencia/foto1.jpg", 3L) } returns Result.success(Unit)
        vm.confirmarDevolucion()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.successMessage)

        // Clear y seleccionar nuevamente para probar error
        vm.clearMessage()
        vm.seleccionarPrestamo(prestamoDetalle)
        vm.onCodigoChanged("NB-001")
        vm.onEstadoChanged(EstadoDevolucion.BUENO)
        coEvery { useCase.invoke(any(), any(), any(), any(), any()) } returns Result.failure(IllegalStateException("Fallo"))
        vm.confirmarDevolucion()
        advanceUntilIdle()
        assertEquals("Fallo", vm.uiState.value.errorMessage)
    }

    @Test
    fun `ReportesViewModel consolida estadisticas de equipos, uso e incidencias`() = runTest {
        val eqRepo = mockk<EquipoRepository>()
        val presRepo = mockk<PrestamoRepository>()

        every { eqRepo.countPorEstadoFlow(EstadoEquipo.DISPONIBLE) } returns flowOf(11)
        every { eqRepo.countPorEstadoFlow(EstadoEquipo.PRESTADO) } returns flowOf(2)
        every { eqRepo.countPorEstadoFlow(EstadoEquipo.EN_MANTENCION) } returns flowOf(1)
        every { eqRepo.countPorEstadoFlow(EstadoEquipo.DE_BAJA) } returns flowOf(0)
        every { presRepo.getEquiposMasPrestados(6) } returns flowOf(listOf(EquipoUsoStats(1L, "NB-001", TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad", 5)))
        every { presRepo.getDocentesConMasIncidencias(5) } returns flowOf(listOf(DocenteIncidenciaStats(1L, "Carlos", "Gómez", "carlos@marcelapaz.cl", 2)))
        every { presRepo.getAllHistorial() } returns flowOf(listOf(prestamoDetalle))

        val vm = ReportesViewModel(eqRepo, presRepo)
        advanceUntilIdle()

        assertEquals(14, vm.uiState.value.totalEquipos)
        assertEquals(1, vm.uiState.value.equiposMasPrestados.size)
        assertEquals(1, vm.uiState.value.docentesConIncidencias.size)
        assertEquals(1, vm.uiState.value.prestamosRecientes.size)
    }

    @Test
    fun `AppViewModelFactory instancia todos los ViewModels registrados y rechaza desconocidos`() {
        val container = mockk<AppContainer>(relaxed = true)
        val factory = AppViewModelFactory(container, extraArgLong = 1L, extraArgString = "1")

        assertNotNull(factory.create(LoginViewModel::class.java))
        assertNotNull(factory.create(RegisterViewModel::class.java))
        assertNotNull(factory.create(SplashViewModel::class.java))
        assertNotNull(factory.create(PerfilViewModel::class.java))
        assertNotNull(factory.create(DocenteHomeViewModel::class.java))
        assertNotNull(factory.create(DisponibilidadViewModel::class.java))
        assertNotNull(factory.create(ReservaFormViewModel::class.java))
        assertNotNull(factory.create(MisReservasViewModel::class.java))
        assertNotNull(factory.create(HorarioDocenteViewModel::class.java))
        assertNotNull(factory.create(InventarioViewModel::class.java))
        assertNotNull(factory.create(EquipoDetalleViewModel::class.java))
        assertNotNull(factory.create(EquipoFormViewModel::class.java))
        assertNotNull(factory.create(PrestamoViewModel::class.java))
        assertNotNull(factory.create(DevolucionViewModel::class.java))
        assertNotNull(factory.create(CraDashboardViewModel::class.java))
        assertNotNull(factory.create(ReportesViewModel::class.java))

        class UnknownVm : ViewModel()
        var threw = false
        try {
            factory.create(UnknownVm::class.java)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }
}
