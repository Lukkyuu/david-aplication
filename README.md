# PrestaAula — Sistema Móvil de Gestión de Préstamos CRA
**Colegio Marcela Paz** • Asignatura: DSY1105 Desarrollo de Aplicaciones Móviles (Duoc UC)  
**Evaluación Parcial 4 — App Móvil Integrada, Microservicios Spring Boot, API Externa, Tests ≥ 80% y APK Firmado**

---

## 1. Nombre del Proyecto
**PrestaAula** — Sistema Móvil de Gestión de Inventario, Reservas, Préstamos y Devoluciones del Centro de Recursos para el Aprendizaje (CRA) del Colegio Marcela Paz.

---

## 2. Integrantes y Colaboración
* **Integrantes**:
  * [Nombre Apellido 1]
  * [Nombre Apellido 2]
* **Número de Equipo**: [N]
* **Repositorio GitHub**: `https://github.com/Lukkyuu/david-aplication`
* **Planificación Trello**: [https://trello.com/b/PrestaAula-DSY1105](https://trello.com/b/PrestaAula-DSY1105) — Desglose completo de tarjetas distribuidas en [docs/TAREAS.md](docs/TAREAS.md).

---

## 3. Funcionalidades Implementadas

### Aplicación Móvil Android (Kotlin + Jetpack Compose + Material 3)
* **Autenticación y Navegación por Roles**: Inicio de sesión, registro con validación de RUT chileno (algoritmo Módulo 11), correo institucional `@marcelapaz.cl`, contraseñas seguras y sesión persistente con DataStore Preferences para 4 roles (`DOCENTE`, `ENCARGADO_CRA`, `UTP`, `ADMIN_FINANZAS`).
* **Gestión de Inventario CRA (CRUD Completo en Tiempo Real)**: Listado con búsqueda y filtros animados por tipo y estado, ficha de detalle con último docente responsable e historial completo, creación, edición y eliminación de equipos sincronizada en tiempo real con el microservicio `ms-equipos` y Room.
* **Consulta de Disponibilidad y Reservas**: Reglas de negocio completas (sin doble reserva en el mismo bloque/fecha, límite de 2 reservas activas por docente en el mismo bloque, plazo máximo de 14 días, vencimiento automático de reservas no retiradas) sincronizadas con `ms-prestamos`.
* **Flujo Rápido de Préstamos y Devoluciones CRA**: Escaneo de QR con CameraX + ML Kit, generación offline de QR con ZXing, captura fotográfica de evidencia con `FileProvider` (obligatoria si el equipo vuelve `DANADO`) y paso automático a `EN_MANTENCION`.
* **Consumo de APIs Externas vía Retrofit (sin interferir con datos locales ni microservicios)**:
  * **Nager.Date Public Holidays API (Chile)**: Muestra en `DocenteHomeScreen` los próximos feriados nacionales de Chile y muestra un aviso informativo en `ReservaFormScreen` si la fecha elegida corresponde a un feriado.
  * **Catálogo de Práctica EduForal**: Filtro de disponibilidad por nombre en `DisponibilidadScreen` (solo lectura, con respaldo local).
* **Reportes y Recursos Nativos**: Gráficos con Compose Canvas para UTP/Finanzas y notificaciones locales con `WorkManager`.

### Arquitectura Integrada (App Android + Microservicios Spring Boot + API Externa)
```mermaid
graph TD
    subgraph ANDROID ["App Móvil Android (Kotlin + Jetpack Compose + MVVM)"]
        UI[Screens & ViewModels]
        REPO[Repositorios Offline-First]
        ROOM[(Room SQLite + DataStore)]
        RETRO_MS[Retrofit Microservicios]
        RETRO_EXT[Retrofit API Externa]
    end

    subgraph BACKEND ["Microservicios Propios (Spring Boot 3 + Java 17)"]
        MS1[ms-equipos :8081]
        DB1[(H2 File DB: equipos_db)]
        MS2[ms-prestamos :8082]
        DB2[(H2 File DB: prestamos_db)]
    end

    subgraph EXTERNAL ["APIs Externas Públicas"]
        NAGER[Nager.Date Public Holidays CL]
        EDU[EduForal Catálogo Práctica]
    end

    UI --> REPO
    REPO --> ROOM
    REPO --> RETRO_MS
    UI --> RETRO_EXT
    RETRO_MS --> MS1
    RETRO_MS --> MS2
    MS1 --> DB1
    MS2 --> DB2
    RETRO_EXT --> NAGER
    RETRO_EXT --> EDU
```

---

## 4. Endpoints Utilizados (Microservicios Propios y API Externa)

### A. Microservicio `ms-equipos` (Spring Boot — `http://localhost:8081` / Emulador: `http://10.0.2.2:8081`)
| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/equipos/health` | Verifica estado del microservicio y total de equipos en BD H2. |
| `GET` | `/api/equipos` | Lista equipos con filtros opcionales `?query=&tipo=&estado=`. |
| `GET` | `/api/equipos/{id}` | Obtiene un equipo por ID. |
| `GET` | `/api/equipos/codigo/{codigo}` | Busca un equipo por código interno (ej. `NB-001`). |
| `POST` | `/api/equipos` | Crea un nuevo equipo validando código único. |
| `PUT` | `/api/equipos/{id}` | Actualiza los datos completos de un equipo. |
| `PATCH` | `/api/equipos/{id}/estado` | Cambia el estado (`DISPONIBLE`, `PRESTADO`, `EN_MANTENCION`, `DE_BAJA`). |
| `DELETE` | `/api/equipos/{id}` | Elimina un equipo del inventario. |
| `GET` | `/h2-console` | Consola web de la base de datos H2 (`jdbc:h2:file:./data/equipos_db`). |

### B. Microservicio `ms-prestamos` (Spring Boot — `http://localhost:8082` / Emulador: `http://10.0.2.2:8082`)
| Método | Endpoint | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/prestamos/health` | Verifica estado del microservicio y conteo de reservas/préstamos. |
| `GET` | `/api/reservas` | Lista reservas (filtros opcionales `?docenteId=&fecha=`). |
| `GET` | `/api/reservas/{id}` | Obtiene detalle de una reserva. |
| `POST` | `/api/reservas` | Crea reserva validando choque de bloque y límite de 2 por docente. |
| `PUT` | `/api/reservas/{id}` | Actualiza una reserva existente. |
| `PATCH` | `/api/reservas/{id}/cancelar` | Cancela una reserva activa. |
| `DELETE` | `/api/reservas/{id}` | Elimina una reserva. |
| `GET` | `/api/prestamos` | Lista préstamos (filtros opcionales `?activos=true&equipoId=&docenteId=`). |
| `POST` | `/api/prestamos` | Registra entrega/préstamo y marca la reserva asociada como `RETIRADA`. |
| `PUT` | `/api/prestamos/{id}/devolucion` | Registra devolución y valida observación obligatoria ante daños. |
| `DELETE` | `/api/prestamos/{id}` | Elimina un registro de préstamo. |
| `GET` | `/h2-console` | Consola web de la base de datos H2 (`jdbc:h2:file:./data/prestamos_db`). |

### C. APIs Externas Públicas (consumidas vía Retrofit)
| Servicio | Método | Endpoint | Uso en la Interfaz |
| :--- | :--- | :--- | :--- |
| **Nager.Date Public Holidays** | `GET` | `https://date.nager.at/api/v3/PublicHolidays/{year}/CL` | Muestra próximos feriados oficiales de Chile en `DocenteHomeScreen` y advierte si una fecha seleccionada en `ReservaFormScreen` es feriado. |
| **EduForal Catálogo Práctica** | `GET` | `https://eduforal.com/api/practica/catalogo/equipos?nombre={q}` | Filtro de disponibilidad por nombre en `DisponibilidadScreen` (solo lectura). |

---

## 5. Pasos para Ejecutar el Proyecto

### Requisitos Previos
* **JDK 17** (Eclipse Temurin / OpenJDK 17).
* **Android Studio** (Koala, Ladybug o superior) con Android SDK Platform 34.
* Emulador Android (API 26+) o dispositivo físico.

### Paso 1: Levantar los Microservicios Spring Boot (`backend/`)
Desde la carpeta `backend/` (incluye Gradle Wrapper, no requiere instalar Maven):
```powershell
cd backend
# Opción rápida (Windows PowerShell — levanta ambos servicios en ventanas separadas):
.\start-microservices.ps1

# O manualmente en dos terminales:
.\gradlew.bat :ms-equipos:bootRun      # Puerto 8081
.\gradlew.bat :ms-prestamos:bootRun    # Puerto 8082
```
Para ejecutar las pruebas de integración Spring Boot + H2 de ambos microservicios:
```bash
cd backend
./gradlew test
```

### Paso 2: Ejecutar la App Android en Android Studio
1. Abrir la carpeta raíz `PrestaAula` en Android Studio (el módulo raíz solo incluye `:app`).
2. Esperar sincronización de Gradle (`gradle/libs.versions.toml`).
3. Seleccionar un emulador API 34 (el emulador se conecta automáticamente a los microservicios locales mediante `10.0.2.2:8081` y `10.0.2.2:8082`).
4. Presionar **Run 'app'** (`Shift + F10`).

### Paso 3: Usuarios de Prueba para Defensa
| Rol | Email Institucional | Contraseña | Nombre Completo | RUT |
| :--- | :--- | :--- | :--- | :--- |
| **DOCENTE** | `carlos.gomez@marcelapaz.cl` | `Docente2026!` | Carlos Gómez Silva | 14.567.890-2 |
| **DOCENTE** | `maria.rodriguez@marcelapaz.cl` | `Docente2026!` | María Rodríguez Pinto | 16.234.567-8 |
| **ENCARGADO_CRA** | `marcela.valenzuela@marcelapaz.cl` | `Cra2026!Paz` | Marcela Valenzuela T. | 13.987.654-K |
| **UTP** | `patricia.lagos@marcelapaz.cl` | `Utp2026!Paz` | Patricia Lagos Fuente | 11.456.789-5 |
| **ADMIN_FINANZAS** | `roberto.munoz@marcelapaz.cl` | `Finanzas2026!` | Roberto Muñoz Castro | 12.345.678-5 |

### Paso 4: Pruebas Unitarias y Cobertura JaCoCo (≥ 80%)
Las pruebas unitarias están implementadas con **JUnit 4 + MockK + kotlinx-coroutines-test** cubriendo ViewModels, Repositorios, DataSources remotos (Microservicios y API Externa), Casos de Uso y Validadores:
```bash
./gradlew jacocoTestReport
```
* **Reporte HTML generado**: `app/build/reports/jacoco/jacocoTestReport/html/index.html`
* **Cobertura alcanzada sobre la lógica de negocio**: **89,52% en líneas** y **83,11% en instrucciones** (superando el mínimo exigido del 80%).

---

## 6. APK Firmado y Llave `.jks`

* **Archivo APK Firmado**: [`release/PrestaAula-v1.1.0-signed.apk`](release/PrestaAula-v1.1.0-signed.apk)
* **Llave Keystore generada**: [`keystore/prestaaula-release.jks`](keystore/prestaaula-release.jks)
* **Configuración técnica**: [`keystore/keystore.properties`](keystore/keystore.properties) y bloque `signingConfigs.create("release")` en [`app/build.gradle.kts`](app/build.gradle.kts).
* **Comando de generación**:
  ```bash
  ./gradlew assembleRelease
  ```
* **Verificación de firma digital**:
  ```bash
  apksigner verify --verbose release/PrestaAula-v1.1.0-signed.apk
  ```

![Evidencia APK Firmado y Llave JKS](docs/evidencia-apk-firmado.png)

---

## Checklist Pauta de Evaluación Parcial 4 (DSY1105)
- [x] **IE 3.1.1 (15%)**: App móvil Kotlin + Jetpack Compose completa con todas sus pantallas, formularios y CRUD sin errores de navegación ni ejecución.
- [x] **IE 3.1.2 (15%)**: Microservicios Spring Boot (`ms-equipos` y `ms-prestamos`) con base de datos H2 activa y endpoints REST funcionales.
- [x] **IE 3.1.3 (15%)**: Integración en tiempo real Android ↔ Microservicios Spring Boot vía Retrofit cubriendo operaciones CRUD desde la interfaz.
- [x] **IE 3.1.4 (15%)**: Consumo de API externa pública vía Retrofit (`Nager.Date` Feriados Chile + Catálogo EduForal) integrada visualmente sin interferir con datos locales ni microservicios.
- [x] **IE 3.2.1 (15%)**: Pruebas unitarias funcionales con JUnit 4 + MockK cubriendo **89,52% de líneas** (≥ 80% verificado con JaCoCo).
- [x] **IE 3.3.1 (10%)**: APK firmado generado (`release/PrestaAula-v1.1.0-signed.apk`) con keystore `.jks` y configuración en `app/build.gradle.kts`.
- [x] **IE 3.3.2 (15%)**: Documentación `README.md`, planificación Trello en `docs/TAREAS.md` y control de versiones en GitHub.
