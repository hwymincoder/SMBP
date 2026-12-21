# SMBP

Khung base backend Java theo mô hình Maven multi-module, cùng convention với `bussiness-backend`.

Repo hiện có **3 library** (`hwymin-common`, `hwymin-core`, `hwymin-messaging`), **3 service hạ tầng** (`config-server`, `eureka-server`, `api-gateway`) và **8 service nghiệp vụ** theo sơ đồ kiến trúc MSS_G7 (`user`, `post`, `friend`, `feed`, `comment`, `notification`, `interaction`, `workflow-orchestrator`) — tất cả đều đã có nghiệp vụ.

Giao diện nằm ở [frontend/](frontend/README.md) (React + Vite). Đã có đủ các màn chính.

**Mới vào dự án?** Làm theo [docs/E2E-FLOWS.md](docs/E2E-FLOWS.md) để tự chạy và lần theo các luồng end-to-end
(đăng bài → feed qua Kafka; kết bạn → saga xếp hạng trên Zeebe, có compensation; upload và story qua MinIO), kèm Postman collection ở `docs/postman/`.

## Stack

| Thành phần | Version |
|---|---|
| JDK | 21 |
| Spring Boot | 4.0.6 (library và infra) |
| Spring Framework | 7.0.7 |
| Spring Cloud (infra) | 2025.1.1 |
| Spring Cloud OpenFeign (gọi giữa các service) | 5.0.1 |
| Maven | 3.9+ (Wrapper 3.3.4 / Maven 3.9.16) |
| PostgreSQL (local qua Docker) | 16-alpine |
| Redis (api-gateway, qua Docker) | 7-alpine |
| Kafka (qua Docker, KRaft) | 4.1.2 |
| Camunda 8 — Zeebe + Operate (qua Docker) | 8.9.21 |

## Cấu trúc hiện tại

```text
SMBP/
├── pom.xml                              # Root reactor (aggregator)
├── mvnw / mvnw.cmd                      # Maven Wrapper
├── .mvn/wrapper/maven-wrapper.properties
├── .gitattributes                       # Chuẩn hoá line-ending
├── .gitignore
├── lombok.config
├── library/
│   ├── pom.xml                          # Aggregator độc lập (không kế thừa root)
│   ├── hwymin-common/                   # 31 class, không phụ thuộc module nội bộ
│   ├── hwymin-core/                     # 49 class, phụ thuộc hwymin-common
│   └── hwymin-messaging/                # outbox + inbox + event envelope (không phụ thuộc module nội bộ)
├── infra/
│   ├── pom.xml                          # Aggregator (parent = root)
│   ├── config-server/                   # :8071
│   ├── eureka-server/                   # :8070
│   └── api-gateway/                     # :8072
├── services/
│   ├── pom.xml                          # Aggregator (parent = root)
│   ├── user-service/                    # :8001, Auth, Profile, User Type, avatar (MinIO)
│   ├── post-service/                    # :8002, bài viết, media và story (MinIO), outbox
│   ├── friend-service/                  # :8003, lời mời, bạn bè, chặn người dùng
│   ├── feed-service/                    # :8004, fan-out, feed xếp hạng, system feed, cache Redis
│   ├── comment-service/                 # :8005, producer: bình luận, reply 1 cấp, mention, ảnh (API /api/v1/..., JWT qua JWKS)
│   ├── notification-service/            # :8006, thông báo in-app, SSE, email OTP
│   ├── interaction-service/             # :8007, reaction trên bài viết và bình luận
│   ├── workflow-orchestrator/           # :8085, chạy mọi saga Zeebe (hiện có friend-backfill), có compensation
│   └── messaging-e2e/                   # chỉ có test end-to-end của các service trên (cần Docker)
├── docker/
│   ├── compose.infra.yml                # postgres + redis + config-server + eureka-server + api-gateway
│   ├── compose.messaging.yml            # kafka (KRaft) + kafka-ui
│   ├── compose.workflow.yml             # Camunda 8.9: Zeebe + Operate
│   ├── .env.example                     # mẫu biến môi trường (docker/.env thật không commit)
│   └── README.md                        # lệnh bật từng nhóm, cổng, ước tính RAM
├── docs/                                # ARCHITECTURE.md, LIBRARIES.md
└── README.md
```

## Nguyên tắc POM

- Root POM chỉ aggregate module, **không** kế thừa Spring Boot và **không** import BOM.
- Mỗi module tự khai báo `<parent>` và dependency của mình.
- `library/*` POM độc lập, không khai báo `<parent>`.
- Library có phụ thuộc nội bộ (`hwymin-core` → `hwymin-common`) muốn build ngoài reactor thì phải `install` dependency đó vào `~/.m2` trước (`verify` không install).
- Module service kế thừa `spring-boot-starter-parent` (4.0.x), `java.version` = 21.

## Bước tiếp theo khi mở rộng

Thêm library mới (`hwymin-<domain>`):

1. Tạo `library/hwymin-<domain>/` theo Maven standard layout.
2. Viết POM độc lập: `groupId` = `com.hwymin`, **không** khai báo `<parent>`.
3. Thêm `<module>` vào `library/pom.xml`.

Thêm service mới:

1. Sao chép `services/post-service` (nếu phát event) hoặc `services/feed-service` (nếu nhận event), rồi đổi tên package, `artifactId`, cổng và tên database.
2. POM service kế thừa `spring-boot-starter-parent` (4.0.6), `java.version` = 21.
3. Thêm `<module>` vào `services/pom.xml` (trước `messaging-e2e`) và thêm database vào `docker/initdb/`.
4. **Giữ đúng bố cục package** `api/` (controller, dto) - `application/` (usecase, và command chỉ khi use case có hơn 3 tham số) - `domain/` (entity, repository, event...) - `infrastructure/` - `config/`. Tầng nào chưa có gì để chứa thì KHÔNG tạo (không thư mục rỗng, không class chỉ để cho đủ tầng). Chi tiết và lý do: `docs/ARCHITECTURE.md` mục 4.3.
5. **Bắt buộc có test kiến trúc (ArchUnit)**: chép `ArchitectureTest` của `post-service`, đổi đúng một hằng số `BASE` sang package gốc của service mới. Luật: `domain/` và `application/` không được phụ thuộc `api/` hay `infrastructure/` của chính service đó.
6. **Thêm `spring-cloud-starter-netflix-eureka-client`** vào POM và khối `eureka.client.service-url.defaultZone` vào `application.yml` (xem `post-service` làm mẫu) để service tự đăng ký với `eureka-server`. Không bắt buộc để service chạy được (đăng ký thất bại chỉ log, không chặn khởi động), nhưng là quy ước chung của mọi service nghiệp vụ hiện tại.

## Lệnh thường dùng

```bash
# Build toàn reactor. Cần Docker đang chạy vì messaging-e2e dùng Testcontainers
# (không có Docker thì thêm: -pl '!services/messaging-e2e').
./mvnw -B -ntp clean verify

# Build riêng từng library để chứng minh POM độc lập.
# hwymin-core phụ thuộc hwymin-common nên hwymin-common phải được INSTALL vào ~/.m2 trước.
./mvnw -B -ntp -f library/hwymin-common/pom.xml clean install
./mvnw -B -ntp -f library/hwymin-core/pom.xml   clean verify

# Chạy local theo từng nhóm (bật/tắt độc lập để tiết kiệm RAM) - chi tiết trong docker/README.md.
# Nhóm infra cần package jar trước và ENCRYPT_KEY trong docker/.env.
docker compose -f docker/compose.infra.yml     up -d --build   # postgres, redis, config, eureka, gateway
docker compose -f docker/compose.messaging.yml up -d           # kafka + kafka-ui
docker compose -f docker/compose.workflow.yml  up -d           # zeebe + operate
```

**Không dùng `--remove-orphans` với các file compose này** (nó xoá container của nhóm khác). Xem `docker/README.md`.

## Cấu hình `ENCRYPT_KEY` (config-server)

`config-server` mã hoá/giải mã các giá trị `{cipher}` bằng một khoá đối xứng đọc từ biến môi trường `ENCRYPT_KEY`. Biến này **bắt buộc** và không có giá trị mặc định. Thiếu biến, để rỗng, còn là placeholder chưa phân giải, hoặc khoá ngắn hơn 32 ký tự thì `config-server` **không khởi động**. Đó là nhờ `EncryptKeyGuard` (kiểm tra tường minh trong ứng dụng), **không phải** hành vi mặc định của Spring: mặc định Spring im lặng dùng chính chuỗi `${ENCRYPT_KEY}` làm khoá (xem `docs/ARCHITECTURE.md` mục 8).

Sinh khoá mới (mỗi môi trường một khoá riêng, không dùng lại khoá đã từng lộ):

```bash
openssl rand -base64 32
```

- **Docker Compose:** `cp docker/.env.example docker/.env` (file thật đã nằm trong `.gitignore`, không commit) rồi thay `ENCRYPT_KEY=REPLACE_ME` bằng khoá vừa sinh. Từ nay **mọi** lệnh `docker compose` trên `compose.infra.yml` (kể cả `down`) đều cần file này.
- **Chạy trực tiếp:** Bash `export ENCRYPT_KEY='<khoá>'`; PowerShell `$env:ENCRYPT_KEY = '<khoá>'`.
- **Test:** không cần biến này, test tự cấp một khoá giả (đủ 32 ký tự để qua guard).

Đổi khoá thì mọi giá trị `{cipher}` trong repo config phải được mã hoá lại bằng khoá mới.

Không commit credential production vào `application.yaml`, `.env`, Docker Compose hoặc CI YAML.
