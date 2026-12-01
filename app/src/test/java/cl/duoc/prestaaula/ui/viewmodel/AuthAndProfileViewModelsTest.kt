package cl.duoc.prestaaula.ui.viewmodel

import cl.duoc.prestaaula.data.datastore.UserSession
import cl.duoc.prestaaula.data.local.entity.UsuarioEntity
import cl.duoc.prestaaula.domain.model.RolUsuario
import cl.duoc.prestaaula.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class AuthAndProfileViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `LoginViewModel valida campos, inicia sesion, maneja error y quickLoginDemo`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val docente = UsuarioEntity(1L, "14.567.890-2", "Carlos", "Gómez", "carlos.gomez@marcelapaz.cl", RolUsuario.DOCENTE, "hash")

        val vm = LoginViewModel(authRepo)
        vm.onEmailChanged("correo-malo")
        assertNotNull(vm.uiState.value.emailError)
        vm.onPasswordChanged("")
        assertNotNull(vm.uiState.value.passwordError)

        // Intentar login con errores no llama repositorio
        vm.login()
        assertNotNull(vm.uiState.value.emailError)

        // Login exitoso
        coEvery { authRepo.login("carlos.gomez@marcelapaz.cl", "Docente2026!") } returns Result.success(docente)
        vm.onEmailChanged("carlos.gomez@marcelapaz.cl")
        vm.onPasswordChanged("Docente2026!")
        vm.login()
        advanceUntilIdle()
        assertEquals(RolUsuario.DOCENTE, vm.uiState.value.loggedInRole)

        // Login con error de credenciales
        coEvery { authRepo.login("carlos.gomez@marcelapaz.cl", "Mala123!") } returns Result.failure(IllegalArgumentException("Credenciales inválidas"))
        vm.onPasswordChanged("Mala123!")
        vm.login()
        advanceUntilIdle()
        assertEquals("Credenciales inválidas", vm.uiState.value.errorMessage)
        vm.clearErrorMessage()
        assertNull(vm.uiState.value.errorMessage)

        // Quick login para los 4 roles
        coEvery { authRepo.login(any(), any()) } returns Result.failure(Exception("fallback"))
        for (rol in RolUsuario.values()) {
            vm.quickLoginDemo(rol)
            advanceUntilIdle()
            assertEquals(rol, vm.uiState.value.loggedInRole)
        }
    }

    @Test
    fun `RegisterViewModel valida todos los campos y registra usuario`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val vm = RegisterViewModel(authRepo)

        // Registro vacio produce errores en todos los campos
        vm.register()
        assertNotNull(vm.uiState.value.rutError)
        assertNotNull(vm.uiState.value.nombreError)
        assertNotNull(vm.uiState.value.apellidoError)
        assertNotNull(vm.uiState.value.emailError)

        // Completar con datos validos
        vm.onRutChanged("11111111-1")
        vm.onNombreChanged("Ana")
        vm.onApellidoChanged("Pérez")
        vm.onEmailChanged("ana.perez@marcelapaz.cl")
        vm.onRolChanged(RolUsuario.DOCENTE)
        vm.onPasswordChanged("Segura2026!")
        vm.onConfirmPasswordChanged("Diferente")
        assertNotNull(vm.uiState.value.confirmPasswordError)

        vm.onConfirmPasswordChanged("Segura2026!")
        assertNull(vm.uiState.value.confirmPasswordError)

        // Caso fallo del repositorio
        coEvery { authRepo.register(any(), any()) } returns Result.failure(IllegalArgumentException("Correo ya existe"))
        vm.register()
        advanceUntilIdle()
        assertEquals("Correo ya existe", vm.uiState.value.errorMessage)
        vm.clearErrorMessage()
        assertNull(vm.uiState.value.errorMessage)

        // Caso exito
        coEvery { authRepo.register(any(), any()) } returns Result.success(10L)
        vm.register()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isSuccess)
    }

    @Test
    fun `SplashViewModel distingue usuario autenticado y no autenticado`() = runTest {
        val authRepo = mockk<AuthRepository>()
        val activeSession = UserSession(1L, "14.567.890-2", "Carlos", "Gómez", "carlos@marcelapaz.cl", RolUsuario.DOCENTE, true)
        every { authRepo.currentSession } returns flowOf(activeSession)

        val vm1 = SplashViewModel(authRepo)
        vm1.checkSession()
        advanceUntilIdle()
        assertTrue(vm1.splashState.value is SplashState.Authenticated)

        every { authRepo.currentSession } returns flowOf(UserSession(0L, "", "", "", "", null, false))
        val vm2 = SplashViewModel(authRepo)
        vm2.checkSession()
        advanceUntilIdle()
        assertTrue(vm2.splashState.value is SplashState.Unauthenticated)
    }

    @Test
    fun `PerfilViewModel expone sesion y ejecuta logout`() = runTest {
        val authRepo = mockk<AuthRepository>(relaxed = true)
        val activeSession = UserSession(3L, "13.987.654-K", "Marcela", "Valenzuela", "marcela@marcelapaz.cl", RolUsuario.ENCARGADO_CRA, true)
        every { authRepo.currentSession } returns flowOf(activeSession)

        val vm = PerfilViewModel(authRepo)
        val job = launch { vm.currentSession.collect() }
        advanceUntilIdle()
        assertEquals("Marcela", vm.currentSession.value.nombre)

        var loggedOutCalled = false
        vm.logout { loggedOutCalled = true }
        advanceUntilIdle()
        assertTrue(loggedOutCalled)
        coVerify { authRepo.logout() }
        job.cancel()
    }
}
