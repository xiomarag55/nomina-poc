# nomina-poc

POC de procesamiento de novedades de nómina (horas extra) diseñado para escalar a producción real.

## Stack

| Tecnología | Versión | Rol |
|---|---|---|
| Java | 17 | Lenguaje base |
| Spring Boot | 4.0.5 | Framework principal |
| Spring Batch | 5.x (vía Boot) | Procesamiento masivo por chunks |
| Spring Data JPA | — | Acceso a datos |
| Flyway | 10.x (vía Boot) | Migraciones de BD versionadas |
| PostgreSQL | — | BD de producción |
| H2 | — | BD en memoria para desarrollo |
| Spring Boot Actuator | — | Health checks, métricas, observabilidad |
| Resilience4j | 2.2.0 | Circuit Breaker y Retry para APIs externas |
| Lombok | — | Reducción de boilerplate |

---

## Arquitectura

El proyecto sigue **Arquitectura Hexagonal (Ports & Adapters)**. El dominio no depende de ningún framework ni tecnología de infraestructura. Las dependencias siempre apuntan hacia adentro.

```
┌─────────────────────────────────────────────────────────────────┐
│                        INFRAESTRUCTURA                          │
│                                                                 │
│  ┌─────────────────┐              ┌──────────────────────────┐  │
│  │  ADAPTADORES IN  │              │     ADAPTADORES OUT      │  │
│  │                 │              │                          │  │
│  │ • REST API       │              │ • OvertimeRepositoryAdap │  │
│  │ • Spring Batch   │              │ • RejectedRepositoryAdap │  │
│  │   (CSV reader)   │              │ • CsvErrorLogAdapter     │  │
│  │ • TenantFilter   │              │ • ResilientClientAdapter │  │
│  └────────┬────────┘              └──────────────┬───────────┘  │
│           │                                      │              │
│    ┌──────▼──────────────────────────────────────▼──────┐       │
│    │               CAPA DE APLICACIÓN                   │       │
│    │         OvertimeApplicationService                 │       │
│    │       (orquestación de casos de uso)               │       │
│    └──────────────────────┬──────────────────────────────┘       │
│                           │                                     │
│          ┌────────────────▼────────────────────┐                │
│          │              DOMINIO                │                │
│          │                                     │                │
│          │  Modelos: OvertimeEntry             │                │
│          │           DisabilityEntry           │                │
│          │           RejectedOvertimeEntry     │                │
│          │                                     │                │
│          │  Puertos: OvertimeRepository        │                │
│          │           RejectedOvertimeRepository│                │
│          │           NoveltyValidator          │                │
│          │           NoveltyEntry              │                │
│          │           ExternalClientPort        │                │
│          │           ErrorLogPort              │                │
│          │                                     │                │
│          │  Servicios: OvertimeValidationSvc   │                │
│          │             DisabilityValidationSvc │                │
│          └─────────────────────────────────────┘                │
└─────────────────────────────────────────────────────────────────┘
```

### Estructura de paquetes

```
com.gigha.nomina
├── domain
│   ├── model           → Entidades y value objects del dominio
│   │   ├── OvertimeEntry
│   │   ├── OvertimeType (enum)
│   │   ├── DisabilityEntry
│   │   ├── DisabilityType (enum)
│   │   ├── OvertimeCsvRow
│   │   ├── RejectedOvertimeEntry
│   │   └── ValidationResult
│   └── port            → Interfaces (puertos de entrada/salida) y servicios de dominio
│       ├── NoveltyEntry          ← contrato base de novedades
│       ├── NoveltyValidator      ← Strategy de validación
│       ├── OvertimeValidationService
│       ├── DisabilityValidationService
│       ├── OvertimeRepository
│       ├── RejectedOvertimeRepository
│       ├── ErrorLogPort
│       └── ExternalClientPort
│
├── application
│   ├── OvertimeApplicationService   → Orquestación de casos de uso
│   └── dto
│       ├── OvertimeProcessResponse
│       └── ServiceStatusResponse
│
└── infrastructure
    ├── adapter
    │   ├── in
    │   │   └── api
    │   │       └── OvertimeController     → Adaptador HTTP de entrada
    │   └── out
    │       ├── persistence
    │       │   ├── OvertimeEntryEntity
    │       │   ├── OvertimeEntryJpaRepository
    │       │   ├── OvertimeRepositoryAdapter
    │       │   ├── RejectedOvertimeEntryJpaRepository
    │       │   └── RejectedOvertimeRepositoryAdapter
    │       ├── errorlog
    │       │   └── CsvErrorLogAdapter
    │       └── client
    │           └── ResilientExternalClientAdapter
    ├── batch
    │   ├── BatchJobConfig
    │   ├── OvertimeBatchItemProcessor
    │   ├── OvertimeBatchItemWriter
    │   ├── ProcessedEntry           → sealed interface (válido | rechazado)
    │   └── TenantAwareTaskDecorator
    ├── config
    │   └── DomainConfig             → @Bean de servicios de dominio + ValidatorRegistry
    └── multitenancy
        ├── TenantContext            → ThreadLocal por request
        └── TenantFilter             → Extrae X-Tenant-Id del header HTTP
```

---

## Decisiones de diseño y su justificación estratégica

### 1. Arquitectura Hexagonal — Base de todo lo demás

**Por qué:** El núcleo del negocio (validaciones, modelos, reglas de nómina) no cambia cuando cambia la tecnología. Con Hexagonal, podemos:
- Cambiar de PostgreSQL a cualquier otra BD sin tocar el dominio.
- Agregar un adaptador SFTP, Kafka o webhook sin modificar la lógica de validación.
- Testear el dominio en aislamiento total, sin levantar Spring.

**Cómo se ve en el código:** `OvertimeValidationService`, `DisabilityValidationService` y todos los `*Repository` son interfaces en el paquete `domain/port`. Ningún import de Spring, JPA o HTTP aparece en el dominio.

---

### 2. Spring Batch — Escalabilidad a cientos de miles de registros

**El problema:** Una llamada REST síncrona que carga 500.000 filas en memoria es un timeout esperando ocurrir. El hilo HTTP bloquea, la memoria explota y no hay forma de reanudar si falla a mitad.

**La solución:** Spring Batch procesa en **chunks transaccionales**:

```
CSV (500k filas)
  └─► FlatFileItemReader (lee chunk de 100)
        └─► OvertimeBatchItemProcessor (valida cada fila)
              └─► OvertimeBatchItemWriter (saveAll del chunk → 1 INSERT por 100 filas)
                    └─► repite hasta el final
```

- Si un chunk falla, solo se revierte ese chunk, no todo el archivo.
- `chunk-size` es configurable por entorno (`app.batch.chunk-size`).
- El Job corre de forma **asíncrona**: el endpoint `/batch` responde en milisegundos con un `jobId` y el procesamiento continúa en background.
- `TenantAwareTaskDecorator` propaga el `TenantContext` del hilo HTTP al hilo del Job.
- Para escalar más se añade `PartitionStep` (paralelismo horizontal por rangos del archivo).

**Flujo asíncrono:**
```
POST /api/overtime/batch  →  { "jobId": 42, "status": "STARTED" }
GET  /api/overtime/batch/42  →  { "status": "COMPLETED", "exitCode": "COMPLETED" }
```

---

### 3. Multi-tenancy — Cientos de clientes aislados

**El problema:** Sin aislamiento de tenant, el cliente A puede ver (o contaminar) los datos del cliente B. Es un defecto de seguridad y corrección fundamental.

**La solución:** Row-level tenancy con propagación automática por `ThreadLocal`:

```
HTTP Request (X-Tenant-Id: acme-corp)
  └─► TenantFilter.doFilter()
        └─► TenantContext.set("acme-corp")
              └─► OvertimeController → ApplicationService
                    └─► OvertimeRepositoryAdapter.findAll()
                          └─► jpaRepository.findByTenantId("acme-corp")
              └─► TenantContext.clear()  // siempre en el finally
```

- Todas las tablas tienen columna `tenant_id NOT NULL` + índice.
- Los adaptadores inyectan `TenantContext.get()` automáticamente en cada query — ningún servicio de aplicación ni controlador necesita conocer el tenant explícitamente.
- Evolución posible: migrar a **schema-per-tenant** en PostgreSQL cambiando únicamente los adaptadores, sin tocar el dominio.

**Requisito del header:**
```
X-Tenant-Id: nombre-del-cliente
```

Un request sin este header recibe `400 Bad Request`.

---

### 4. Strategy Pattern (NoveltyValidator) — Extensibilidad para nuevos tipos de novedades

**El problema:** Si el código de validación y procesamiento estuviera acoplado a "horas extra", añadir "incapacidades" requeriría duplicar el 80% de la lógica.

**La solución:** Cada tipo de novedad es una implementación independiente de `NoveltyValidator`:

```java
// Para añadir Bonos de nómina:
public class BonusValidationService implements NoveltyValidator {
    @Override public String noveltyType() { return "BONUS"; }
    @Override public ValidationResult validate(String[] rawFields) { ... }
    @Override public NoveltyEntry parse(String[] rawFields, String tenantId) { ... }
}

// Declarar el @Bean en DomainConfig — el registro lo detecta automáticamente
@Bean
public BonusValidationService bonusValidationService() {
    return new BonusValidationService();
}
```

El `NoveltyValidatorRegistry` (un `Map<String, NoveltyValidator>` autoinyectado) recoge todos los validadores disponibles en el contexto de Spring. No hay `if/else` ni `switch` para decidir qué validador usar.

---

### 5. Flyway — Migraciones de BD bajo control de versión

**El problema:** `ddl-auto: update` en producción modifica el schema en caliente, sin revisión, sin historial, sin forma de revertir. Es una bomba de tiempo.

**La solución:**
- `ddl-auto: none` en todos los entornos.
- Flyway ejecuta migraciones versionadas en `db/migration/V*.sql`.
- Cada cambio de schema es un commit revisable con código fuente.
- Funciona igual en H2 (dev) y PostgreSQL (prod).

```
db/migration/
  V1__create_application_tables.sql   ← estado inicial con tenant_id
  V2__add_bonus_table.sql             ← futura migración de Bonos
```

---

### 6. Resilience4j — Conexiones robustas con APIs externas

**El problema:** Si la API de un cliente A está caída, no debe bloquear ni ralentizar el procesamiento del cliente B.

**La solución:** `ResilientExternalClientAdapter` con dos capas de protección:

```
@CircuitBreaker: Si >50% de llamadas fallan en 10 requests → circuito abierto 30s
@Retry:          Antes de fallar, reintenta 3 veces con 1s de espera
Fallback:        Devuelve lista vacía y registra el warning — el sistema no cae
```

La configuración de umbral y tiempos vive en `application.yml`, ajustable por entorno sin redespliegue.

---

### 7. Spring Boot Actuator — Observabilidad para cloud

Los endpoints de salud son obligatorios para que Kubernetes pueda gestionar el ciclo de vida del pod:

```
GET /actuator/health    → liveness probe (¿está vivo el proceso?)
GET /actuator/metrics   → métricas para Prometheus/Grafana
GET /actuator/batch     → estado de los Jobs de Batch
```

---

## Cómo ejecutar

### Desarrollo (H2 en memoria)

```bash
mvn spring-boot:run
```

- H2 console disponible en: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:nominadb`

### Producción (PostgreSQL)

```bash
mvn spring-boot:run -Dspring.profiles.active=prod \
  -DDB_URL=jdbc:postgresql://host:5432/nomina \
  -DDB_USER=usuario \
  -DDB_PASSWORD=clave
```

Las credenciales deben provenir de variables de entorno o un gestor de secretos (Azure Key Vault, AWS Secrets Manager).

### Docker / Cloud

```bash
mvn clean package -DskipTests
java -jar target/nomina-poc-0.0.1-SNAPSHOT.jar \
     --spring.profiles.active=prod \
     --DB_URL=${DB_URL} \
     --DB_USER=${DB_USER} \
     --DB_PASSWORD=${DB_PASSWORD}
```

---

## API Reference

### Procesamiento

| Método | Endpoint | Descripción | Header requerido |
|---|---|---|---|
| `POST` | `/api/overtime/process` | Síncrono — volúmenes pequeños / testing | `X-Tenant-Id` |
| `POST` | `/api/overtime/batch` | Asíncrono con Spring Batch — producción | `X-Tenant-Id` |
| `GET` | `/api/overtime/batch/{jobId}` | Estado de un Job Batch | `X-Tenant-Id` |

### Consultas

| Método | Endpoint | Descripción | Header requerido |
|---|---|---|---|
| `GET` | `/api/overtime/clean` | Registros válidos del tenant actual | `X-Tenant-Id` |
| `GET` | `/api/overtime/rejected` | Registros rechazados del tenant actual | `X-Tenant-Id` |
| `GET` | `/api/overtime/status` | Conteos del tenant actual | `X-Tenant-Id` |

### Ejemplo: flujo batch completo

```bash
# 1. Disparar el Job (responde inmediatamente)
curl -X POST http://localhost:8080/api/overtime/batch \
  -H "X-Tenant-Id: acme-corp" \
  -F "file=@novedades.csv"

# Respuesta:
# { "jobId": 1, "status": "STARTED" }

# 2. Consultar el estado (polling)
curl http://localhost:8080/api/overtime/batch/1 \
  -H "X-Tenant-Id: acme-corp"

# Respuesta cuando termina:
# { "jobId": 1, "status": "COMPLETED", "exitCode": "COMPLETED", ... }
```

### Formato del CSV

```csv
documento,tipo_he,cantidad_horas,fecha_reporte
12345678,HE_DIURNA,8.00,2025-04-01
98765432,HE_NOCTURNA,4.50,2025-04-01
11111111,TIPO_INVALIDO,0,2025-04-01
```

Tipos de hora extra válidos: `HE_DIURNA`, `HE_NOCTURNA`, `HE_DOMINICAL`, `HE_FESTIVA`

---

## Reglas de validación

| Campo | Regla |
|---|---|
| `documento` | No vacío |
| `tipo_he` | Debe ser uno de los 4 tipos permitidos |
| `cantidad_horas` | Número válido y mayor a 0 (acepta coma como separador decimal) |
| `fecha_reporte` | No vacío, formato `yyyy-MM-dd` |

Los registros que no superan alguna regla se guardan en `rejected_entries` con el detalle del error y se registran también en un archivo CSV de errores en `output/`.

---

## Roadmap de evolución

### Para añadir un nuevo tipo de novedad (ej. Bonos)

1. Crear `BonusEntry implements NoveltyEntry` en `domain/model/`
2. Crear `BonusValidationService implements NoveltyValidator` en `domain/port/`
3. Declarar `@Bean` en `DomainConfig`
4. Crear migración Flyway `V2__add_bonus_table.sql`

**No se modifica ningún archivo existente.**

### Para escalar el procesamiento

- Aumentar `app.batch.chunk-size` para chunks más grandes.
- Añadir `PartitionStep` en `BatchJobConfig` para procesar el archivo en paralelo por rangos.
- Desplegar múltiples réplicas — Spring Batch usa la BD como coordinador y previene ejecuciones duplicadas.

### Para conectar APIs de clientes

- Implementar `ExternalClientPort` con el protocolo del cliente (REST, SFTP, Kafka).
- El Circuit Breaker y Retry ya están configurados en `application.yml`.
- Cada cliente puede tener su propia configuración de Resilience4j por tenant.

### Para separar schemas por cliente (schema-per-tenant)

Actualmente row-level tenancy (columna `tenant_id`). Si algún cliente requiere aislamiento total:
1. Cambiar `OvertimeRepositoryAdapter` para usar el schema del tenant en el `DataSource`.
2. El dominio y la capa de aplicación no cambian.
