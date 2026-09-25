# Chạy toàn bộ service — hướng dẫn đầy đủ

Tài liệu này hướng dẫn **chạy tất cả service** của SMBP: 3 service hạ tầng (`config-server`, `eureka-server`, `api-gateway`) + 8 service nghiệp vụ + các hạ tầng phụ trợ (Postgres, Redis, Kafka, Camunda Zeebe).

Có **hai cách chạy**, chọn theo mục đích:

| Cách | Dùng khi | Đặc điểm |
|---|---|---|
| **A. Toàn bộ bằng Docker** | Muốn dựng nhanh cả stack, không sửa code | Chỉ 3 service infra có sẵn Dockerfile. 8 service nghiệp vụ **chưa có** Dockerfile → phải chạy bằng cách B |
| **B. Hạ tầng Docker + app chạy local** | Đang phát triển, cần sửa code và restart nhanh | Cách **khuyến nghị** cho dev |

> Mục 9 có giải thích vì sao 8 service nghiệp vụ chưa chạy được hoàn toàn bằng Docker và cần làm gì nếu bạn muốn.

---

## 0. Bảng cổng — tra cứu nhanh

Tất cả cổng host đều bind `127.0.0.1`, không nghe trên LAN.

### Hạ tầng phụ trợ (Docker)

| Thành phần | Cổng host | Biến trong `docker/.env` | Ghi chú |
|---|---|---|---|
| PostgreSQL | **15432** | `DB_PORT` | Mặc định compose là 5432; `.env.example` đặt 15432 vì máy dev đã có Postgres giữ 5432 |
| Redis | 6379 | `REDIS_PORT` | |
| Kafka | **29092** | `KAFKA_PORT` | Cho app chạy trên host. Trong network `smbp-net` dùng `kafka:9092` |
| Kafka UI | 8090 | `KAFKA_UI_PORT` | http://localhost:8090 |
| Zeebe gRPC | 26500 | `ZEEBE_GRPC_PORT` | Client Zeebe kết nối |
| Zeebe management | 9600 | `ZEEBE_MGMT_PORT` | `/actuator/health` |
| Operate UI + REST | 8080 | `OPERATE_PORT` | http://localhost:8080/operate (demo/demo) |

### Service hạ tầng (Docker hoặc local)

| Service | Cổng | Ghi chú |
|---|---|---|
| eureka-server | 8070 | `EUREKA_SERVER_PORT` |
| config-server | 8071 | `CONFIG_SERVER_PORT` |
| api-gateway | 8072 | `API_GATEWAY_PORT` |

### Service nghiệp vụ (local, hoặc IDE)

| # | Service | Cổng | Database | Có nghiệp vụ? |
|---|---|---|---|---|
| 1 | user-service | 8001 | `userdb` | Khung rỗng |
| 2 | post-service | 8002 | `postdb` | ✅ Producer mẫu (outbox) |
| 3 | friend-service | 8003 | `frienddb` | ✅ Producer thật |
| 4 | feed-service | 8004 | `feeddb` | ✅ Consumer mẫu (inbox guard) |
| 5 | comment-service | 8005 | `commentdb` | Khung rỗng |
| 6 | notification-service | 8006 | `notificationdb` | Khung rỗng |
| 7 | interaction-service | 8007 | *(TBD)* | Khung tối thiểu, **chưa có datasource** |
| 8 | workflow-orchestrator | 8085 | `backfilldb` | ✅ Saga Zeebe (friend-backfill) |

---

## 1. Chuẩn bị (làm một lần)

### 1.1. Bật Docker Desktop

Kiểm tra daemon đã chạy:

```bash
docker info
```

Lỗi `failed to connect to the docker API at npipe://...` nghĩa là Docker Desktop chưa khởi động.

Cấp cho Docker Desktop / WSL2 **tối thiểu 3,5 GiB RAM** (WSL2 mặc định chỉ lấy 50% RAM máy). Chạy cả 3 nhóm container tốn thực tế ≈ 2,5 GiB.

### 1.2. Tạo `docker/.env`

```bash
cp docker/.env.example docker/.env
```

Mở `docker/.env` và điền:

| Biến | Bắt buộc? | Giá trị |
|---|---|---|
| `ENCRYPT_KEY` | ✅ **Bắt buộc** | Sinh bằng `openssl rand -base64 32` (44 ký tự) |
| `GIT_USERNAME` | Tuỳ | GitHub username, để clone repo config private |
| `GIT_TOKEN` | Tuỳ | GitHub PAT có quyền đọc repo config |
| `DB_PORT` | Nên đặt | `15432` nếu máy bạn đã có Postgres giữ 5432 |
| `DB_USER` / `DB_PASSWORD` | Nên đặt | `smbp` / mật khẩu PostgreSQL hiện có (ví dụ `smbp1234` cho lần tạo mới) |

Sinh khoá:

```bash
openssl rand -base64 32
```

> ### ⚠️ Vì sao `ENCRYPT_KEY` bắt buộc
> `config-server` dùng khoá này để mã hoá/giải mã các giá trị `{cipher}` trong repo config. Có **hai lớp chặn**:
> 1. `docker/compose.infra.yml` khai báo `${ENCRYPT_KEY:?...}` → **mọi** lệnh compose trên file này (`config`, `up`, `down`, `ps`, `logs`…) đều từ chối chạy nếu thiếu biến.
> 2. `EncryptKeyGuard` trong `config-server` → từ chối khởi động nếu khoá thiếu, rỗng, còn là placeholder, hoặc **ngắn hơn 32 ký tự**.
>
> Lý do cần lớp chặn: Spring Boot **không** báo lỗi khi `${ENCRYPT_KEY}` thiếu biến — nó giữ nguyên chuỗi `"${ENCRYPT_KEY}"` làm khoá. Đã kiểm chứng: ciphertext do instance đó tạo ra giải mã được bằng chính chuỗi literal ấy, nên ai cũng đọc được.
>
> **Lối thoát cho `down`:** lỡ xoá `docker/.env` khi container đang chạy thì vẫn tắt được, vì lệnh `down` không dùng tới khoá:
> ```bash
> ENCRYPT_KEY=x docker compose -f docker/compose.infra.yml down          # Git Bash
> ```
> ```powershell
> $env:ENCRYPT_KEY = 'x'; docker compose -f docker/compose.infra.yml down   # PowerShell
> ```

### 1.3. Kiểm tra JDK

```bash
java -version    # phải là JDK 21
```

Dự án dùng Maven Wrapper (`./mvnw`), **không cần** cài Maven riêng.

---

## 2. Cách B — Hạ tầng Docker + app chạy local (khuyến nghị cho dev)

### 2.1. Bước 1 — Build jar cho 3 service infra

Làm **một lần**, và lặp lại mỗi khi sửa code trong `infra/`. Dockerfile của infra `COPY target/*.jar app.jar`, nên **jar phải có sẵn trước** khi build image:

```bash
./mvnw -B -ntp -pl infra/config-server,infra/eureka-server,infra/api-gateway -am clean package -DskipTests
```

> `-am` (also-make) để Maven build luôn các library mà infra phụ thuộc.

### 2.2. Bước 2 — Bật hạ tầng phụ trợ

```bash
# Postgres + Redis + 3 service infra (config-server, eureka-server, api-gateway)
docker compose -f docker/compose.infra.yml up -d --build --wait

# Kafka (KRaft, không Zookeeper) + Kafka UI
docker compose -f docker/compose.messaging.yml up -d

# Camunda 8.9 Zeebe + Operate — CHỈ cần nếu chạy workflow-orchestrator
docker compose -f docker/compose.workflow.yml up -d
```

`--wait` chờ healthcheck xong mới trả về. Thứ tự khởi động do `depends_on` + healthcheck quyết định: `config-server` (healthy) → `eureka-server` (healthy) → `api-gateway`.

Kiểm tra:

```bash
docker ps --format "table {{.Names}}\t{{.Status}}"

curl http://localhost:8070/actuator/health   # eureka-server
curl http://localhost:8071/actuator/health   # config-server (cần ENCRYPT_KEY hợp lệ)
curl http://localhost:8072/actuator/health   # api-gateway
curl http://localhost:8090                   # Kafka UI
```

> ### ⚠️ TUYỆT ĐỐI KHÔNG dùng `--remove-orphans`
> Cả 3 file compose dùng **chung project name `smbp-backend`** và **chung network `smbp-net`** (để container nhóm này gọi nhóm kia bằng tên service, ví dụ `kafka:9092`). Vì chung project, với mỗi file thì container của hai nhóm kia bị coi là "orphan" → `up --remove-orphans` sẽ **dừng và xoá luôn container của các nhóm khác** (đã từng xoá mất zeebe đang chạy).
>
> Cảnh báo `Found orphan containers` là **bình thường**. `.env.example` đã có `COMPOSE_IGNORE_ORPHANS=true` để tắt cảnh báo đó.
>
> `down -v` xoá volume → **mất toàn bộ dữ liệu PostgreSQL**.

### 2.3. Bước 3 — Dùng chung `docker/.env`

Docker Compose và toàn bộ service Spring Boot đọc chung `docker/.env`. **Không cần `export`, `$env:`, hay khai báo Environment variables trong IDE.** Các giá trị đã cấu hình ở mục 1.2 được dùng trực tiếp:

```dotenv
DB_PORT=15432
DB_USER=smbp
DB_PASSWORD=smbp1234
KAFKA_PORT=29092
EUREKA_SERVER_PORT=8070
# Giữ ENCRYPT_KEY thật đã sinh ở mục 1.2; không thay bằng khoá mới nếu đang dùng dữ liệu {cipher}.

# Khi chạy workflow-orchestrator
ZEEBE_GRPC_PORT=26500
OPERATE_PORT=8080
```

`DB_PASSWORD` phải khớp mật khẩu database hiện có. `smbp1234` là giá trị mẫu cho lần tạo mới; sửa `.env` không đổi mật khẩu role trong volume PostgreSQL đã khởi tạo.

Spring Boot nạp file bằng `spring.config.import` với hậu tố `[.properties]`. Working directory được hỗ trợ: **repo root** hoặc **thư mục module** (ví dụ `services/feed-service`, `infra/config-server`). Trong Docker, Compose truyền các giá trị cần thiết vào container; các import file là `optional` nên không cần copy `.env` vào image.

Dùng định dạng `KEY=value` một dòng, không dấu nháy, không `export`, không comment cuối dòng. Dùng giá trị literal; tránh `$`, backslash và giá trị cần escape vì Compose và Java Properties xử lý khác nhau. Khoá base64 sinh bằng `openssl rand -base64 32` dùng được trực tiếp.

Nếu Run Configuration hoặc shell còn khai báo các biến cũ, hãy bỏ chúng: biến môi trường và tham số dòng lệnh vẫn có ưu tiên cao hơn file. Restart service sau mỗi lần sửa `.env`.

### 2.4. Bước 4 — Chạy từng service

Chạy theo thứ tự tuỳ nhu cầu. Mỗi lệnh dưới đây mở một terminal riêng (hoặc chạy nền).

#### Nhóm A — service nghiệp vụ có logic thật (chạy được ngay)

```bash
./mvnw -B -ntp -f services/post-service/pom.xml          spring-boot:run   # :8002
./mvnw -B -ntp -f services/friend-service/pom.xml        spring-boot:run   # :8003
./mvnw -B -ntp -f services/feed-service/pom.xml          spring-boot:run   # :8004
./mvnw -B -ntp -f services/workflow-orchestrator/pom.xml spring-boot:run   # :8085 (cần Zeebe)
```

#### Nhóm B — service khung rỗng (chỉ khởi động, không có endpoint nghiệp vụ)

```bash
./mvnw -B -ntp -f services/user-service/pom.xml         spring-boot:run   # :8001
./mvnw -B -ntp -f services/comment-service/pom.xml      spring-boot:run   # :8005
./mvnw -B -ntp -f services/notification-service/pom.xml spring-boot:run   # :8006
./mvnw -B -ntp -f services/interaction-service/pom.xml  spring-boot:run   # :8007
```

> `interaction-service` **không có datasource, Flyway hay Kafka** (sơ đồ MSS_G7 ghi cổng/DB là "TBD"), nên nó chỉ cần `EUREKA_SERVER_PORT` là chạy được.

#### 2.4.1. Chạy từ IntelliJ IDEA

Tạo Run Configuration cho service và đặt **Working directory** là `$PROJECT_DIR$` (repo root), hoặc thư mục module tương ứng. Có thể bật ô này ở `Run → Edit Configurations... → Modify options → Working directory`.

Để trống các biến `DB_*`, `KAFKA_PORT`, `EUREKA_SERVER_PORT`, `ENCRYPT_KEY` trong **Environment variables** nếu trước đây đã khai báo ở đó. Service tự đọc `docker/.env`; không cần plugin EnvFile hay sửa biến môi trường Windows.

`System.getenv("DB_PORT")` không dùng để kiểm tra cách nạp này: file được đưa vào Spring Environment, không ghi vào môi trường hệ điều hành. Khi debug, kiểm tra `environment.getProperty("DB_PORT")` hoặc URL datasource đã phân giải; không in mật khẩu hay khoá ra log.

### 2.5. Bước 5 — Bật service infra chạy local (tuỳ chọn)

Nếu bạn đã bật `compose.infra.yml`, 3 service infra đã chạy trong Docker rồi — **bỏ qua bước này**. Chỉ làm khi muốn sửa code infra và chạy trực tiếp:

```bash
# Chỉ bật hạ tầng phụ trợ, KHÔNG bật 3 service infra
docker compose -f docker/compose.infra.yml up -d postgres redis
docker compose -f docker/compose.messaging.yml up -d

# Rồi chạy app infra trên host
./mvnw -B -ntp -f infra/eureka-server/pom.xml spring-boot:run   # :8070
./mvnw -B -ntp -f infra/config-server/pom.xml spring-boot:run   # :8071 (cần ENCRYPT_KEY)
./mvnw -B -ntp -f infra/api-gateway/pom.xml   spring-boot:run   # :8072
```

`eureka-server` đọc `EUREKA_SERVER_PORT` từ `docker/.env` khi chạy local (mặc định 8070); `SERVER_PORT` do Compose truyền vào vẫn được ưu tiên trong container.

---

## 3. Cách A — Toàn bộ service infra bằng Docker

Chỉ áp dụng cho **3 service hạ tầng**. 8 service nghiệp vụ không có Dockerfile (xem mục 9).

```bash
# 1. Build jar infra (BẮT BUỘC trước khi build image)
./mvnw -B -ntp -pl infra/config-server,infra/eureka-server,infra/api-gateway -am clean package -DskipTests

# 2. Bật theo thứ tự: infra → messaging → workflow
docker compose -f docker/compose.infra.yml     up -d --build --wait
docker compose -f docker/compose.messaging.yml up -d
docker compose -f docker/compose.workflow.yml  up -d
```

Tắt theo thứ tự ngược lại:

```bash
docker compose -f docker/compose.workflow.yml  down
docker compose -f docker/compose.messaging.yml down
docker compose -f docker/compose.infra.yml     down
```

### Bật/tắt từng nhóm riêng lẻ

Ba nhóm **không phụ thuộc nhau lúc khởi động**, nên bật riêng nhóm nào cần cũng được (tiết kiệm RAM):

```bash
# Chỉ nhóm infra
docker compose -f docker/compose.infra.yml up -d --build --wait

# Chỉ Kafka
docker compose -f docker/compose.messaging.yml up -d

# Chỉ Camunda
docker compose -f docker/compose.workflow.yml up -d
```

### 3.1. Kiểm tra hạ tầng có thật sự đang chạy

**Luôn chạy bước này trước khi nghi ngờ code.** Nhiều lỗi `Connection refused` hoá ra chỉ vì container đã tắt.

```bash
# Chỉ liệt kê container ĐANG chạy
docker ps

# Liệt kê TẤT CẢ, kể cả đã dừng (cần cái này mới thấy container tắt)
docker ps -a --filter "name=smbp_" --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

Trạng thái mong đợi — nếu thiếu bất kỳ dòng nào thì đó là nguyên nhân:

| Container | Trạng thái mong đợi |
|---|---|
| `smbp_postgres` | `Up (healthy)` |
| `smbp_redis` | `Up (healthy)` |
| `smbp_config_server` | `Up (healthy)` |
| `smbp_eureka_server` | `Up (healthy)` |
| `smbp_api_gateway` | `Up (healthy)` |
| `smbp_kafka` | `Up (healthy)` |
| `smbp_kafka_ui` | `Up (healthy)` |
| `smbp_zeebe` | `Up (healthy)` (chỉ khi cần saga) |
| `smbp_zeebe_data_init` | `Exited (0)` — **đúng**, xem mục 3.2 |

Kiểm tra cổng có thật sự lắng nghe không:

```bash
netstat -ano | findstr "15432 6379 8070 8071 8072 29092"
```

> ### ⚠️ Vì sao `postgres` và `redis` không tự lên lại sau khi restart máy
> Trong `compose.infra.yml`, hai container này dùng `restart: unless-stopped`, còn 3 service infra dùng `restart: "on-failure:3"`. Khác biệt:
>
> | Restart policy | Sau khi Docker Desktop khởi động lại |
> |---|---|
> | `unless-stopped` | Tự lên lại — **trừ khi** người dùng đã chủ động `docker stop` nó. Đã stop tay thì Docker tôn trọng quyết định đó và **không** bật lại. |
> | `on-failure:3` | Tự lên lại (container thoát mã 0 khi bị stop vẫn được coi là cần chạy lại). |
>
> Hệ quả thực tế: sau khi restart máy, bạn có thể thấy 6 container `Up` nhưng **`smbp_postgres` và `smbp_redis` nằm ở `Exited (0)`**. Dấu hiệu nhận biết: `Exited (0)` là thoát **sạch sẽ** (do lệnh `stop`), khác hẳn crash. Cách sửa:
>
> ```bash
> docker compose -f docker/compose.infra.yml up -d --wait
> ```
>
> Lệnh này bật lại hai container đang tắt và giữ nguyên những cái đang chạy.

### 3.2. `smbp_zeebe_data_init` ở trạng thái `Exited (0)` là ĐÚNG

Đây là **container one-shot**, không phải service thường trực. Nó `chown` volume `zeebe-h2` cho uid 1001 rồi thoát:

```yaml
entrypoint: ["/bin/sh", "-c", "chown -R 1001:1001 /usr/local/camunda/camunda-data && chmod 775 ..."]
restart: "no"
```

`zeebe` phụ thuộc vào nó bằng `condition: service_completed_successfully` → **chỉ khởi động khi container này thoát với mã 0**. Vì vậy `Exited (0)` ở đây là **điều kiện bắt buộc**, không phải sự cố.

Ba chỗ dễ gây hiểu lầm, đều không phải lỗi:
1. `docker ps` không hiện nó — lệnh này chỉ liệt kê container đang chạy. Phải dùng `docker ps -a`.
2. `docker pull` báo `Existed` — đó là thông báo về **image** (`camunda/camunda:8.9.21` đã có sẵn), không liên quan tới container.
3. Trạng thái `Exited` — với container one-shot, đây là **đích đến**.

Phân biệt bằng exit code, không bằng trạng thái:

```bash
docker inspect smbp_zeebe_data_init --format 'ExitCode={{.State.ExitCode}} OOMKilled={{.State.OOMKilled}}'
```

| Kết quả | Ý nghĩa | Xử lý |
|---|---|---|
| `ExitCode=0`, `OOMKilled=false` | ✅ Thành công | Không cần làm gì |
| `ExitCode=1`, `OOMKilled=true` | `mem_limit: 64m` không đủ (log rỗng vì bị kill trước khi in được gì) | Nâng `mem_limit` lên `256m` |
| `ExitCode` khác 0 | Có lỗi thật | `docker logs smbp_zeebe_data_init` |

Bằng chứng gián tiếp cho thấy nó đã thành công: `smbp_zeebe` ở trạng thái `Up (healthy)` — điều này **không thể** xảy ra nếu `zeebe-data-init` thất bại — và volume `zeebe-h2` có file `h2db.mv.db`.

### Ước tính RAM

| Nhóm | Container: trần | Tổng trần | Đo thật |
|---|---|---|---|
| infra | postgres 512m, redis 256m, config-server 512m, eureka-server 512m, api-gateway 512m | 2,25 GiB | ≈ 0,7 GiB |
| messaging | kafka 1g, kafka-ui 512m | 1,50 GiB | ≈ 0,74 GiB |
| workflow | zeebe 2g (đã gồm Operate) | 2,00 GiB | ≈ 1,25 GiB |
| **Cả 3 nhóm** | | **5,75 GiB** | **≈ 2,5 GiB** |

---

## 4. Khởi tạo database

Mỗi service một database riêng trên **cùng một container Postgres** (DB-per-service). Service này không đọc bảng của service kia, và **không có khoá ngoại xuyên database**.

Các database cần có: `userdb`, `postdb`, `frienddb`, `feeddb`, `commentdb`, `notificationdb`, `backfilldb`.

Script `docker/initdb/01-create-service-databases.sql` được Postgres tự chạy **MỘT LẦN DUY NHẤT**, chỉ khi volume dữ liệu còn trống.

> ### ⚠️ Nếu volume `postgres-data` đã có từ trước
> Script **KHÔNG chạy lại**. Tạo database bằng tay:
> ```bash
> docker exec smbp_postgres psql -U smbp -d smbp -c "CREATE DATABASE postdb"
> ```
> (đổi `-U` theo `DB_USER` trong `docker/.env`)
>
> **Không xoá volume chỉ vì việc này** — nó chứa dữ liệu của bạn.

Bảng thì không cần tạo tay: **Flyway của từng service tự tạo** khi service khởi động lần đầu (migration nằm ở `services/<tên>/src/main/resources/db/migration/<service>/`).

Kiểm tra danh sách database:

```bash
docker exec smbp_postgres psql -U smbp -d smbp -c "\l"
```

---

## 5. Kiểm thử toàn hệ thống

### 5.1. Kiểm tra service còn sống

Mọi service đều expose `health,info`:

```bash
for p in 8001 8002 8003 8004 8005 8006 8007 8085; do
  echo -n "port $p: "
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:$p/actuator/health
done
```

### 5.2. Kiểm tra đăng ký Eureka

Mở http://localhost:8070 — các service đã khởi động phải xuất hiện trong danh sách `UP`.

> Đăng ký Eureka thất bại **chỉ log WARN, không chặn khởi động** (client tự retry nền). Service vẫn chạy bình thường nếu Eureka không có.

### 5.3. Kiểm tra luồng outbox → Kafka → inbox

Đây là luồng nghiệp vụ cốt lõi. Topics đang dùng:

| Topic | Producer | Consumer |
|---|---|---|
| `post.post.created.v1` | post-service | feed-service |
| `friend.friendship.created.v1` | friend-service | workflow-orchestrator |
| `backfill.workflow.start.attempts` | workflow-orchestrator | workflow-orchestrator |

Xem message trên Kafka UI: http://localhost:8090

Hoặc qua CLI trong container:

```bash
docker exec smbp_kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker exec smbp_kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic post.post.created.v1 --from-beginning --max-messages 5
```

Kiểm tra bảng outbox/inbox trong DB:

```bash
# Outbox của post-service: published_at NULL = chưa gửi được lên Kafka
docker exec smbp_postgres psql -U smbp -d postdb -c "SELECT id, event_type, published_at FROM outbox_event"

# Inbox của feed-service: mỗi event chỉ được xử lý đúng một lần
docker exec smbp_postgres psql -U smbp -d feeddb -c "SELECT event_id, consumer FROM consumed_event"
```

### 5.4. Kiểm tra saga trên Camunda

Mở http://localhost:8080/operate (đăng nhập `demo` / `demo`) → xem process `friend-backfill` đã deploy và các instance đã chạy.

### 5.5. Test tự động

```bash
# Toàn reactor — CẦN Docker đang chạy (messaging-e2e dùng Testcontainers)
./mvnw -B -ntp clean verify

# Không có Docker thì loại module e2e ra
./mvnw -B -ntp clean verify -pl '!services/messaging-e2e'
```

Test **không cần** `ENCRYPT_KEY` — test tự cấp một khoá giả đủ 32 ký tự để qua `EncryptKeyGuard`.

Chạy riêng test kiến trúc (ArchUnit) của một service:

```bash
./mvnw -B -ntp -f services/post-service/pom.xml test -Dtest=ArchitectureTest
```

Chạy riêng test end-to-end:

```bash
./mvnw -B -ntp -f services/messaging-e2e/pom.xml test -Dtest=PostFeedOutboxTest
./mvnw -B -ntp -f services/messaging-e2e/pom.xml test -Dtest=FriendBackfillWorkflowTest
```

> `messaging-e2e` chạy post-service và feed-service **chung một JVM** trên Testcontainers thật (Kafka + Postgres + Camunda container). Vì classpath có chứa Camunda auto-configuration, mọi service khác khởi động trong đó cần thêm `--camunda.client.enabled=false`.

---

## 6. Build

```bash
# Toàn reactor. CẦN Docker đang chạy (messaging-e2e dùng Testcontainers).
./mvnw -B -ntp clean verify

# Build một service lẻ (-am để build luôn library phụ thuộc)
./mvnw -B -ntp -f services/post-service/pom.xml clean package -DskipTests

# Build một service infra
./mvnw -B -ntp -f infra/api-gateway/pom.xml clean package
```

### Build library ngoài reactor

`library/` là aggregator **độc lập** (không kế thừa root POM). `hwymin-core` phụ thuộc `hwymin-common`, nên **thứ tự bắt buộc**: `hwymin-common` phải được **install** vào `~/.m2` trước (`verify` không install).

```bash
./mvnw -B -ntp -f library/hwymin-common/pom.xml clean install
./mvnw -B -ntp -f library/hwymin-core/pom.xml   clean verify
```

Kiểm tra cây phụ thuộc (dùng khi thêm library mới — xem mục 8):

```bash
./mvnw -B -ntp -f library/hwymin-core/pom.xml dependency:tree
```

---

## 7. Dừng và dọn dẹp

```bash
# Dừng từng nhóm (thứ tự ngược với lúc bật)
docker compose -f docker/compose.workflow.yml  down
docker compose -f docker/compose.messaging.yml down
docker compose -f docker/compose.infra.yml     down

# Dừng tất cả container của project
docker ps --filter "name=smbp_" -q | xargs -r docker stop

# Xem log
docker logs -f smbp_config_server
docker logs -f smbp_kafka
docker compose -f docker/compose.infra.yml logs -f
```

> ### ⚠️ `down -v` xoá volume — MẤT DỮ LIỆU
> Với `compose.infra.yml` nghĩa là mất toàn bộ dữ liệu PostgreSQL. Chỉ dùng khi thật sự muốn reset từ đầu.

---

## 8. Xử lý sự cố

| Triệu chứng | Nguyên nhân & cách sửa |
|---|---|
| `Connection refused` tới `localhost:5432` | **Hai nguyên nhân chồng nhau, kiểm tra theo thứ tự:** (1) `smbp_postgres` có đang chạy không → `docker ps -a --filter name=smbp_postgres`. (2) `docker/.env` có `DB_PORT=15432` và working directory là repo root hoặc module chưa. Xem mục 2.3 và 3.1. |
| `Connection refused` tới `localhost:15432` | Cổng đúng nhưng Postgres đang tắt. Bật lại: `docker compose -f docker/compose.infra.yml up -d --wait`. |
| Đã sửa `.env` mà lỗi vẫn y hệt | Restart service, kiểm tra Working directory và bỏ biến cũ trong Environment variables / tham số dòng lệnh của Run Configuration (mục 2.4.1). |
| `password authentication failed for user "smbp"` (`28P01`) | Service kết nối được PostgreSQL nhưng mật khẩu sai. Kiểm tra `DB_PASSWORD` trong `docker/.env`, biến ghi đè trong IDE và restart service. Volume đã khởi tạo giữ mật khẩu cũ; sửa `.env` hay recreate container không đổi mật khẩu role. Dùng đúng mật khẩu hiện có, không xoá volume để sửa lỗi này. |
| Sau khi restart máy, chỉ một vài container chạy | `postgres`/`redis` dùng `unless-stopped` nên đã bị stop tay thì không tự lên. `docker compose -f docker/compose.infra.yml up -d --wait`. Xem mục 3.1. |
| `smbp_zeebe_data_init` báo `Exited` | **Đây là trạng thái đúng** với container one-shot. Kiểm tra `ExitCode=0` mới là điều quan trọng. Xem mục 3.2. |
| `failed to connect to the docker API at npipe://...` | Docker Desktop chưa khởi động. Bật lên rồi thử lại. |
| `required variable ENCRYPT_KEY is missing a value` | `docker/.env` thiếu `ENCRYPT_KEY`. Xem mục 1.2. Kể cả lệnh `down` cũng cần biến này. Lối thoát nhanh khi chỉ muốn bật postgres/redis: `ENCRYPT_KEY=x docker compose -f docker/compose.infra.yml up -d postgres redis`. |
| `config-server` container ở trạng thái `Exited` | `EncryptKeyGuard` từ chối khoá: thiếu, rỗng, còn là `REPLACE_ME`, hoặc **ngắn hơn 32 ký tự**. Sinh khoá mới bằng `openssl rand -base64 32`. Restart policy là `on-failure:3` nên container dừng hẳn thay vì restart vô hạn. |
| `COPY target/*.jar app.jar` báo không tìm thấy file | Chưa build jar. Chạy `./mvnw -B -ntp -pl infra/config-server,infra/eureka-server,infra/api-gateway -am clean package -DskipTests`. |
| `FATAL: database "xxxdb" does not exist` | Volume Postgres đã có từ trước nên script initdb không chạy. Tạo tay — xem mục 4. |
| Container của nhóm khác tự nhiên biến mất | Bạn đã dùng `--remove-orphans`. **Không bao giờ dùng flag này** với 3 file compose (chung project `smbp-backend`). |
| Postgres không lên, báo cổng bận | Máy đã có PostgreSQL cài sẵn giữ 5432. Đặt `DB_PORT=15432` trong `docker/.env`. |
| Kafka container bị OOM-kill | Heap Kafka mặc định 1g bằng đúng `mem_limit`. Compose đã set `KAFKA_HEAP_OPTS: "-Xms512m -Xmx512m"` — kiểm tra bạn không vô tình ghi đè. |
| Zeebe không ghi được H2 | Container `zeebe-data-init` phải chạy xong trước (nó `chown` volume cho uid 1001). Kiểm tra `docker ps -a \| grep zeebe-data-init`. |
| `NoSuchMethodError ...disableContentCompression()` khi chạy workflow-orchestrator | BOM Boot 4.0.6 hạ `httpclient5`/`httpcore5`/`netty` xuống dưới mức Camunda client 8.9.21 cần. POM của service đã override 3 property này — kiểm tra bạn không sửa mất. |
| Zeebe từ chối deploy BPMN với `value is null` | Trong BPMN, `compensateEventDefinition` **phải có `id`**; và `association` phải nằm sau mọi flow element trong `<process>`. |
| Cảnh báo `Found orphan containers` | Bình thường do 3 file dùng chung project. Đã có `COMPOSE_IGNORE_ORPHANS=true` để tắt. |
| Lỗi `docker exec ... ls -l /usr/...` báo `No such file or directory` dù file có thật | Bạn đang ở **Git Bash**, nó tự dịch đường dẫn Unix thành đường dẫn Windows (`/usr/local/...` → `C:/Program Files/Git/usr/local/...`). Thêm `MSYS_NO_PATHCONV=1` trước lệnh. |

---

## 9. Vì sao chỉ 3 service infra chạy được bằng Docker

`infra/config-server`, `infra/eureka-server`, `infra/api-gateway` có Dockerfile (chung một khuôn: `eclipse-temurin:21-jre-alpine`, chạy bằng user không phải root, `HEALTHCHECK` gọi `/actuator/health`).

**8 service nghiệp vụ trong `services/` chưa có Dockerfile.** Vì vậy cách A chỉ phủ được tầng hạ tầng; các service nghiệp vụ phải chạy bằng cách B (mục 2).

Nếu muốn container hoá service nghiệp vụ, có sẵn hai hướng:

1. **Chép Dockerfile của infra** vào `services/<tên>/Dockerfile`, sửa `ENV SERVER_PORT` và `EXPOSE` cho khớp cổng service (8001–8007, 8085). Nhớ build jar trước khi build image.
2. **Dùng `jib-maven-plugin`** — đã được khai báo trong POM của các module infra. Jib build image trực tiếp từ Maven, **không cần Dockerfile và không cần Docker daemon**:
   ```bash
   ./mvnw -B -ntp -f services/post-service/pom.xml compile jib:buildTar
   ```

Khi thêm service vào compose, cần lưu ý:
- Service phải trỏ tới `postgres:5432` (không phải `localhost`), `kafka:9092` (không phải `localhost:29092`), `config-server:8071`, `eureka-server:8070` — vì trong network `smbp-net` thì `localhost` là chính container đó.
- `DB_PORT` dùng cho app chạy trên host; trong container cổng luôn là 5432.
- Thêm `depends_on` với `condition: service_healthy` cho postgres/kafka.
- Đặt `mem_limit` và `restart: on-failure:3` cho service (lỗi cấu hình là lỗi vĩnh viễn, restart vô hạn chỉ sinh stack trace trùng lặp).

---

## 10. Tài liệu liên quan

| File | Nội dung |
|---|---|
| `README.md` | Tổng quan dự án, nguyên tắc POM, lệnh thường dùng |
| `docs/ARCHITECTURE.md` | Kiến trúc 3 tầng, luồng runtime, các pitfall đã gặp, việc còn lại |
| `docs/LIBRARIES.md` | Nội dung từng library trong `library/` |
| `docker/README.md` | Chi tiết 3 file compose: cổng, RAM, thứ tự bật/tắt |
| `docker/.env.example` | Mẫu đầy đủ các biến môi trường kèm chú thích |

---

## 11. TL;DR — chạy nhanh nhất

```bash
# 0. Bật Docker Desktop

# 1. Chuẩn bị (một lần)
cp docker/.env.example docker/.env
openssl rand -base64 32          # dán vào ENCRYPT_KEY trong docker/.env

# 2. Build jar infra
./mvnw -B -ntp -pl infra/config-server,infra/eureka-server,infra/api-gateway -am clean package -DskipTests

# 3. Bật hạ tầng
docker compose -f docker/compose.infra.yml     up -d --build --wait
docker compose -f docker/compose.messaging.yml up -d
docker compose -f docker/compose.workflow.yml  up -d     # chỉ khi cần saga

# 3b. XÁC NHẬN hạ tầng đã lên (đừng bỏ qua bước này)
docker ps -a --filter "name=smbp_" --format "table {{.Names}}\t{{.Status}}"
# phải thấy smbp_postgres và smbp_redis ở trạng thái Up (healthy)

# 4. Kiểm tra docker/.env (xem mục 2.3)
# Điền DB_PORT, DB_USER, DB_PASSWORD, KAFKA_PORT, EUREKA_SERVER_PORT và ENCRYPT_KEY trong docker/.env.
# Các service tự đọc file; không cần export biến môi trường.

# DB_PASSWORD phải khớp database đã khởi tạo. Working directory: repo root hoặc module.
# Chạy IntelliJ: đặt Working directory và bỏ biến cũ trong Run Configuration (mục 2.4.1).

# 5. Chạy service nghiệp vụ (mỗi lệnh một terminal)
./mvnw -B -ntp -f services/post-service/pom.xml          spring-boot:run
./mvnw -B -ntp -f services/friend-service/pom.xml        spring-boot:run
./mvnw -B -ntp -f services/feed-service/pom.xml          spring-boot:run
./mvnw -B -ntp -f services/workflow-orchestrator/pom.xml spring-boot:run
```
