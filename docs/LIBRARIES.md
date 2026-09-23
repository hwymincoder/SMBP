# The SMBP Library Layer

This document explains what the `library/` layer contains, when to use it, and the principles to follow when adding a module.

For the overall picture, see [ARCHITECTURE.md](./ARCHITECTURE.md).

---

## 1. Why a Library Layer

Every service in the system needs the same handful of things: a response format, exceptions, date/time utilities, web configuration, logging, HTTP handling. If each service wrote its own, within a few months there would be five different versions of `ApiResponse` and no service could talk to any other.

The library layer solves that, under two design constraints:

1. **A library knows nothing about services.** The dependency direction is one-way: `service → library`.
2. **A library must build without the reactor.** `./mvnw -f library/<name>/pom.xml clean verify` works as-is only for `hwymin-common`, which has no internal dependencies. A library that depends on another internal library (`hwymin-core` → `hwymin-common`) needs that dependency **already installed in the local repository** — `verify` does not install it. The official sequence is:

```bash
./mvnw -B -ntp -f library/hwymin-common/pom.xml clean install
./mvnw -B -ntp -f library/hwymin-core/pom.xml   clean verify
./mvnw -B -ntp clean verify
```

Constraint (2) is why a library POM **inherits no `<parent>`** and must declare every dependency version explicitly.

---

## 2. The Existing Libraries

### 2.1 `hwymin-common` — base layer, no internal dependencies

`com.hwymin:hwymin-common:1.0.0-SNAPSHOT` — 31 classes.

This is the lowest layer. It **does not** depend on `hwymin-core` or any other internal module. Anything purely generic that does not touch the web belongs here.

| Group | Contents |
|---|---|
| `constants/` | `CommonConstants`, `DateTimeConstants`, `ResponseCode`, `ResponseDescription`, `ResponseMessage`, `ZoneIdConstants` |
| `model/` | `Pagination`, `Pair`, `SortField`, `TreeData` |
| `model/request/` | `SearchRequest` |
| `model/response/` | `ApiResponse`, `PageableResponse`, `DropdownResponse` |
| `util/` | `DateTimeUtils`, `JsonUtils`, `MapperUtils`, `ObjectUtils`, `ClassUtils`, `ReflectionUtils`, `ValidationUtils`, `PaginationUtils`, `TreeUtils`, `SqlStringUtils`, `UriUtils`, `LoggingUtils` |
| `enums/` | `SortDirection` |
| `exception/` | `CloneFailedException` |
| `freemarker/` | `FreeMarkerConfig`, `FreeMarkerRenderer` |
| `config/` | `MapstructConfig` |

Main dependencies: `commons-lang3`, four Jackson artifacts, `mapstruct`, `slf4j-api`, `spring-boot`, `spring-webmvc`, `jakarta.persistence-api` (only for `TreeData`'s `@MappedSuperclass` / `@Transient`; it does **not** pull Hibernate — a service that really uses JPA brings its own), `starter-validation`, `starter-freemarker`, `commons-io`, Logback. Built against Spring Boot 4.0.6 / Spring Framework 7.0.7, with Jackson 2.x (`com.fasterxml`).

**When to use it:** you need the response contract (`ApiResponse`), pagination (`PageableResponse`, `Pagination`), date/time or JSON utilities, or mapping support.

### 2.2 `hwymin-core` — web / HTTP / OpenAPI

`com.hwymin:hwymin-core:1.0.0-SNAPSHOT` — 49 classes. Depends on `hwymin-common`.

This is the layer for Spring Boot services that speak HTTP. It gathers what virtually every service needs but nobody wants to copy again.

| Group | Contents |
|---|---|
| `config/` | `WebConfig`, `CorsConfig`, `LocaleConfig`, `MessageConfig`, `OpenApiConfig`, `CoreConfig`, `ComponentScanConfig` |
| `config/async/` | `AsyncConfig`, `CoreTaskDecorator` (propagates context across threads) |
| `config/http/` | `HttpClientConfig` (Apache HttpClient 5), `RestClientConfig` |
| `config/properties/` | `BackendProperties`, `HttpClientProperties`, `RestClientProperties`, `ThreadingProperties` |
| `handler/` | `GlobalExceptionHandler`, `ApiResponseEnricherAdvice`, `GlobalRestClientErrorHandler`, `LoggingAsyncExceptionHandler` |
| `helper/` | `MessageHelper` (i18n), `RestClientHelper` |
| `exception/` | `BadRequestException`, `NotFoundException`, `UnauthorizedException`, `InputValidationException` |
| `http/` | `ResponseBuilder`, `MutableHttpServletRequest`, `IpResolutionContext` |
| `io/` | `NamedByteArrayResource`, `NamedInputStreamResource` (multipart with a filename) |
| `util/` | `HttpUtils`, `NetworkUtils`, `JwtUtils`, `EncryptionUtils`, `EnvironmentUtils`, `RestClientUtils`, `CoreUtils`, `ApplicationContextUtils`, `BeanDefinitionUtils` |
| `task/` | `HttpClientIdleMonitorTask`, `ThreadPoolStateLogTask` |
| `constants/` | `CoreBeanNames`, `CoreConstants`, `CoreHttpHeader`, `RequestLoggingConstants` |
| `context/` | `NodeIdHolder` |
| `controller/`, `factory/`, `annotation/` | `FaviconController`, `MapEntryFactoryBean`, `DisableDatabaseAutoConfig` |

Main dependencies: `spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-restclient` (Spring Boot 4 no longer auto-configures `RestClient.Builder` through `starter-web`), `springdoc-openapi` 3.0.3, `httpclient5` 5.5.2, `java-jwt` 4.5.0, `commons-text`, `dotenv-java`, `jasypt-spring-boot-starter` 3.0.5, plus explicit pins for `slf4j-api`, Jackson 2.x, `commons-lang3` and `spring-boot-web-server` — see section 4.

`@DisableDatabaseAutoConfig` excludes the JDBC / JPA / Flyway / Liquibase auto-configurations **by class name**, so `hwymin-core` never pulls those modules onto a consumer's classpath (see its Javadoc for why this beats class literals on Spring Boot 4).

**When to use it:** a service needs standard error formatting, calls another service over HTTP, needs i18n, OpenAPI, or JWT.

### 2.3 `hwymin-messaging` — transactional outbox, inbox, event envelope

`com.hwymin:hwymin-messaging:1.0.0-SNAPSHOT`. **Independent**: no dependency on `hwymin-common` / `hwymin-core`, so `./mvnw -f library/hwymin-messaging/pom.xml clean verify` works on its own. It is payload-agnostic and contains no business logic of any service.

| Package | Contents |
|---|---|
| `event/` | `EventEnvelope`, `EventCodec`, `EventTypes` (topic naming `<domain>.<aggregate>.<event>.v<major>`) |
| `outbox/` | `OutboxEvent`, `OutboxEventRepository` (`FOR UPDATE SKIP LOCKED`), `OutboxRecorder` (the only way to emit an event), `OutboxPublisher` (the only thing that talks to Kafka) |
| `inbox/` | `ConsumedEvent`, `InboxGuard` (`firstTime(eventId, consumer)`) |

A service opts in explicitly: `@Import(OutboxConfiguration.class)` (producer) or `@Import(InboxConfiguration.class)` (consumer), plus its own `@EntityScan` / `@EnableJpaRepositories`. See `services/post-service` and `services/feed-service` for the pattern. It uses **Jackson 3** (`tools.jackson`), the Boot 4 default, unlike `hwymin-core` (see [ARCHITECTURE.md](./ARCHITECTURE.md) section 8). JPA, Hibernate, Kafka and Spring Boot are `provided`: the service brings them through its starters.

### 2.4 Relationship Between `common` and `core`

```text
hwymin-common      (no internal dependencies)
      ▲
      │ depends on
      │
hwymin-core        (depends on hwymin-common)
      ▲
      │ depends on
      │
service / other library
```

The rule: **anything generic goes in `common`; anything needing web/HTTP goes in `core`.** If a utility does not need `spring-web`, do not put it in `core` — every service that only wants that utility would otherwise drag in the whole web stack.

---

## 3. Principles for Designing a Library

Read these before creating a new module:

1. **Inherit no `<parent>`.** The POM declares `groupId`, `artifactId`, `version`, and the version of **every** dependency. This is the precondition for `-f library/<name>/pom.xml` working outside the reactor (a library with internal dependencies additionally needs them installed — see section 1).
2. **Import no internal BOM.** The root POM deliberately does not distribute a BOM; in exchange, every version must be explicit.
3. **`groupId` = `com.hwymin`**, `version` = `1.0.0-SNAPSHOT` (matching the existing libraries).
4. **No bootstrap class, no `application.yml`.** A library is a plain JAR. Defaults live in `@ConfigurationProperties` under their own prefix; consumers override with their own properties.
5. **Properties need their own prefix.** `backend.*`, `http.client.*`, `rest.client.*` — do not use a generic prefix that collides with a service.
6. **`java.version` = 21**, UTF-8 encoding.
7. **Keep no secrets in source.**

---

## 4. Pitfalls When Adding a Library

**A dependency silently downgrading an important artifact.** Because there is no BOM, a third-party artifact can beat the higher versions coming from Spring Boot. A real case already hit: `httpclient5` pulled in `slf4j-api:1.7.36`, which removed `Logger#atLevel()` from SLF4J 2.x and broke compilation.

Prevention — after adding a dependency, always check:

```bash
./mvnw -B -ntp -f library/<name>/pom.xml dependency:tree | grep -E "slf4j|jackson|spring-core"
```

If an artifact was downgraded, **pin it explicitly** in the library POM with a comment explaining why.

**Artifacts to watch:** `slf4j-api`, `jackson-core` / `jackson-databind` / `jackson-annotations`, `commons-lang3`, `spring-core`, `spring-context`, every `spring-boot-*` module, `logback-classic`, `jakarta.validation-api`.

**Real cases so far** (all pinned and commented in `hwymin-core/pom.xml`):

| Pinned | Pulled down by |
|---|---|
| `slf4j-api` 2.0.17 | `httpclient5` → 1.7.36 |
| `jackson-core` / `jackson-databind` 2.21.2, `jackson-annotations` 2.21 | `java-jwt` 4.5.0 → 2.15.4 |
| `jackson-dataformat-yaml` 2.21.2 | `swagger-core-jakarta` (via springdoc) → 2.21.1 |
| `commons-lang3` 3.19.0 | `commons-text` 1.14.0 → 3.18.0 |
| `spring-boot-web-server` 4.0.6 | `springdoc-openapi` 3.0.3 (built on Boot 4.0.5) → 4.0.5 |
| `jakarta.validation-api` 3.1.1 | `swagger-core-jakarta` → 3.0.2 |

**Jackson 2 vs Jackson 3.** Spring Boot 4 uses Jackson 3 (`tools.jackson`) for Spring MVC, while these libraries use Jackson 2 (`com.fasterxml`). Their `ObjectMapper` configuration therefore does not apply to a service's REST responses. This is a known, open item — see [ARCHITECTURE.md](./ARCHITECTURE.md) section 8.

**Putting things in the wrong layer.** If a utility does not need `spring-web` but sits in `hwymin-core`, every consumer drags in the whole web stack. Consider putting it in `hwymin-common` first.

**Forgetting to build standalone.** `./mvnw clean verify` at the root still passes even when a library POM is missing a version, because the reactor can resolve the artifact from the local repository. Only building with `-f library/<name>/pom.xml` catches it (for `hwymin-core`, install `hwymin-common` first — see section 1).
