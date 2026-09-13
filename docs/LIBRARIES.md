# The SMBP Library Layer

This document explains what the `library/` layer contains, when to use it, and the principles to follow when adding a module.

For the overall picture, see [ARCHITECTURE.md](./ARCHITECTURE.md).

---

## 1. Why a Library Layer

Every service in the system needs the same handful of things: a response format, exceptions, date/time utilities, web configuration, logging, HTTP handling. If each service wrote its own, within a few months there would be five different versions of `ApiResponse` and no service could talk to any other.

The library layer solves that, under two design constraints:

1. **A library knows nothing about services.** The dependency direction is one-way: `service → library`.
2. **A library must build standalone.** `./mvnw -f library/<name>/pom.xml clean verify` has to work without the reactor.

Constraint (2) is why a library POM **inherits no `<parent>`** and must declare every dependency version explicitly.

---

## 2. The Two Existing Libraries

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

Main dependencies: `commons-lang3`, four Jackson artifacts, `mapstruct`, `slf4j-api`, `spring-boot`, `spring-webmvc`, `hibernate-core` (brings `jakarta.persistence` for `TreeData`), `starter-validation`, `starter-freemarker`, `commons-io`, Logback.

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

Main dependencies: `spring-boot-starter-web`, `spring-boot-starter-validation`, `springdoc-openapi` 2.8.14, `httpclient5` 5.5.1, `java-jwt` 4.5.0, `commons-text`, `dotenv-java`, `jasypt-spring-boot-starter`, `slf4j-api` (explicitly pinned — see section 4).

**When to use it:** a service needs standard error formatting, calls another service over HTTP, needs i18n, OpenAPI, or JWT.

### 2.3 Relationship Between the Two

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

1. **Inherit no `<parent>`.** The POM declares `groupId`, `artifactId`, `version`, and the version of **every** dependency. This is the precondition for `-f library/<name>/pom.xml` working standalone.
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

**Artifacts to watch:** `slf4j-api`, `jackson-databind`, `spring-core`, `spring-context`, `logback-classic`.

**Putting things in the wrong layer.** If a utility does not need `spring-web` but sits in `hwymin-core`, every consumer drags in the whole web stack. Consider putting it in `hwymin-common` first.

**Forgetting to build standalone.** `./mvnw clean verify` at the root still passes even when a library POM is missing a version, because the reactor can resolve the artifact from the local repository. Only building with `-f library/<name>/pom.xml` catches it.
