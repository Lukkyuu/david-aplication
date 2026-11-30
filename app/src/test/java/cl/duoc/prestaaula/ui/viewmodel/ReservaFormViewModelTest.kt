package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.datastore.UserSession
import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.DisponibilidadDocenteEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.local.entity.UsuarioEntity
import cl.duoc.prestaaula.data.local.relation.DisponibilidadConBloque
import cl.duoc.prestaaula.data.local.relation.ReservaConDetalle
import cl.duoc.prestaaula.domain.model.DiaSemana
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.RolUsuario
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import cl.duoc.prestaaula.domain.usecase.ReservarEquipoUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas unitarias de ReservaFormViewModel enfocadas en crearReserva y la identidad
 * con que se registra cada reserva.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReservaFormViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val sessionFlow = MutableStateFlow(UserSession())
    private var ultimaReservaGuardada: ReservaEntity? = null

    private val fakeAuthRepository = object : AuthRepository {
        override val currentSession: Flow<UserSession> = sessionFlow
        override suspend fun login(email: String, rawPassword: String): Result<UsuarioEntity> =
            Result.failure(UnsupportedOperationException())
        override suspend fun register(usuario: UsuarioEntity, rawPassword: String): Result<Long> =
            Result.failure(UnsupportedOperationException())
        override suspend fun logout() {}
        override fun getUsuarioById(id: Long): Flow<UsuarioEntity?> = flowOf(null)
        override fun getDocentes(): Flow<List<UsuarioEntity>> = flowOf(emptyList())
        override suspend fun getUsuarioByRut(rut: String): UsuarioEntity? = null
    }

    private val fakeEquipoRepository = object : EquipoRepository {
        private val equipo = EquipoEntity(1L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad E14", "NB-001", EstadoEquipo.DISPONIBLE)
        override fun getEquipos(query: String, tipo: TipoEquipo?, estado: EstadoEquipo?): Flow<List<EquipoEntity>> = flowOf(listOf(equipo))
        override fun getEquipoById(id: Long): Flow<EquipoEntity?> = flowOf(equipo.takeIf { it.id == id })
        override suspend fun getEquipoByIdSync(id: Long): EquipoEntity? = equipo.takeIf { it.id == id }
        override suspend fun getEquipoByCodigo(codigo: String): EquipoEntity? = equipo
        override fun getDisponiblesParaFechaYBloque(fecha: String, bloqueId: Long, tipo: TipoEquipo?, nombre: String): Flow<List<EquipoEntity>> = flowOf(listOf(equipo))
        override suspend fun insertEquipo(equipo: EquipoEntity): Long = 1L
        override suspend fun updateEquipo(equipo: EquipoEntity) {}
        override suspend fun deleteEquipo(equipo: EquipoEntity) {}
        override suspend fun updateEstado(id: Long, estado: EstadoEquipo) {}
        override fun countPorEstadoFlow(estado: EstadoEquipo): Flow<Int> = flowOf(1)
    }

    private val fakeBloqueRepository = object : BloqueHorarioRepository {
        private val bloques = listOf(BloqueHorarioEntity(1L, 1, "08:00", "08:45", "Bloque 1"))
        override fun getBloques(): Flow<List<BloqueHorarioEntity>> = flowOf(bloques)
        override suspend fun getBloquesSync(): List<BloqueHorarioEntity> = bloques
        override suspend fun getBloqueById(id: Long): BloqueHorarioEntity? = bloques.first()
        override fun getHorarioDocente(docenteId: Long): Flow<List<DisponibilidadConBloque>> = flowOf(emptyList())
        override fun getBloquesDocentePorDia(docenteId: Long, diaSemana: DiaSemana): Flow<List<DisponibilidadConBloque>> = flowOf(emptyList())
        override suspend fun guardarHorarioDocente(docenteId: Long, bloques: List<DisponibilidadDocenteEntity>) {}
    }

    private val fakeReservaRepository = object : ReservaRepository {
        override suspend fun crearReserva(reserva: ReservaEntity): Result<Long> {
            if (reserva.docenteId <= 0L) {
                return Result.failure(IllegalArgumentException("Identidad de docente inválida"))
            }
            ultimaReservaGuardada = reserva
            return Result.success(77L)
        }
        override suspend fun cancelarReserva(reservaId: Long): Result<Unit> = Result.success(Unit)
        override fun getReservasPorDocente(docenteId: Long): Flow<List<ReservaConDetalle>> = flowOf(emptyList())
        override fun getReservasActivasPorDocente(docenteId: Long): Flow<List<ReservaConDetalle>> = flowOf(emptyList())
        override fun getReservasHoyPorDocente(docenteId: Long, fechaHoy: String): Flow<List<ReservaConDetalle>> = flowOf(emptyList())
        override fun getReservasActivasHoy(fechaHoy: String): Flow<List<ReservaConDetalle>> = flowOf(emptyList())
        override suspend fun verificarConflictoReserva(equipoId: Long, fecha: String, bloqueId: Long): Boolean = false
        override suspend fun countReservasActivasDocenteEnBloque(docenteId: Long, fecha: String, bloqueId: Long): Int = 0
        override suspend fun revisarYVencerReservas(fechaHoy: String, horaActual: String): Int = 0
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        ultimaReservaGuardada = null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `confirmarReserva registra la reserva con la identidad exacta del docente en sesion`() = runTest {
        // Sesión activa de María Rodríguez (userId = 2L), no Carlos Gómez (1L)
        sessionFlow.value = UserSession(
            userId = 2L,
            rut = "16.234.567-8",
            nombre = "María",
            apellido = "Rodríguez Pinto",
            email = "maria.rodriguez@marcelapaz.cl",
            rol = RolUsuario.DOCENTE,
            isLoggedIn = true
        )

        val useCase = ReservarEquipoUseCase(fakeReservaRepository, fakeEquipoRepository)
        val viewModel = ReservaFormViewModel(
            equipoIdArg = 1L,
            authRepository = fakeAuthRepository,
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            reservarEquipoUseCase = useCase
        )

        viewModel.onCursoChanged("4° Medio B")
        viewModel.onFechaChanged(LocalDate.now().toString())
        viewModel.confirmarReserva()

        assertTrue(viewModel.uiState.value.isSuccess)
        assertNotNull(ultimaReservaGuardada)
        assertEquals(2L, ultimaReservaGuardada?.docenteId)
        assertEquals(1L, ultimaReservaGuardada?.equipoId)
        assertEquals("4° Medio B", ultimaReservaGuardada?.curso)
    }

    @Test
    fun `confirmarReserva rechaza registrar si no hay identidad de docente activa en sesion`() = runTest {
        // Sesión vacía (userId = 0L) -> No debe usar 1L por defecto ni insertar reserva
        sessionFlow.value = UserSession(userId = 0L, isLoggedIn = false)

        val useCase = ReservarEquipoUseCase(fakeReservaRepository, fakeEquipoRepository)
        val viewModel = ReservaFormViewModel(
            equipoIdArg = 1L,
            authRepository = fakeAuthRepository,
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            reservarEquipoUseCase = useCase
        )

        viewModel.onCursoChanged("2° Medio A")
        viewModel.confirmarReserva()

        assertFalse(viewModel.uiState.value.isSuccess)
        assertNull(ultimaReservaGuardada)
        assertTrue(viewModel.uiState.value.errorMessage?.contains("identidad de docente") == true)
    }
}
