  # Axiz Payment Processing PoC

PoC profesional de un microservicio REST para **payment processing** en una fintech, implementado con **Java 25**, **Spring Boot 4**, **arquitectura hexagonal**, **DDD**, **PostgreSQL**, **Flyway** e **InfluxDB**.

La PoC modela un flujo mínimo de pagos: consultar comercios, autorizar pagos, capturar pagos aprobados y consultar métricas operativas de procesamiento almacenadas en InfluxDB.

# Funcionalidad

El servicio simula el procesamiento de pagos de una fintech. La operación principal es la autorización de un pago contra un procesador/acquirer simulado. Cada autorización se persiste en PostgreSQL y además genera una medición time-series en InfluxDB para análisis operativo.

InfluxDB se usa para un caso donde sí aplica en payment processing: **observabilidad y analítica temporal de eventos de pago**, por ejemplo cantidad de autorizaciones, aprobaciones, rechazos, capturas, monto autorizado y latencia promedio por comercio en ventanas de tiempo.

El alcance de negocio de la PoC es intencionalmente acotado:

- Consultar comercios activos precargados.
- Autorizar pagos con reglas determinísticas de riesgo, límite y método de pago.
- Capturar pagos previamente autorizados.
- Consultar métricas time-series agregadas desde InfluxDB.

# Decisiones técnicas

| Decisión | Selección | Sustento |
|---|---:|---|
| Lenguaje | Java 25 | Versión solicitada para validar una base moderna sobre JVM. |
| Framework | Spring Boot 4.1.0 | Spring Boot 4.1.0 declara compatibilidad hasta Java 26, por lo que Java 25 es válido. |
| REST | Spring MVC con `spring-boot-starter-webmvc` | En Spring Boot 4 los starters son más modulares y MVC usa starter específico. |
| Persistencia transaccional | PostgreSQL + JDBC | Suficiente para la PoC y evita complejidad innecesaria de ORM. |
| Migraciones y seed relacional | Flyway | Única fuente para schema y datos base; no se duplican scripts de carga SQL. |
| Time-series | InfluxDB 2.x + Java client | Se usa para métricas temporales de pagos: latencia, aprobaciones, rechazos y montos. |
| Broker | No incluido | No es necesario para probar el concepto solicitado; agregar Kafka/RabbitMQ sería sobre-ingeniería. |

# Estructura del proyecto

```text
axiz-payment-processing-poc/
├── infraestructura/
│   ├── docker-compose.yml
│   ├── .env
│   └── http/
│       ├── payment-processing.http
│       └── responses/
│           ├── authorization-approved.example.json
│           └── metrics-summary.example.json
├── datasets/
│   ├── payment-authorizations.jsonl
│   └── load-payment-dataset.py
├── src/
│   ├── main/
│   │   ├── java/pe/axiz/paymentprocessing/
│   │   │   ├── application/
│   │   │   ├── domain/
│   │   │   └── infrastructure/
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/
│   │           ├── V1__create_payment_processing_schema.sql
│   │           └── V2__seed_merchants.sql
│   └── test/java/pe/axiz/paymentprocessing/
├── pom.xml
└── README.md
```

# Arquitectura

```mermaid
flowchart LR
    Client[Cliente REST / IntelliJ HTTP / curl] --> Controller[Inbound REST Controllers]
    Controller --> App[Application Service]
    App --> Domain[Dominio DDD\nPayment, Merchant, Money]
    App --> ProcessorPort[PaymentProcessorPort]
    App --> PaymentRepoPort[PaymentRepository]
    App --> MerchantRepoPort[MerchantRepository]
    App --> MetricsPort[PaymentMetricsPort]

    ProcessorPort --> SimProcessor[Simulated Payment Processor Adapter]
    PaymentRepoPort --> JdbcPayment[JdbcPaymentRepository]
    MerchantRepoPort --> JdbcMerchant[JdbcMerchantRepository]
    MetricsPort --> InfluxAdapter[InfluxPaymentMetricsAdapter]

    JdbcPayment --> Postgres[(PostgreSQL)]
    JdbcMerchant --> Postgres
    InfluxAdapter --> Influx[(InfluxDB)]
    Flyway[Flyway migrations] --> Postgres
```

# Diseño DDD y hexagonal

```text
domain/
├── model/                  # Entidades, Value Objects y reglas de negocio puras
│   ├── Payment.java         # Aggregate root de pago
│   ├── Merchant.java        # Comercio fintech
│   ├── Money.java           # Value Object monetario
│   ├── ProcessorDecision.java
│   ├── PaymentMethod.java
│   ├── PaymentStatus.java
│   └── DomainException.java
└── port/out/               # Puertos de salida del dominio/aplicación
    ├── PaymentRepository.java
    ├── MerchantRepository.java
    ├── PaymentProcessorPort.java
    └── PaymentMetricsPort.java
```

```text
application/
├── PaymentApplicationService.java   # Orquesta casos de uso y transacciones
├── command/                         # Comandos de entrada de aplicación
└── query/                           # Respuestas y proyecciones de consulta
```

```text
infrastructure/
├── inbound/rest/                    # Adaptadores REST
├── outbound/persistence/            # Adaptadores JDBC PostgreSQL
├── outbound/processor/              # Procesador de pagos simulado
├── outbound/timeseries/             # Adaptador InfluxDB
└── config/                          # Beans y configuration properties
```

# Código principal

| Componente | Archivo | Responsabilidad |
|---|---|---|
| Aggregate root | `Payment.java` | Controla invariantes: solo pagos `AUTHORIZED` pueden capturarse; pagos `DECLINED` requieren motivo; pagos `CAPTURED` requieren fecha de captura. |
| Value Object | `Money.java` | Normaliza moneda ISO-4217, escala a 2 decimales y rechaza montos no positivos. |
| Caso de uso | `PaymentApplicationService.java` | Valida comercio, evita duplicidad por `merchantId + externalReference`, autoriza/captura y registra métricas. |
| Entrada REST | `PaymentController.java` | Expone endpoints funcionales del flujo de pagos. |
| Métricas REST | `PaymentMetricsController.java` | Expone consultas agregadas desde InfluxDB. |
| Persistencia | `JdbcPaymentRepository.java` | Persiste y rehidrata el aggregate `Payment` con PostgreSQL. |
| Seed/Migración | `db/migration/*.sql` | Flyway crea schema y precarga comercios. |
| Time-series | `InfluxPaymentMetricsAdapter.java` | Escribe eventos `AUTHORIZATION`/`CAPTURE` y consulta resumen por ventana. |
| Simulación acquirer | `SimulatedPaymentProcessorAdapter.java` | Decide aprobación/rechazo con reglas determinísticas de riesgo, monto y método. |

# Infraestructura mínima

La carpeta `infraestructura/` levanta solo lo necesario para probar la PoC:

- `postgres`: persistencia transaccional de comercios y pagos.
- `influxdb`: almacenamiento time-series de eventos y métricas de pagos.

No se incluye broker porque el flujo de esta PoC es sincrónico y no requiere eventos distribuidos para probar el caso de uso.

# Levantar infraestructura

Desde la raíz del proyecto:

```bash
cd infraestructura
docker compose --env-file .env up -d
docker compose ps
```

Validar servicios:

```bash
docker compose logs postgres --tail=30
docker compose logs influxdb --tail=30
```

Variables principales usadas por el servicio:

```bash
DB_URL=jdbc:postgresql://localhost:5432/payment_processing
DB_USERNAME=payment_app
DB_PASSWORD=payment_app_secret
INFLUX_URL=http://localhost:8086
INFLUX_ORG=axiz
INFLUX_BUCKET=payment-processing
INFLUX_TOKEN=axiz-dev-token
```

# Migraciones y datos iniciales

La carga inicial relacional se maneja únicamente con Flyway:

| Migración | Qué hace |
|---|---|
| `V1__create_payment_processing_schema.sql` | Crea tablas `merchants` y `payments`, índices y constraints. |
| `V2__seed_merchants.sql` | Precarga comercios de prueba. |

No hay scripts SQL duplicados en `infraestructura/` ni en `datasets/`. Esto evita doble fuente de verdad.

# Ejecutar el proyecto

Requisitos locales:

- JDK 25.
- Maven 3.9+.
- Docker con Docker Compose.

Compilar y ejecutar tests:

```bash
mvn clean verify
```

Ejecutar el microservicio:

```bash
mvn spring-boot:run
```

También puedes ejecutar el jar:

```bash
mvn clean package
java -jar target/payment-processing-poc-0.1.0-SNAPSHOT.jar
```

Healthcheck:

```bash
curl http://localhost:8080/actuator/health
```

# Endpoints en orden de ejecución

| Orden | Método | Endpoint | Descripción funcional | Descripción técnica |
|---:|---|---|---|---|
| 1 | `GET` | `/actuator/health` | Valida que el servicio esté arriba. | Endpoint Actuator para health/liveness/readiness. |
| 2 | `GET` | `/v1/merchants` | Lista comercios activos precargados. | Consulta `merchants` vía `MerchantRepository`. |
| 3 | `POST` | `/v1/payments/authorizations` | Autoriza un pago para un comercio. | Valida request, ejecuta `PaymentApplicationService.authorize`, persiste en PostgreSQL y escribe evento `AUTHORIZATION` en InfluxDB. |
| 4 | `GET` | `/v1/payments/{paymentId}` | Consulta el estado de un pago. | Rehidrata el aggregate `Payment` desde PostgreSQL. |
| 5 | `POST` | `/v1/payments/{paymentId}/capture` | Captura un pago autorizado. | Aplica regla DDD `Payment.capture`, actualiza PostgreSQL y escribe evento `CAPTURE` en InfluxDB. |
| 6 | `GET` | `/v1/payments/metrics/summary?merchantId={merchantId}&window=1h` | Consulta métricas operativas por comercio. | Ejecuta consulta Flux sobre InfluxDB y calcula agregados. |

# Request/response

Los requests listos para IntelliJ HTTP Client están en:

```text
infraestructura/http/payment-processing.http
```

Ejemplo de autorización:

```bash
curl -X POST http://localhost:8080/v1/payments/authorizations \
  -H 'Content-Type: application/json' \
  -d '{
    "merchantId": "mrc_axiz_testing",
    "externalReference": "order-001",
    "customerId": "cus-001",
    "amount": 149.90,
    "currency": "PEN",
    "method": "CARD",
    "country": "PE"
  }'
```

Ejemplo de captura:

```bash
curl -X POST http://localhost:8080/v1/payments/<paymentId>/capture
```

Ejemplo de métricas:

```bash
curl 'http://localhost:8080/v1/payments/metrics/summary?merchantId=mrc_axiz_testing&window=1h'
```

Valores permitidos para `window`:

```text
5m, 15m, 30m, 1h, 6h, 12h, 24h, 7d
```

# Datasets

La carpeta `datasets/` contiene un dataset de pagos de prueba en JSON Lines y un script de carga por API.

```text
datasets/payment-authorizations.jsonl
datasets/load-payment-dataset.py
```

El dataset no duplica la carga inicial de Flyway. Su objetivo es generar pagos de negocio y eventos en InfluxDB usando la API pública del microservicio.

Ejecutar carga:

```bash
python3 datasets/load-payment-dataset.py http://localhost:8080
```

El script hace lo siguiente:

1. Lee cada línea de `payment-authorizations.jsonl`.
2. Envía cada registro a `POST /v1/payments/authorizations`.
3. Si el registro tiene `captureIfAuthorized=true` y el pago fue aprobado, ejecuta `POST /v1/payments/{paymentId}/capture`.
4. Genera `datasets/output/load-results.json` con el resultado de cada operación.
5. Indirectamente precarga métricas en InfluxDB, porque cada autorización/captura escribe un evento time-series.

# Tests

Ejecutar:

```bash
mvn test
```

| Test | Qué valida | Por qué importa |
|---|---|---|
| `MoneyTest.shouldNormalizeCurrencyAndScale` | Moneda a mayúsculas y monto a escala 2. | Evita inconsistencias monetarias. |
| `MoneyTest.shouldRejectNegativeAmount` | Rechazo de montos negativos. | Protege invariantes financieras básicas. |
| `PaymentTest.shouldAuthorizeApprovedPaymentAndCaptureIt` | Pago aprobado pasa de `AUTHORIZED` a `CAPTURED`. | Valida el flujo feliz de captura. |
| `PaymentTest.shouldNotCaptureDeclinedPayment` | Pago rechazado no puede capturarse. | Valida regla DDD crítica. |
| `PaymentApplicationServiceTest.shouldAuthorizeAndRecordMetric` | Orquestación de autorización y registro de métrica. | Valida el caso de uso sin infraestructura real. |
| `PaymentApplicationServiceTest.shouldCaptureAuthorizedPayment` | Captura de pago autorizado y métrica de captura. | Valida integración de puertos con fakes. |

# Flujo recomendado para probar de punta a punta

```bash
cd infraestructura
docker compose --env-file .env up -d
cd ..

mvn clean verify
mvn spring-boot:run
```

En otra terminal:

```bash
curl http://localhost:8080/v1/merchants
python3 datasets/load-payment-dataset.py http://localhost:8080
curl 'http://localhost:8080/v1/payments/metrics/summary?merchantId=mrc_axiz_testing&window=1h'
```

# Consideraciones productivas aplicadas

- Paquete base `pe.axiz`, representando `axiz.pe`.
- Arquitectura hexagonal con dominio sin dependencias de Spring.
- Separación entre comandos de aplicación, dominio, puertos y adaptadores.
- Migraciones versionadas con Flyway.
- Validación de requests con Jakarta Validation.
- Manejo de errores con `ProblemDetail`.
- Constraints de base de datos para consistencia.
- Idempotencia parcial por `merchantId + externalReference`.
- Métricas time-series separadas de persistencia transaccional.
- Infraestructura mínima, sin broker ni componentes innecesarios.

# Limpieza

```bash
cd infraestructura
docker compose down -v
```
