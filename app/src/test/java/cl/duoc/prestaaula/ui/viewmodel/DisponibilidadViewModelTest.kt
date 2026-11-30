package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.local.entity.BloqueHorarioEntity
import cl.duoc.prestaaula.data.local.entity.DisponibilidadDocenteEntity
import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.local.relation.DisponibilidadConBloque
import cl.duoc.prestaaula.data.remote.DefaultEduForalCatalogoDataSource
import cl.duoc.prestaaula.domain.model.DiaSemana
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.EstadoReserva
import cl.duoc.prestaaula.domain.model.TipoEquipo
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de DisponibilidadViewModel y la integración con el catálogo de práctica (API EduForal).
 *
 * Demuestra:
 * 1. Caso 1: Búsqueda por nombre de un equipo disponible en el catálogo de práctica.
 * 2. Caso 2: Búsqueda por nombre de un equipo que no aparece (no existe o está en mantención/ocupado).
 * 3. Las reglas de fecha y bloque se mantienen en la lógica local.
 * 4. La consulta desde DisponibilidadViewModel NO crea ni asigna ninguna reserva.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DisponibilidadViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val equiposLocales = listOf(
        EquipoEntity(1L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad E14 Gen 4", "NB-001", EstadoEquipo.DISPONIBLE),
        EquipoEntity(2L, TipoEquipo.NOTEBOOK, "Lenovo", "ThinkPad E14 Gen 4", "NB-002", EstadoEquipo.DISPONIBLE),
        EquipoEntity(5L, TipoEquipo.NOTEBOOK, "Asus", "ExpertBook B1", "NB-005", EstadoEquipo.EN_MANTENCION),
        EquipoEntity(6L, TipoEquipo.PROYECTOR, "Epson", "PowerLite X49", "PROY-001", EstadoEquipo.DISPONIBLE),
        EquipoEntity(12L, TipoEquipo.TABLET, "Apple", "iPad 9na Gen", "TAB-003", EstadoEquipo.DISPONIBLE)
    )

    private val reservasActivas = mutableListOf(
        // PROY-001 ocupado en fecha 2026-11-30 bloque 2 (regla local)
        ReservaEntity(
            id = 10L,
            equipoId = 6L,
            docenteId = 1L,
            curso = "3° Medio A",
            fecha = "2026-11-30",
            bloqueId = 2L,
            estado = EstadoReserva.ACTIVA
        )
    )

    private val fakeEquipoRepository = object : EquipoRepository {
        override fun getEquipos(query: String, tipo: TipoEquipo?, estado: EstadoEquipo?): Flow<List<EquipoEntity>> =
            flowOf(equiposLocales)

        override fun getEquipoById(id: Long): Flow<EquipoEntity?> =
            flowOf(equiposLocales.find { it.id == id })

        override suspend fun getEquipoByIdSync(id: Long): EquipoEntity? =
            equiposLocales.find { it.id == id }

        override suspend fun getEquipoByCodigo(codigo: String): EquipoEntity? =
            equiposLocales.find { it.codigoInterno.equals(codigo, ignoreCase = true) }

        override fun getDisponiblesParaFechaYBloque(
            fecha: String,
            bloqueId: Long,
            tipo: TipoEquipo?,
            nombre: String
        ): Flow<List<EquipoEntity>> {
            val idsReservadosEnFechaYBloque = reservasActivas
                .filter { it.fecha == fecha && it.bloqueId == bloqueId && it.estado == EstadoReserva.ACTIVA }
                .map { it.equipoId }
                .toSet()

            val disponibles = equiposLocales.filter { eq ->
                eq.estado == EstadoEquipo.DISPONIBLE &&
                    (tipo == null || eq.tipo == tipo) &&
                    eq.id !in idsReservadosEnFechaYBloque &&
                    (nombre.isBlank() || "${eq.tipo.displayName} ${eq.marca} ${eq.modelo} ${eq.codigoInterno}".contains(nombre.trim(), ignoreCase = true))
            }
            return flowOf(disponibles)
        }

        override suspend fun insertEquipo(equipo: EquipoEntity): Long = equipo.id
        override suspend fun updateEquipo(equipo: EquipoEntity) {}
        override suspend fun deleteEquipo(equipo: EquipoEntity) {}
        override suspend fun updateEstado(id: Long, estado: EstadoEquipo) {}
        override fun countPorEstadoFlow(estado: EstadoEquipo): Flow<Int> =
            flowOf(equiposLocales.count { it.estado == estado })
    }

    private val fakeBloqueRepository = object : BloqueHorarioRepository {
        private val bloques = listOf(
            BloqueHorarioEntity(1L, 1, "08:00", "08:45", "Bloque 1 (08:00 - 08:45)"),
            BloqueHorarioEntity(2L, 2, "08:45", "09:30", "Bloque 2 (08:45 - 09:30)")
        )
        override fun getBloques(): Flow<List<BloqueHorarioEntity>> = flowOf(bloques)
        override suspend fun getBloquesSync(): List<BloqueHorarioEntity> = bloques
        override suspend fun getBloqueById(id: Long): BloqueHorarioEntity? = bloques.find { it.id == id }
        override fun getHorarioDocente(docenteId: Long): Flow<List<DisponibilidadConBloque>> = flowOf(emptyList())
        override fun getBloquesDocentePorDia(docenteId: Long, diaSemana: DiaSemana): Flow<List<DisponibilidadConBloque>> = flowOf(emptyList())
        override suspend fun guardarHorarioDocente(docenteId: Long, bloques: List<DisponibilidadDocenteEntity>) {}
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `Caso 1 - buscar un equipo disponible por nombre en el catalogo de practica lo retorna`() = runTest {
        val viewModel = DisponibilidadViewModel(
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            eduForalCatalogoDataSource = DefaultEduForalCatalogoDataSource()
        )

        viewModel.onFechaChanged("2026-11-30")
        viewModel.onBloqueChanged(1L)
        viewModel.consultarEquiposDisponiblesPorNombre("ThinkPad")

        val state = viewModel.uiState.first { !it.isLoading && it.nombreFiltro == "ThinkPad" }

        assertEquals(2, state.equiposDisponibles.size)
        assertTrue(state.equiposDisponibles.all { it.modelo.contains("ThinkPad") })
        assertFalse(state.sinResultadosBusqueda)
        assertTrue(state.mensajeConsultaCatalogo?.contains("Catálogo de práctica") == true)
    }

    @Test
    fun `Caso 2 - buscar un equipo que no aparece en el catalogo o esta en mantencion retorna lista vacia`() = runTest {
        val viewModel = DisponibilidadViewModel(
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            eduForalCatalogoDataSource = DefaultEduForalCatalogoDataSource()
        )

        // Subcaso 2A: Equipo inexistente en el catálogo ("MacBook")
        viewModel.consultarEquiposDisponiblesPorNombre("MacBook")
        val stateInexistente = viewModel.uiState.first { !it.isLoading && it.nombreFiltro == "MacBook" }
        assertTrue(stateInexistente.equiposDisponibles.isEmpty())
        assertTrue(stateInexistente.sinResultadosBusqueda)

        // Subcaso 2B: Equipo en mantención / no disponible en catálogo de práctica ("ExpertBook")
        viewModel.consultarEquiposDisponiblesPorNombre("ExpertBook")
        val stateMantencion = viewModel.uiState.first { !it.isLoading && it.nombreFiltro == "ExpertBook" }
        assertTrue(stateMantencion.equiposDisponibles.isEmpty())
        assertTrue(stateMantencion.sinResultadosBusqueda)
    }

    @Test
    fun `Reglas locales de fecha y bloque se mantienen al consultar por nombre`() = runTest {
        val viewModel = DisponibilidadViewModel(
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            eduForalCatalogoDataSource = DefaultEduForalCatalogoDataSource()
        )

        // PROY-001 (Epson) está libre en Bloque 1 pero reservado en Bloque 2 el 2026-11-30
        viewModel.onFechaChanged("2026-11-30")
        viewModel.onBloqueChanged(1L)
        viewModel.consultarEquiposDisponiblesPorNombre("Epson")

        val stateBloque1 = viewModel.uiState.first { !it.isLoading && it.bloqueSeleccionadoId == 1L && it.nombreFiltro == "Epson" }
        assertEquals(1, stateBloque1.equiposDisponibles.size)

        // Al cambiar al Bloque 2, la regla local excluye el equipo aunque exista en el catálogo
        viewModel.onBloqueChanged(2L)
        val stateBloque2 = viewModel.uiState.first { !it.isLoading && it.bloqueSeleccionadoId == 2L && it.nombreFiltro == "Epson" }
        assertTrue(stateBloque2.equiposDisponibles.isEmpty())
    }

    @Test
    fun `Verificar que una consulta de disponibilidad por nombre NO crea ni asigna una reserva`() = runTest {
        val reservasInicialesCount = reservasActivas.size
        val viewModel = DisponibilidadViewModel(
            equipoRepository = fakeEquipoRepository,
            bloqueHorarioRepository = fakeBloqueRepository,
            eduForalCatalogoDataSource = DefaultEduForalCatalogoDataSource()
        )

        // Ejecutamos consulta de Caso 1 (equipo disponible) y Caso 2 (equipo que no aparece)
        viewModel.consultarEquiposDisponiblesPorNombre("ThinkPad")
        viewModel.uiState.first { !it.isLoading && it.nombreFiltro == "ThinkPad" }

        viewModel.consultarEquiposDisponiblesPorNombre("MacBook")
        viewModel.uiState.first { !it.isLoading && it.nombreFiltro == "MacBook" }

        // Verificación: la cantidad y estado de las reservas permanece intacto
        assertEquals(reservasInicialesCount, reservasActivas.size)
    }
}
