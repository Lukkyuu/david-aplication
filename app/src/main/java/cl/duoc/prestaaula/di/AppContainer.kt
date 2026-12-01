package cl.duoc.prestaaula.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.prestaaula.data.datastore.UserSessionDataStore
import cl.duoc.prestaaula.data.local.PrestaAulaDatabase
import cl.duoc.prestaaula.data.local.transaction.RoomTransactionRunner
import cl.duoc.prestaaula.data.local.transaction.TransactionRunner
import cl.duoc.prestaaula.data.remote.DefaultEduForalCatalogoDataSource
import cl.duoc.prestaaula.data.remote.EduForalApiService
import cl.duoc.prestaaula.data.remote.EduForalCatalogoDataSource
import cl.duoc.prestaaula.data.remote.external.DefaultFeriadosChileDataSource
import cl.duoc.prestaaula.data.remote.external.FeriadosChileApiService
import cl.duoc.prestaaula.data.remote.external.FeriadosChileDataSource
import cl.duoc.prestaaula.data.remote.microservice.DefaultMicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.EquiposMicroserviceApi
import cl.duoc.prestaaula.data.remote.microservice.MicroserviceSyncDataSource
import cl.duoc.prestaaula.data.remote.microservice.PrestamosMicroserviceApi
import cl.duoc.prestaaula.data.repository.AuthRepositoryImpl
import cl.duoc.prestaaula.data.repository.BloqueHorarioRepositoryImpl
import cl.duoc.prestaaula.data.repository.EquipoRepositoryImpl
import cl.duoc.prestaaula.data.repository.PrestamoRepositoryImpl
import cl.duoc.prestaaula.data.repository.ReservaRepositoryImpl
import cl.duoc.prestaaula.data.seed.DatabaseSeeder
import cl.duoc.prestaaula.domain.repository.AuthRepository
import cl.duoc.prestaaula.domain.repository.BloqueHorarioRepository
import cl.duoc.prestaaula.domain.repository.EquipoRepository
import cl.duoc.prestaaula.domain.repository.PrestamoRepository
import cl.duoc.prestaaula.domain.repository.ReservaRepository
import cl.duoc.prestaaula.domain.usecase.RegistrarDevolucionUseCase
import cl.duoc.prestaaula.domain.usecase.RegistrarPrestamoUseCase
import cl.duoc.prestaaula.domain.usecase.ReservarEquipoUseCase
import cl.duoc.prestaaula.domain.usecase.VencerReservasUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Contenedor de Inyección de Dependencias manual para PrestaAula.
 * Proporciona instancias únicas de repositorios, base de datos y servicios.
 * Se justifica su uso frente a Hilt para facilitar la explicación técnica en la defensa académica.
 */
interface AppContainer {
    val database: PrestaAulaDatabase
    val transactionRunner: TransactionRunner
    val sessionDataStore: UserSessionDataStore
    val authRepository: AuthRepository
    val equipoRepository: EquipoRepository
    val reservaRepository: ReservaRepository
    val prestamoRepository: PrestamoRepository
    val bloqueHorarioRepository: BloqueHorarioRepository
    val eduForalApiService: EduForalApiService
    val eduForalCatalogoDataSource: EduForalCatalogoDataSource
    val equiposMicroserviceApi: EquiposMicroserviceApi
    val prestamosMicroserviceApi: PrestamosMicroserviceApi
    val microserviceSyncDataSource: MicroserviceSyncDataSource
    val feriadosChileApiService: FeriadosChileApiService
    val feriadosChileDataSource: FeriadosChileDataSource

    val reservarEquipoUseCase: ReservarEquipoUseCase
    val registrarPrestamoUseCase: RegistrarPrestamoUseCase
    val registrarDevolucionUseCase: RegistrarDevolucionUseCase
    val vencerReservasUseCase: VencerReservasUseCase
}

class DefaultAppContainer(private val context: Context) : AppContainer {

    override val database: PrestaAulaDatabase by lazy {
        Room.databaseBuilder(
            context,
            PrestaAulaDatabase::class.java,
            "prestaaula.db"
        ).addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    DatabaseSeeder.seedDatabaseIfEmpty(database)
                }
            }
        }).build().also { dbInstance ->
            CoroutineScope(Dispatchers.IO).launch {
                DatabaseSeeder.seedDatabaseIfEmpty(dbInstance)
            }
        }
    }

    override val transactionRunner: TransactionRunner by lazy {
        RoomTransactionRunner(database)
    }

    override val sessionDataStore: UserSessionDataStore by lazy {
        UserSessionDataStore(context)
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            usuarioDao = database.usuarioDao(),
            sessionDataStore = sessionDataStore
        )
    }

    override val equiposMicroserviceApi: EquiposMicroserviceApi by lazy {
        EquiposMicroserviceApi.create()
    }

    override val prestamosMicroserviceApi: PrestamosMicroserviceApi by lazy {
        PrestamosMicroserviceApi.create()
    }

    override val microserviceSyncDataSource: MicroserviceSyncDataSource by lazy {
        DefaultMicroserviceSyncDataSource(
            equiposApi = equiposMicroserviceApi,
            prestamosApi = prestamosMicroserviceApi
        )
    }

    override val feriadosChileApiService: FeriadosChileApiService by lazy {
        FeriadosChileApiService.create()
    }

    override val feriadosChileDataSource: FeriadosChileDataSource by lazy {
        DefaultFeriadosChileDataSource(apiService = feriadosChileApiService)
    }

    override val equipoRepository: EquipoRepository by lazy {
        EquipoRepositoryImpl(
            equipoDao = database.equipoDao(),
            syncDataSource = microserviceSyncDataSource
        )
    }

    override val reservaRepository: ReservaRepository by lazy {
        ReservaRepositoryImpl(
            reservaDao = database.reservaDao(),
            equipoDao = database.equipoDao(),
            transactionRunner = transactionRunner,
            usuarioDao = database.usuarioDao(),
            context = context,
            syncDataSource = microserviceSyncDataSource
        )
    }

    override val eduForalApiService: EduForalApiService by lazy {
        EduForalApiService.create()
    }

    override val eduForalCatalogoDataSource: EduForalCatalogoDataSource by lazy {
        DefaultEduForalCatalogoDataSource(apiService = eduForalApiService)
    }

    override val prestamoRepository: PrestamoRepository by lazy {
        PrestamoRepositoryImpl(
            prestamoDao = database.prestamoDao(),
            equipoDao = database.equipoDao(),
            reservaDao = database.reservaDao(),
            transactionRunner = transactionRunner,
            syncDataSource = microserviceSyncDataSource
        )
    }

    override val bloqueHorarioRepository: BloqueHorarioRepository by lazy {
        BloqueHorarioRepositoryImpl(
            bloqueHorarioDao = database.bloqueHorarioDao(),
            disponibilidadDocenteDao = database.disponibilidadDocenteDao()
        )
    }

    override val reservarEquipoUseCase: ReservarEquipoUseCase by lazy {
        ReservarEquipoUseCase(reservaRepository, equipoRepository)
    }

    override val registrarPrestamoUseCase: RegistrarPrestamoUseCase by lazy {
        RegistrarPrestamoUseCase(prestamoRepository)
    }

    override val registrarDevolucionUseCase: RegistrarDevolucionUseCase by lazy {
        RegistrarDevolucionUseCase(prestamoRepository)
    }

    override val vencerReservasUseCase: VencerReservasUseCase by lazy {
        VencerReservasUseCase(reservaRepository)
    }
}
