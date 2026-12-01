package cl.duoc.prestaaula.data.remote

import cl.duoc.prestaaula.data.local.entity.EquipoEntity
import cl.duoc.prestaaula.data.local.entity.PrestamoEntity
import cl.duoc.prestaaula.data.local.entity.ReservaEntity
import cl.duoc.prestaaula.data.remote.external.DefaultFeriadosChileDataSource
import cl.duoc.prestaaula.data.remote.external.FeriadoChileDto
import cl.duoc.prestaaula.data.remote.external.FeriadosChileApiService
import cl.duoc.prestaaula.data.remote.microservice.DefaultMicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.EquipoRemoteDto
import cl.duoc.prestaaula.data.remote.microservice.EquiposMicroserviceApi
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceHealthDto
import cl.duoc.prestaaula.data.remote.microservice.PrestamoRemoteDto
import cl.duoc.prestaaula.data.remote.microservice.PrestamosMicroserviceApi
import cl.duoc.prestaaula.data.remote.microservice.ReservaRemoteDto
import cl.duoc.prestaaula.domain.model.EstadoDevolucion
import cl.duoc.prestaaula.domain.model.EstadoEquipo
import cl.duoc.prestaaula.domain.model.EstadoReserva
import cl.duoc.prestaaula.domain.model.TipoEquipo
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class MicroserviceAndExternalApiTest {

    private val equipoEjemplo = EquipoEntity(
        id = 1L,
        tipo = TipoEquipo.NOTEBOOK,
        marca = "Lenovo",
        modelo = "ThinkPad E14",
        codigoInterno = "NB-001",
        estado = EstadoEquipo.DISPONIBLE,
        observaciones = "OK"
    )

    @Test
    fun `DTOs remotos convierten correctamente a entidades y viceversa`() {
        val eqDto = EquipoRemoteDto.fromEntity(equipoEjemplo)
        assertEquals("NOTEBOOK", eqDto.tipo)
        assertEquals("NB-001", eqDto.codigoInterno)
        assertEquals(TipoEquipo.NOTEBOOK, eqDto.toEntity().tipo)

        // Fallback ante enums desconocidos
        val unknownEq = EquipoRemoteDto(null, "DESCONOCIDO", "X", "Y", "Z-1", "INVALIDO").toEntity()
        assertEquals(TipoEquipo.OTRO, unknownEq.tipo)
        assertEquals(EstadoEquipo.DISPONIBLE, unknownEq.estado)

        val resEntity = ReservaEntity(2L, 1L, 3L, "2° Medio", "2026-12-01", 1L, EstadoReserva.ACTIVA, 100L, "Obs")
        val resDto = ReservaRemoteDto.fromEntity(resEntity)
        assertEquals(EstadoReserva.ACTIVA, resDto.toEntity().estado)

        val presEntity = PrestamoEntity(3L, 1L, 2L, 5L, "3° Medio", 100L, 200L, EstadoDevolucion.BUENO, "Ok", "foto.jpg", 3L)
        val presDto = PrestamoRemoteDto.fromEntity(presEntity)
        assertEquals(EstadoDevolucion.BUENO, presDto.toEntity().estadoAlDevolver)
    }

    @Test
    fun `verificarSaludMicroservicios reporta ambos conectados, uno conectado y desconectados`() = runTest {
        val equiposApi = mockk<EquiposMicroserviceApi>()
        val prestamosApi = mockk<PrestamosMicroserviceApi>()
        val ds = DefaultMicroserviceSyncDataSource(equiposApi, prestamosApi)

        coEvery { equiposApi.health() } returns MicroserviceHealthDto("ms-equipos", "UP", 16)
        coEvery { prestamosApi.health() } returns MicroserviceHealthDto("ms-prestamos", "UP", null, 1, 4)
        val bothUp = ds.verificarSaludMicroservicios()
        assertTrue(bothUp.msEquiposOnline)
        assertTrue(bothUp.msPrestamosOnline)

        coEvery { prestamosApi.health() } throws RuntimeException("Connection refused")
        val onlyEquipos = ds.verificarSaludMicroservicios()
        assertTrue(onlyEquipos.msEquiposOnline)
        assertFalse(onlyEquipos.msPrestamosOnline)

        coEvery { equiposApi.health() } throws RuntimeException("Connection refused")
        coEvery { prestamosApi.health() } returns MicroserviceHealthDto("ms-prestamos", "UP")
        val onlyPrestamos = ds.verificarSaludMicroservicios()
        assertFalse(onlyPrestamos.msEquiposOnline)
        assertTrue(onlyPrestamos.msPrestamosOnline)

        coEvery { prestamosApi.health() } throws RuntimeException("Down")
        val noneUp = ds.verificarSaludMicroservicios()
        assertFalse(noneUp.msEquiposOnline)
        assertFalse(noneUp.msPrestamosOnline)
    }

    @Test
    fun `operaciones CRUD de DefaultMicroserviceSyncDataSource sincronizan y manejan modo offline`() = runTest {
        val equiposApi = mockk<EquiposMicroserviceApi>()
        val prestamosApi = mockk<PrestamosMicroserviceApi>()
        val ds = DefaultMicroserviceSyncDataSource(equiposApi, prestamosApi)

        val dto = EquipoRemoteDto.fromEntity(equipoEjemplo)
        coEvery { equiposApi.listarEquipos() } returns listOf(dto)
        coEvery { equiposApi.crearEquipo(any()) } returns dto
        coEvery { equiposApi.actualizarEquipo(1L, any()) } returns dto
        coEvery { equiposApi.actualizarEstado(1L, any()) } returns dto.copy(estado = "PRESTADO")
        coEvery { equiposApi.eliminarEquipo(1L) } returns Response.success(Unit)

        assertEquals(1, ds.obtenerEquiposRemotos().getOrThrow().size)
        assertEquals("NB-001", ds.sincronizarCrearEquipo(equipoEjemplo).getOrThrow().codigoInterno)
        assertEquals("NB-001", ds.sincronizarActualizarEquipo(equipoEjemplo).getOrThrow().codigoInterno)
        assertEquals(EstadoEquipo.PRESTADO, ds.sincronizarEstadoEquipo(1L, EstadoEquipo.PRESTADO).getOrThrow().estado)
        assertTrue(ds.sincronizarEliminarEquipo(1L).isSuccess)

        val reserva = ReservaEntity(10L, 1L, 2L, "4°A", "2026-12-05", 2L)
        val resDto = ReservaRemoteDto.fromEntity(reserva)
        coEvery { prestamosApi.crearReserva(any()) } returns resDto
        coEvery { prestamosApi.cancelarReserva(10L) } returns resDto.copy(estado = "CANCELADA")

        assertTrue(ds.sincronizarCrearReserva(reserva).isSuccess)
        assertEquals(EstadoReserva.CANCELADA, ds.sincronizarCancelarReserva(10L).getOrThrow().estado)

        val prestamo = PrestamoEntity(20L, 1L, 2L, 10L, "4°A")
        val presDto = PrestamoRemoteDto.fromEntity(prestamo)
        coEvery { prestamosApi.registrarPrestamo(any()) } returns presDto
        coEvery { prestamosApi.registrarDevolucion(20L, any()) } returns presDto.copy(estadoAlDevolver = "BUENO")

        assertTrue(ds.sincronizarRegistrarPrestamo(prestamo).isSuccess)
        assertEquals(
            EstadoDevolucion.BUENO,
            ds.sincronizarRegistrarDevolucion(20L, EstadoDevolucion.BUENO, "Bien", null, 3L).getOrThrow().estadoAlDevolver
        )

        // Modo offline no crashea y retorna Result.failure
        coEvery { equiposApi.listarEquipos() } throws RuntimeException("Timeout")
        coEvery { equiposApi.crearEquipo(any()) } throws RuntimeException("Timeout")
        coEvery { equiposApi.actualizarEquipo(any(), any()) } throws RuntimeException("Timeout")
        coEvery { equiposApi.actualizarEstado(any(), any()) } throws RuntimeException("Timeout")
        coEvery { equiposApi.eliminarEquipo(any()) } throws RuntimeException("Timeout")
        coEvery { prestamosApi.crearReserva(any()) } throws RuntimeException("Timeout")
        coEvery { prestamosApi.cancelarReserva(any()) } throws RuntimeException("Timeout")
        coEvery { prestamosApi.registrarPrestamo(any()) } throws RuntimeException("Timeout")
        coEvery { prestamosApi.registrarDevolucion(any(), any()) } throws RuntimeException("Timeout")

        assertTrue(ds.obtenerEquiposRemotos().isFailure)
        assertTrue(ds.sincronizarCrearEquipo(equipoEjemplo).isFailure)
        assertTrue(ds.sincronizarActualizarEquipo(equipoEjemplo).isFailure)
        assertTrue(ds.sincronizarEstadoEquipo(1L, EstadoEquipo.DISPONIBLE).isFailure)
        assertTrue(ds.sincronizarEliminarEquipo(1L).isFailure)
        assertTrue(ds.sincronizarCrearReserva(reserva).isFailure)
        assertTrue(ds.sincronizarCancelarReserva(10L).isFailure)
        assertTrue(ds.sincronizarRegistrarPrestamo(prestamo).isFailure)
        assertTrue(ds.sincronizarRegistrarDevolucion(20L, EstadoDevolucion.BUENO, "", null, 3L).isFailure)
    }

    @Test
    fun `FeriadosChileDataSource consulta API externa, usa cache y busca feriado por fecha`() = runTest {
        val api = mockk<FeriadosChileApiService>()
        coEvery { api.getFeriadosChile(2026) } returns listOf(
            FeriadoChileDto("2026-01-01", "Año Nuevo", "New Year's Day"),
            FeriadoChileDto("2026-12-08", "Inmaculada Concepción", "Immaculate Conception"),
            FeriadoChileDto("2026-12-25", "Navidad", "Christmas Day")
        )

        val ds = DefaultFeriadosChileDataSource(api)
        val proximos = ds.obtenerProximosFeriados("2026-12-01", limite = 3).getOrThrow()
        assertEquals(2, proximos.size)
        assertEquals("2026-12-08", proximos[0].date)

        // Segunda llamada debe usar cache (solo 1 invocacion al API)
        val navidad = ds.buscarFeriadoEnFecha("2026-12-25")
        assertNotNull(navidad)
        assertEquals("Navidad", navidad?.localName)
        assertNull(ds.buscarFeriadoEnFecha("2026-12-10"))
        assertNull(ds.buscarFeriadoEnFecha("fecha-invalida"))

        coVerify(exactly = 1) { api.getFeriadosChile(2026) }
    }

    @Test
    fun `FeriadosChileDataSource maneja error de red limpiamente`() = runTest {
        val api = mockk<FeriadosChileApiService>()
        coEvery { api.getFeriadosChile(any()) } throws RuntimeException("Sin internet")
        val ds = DefaultFeriadosChileDataSource(api)

        assertTrue(ds.obtenerProximosFeriados("2026-12-01").isFailure)
        assertNull(ds.buscarFeriadoEnFecha("2026-12-25"))
    }

    @Test
    fun `DefaultEduForalCatalogoDataSource consume API remota y aplica respaldo local`() = runTest {
        val api = mockk<EduForalApiService>()
        coEvery { api.consultarEquiposDisponiblesPorNombre("ThinkPad") } returns listOf(
            CatalogoPracticaItemDto(1L, "NB-001", "Notebook Lenovo ThinkPad", "NOTEBOOK", "Lenovo", "ThinkPad", true),
            CatalogoPracticaItemDto(5L, "NB-005", "Notebook Asus ExpertBook", "NOTEBOOK", "Asus", "ExpertBook", false)
        )
        val ds = DefaultEduForalCatalogoDataSource(api)
        val res = ds.consultarDisponiblesPorNombre("ThinkPad")
        assertEquals(1, res.size)
        assertEquals("NB-001", res[0].codigo)

        // Fallback cuando falla red
        coEvery { api.consultarEquiposDisponiblesPorNombre("Epson") } throws RuntimeException("Offline")
        val fallback = ds.consultarDisponiblesPorNombre("Epson")
        assertTrue(fallback.any { it.codigo == "PROY-001" })

        // Excluir si esta no disponible en catalogo remoto
        val noDisp = listOf(CatalogoPracticaItemDto(1L, "NB-001", "ThinkPad", "NOTEBOOK", "Lenovo", "ThinkPad E14", false))
        assertFalse(ds.coincideConFiltroCatalogo(equipoEjemplo, "ThinkPad", noDisp))
        assertTrue(ds.coincideConFiltroCatalogo(equipoEjemplo, "ThinkPad", null))
    }
}
