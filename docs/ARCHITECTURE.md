# SMBP Project Architecture

## 1. Overview

SMBP is a Java backend base skeleton built as a **Maven multi-module** project, split into three layers with separate responsibilities:

| Layer | Directory | Responsibility | Standalone? |
|---|---|---|---|
| Shared libraries | `library/` | Reusable code for every service | No |
| Infrastructure | `infra/` | Foundational microservice infrastructure | Yes |
| Business services | `services/` | Services holding business logic | Yes |

The rule that runs through everything: **libraries know nothing about services**. The dependency direction is always `services → library` and `infra → library`, never the reverse. That makes it possible to split the repo, publish to an internal registry, or reuse a library in another project without dragging services along.

## 2. Stack

| Component | Version | Notes |
|---|---|---|
| JDK | 21 | Every module |
| Maven | 3.9.16 (Wrapper 3.3.4) | Use `./mvnw`, no local Maven install needed |
| Spring Boot | **3.5.7** (library) / **4.0.6** (infra) | The two layers are out of sync — see section 8 |
| Spring Framework | 6.2.12 | |
| PostgreSQL | 16-alpine | Via Docker |
| Redis | 7-alpine | Used by api-gateway (rate limiting / session) |
| Spring Cloud | 2025.1.1 | Infra layer only |

## 3. Directory Tree

```text
SMBP/
├── pom.xml                        # Root reactor: library, infra, services
├── mvnw / mvnw.cmd                # Maven Wrapper
├── .mvn/wrapper/                  # Wrapper config (Maven 3.9.16)
├── .gitattributes / .gitignore
├── lombok.config                  # Shared Lombok configuration
├── README.md
├── docs/                          # Project documentation
│
├── library/                       # Layer 1 — shared libraries
│   ├── pom.xml                    #   standalone aggregator
│   ├── hwymin-common/             #   base utilities, no internal dependencies
│   └── hwymin-core/               #   web/HTTP/OpenAPI, depends on hwymin-common
│
├── infra/                         # Layer 2 — infrastructure
│   ├── pom.xml                    #   aggregator
│   ├── config-server/             #   centralised configuration (git backend)
│   ├── eureka-server/             #   service discovery
│   └── api-gateway/               #   single entry point
│
├── services/                      # Layer 3 — business logic (no service yet)
│   └── pom.xml                    #   aggregator
│
└── docker/
    ├── docker-compose.yml         # Full local stack
    └── .env                       # Environment variables for compose
```

## 4. Role of Each Layer

### 4.1 `library/` — shared libraries

Holds code that many services need at once: response contracts, exceptions, HTTP utilities, web configuration, logging. See [LIBRARIES.md](./LIBRARIES.md) for what each module contains.

Characteristics:
- Plain JARs: **no** bootstrap class, **no** `application.yml`.
- Default configuration lives in `@ConfigurationProperties` classes; consumers override it through their own properties.
- `library/pom.xml` is a **standalone** aggregator (it inherits no parent).

### 4.2 `infra/` — infrastructure

Three foundational services, each a Spring Boot app packaged with `spring-boot-maven-plugin` and `jib-maven-plugin`:

| Module | Responsibility | Port |
|---|---|---|
| `config-server` | Centralised configuration, backed by a private git repo | 8071 |
| `eureka-server` | Service registry so services can find each other | 8070 |
| `api-gateway` | Single entry point, routing plus circuit breaker | 8072 |

`infra/pom.xml` is an aggregator whose `<parent>` points at the root, **but the child modules still inherit `spring-boot-starter-parent`** — in Maven, the aggregator relationship (`<modules>`) and the inheritance relationship (`<parent>`) are independent.

### 4.3 `services/` — business logic

No service yet. This is where services holding real business logic will live. The first service should inherit `spring-boot-starter-parent` and declare dependencies on `hwymin-core` / `hwymin-common` to share contracts.

### 4.4 `docker/`

`docker-compose.yml` brings up the full local stack: postgres + config-server + eureka-server + redis + api-gateway. Startup order is driven by `depends_on` plus `healthcheck` (no `sleep`).

Note: images are built from **already-packaged jars**, so you must `package` before running `docker compose build`:

```bash
./mvnw -f infra/config-server/pom.xml clean package -DskipTests
./mvnw -f infra/eureka-server/pom.xml clean package -DskipTests
./mvnw -f infra/api-gateway/pom.xml   clean package -DskipTests
docker compose -f docker/docker-compose.yml up -d --build
```

## 5. POM Principles

This is the easiest part to get wrong when extending the project, so read it before adding a module:

1. **The root POM only aggregates.** It does not inherit Spring Boot and does not import a BOM. This keeps the root from imposing versions on every module.
2. **Each module declares its own `<parent>` and dependencies.** There is no central internal BOM.
3. **`library/*` POMs are standalone** — no `<parent>`, with `groupId`, `version`, and every dependency version declared explicitly. This is what makes reuse provable: `./mvnw -f library/hwymin-core/pom.xml clean verify` must work without the reactor.
4. **Service modules inherit `spring-boot-starter-parent`** with `java.version` set to 21.

A consequence of (3): because there is no BOM, **every version must be written explicitly in the library POM**. That is the price of not tying a library to the consumer's Spring Boot — and it is also the root cause of version conflicts (see section 7).

## 6. Runtime Flow

```text
                        ┌─────────────────┐
                        │  config-server  │  config git repo (private)
                        │     :8071       │
                        └────────┬────────┘
                                 │ every service reads config at startup
                                 │ (spring.config.import)
              ┌──────────────────┼──────────────────┐
              ▼                  ▼                  ▼
     ┌─────────────────┐  ┌──────────────┐  ┌──────────────┐
     │  eureka-server  │  │ api-gateway  │  │   services   │
     │     :8070       │◄─│    :8072     │  │  (none yet)  │
     └─────────────────┘  └──────┬───────┘  └──────────────┘
      register & look up         │ route requests
      services                   ▼
                            ┌──────────┐
                            │  redis   │
                            │  :6379   │
                            └──────────┘
```

Clients only ever talk to `api-gateway`. The gateway queries `eureka-server` to learn which services are alive, then routes to them.

## 7. Pitfalls Already Hit

**`slf4j-api` downgraded by a conflicting dependency.** In `hwymin-core`, `httpclient5` pulls in `slf4j-api:1.7.36` at a shallower depth, which beats the 2.x versions coming from Spring Boot. The result: `Logger#atLevel()` (a SLF4J 2.x API) does not exist, so compilation fails.

The original Gradle build avoided this by importing the Spring Boot BOM to force versions. SMBP deliberately **does not** use a BOM, so the version had to be pinned explicitly:

```xml
<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-api</artifactId>
    <version>${slf4j.version}</version>
</dependency>
```

When adding a new library, **always run `dependency:tree` to check that important artifacts** (`slf4j-api`, `jackson-*`, `spring-core`) have not been pulled down to an older version.

## 8. Current State and Remaining Work

**In place:**
- A working three-layer reactor: `library` → `infra` → `services`.
- `hwymin-common` (31 classes) and `hwymin-core` (49 classes), complete.
- Three infrastructure services plus a full-stack docker compose file.

**Still inconsistent / to be resolved:**

| Issue | Detail |
|---|---|
| Spring Boot split across layers | Library uses 3.5.7, infra uses 4.0.6. The README says 3.5.7, so it no longer matches reality. A direction needs to be chosen. |
| Artifact versions differ | Library is `1.0.0-SNAPSHOT`, infra is `0.0.1-SNAPSHOT`. |
| `config-server` test needs network | The `contextLoads` test boots the app, which clones the config git repo. CI without credentials will fail and turn the whole reactor red. |
| Secret in the repo | `infra/config-server/.../application.yml` contains a base64 `encrypt.key` (decodes to a password). Should move to an environment variable. |
| Inconsistent jib image tags | `api-gateway`/`config-server` are tagged `:s11`, `eureka-server` has no tag. |
| Tutorial leftovers in api-gateway | `info.app.description` still says "Eazy Bank", there is an unused `accounts-circuit-breaker`, and the logger `com.hwymin.api-gateway` is misspelled (should be `apigateway`). |

## 9. Common Commands

```bash
# Build the whole reactor
./mvnw -B -ntp clean verify

# Build a single library (proves the POM is standalone)
./mvnw -B -ntp -f library/hwymin-core/pom.xml clean verify

# Build a single infrastructure service
./mvnw -B -ntp -f infra/api-gateway/pom.xml clean package

# Inspect a module's dependency tree
./mvnw -B -ntp -f library/hwymin-core/pom.xml dependency:tree

# Bring up local infrastructure
docker compose -f docker/docker-compose.yml up -d --build
```

## 10. Conventions When Adding Code

- **Never commit credentials** to `application.yaml`, `.env`, `docker-compose.yml`, or CI config. Use environment variables.
- **Never leave secrets in source.** The `.env` file is for local machines only and must stay in `.gitignore`.
- **Libraries do not read configuration files.** Defaults belong in `@ConfigurationProperties` under their own prefix (`backend.*`, `http.client.*`, `rest.client.*`); consumers override as needed.
- **UTF-8 encoding, LF line endings** for Java files (see `.gitattributes`).
