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
| Spring Boot | **4.0.6** | Both layers (library and infra) |
| Spring Framework | 7.0.7 | Managed by Spring Boot 4.0.6 |
| PostgreSQL | 16-alpine | Via Docker |
| Redis | 7-alpine | OTPs in user-service, ranked feed sessions in feed-service |
| MinIO | Chainguard build, pinned by digest | Avatars, post images, story images |
| Kafka | 4.1.2 (KRaft, 1 broker) | Events for the saga. Matches the kafka-clients version Spring Boot 4.0.6 manages |
| Camunda 8 (Zeebe + Operate) | 8.9.21 | Workflow orchestration. Dev only: H2 storage, no Elasticsearch |
| Spring Cloud | 2025.1.1 | Infra layer, Eureka/Config clients in the services |
| Spring Cloud OpenFeign | 5.0.1 (Feign 13.6) | Service-to-service HTTP calls (`/internal/**`), managed by Spring Cloud 2025.1.1 |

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
│   ├── hwymin-core/               #   web/HTTP/OpenAPI, depends on hwymin-common
│   └── hwymin-messaging/          #   outbox + inbox + event envelope (Jackson 3, no internal dependencies)
│
├── infra/                         # Layer 2 — infrastructure
│   ├── pom.xml                    #   aggregator
│   ├── config-server/             #   centralised configuration (git backend)
│   ├── eureka-server/             #   service discovery
│   └── api-gateway/               #   single entry point
│
├── services/                      # Layer 3 — business logic (MSS_G7 target: user/post/friend/feed/comment/notification/interaction)
│   ├── pom.xml                    #   aggregator
│   ├── user-service/              #   auth (JWT RS256 + JWKS, refresh rotation), OTP, profile, avatar, search (:8001)
│   ├── post-service/              #   posts, media upload (MinIO), stories; post + outbox_event in one transaction (:8002)
│   ├── friend-service/            #   requests, friendships, blocks; outbox producer (:8003)
│   ├── feed-service/              #   inbox guard + fan-out, ranking signals, ranked feed sessions, backfill steps, hydration (:8004)
│   ├── comment-service/           #   comments, one-level replies, mentions, images; outbox producer (:8005)
│   ├── notification-service/      #   stores, groups and pushes notifications (SSE); sends OTP emails (:8006)
│   ├── interaction-service/       #   reactions on posts and comments, batch counts, who reacted (:8007)
│   ├── workflow-orchestrator/     #   runs every Zeebe saga (currently friend-backfill): BPMN + workers + compensation (:8085)
│   └── messaging-e2e/             #   test-only: the services + Kafka + Postgres (+ Camunda) via Testcontainers (needs Docker)
│
└── docker/
    ├── compose.infra.yml          # postgres, redis, minio, config-server, eureka-server, api-gateway
    ├── compose.messaging.yml      # kafka (KRaft) + kafka-ui
    ├── compose.workflow.yml       # Camunda 8.9: Zeebe + Operate
    ├── initdb/                    # Creates one database per service on first Postgres start
    ├── .env.example               # Template for docker/.env (the real .env is git-ignored)
    └── README.md                  # Commands, ports, RAM estimate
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
| `api-gateway` | Single entry point: JWT validation, CORS, per-route timeouts and body limits, circuit breakers, common JSON errors | 8072 |

`infra/pom.xml` is an aggregator whose `<parent>` points at the root, **but the child modules still inherit `spring-boot-starter-parent`** — in Maven, the aggregator relationship (`<modules>`) and the inheritance relationship (`<parent>`) are independent.

### 4.3 `services/` — business logic

`post-service` and `feed-service` are the reference slice for the event-driven pattern; copy them (and the package layout described at the end of this section) for new services. They teach five things, explained in the code comments: (1) write the business row and the `outbox_event` row in one `@Transactional`; (2) `OutboxPublisher` polls with `SELECT ... FOR UPDATE SKIP LOCKED` and is the only thing that talks to Kafka; (3) events use a standard envelope and the topic name `<domain>.<aggregate>.<event>.v<major>`; (4) the consumer de-duplicates with `consumed_event` (PK = event_id + consumer) in the same transaction as its business work; (5) database per service: `feed-service` never reads `post-service` tables and there is no foreign key across databases. The reusable part is `library/hwymin-messaging`. Services inherit `spring-boot-starter-parent` and do not depend on `config-server` (`spring.config.import=optional:configserver:`).

**Synchronous service-to-service calls use Spring Cloud OpenFeign.** When a service needs an answer right away (does this post exist, who wrote this comment, which posts to backfill), it calls the other service's `/internal/**` API through a `@FeignClient` interface in `infrastructure/client/` (`<Target>FeignClient`). An adapter in the same package (`<Target>ServiceClient`) implements the domain port, so use cases never see Feign, and turns `FeignException` into the service's own error (404 → "not found", anything else → `503 DEPENDENCY_UNAVAILABLE`, or a logged empty result when the data is only decoration). Each `@FeignClient` takes its `url` from `clients.<target>-service-url` (`backfill.*` in the orchestrator): set means a direct call, empty means the name is resolved through Eureka + Spring Cloud LoadBalancer. Timeouts are per client under `spring.cloud.openfeign.client.config.<name>`. `@EnableFeignClients` is limited to the service's client package because `messaging-e2e` starts several services in one JVM. `/internal/**` has no gateway route and needs no token.

`messaging-e2e` has the tests for those slices (`t1`..`t4` for outbox/inbox, `t5`..`t10` for the workflow, on a real `camunda/camunda` container built from `docker/compose.workflow.yml`). It is a separate test-only module because the end-to-end test needs both services in one JVM, which neither service can do without depending on the other. The services publish a plain jar (the main artifact, used by that module) and a runnable `*-exec.jar`. **`./mvnw clean verify` at the root now needs a running Docker daemon** (Testcontainers); exclude the module with `-pl '!services/messaging-e2e'` when Docker is not available.

`workflow-orchestrator` is the reference slice for a **saga on Camunda 8 (Zeebe)**: a `friendship.created` event starts a `friend-backfill` process that fetches candidate posts of both users, collects reaction, comment and mutual-friend signals in parallel, ranks and inserts the posts into both feeds in one call, and confirms; if the confirm step finds the pair blocked, the compensation deletes exactly what the workflow inserted. The formula lives in `RankingPolicy` (feed-service, see [FRIEND_BACKFILL_RANKING.md](FRIEND_BACKFILL_RANKING.md)); reading the feed is ranked separately at request time, see [FEED_RANKING.md](FEED_RANKING.md). Rules the code follows:

- **Zeebe holds all saga state.** No saga classes, no `saga_*` tables, no recovery job in the services: the orchestrator only starts instances (`InboxGuard` first) and serves jobs. Its own database has just `consumed_event`.
- **One retry layer: Zeebe job retries.** The OpenFeign clients never retry (`Retryer.NEVER_RETRY`, the Spring Cloud OpenFeign default; do not add a `Retryer` bean), because client retries would multiply every job attempt invisibly. Test `t9` checks the request count equals the job attempts. `ServiceCalls` maps a `FeignException` to the three failure types below (status -1 = connection refused/timeout → transient).
- **Three-way decision on a job failure** (`JobFailureHandler`): transient (timeout, 5xx, 408, 429) → `failJob` with one retry less; permanent (400, bug) → `failJob(retries=0)` → incident, no compensation; business rule (`409 USER_BLOCKED`) → `throwError` → BPMN error boundary → compensation.
- **Compensation only undoes what the workflow created.** `feed_entry.backfill_job_id` points at the `feed_backfill_job` row of the workflow and marks rows inserted with `INSERT ... ON CONFLICT (user_id, post_id) DO NOTHING`. A row the normal fan-out already wrote keeps `NULL`, so the compensating `DELETE ... WHERE backfill_job_id = ?` never touches it. Never resolve the collision by overwriting or deleting first.
- **A BPMN compensation handler only runs for an activity that has completed.** So the business check lives in a step *after* `rank-insert-feed` (`confirm-backfill`); if `rank-insert-feed` itself threw the business error its handler would never run (verified on Zeebe 8.9.21).

`friend-service` is a real producer, same pattern as `post-service`: `POST /api/v1/friends/requests` creates a pending `friend_request`, and accepting it writes the `friendship` rows and a `friend.friendship.created.v1` outbox row in one `@Transactional`. `OutboxPublisher` sends it, and both feed-service and `workflow-orchestrator` consume it.

**Eureka:** every business service (`user-service`, `post-service`, `friend-service`, `feed-service`, `comment-service`, `notification-service`, `interaction-service`, `workflow-orchestrator`) now has `spring-cloud-starter-netflix-eureka-client` and registers with `eureka-server` (`eureka.client.service-url.defaultZone`, verified against a real Eureka registry). Registration failing does not block startup (client retries in the background); `api-gateway` routes to them through `lb://<service>`.

#### Package layout of a service

Every service uses the same layout under its root package `com.hwymin.<service>`. **A layer with nothing to hold is not created** (`friend-service` has no `infrastructure/`; the orchestrator has no `api/`), and there are no placeholder classes to fill a layer. The layout is deliberately not split further (no `domain/aggregate` vs `domain/entity`).

```
com/hwymin/<service>/
├── api/
│   ├── controller/      # HTTP: validates the request, translates errors to status codes, decides nothing about the business
│   └── dto/             # request / response records
├── application/
│   ├── usecase/         # one class per use case; the @Transactional boundary lives here
│   └── command/         # only when a use case takes more than 3 parameters
├── domain/
│   ├── entity/          # JPA entities and their id classes
│   ├── repository/      # Spring Data interfaces, plus plain interfaces for the ports below
│   ├── event/           # contracts THIS service issues and owns (post-service: PostCreatedPayload)
│   └── failure/, port/  # only where needed (orchestrator: the three failure types; ports listed below)
├── infrastructure/
│   ├── persistence/     # implementations of domain ports (feed-service: FeedEntryJdbcStore, CandidateJdbcStore)
│   ├── messaging/       # Kafka listeners; dto/ = JSON shapes of OTHER services' events that we only read
│   ├── client/          # outbound HTTP
│   └── workflow/        # Zeebe: starter, JobFailureHandler, worker/
└── config/              # @Configuration, @ConfigurationProperties
```

**Dependency rule.** `domain/` and `application/` must not depend on the same service's `api/` or `infrastructure/`; the reverse direction is free. `ArchitectureTest` in each service enforces it with ArchUnit (one test per direction; a new service changes a single constant). A consequence: a Kafka listener decodes the message and hands the use case plain values or a command, because the JSON shape of another service's event lives in `infrastructure/messaging/dto` and the use case may not see it. For the same reason `PostCreatedPayload` sits in `domain/event` (post-service issues and owns that contract) while `PostCreated` and `FriendshipCreated` sit in `infrastructure/messaging/dto` (someone else's contract that we merely read).

**Why JPA is allowed in `domain/`.** This is a layered architecture with an enforced dependency direction, not "pure" clean architecture. `domain/` deliberately carries `jakarta.persistence` annotations and Spring Data repositories. The pure form needs a separate POJO domain model, a JPA entity, and mappers in both directions: it doubles the data-layer code and adds a layer where bugs breed (a forgotten field mapping, lost dirty checking, lazy loading), to buy the ability to swap the ORM, which will not happen in a 10-week project. The rule keeps what matters: business code does not know HTTP, Kafka, Zeebe or raw SQL.

**Ports, and when to add one.** A port (an interface in `domain/` implemented in `infrastructure/`) exists only where the use case must call *out* to something whose technology would otherwise leak into it: raw SQL with rules that matter, another service over HTTP, object storage, Redis, SSE or Zeebe.

| Service | Ports | Implemented by |
|---|---|---|
| feed-service | `FeedEntryStore`, `BackfillJobStore`, `RankingSignalStore`, `CandidateStore`, `ImpressionStore`, `FeedbackStore`, `RankingModelStore` (in `domain/repository`); `PostCatalog`, `ProfileDirectory`, `EngagementReader`, `FeedSessionStore` | `infrastructure/persistence` (`INSERT ... ON CONFLICT DO NOTHING`, delete only rows carrying the workflow's own key), `client/`, `cache/` (Redis session snapshot) |
| post-service | `MediaStorage`, `RelationshipPort` | `infrastructure/storage/MinioMediaStorage`, `client/FriendServiceClient` |
| user-service | `AvatarStorage` | `infrastructure/storage` |
| comment-service | `PostLookup` | `infrastructure/client` |
| interaction-service | `TargetLookup` | `infrastructure/client` |
| notification-service | `ActorDirectory`, `FriendDirectory`, `NotificationPusher` | `infrastructure/client`, `realtime/SseHub` |
| workflow-orchestrator | `WorkflowStarter` | `infrastructure/workflow/ZeebeWorkflowStarter` (message names, correlation keys, REST `409` vs gRPC `ALREADY_EXISTS`), so `StartBackfillUseCase` has no `io.camunda` import |

Everything else is not wrapped on purpose. Spring Data repositories are already interfaces the use cases depend on; controllers and Kafka listeners are entry points, so they call *in* and the dependency already points the right way; the HTTP clients and the workers both live in `infrastructure/`, so no use case calls them. Do not add an interface just to have one.

### 4.4 `docker/`

The local stack is split into three compose files so each group can be started or stopped on its own (dev machines are RAM-limited): `compose.infra.yml`, `compose.messaging.yml`, `compose.workflow.yml`. All three share one project name and one network (`smbp-net`), so containers in one group reach the others by service name. Startup order inside a group is driven by `depends_on` plus `healthcheck` (no `sleep`). Every container has a `mem_limit`, and every published port is bound to `127.0.0.1`. See [docker/README.md](../docker/README.md) for commands, ports and measured RAM.

**Never use `--remove-orphans` with these files**: with a shared project, it stops and removes the containers of the other groups.

`config-server` needs the `ENCRYPT_KEY` environment variable (the symmetric key for `{cipher}` values). Put it in `docker/.env` (git-ignored). It is enforced twice, because neither check is Spring's default behaviour (see section 8): `compose.infra.yml` refuses to run **any** command without it (`${ENCRYPT_KEY:?...}`, so `config` and `down` need `docker/.env` too), and `config-server` itself (`EncryptKeyGuard`) refuses to start when the key is missing, blank, an unresolved placeholder or shorter than 32 characters. See [README.md](../README.md) for how to generate and set it.

Note: images are built from **already-packaged jars**, so you must `package` before running `docker compose build`:

```bash
./mvnw -f infra/config-server/pom.xml clean package -DskipTests
./mvnw -f infra/eureka-server/pom.xml clean package -DskipTests
./mvnw -f infra/api-gateway/pom.xml   clean package -DskipTests
docker compose -f docker/compose.infra.yml up -d --build
```

## 5. POM Principles

This is the easiest part to get wrong when extending the project, so read it before adding a module:

1. **The root POM only aggregates.** It does not inherit Spring Boot and does not import a BOM. This keeps the root from imposing versions on every module.
2. **Each module declares its own `<parent>` and dependencies.** There is no central internal BOM.
3. **`library/*` POMs are standalone** — no `<parent>`, with `groupId`, `version`, and every dependency version declared explicitly. This is what makes reuse provable: `./mvnw -f library/hwymin-common/pom.xml clean verify` must work without the reactor. A library that depends on another internal library (`hwymin-core` → `hwymin-common`) additionally needs that dependency **installed in the local repository** first (`clean install`) — `verify` does not install.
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
     │     :8070       │◄─│    :8072     │  │  (8 apps)    │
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

**Other pins added when moving to Spring Boot 4.0.6.** Same root cause (no BOM, so the shallowest declaration wins). Each one is commented in `hwymin-core/pom.xml`:

| Pinned | Why |
|---|---|
| `jackson-core` / `jackson-databind` 2.21.2, `jackson-annotations` 2.21 | `java-jwt` 4.5.0 pulls 2.15.4, which would run next to `jackson-datatype-*` 2.21.2 |
| `jackson-dataformat-yaml` 2.21.2 | `swagger-core-jakarta` (via springdoc) pulls 2.21.1 |
| `commons-lang3` 3.19.0 | `commons-text` 1.14.0 pulls 3.18.0 |
| `spring-boot-web-server` 4.0.6 | `springdoc-openapi` 3.0.3 is built on Boot 4.0.5 |
| `jakarta.validation-api` 3.1.1 | Hibernate Validator 9 needs 3.1; `swagger-core-jakarta` declares 3.0.2 |

Spring Boot 4 also broke things that compile cleanly and only fail at runtime (or silently):

- `RestClient.Builder` is no longer auto-configured through `starter-web`, so `hwymin-core` declares `spring-boot-starter-restclient` explicitly. Without it the context does not start.
- `spring-boot-autoconfigure` no longer contains the JDBC / JPA / Flyway / Liquibase auto-configurations, so `@DisableDatabaseAutoConfig` excludes them **by class name** (see its Javadoc). A misspelled or moved name is silently ignored, so `DisableDatabaseAutoConfigTest` checks every name against the Spring Boot jars on each build — if it goes red after an upgrade, fix the names in the annotation.
- `HttpHeaders` is no longer a `MultiValueMap` in Spring Framework 7 (`containsKey` became `containsHeader`).

**Camunda 8.9 + Spring Boot 4 pitfalls** (all hit while building `workflow-orchestrator`; each fails at runtime or at deployment, not at compile time):

- Use `io.camunda:camunda-spring-boot-starter` (the Boot 4 one). `-3-starter` is for Boot 3.5, `-4-starter` is an alias, `spring-boot-starter-camunda-sdk` is deprecated.
- The Boot 4.0.6 BOM downgrades `httpclient5` (5.5.2), `httpcore5` (5.3.6) and `netty` (4.2.12) below what Camunda client 8.9.21 was built with (5.6.4 / 5.4.3 / 4.2.18): `NoSuchMethodError ...disableContentCompression()` when the client is created. Override the three properties in the service POM.
- In BPMN, a `compensateEventDefinition` **must have an `id`**; without it Zeebe rejects the deployment with the useless message `value is null`. `association` elements must come after every flow element in the `<process>`.
- `@JobWorker` classes and methods must be `public`: the SDK invokes them by reflection (`IllegalAccessException ... package access`).
- SDK 8.9 sends commands over REST by default, so a duplicate message publish fails with an HTTP `409 ALREADY_EXISTS` (`ProblemException`), not a gRPC status. Handle both.
- The classpath of `messaging-e2e` now contains the Camunda auto-configuration, so every other service started there needs `--camunda.client.enabled=false`.

## 8. Current State and Remaining Work

**In place:**
- A working three-layer reactor: `library` → `infra` → `services`.
- `hwymin-common` (31 classes) and `hwymin-core` (49 classes), complete.
- A single Spring Boot line (4.0.6) and a single artifact version (1.0.0-SNAPSHOT) across library and infra.
- Three infrastructure services, plus the local stack split into three compose files (infra / messaging / workflow) that can be started independently.
- All three services follow the same layered package layout, with the dependency direction enforced by one ArchUnit test per service (see 4.3).
- `library/hwymin-messaging` and the `post-service` → Kafka → `feed-service` slice (transactional outbox, idempotent consumer, database per service), covered by four end-to-end tests.
- `workflow-orchestrator`: a Zeebe workflow with compensation, three-way failure handling and a single retry layer, covered by six end-to-end tests on a real Camunda container plus unit tests for the decision tree.
- Every consumer uses a dead-letter topic: `DeadLetterConfiguration` in `hwymin-messaging` retries a record 3 times, then publishes it to `<topic>.DLT`.
- All business services are implemented, with uploads in MinIO (bucket `smbp-media`, public read, random UUID object keys). See [E2E-FLOWS.md](E2E-FLOWS.md) for every API and flow.

**Handled, worth remembering:**

- **A `${VAR}` without a default in a yml file does not fail fast when the variable is missing.** `encrypt.key: ${ENCRYPT_KEY}` looked safe, but Boot's `Binder` (the `@ConfigurationProperties` path) and `Environment.resolvePlaceholders` leave an unresolvable placeholder as plain text (`Environment.getProperty` throws instead; measured on Boot 4.0.6 / Spring 7.0.7). So `config-server` started and encrypted with the literal string `${ENCRYPT_KEY}` as its key. Verified: a ciphertext produced by an instance started without the variable decrypts with `Encryptors.text("${ENCRYPT_KEY}", "deadbeef")`, while an empty or any other key fails, so anyone could decrypt what it encrypted. It is now blocked in two layers: `EncryptKeyGuard` in `config-server` (application level, also protects runs outside Docker; refuses a missing, blank, unresolved or under-32-character key and never prints the key) and `${ENCRYPT_KEY:?...}` in `compose.infra.yml` (earlier and clearer error, at the cost that every compose command on that file needs `docker/.env`). **Lesson for every `${VAR}` in a yml file:** "no default" is not a guarantee. Validate sensitive values explicitly.

**Still to do:**

| Issue | Detail |
|---|---|
| **Jackson 2 vs Jackson 3 — HIGH, silent** | Spring Boot 4 uses Jackson 3 (`tools.jackson`) for Spring MVC; `hwymin-common` / `hwymin-core` still use Jackson 2 (`com.fasterxml`). Every `ObjectMapper` setting in `hwymin-core` (date formats, `NON_EMPTY`, naming strategy, modules) therefore **silently does not apply** to the JSON a service returns over REST. It compiles, the context boots, and the response body is simply formatted differently from what the library intends. A smoke test showed both beans side by side: `objectMapper` (Jackson 2, library) and `jacksonJsonMapper` (Jackson 3, Boot). Fix by moving the library's JSON configuration and `JsonUtils` to Jackson 3, or by wiring MVC to the library's Jackson 2 mapper through Boot's Jackson 2 compatibility module. **Do this before the first service returns JSON to a client.** |
| Rotate `ENCRYPT_KEY` | The old `encrypt.key` was committed to git and must be treated as leaked. Rotate it and re-encrypt every `{cipher}` value in the private config repo (both outside this repo). |
| Libraries are almost untested | `hwymin-core` has one test, `DisableDatabaseAutoConfigTest`, which guards the `excludeName` list of `@DisableDatabaseAutoConfig` against Spring Boot renaming or moving those classes. Everything else in `hwymin-common` / `hwymin-core` has no tests yet, so `verify` otherwise proves only compile and packaging. `jasypt-spring-boot` 3.0.5 is kept but its encryption path was not exercised on Boot 4. |
| Workflow and messaging stacks are DEV configuration | Zeebe runs one node with `partitionCount=1` / `replicationFactor=1` (**production must be 3**), storage is H2 instead of Elasticsearch/OpenSearch/PostgreSQL, and the Camunda API is open (`unprotectedApi`, demo user) behind `127.0.0.1` only. Kafka is a single broker with every replication factor 1. |
| Ranking model is small | The feed ranks at read time with four logistic heads retrained every 15 minutes from `feed_impression`. Until enough labelled impressions exist (5 positives, 20 negatives per head) the hand-set priors in `ModelPriors` are used. Signals come only from events retained in Kafka plus the `post_stats` sync job, so affinity history older than the Kafka retention is lost. |

## 9. Common Commands

```bash
# Build the whole reactor
./mvnw -B -ntp clean verify

# Build the libraries outside the reactor (proves each POM is standalone).
# hwymin-core depends on hwymin-common, so hwymin-common must be INSTALLED first.
./mvnw -B -ntp -f library/hwymin-common/pom.xml clean install
./mvnw -B -ntp -f library/hwymin-core/pom.xml   clean verify

# Build a single infrastructure service
./mvnw -B -ntp -f infra/api-gateway/pom.xml clean package

# Inspect a module's dependency tree
./mvnw -B -ntp -f library/hwymin-core/pom.xml dependency:tree

# Bring up the local stack, one group at a time (see docker/README.md)
docker compose -f docker/compose.infra.yml     up -d --build
docker compose -f docker/compose.messaging.yml up -d
docker compose -f docker/compose.workflow.yml  up -d
```

## 10. Conventions When Adding Code

- **Never commit credentials** to `application.yaml`, `.env`, `docker/compose.*.yml`, or CI config. Use environment variables.
- **Never leave secrets in source.** The `.env` file is for local machines only and must stay in `.gitignore`.
- **Libraries do not read configuration files.** Defaults belong in `@ConfigurationProperties` under their own prefix (`backend.*`, `http.client.*`, `rest.client.*`); consumers override as needed.
- **UTF-8 encoding, LF line endings** for Java files (see `.gitattributes`).
