# Chạy SMBP trên máy local bằng VS Code

Tài liệu này dành cho thành viên nhóm vừa pull nhánh `dev_branch`: làm theo từ trên xuống là chạy được toàn bộ service bằng VS Code và gọi được 3 luồng mẫu bằng Postman.

**Nguyên tắc:** mọi app Java (11 app) chạy trong **VS Code**; chỉ hạ tầng chạy trong **Docker** (PostgreSQL, Redis, Kafka, Kafka UI, Zeebe/Operate).

> Không chạy `eureka-server` / `api-gateway` / `config-server` trong Docker khi các service chạy trong VS Code: gateway trong container sẽ không gọi tới được service trên máy bạn.

---

## 1. Cần cài

| Công cụ | Ghi chú |
|---|---|
| JDK 21 | Mọi module build với Java 21 |
| Docker Desktop | Cấp cho WSL2 tối thiểu ~3,5 GiB RAM (Settings → Resources) |
| VS Code | + extension **Extension Pack for Java** |
| Postman | Để gọi API |
| Git | |

Không cần cài Maven: repo có sẵn Maven Wrapper (`mvnw`).

## 2. Lấy code

```bash
git fetch origin
git checkout dev_branch
git pull
```

## 3. Secret cần xin trưởng nhóm

Gửi riêng từng người, **không commit, không gửi vào nhóm chat chung**.

| Secret | Dùng cho | Bắt buộc? |
|---|---|---|
| `ENCRYPT_KEY` | Khoá mã hoá của config-server. File `docker/compose.infra.yml` đòi biến này cho **mọi** lệnh compose, kể cả khi chỉ bật postgres | **Có** (để chạy được lệnh docker) |
| `GIT_USERNAME` + `GIT_TOKEN` | GitHub token chỉ-đọc để config-server clone repo private `hwymincoder/Hwymin-config` | Chỉ khi chạy config-server |

Chạy 3 luồng mẫu **không cần** config-server: mọi app đều khai báo `optional:configserver:` nên thiếu nó vẫn khởi động bình thường.

## 4. Tạo `docker/.env`

```bash
cp docker/.env.example docker/.env
```

Mở `docker/.env`, sửa:

- `ENCRYPT_KEY=` → khoá nhận ở bước 3.
- `DB_PORT=15432` → giữ nguyên nếu máy bạn **đã cài PostgreSQL** (nó chiếm cổng 5432). Máy không cài Postgres thì đổi thành `5432` cũng được.
- `DB_PASSWORD=` → đặt mật khẩu tuỳ ý (chỉ dùng local). **Nhớ giá trị này**, bước 6 cần dùng lại.

`docker/.env` đã nằm trong `.gitignore`, không bao giờ bị commit.

## 5. Bật hạ tầng bằng Docker

Chạy ở thư mục gốc repo:

```bash
docker compose -f docker/compose.infra.yml     up -d postgres redis
docker compose -f docker/compose.messaging.yml up -d
docker compose -f docker/compose.workflow.yml  up -d
```

Lưu ý:

- Dòng đầu **chỉ** bật `postgres redis`, không bật config-server/eureka/gateway trong Docker.
- **Máy đã từng chạy cả `compose.infra.yml`**: các container `smbp_config_server`, `smbp_eureka_server`, `smbp_api_gateway` có thể **tự bật lại khi mở Docker Desktop** (restart policy) và chiếm cổng 8070–8072. Kiểm tra bằng `docker ps`; nếu có thì tắt trước khi chạy app trong VS Code:

  ```bash
  docker stop smbp_config_server smbp_eureka_server smbp_api_gateway
  ```

- Zeebe cần khoảng 1 phút mới sẵn sàng. Kiểm tra bằng `docker ps` (cột STATUS là `healthy`).
- **Không bao giờ** dùng `--remove-orphans` với 3 file compose này: nó xoá container của 2 nhóm còn lại.

Kiểm tra Postgres đã có đủ database:

```bash
docker exec smbp_postgres psql -U smbp -d postgres -Atc "SELECT datname FROM pg_database WHERE datistemplate = false"
```

Phải thấy `userdb`, `postdb`, `frienddb`, `feeddb`, `commentdb`, `notificationdb`, `backfilldb`. Nếu thiếu, xem mục [Lỗi thường gặp](#10-lỗi-thường-gặp).

## 6. Biến môi trường cho app chạy trong VS Code: không cần làm gì

Mọi app (`services/*`, `infra/*`) tự nạp `docker/.env` qua `spring.config.import` trong `application.yml`, nên `DB_PORT`, `DB_PASSWORD`, `GIT_USERNAME`, `GIT_TOKEN`, `ENCRYPT_KEY`... lấy **cùng giá trị** Docker đang dùng ở bước 4. Sửa `docker/.env` rồi chạy lại app là có hiệu lực, không cần khởi động lại VS Code.

- File được tìm ở `../../docker/.env` (working directory là thư mục module, `cwd` trong `.vscode/launch.json`) hoặc `./docker/.env` (chạy từ gốc repo). Tự tạo cấu hình chạy với working directory khác thì app **không thấy** file (bỏ qua im lặng) và sẽ lỗi kết nối DB.
- Biến môi trường của hệ điều hành **ưu tiên hơn** `docker/.env`. Nếu trước đây đã `setx`, xoá đi để khỏi bị giá trị cũ đè (chạy trong cmd, rồi thoát hẳn VS Code và mở lại một lần):

  ```bat
  for %v in (DB_PORT DB_PASSWORD GIT_USERNAME GIT_TOKEN ENCRYPT_KEY) do reg delete HKCU\Environment /v %v /f
  ```

- `docker/.env` được đọc như file `.properties`: chỉ dùng dạng `KEY=VALUE`, **không** bọc giá trị trong dấu nháy (dấu nháy sẽ thành một phần giá trị), không dùng `export`.

## 7. Mở project và chạy trong VS Code

1. Cài extension **Extension Pack for Java** (`vscjava.vscode-java-pack`) và JDK 21.
2. **File → Open Folder** → chọn **thư mục gốc** repo. Đợi Java extension import Maven xong (góc dưới trái hết quay). Không cần `mvn install`.
3. Tab **Run and Debug** (Ctrl+Shift+D) đã có sẵn các cấu hình trong `.vscode/launch.json`:

   | Cấu hình | Chạy những gì |
   |---|---|
   | **SMBP - luồng mẫu** | eureka-server, api-gateway, post, friend, feed, workflow-orchestrator (đủ cho 3 luồng mẫu) |
   | **SMBP - tất cả** | Như trên + user, comment, notification, interaction |
   | Từng app riêng | Ví dụ `post-service`, `config-server`... |

4. Chọn **SMBP - luồng mẫu** → F5. Mỗi app có log riêng trong **Debug Console** (chọn app ở ô Call Stack). Dừng một app thì dừng tất cả (`stopAll`).
5. Đợi **khoảng 30–60 giây** sau khi các app báo `Started ...Application`: service cần thời gian đăng ký lên Eureka và gateway cần làm mới danh sách service. Gọi qua gateway quá sớm sẽ nhận câu trả lời fallback (xem mục 10).

Mỗi cấu hình đặt `cwd` = thư mục module (giống IntelliJ) để app tìm thấy `../../docker/.env` (mục 6). Tự thêm cấu hình mới thì **giữ `cwd` và biến `EUREKA_INSTANCE_HOSTNAME`**.

Nếu báo lỗi Lombok / không thấy class: Command Palette → **Java: Clean Java Language Server Workspace**.

### Vì sao cấu hình chạy có biến `EUREKA_INSTANCE_HOSTNAME=localhost`

Mặc định mỗi service đăng ký lên Eureka bằng **tên máy** (ví dụ `PHN-F0013935.mshome.net`). api-gateway dùng bộ phân giải DNS riêng của Netty nên **không phân giải được** tên này trên máy Windows có Hyper-V/WSL, và lỗi bị circuit breaker che mất. Đặt `localhost` thì gateway gọi thẳng `localhost:<port>`, luôn đúng khi mọi thứ chạy trên cùng một máy. Nếu bạn tự tạo cấu hình mới, **nhớ thêm biến này**.

## 8. Kiểm tra đã chạy đúng

- Eureka dashboard: http://localhost:8070. Phải thấy `API-GATEWAY`, `POST-SERVICE`, `FRIEND-SERVICE`, `FEED-SERVICE`, `WORKFLOW-ORCHESTRATOR`.
- Health của từng app, ví dụ http://localhost:8002/actuator/health, phải trả `{"status":"UP", ...}`.

### Bảng cổng

| App / công cụ | Cổng / URL |
|---|---|
| eureka-server | http://localhost:8070 |
| config-server (tuỳ chọn) | 8071 |
| **api-gateway** | **http://localhost:8072** |
| user-service | 8001 |
| post-service | 8002 |
| friend-service | 8003 |
| feed-service | 8004 |
| comment-service | 8005 |
| notification-service | 8006 |
| interaction-service | 8007 |
| workflow-orchestrator | 8085 |
| Camunda Operate (xem workflow) | http://localhost:8080/operate (user/pass: `demo` / `demo`) |
| Kafka UI (xem topic, message) | http://localhost:8090 |
| PostgreSQL | `localhost:15432` (theo `DB_PORT`), user `smbp` |

user, comment, notification, interaction hiện là **service rỗng** (khởi động được nhưng chưa có API).

## 9. Test 3 luồng mẫu bằng Postman

### Chuẩn bị trong Postman

Tạo một Environment với biến:

| Biến | Giá trị |
|---|---|
| `gateway` | `http://localhost:8072` |

Đi qua gateway: `{{gateway}}/posts`, `{{gateway}}/friends`. Muốn bỏ qua gateway thì gọi thẳng cổng service (ví dụ `http://localhost:8002/posts`), kết quả như nhau.

Endpoint `/internal/**` là API nội bộ cho workflow, **không có route qua gateway**: phải gọi thẳng cổng service.

Để xem kết quả trong database, mở psql trong container (thay `feeddb` bằng DB cần xem):

```bash
docker exec -it smbp_postgres psql -U smbp -d feeddb
```

(Hoặc kết nối bằng DBeaver tới `localhost:15432`.)

### Luồng 1: Choreography (Outbox → Kafka → fan-out feed)

Đăng bài → post-service ghi bài + event vào bảng `outbox_event` trong cùng transaction → publisher đẩy lên Kafka topic `post.post.created.v1` → feed-service ghi bài vào feed của từng follower.

Dữ liệu mẫu có sẵn: user `22222222-2222-2222-2222-222222222222` và `33333333-3333-3333-3333-333333333333` đang follow user `11111111-1111-1111-1111-111111111111`.

**Request**

```
POST {{gateway}}/posts
Content-Type: application/json

{
  "authorId": "11111111-1111-1111-1111-111111111111",
  "content": "Bài test luồng 1"
}
```

**Kết quả mong đợi**: `201 Created`, body `{"postId": "<uuid>"}`.

**Kiểm tra** (thay `<postId>`):

```sql
-- trong feeddb: phải có 2 dòng, cho user 2222... và 3333...; created_by_workflow_key = NULL
SELECT user_id, author_id, created_by_workflow_key FROM feed_entry WHERE post_id = '<postId>';

-- trong postdb: event đã được publish (published_at khác NULL)
SELECT event_type, published_at FROM outbox_event WHERE aggregate_id = '<postId>';
```

Trên Kafka UI (http://localhost:8090) → Topics → `post.post.created.v1` sẽ thấy message.

> Hiện **chưa có API GET feed**, nên xem feed bằng SQL.

### Luồng 2: Saga orchestration (kết bạn → lấp bài cũ vào feed)

Tạo kết bạn → friend-service publish `friend.friendship.created.v1` qua Kafka → workflow-orchestrator khởi động process BPMN `friend-backfill` trên Zeebe: lấy bài gần nhất của người bạn (post-service) → ghi vào feed của `userId` (feed-service) → xác nhận.

Tạo 2 UUID mới, dán cố định vào các request bên dưới: **X** (người bạn, có bài viết) và **U** (người dùng). Lấy UUID bằng PowerShell `[guid]::NewGuid()` (chạy 2 lần). Không dùng `{{$randomUUID}}` của Postman ở đây: biến đó sinh UUID khác nhau ở mỗi lần gửi, nên X ở bước 1 và bước 2 sẽ không khớp.

**Bước 1:** tạo vài bài cho X (gửi 2–3 lần):

```
POST {{gateway}}/posts
Content-Type: application/json

{ "authorId": "<X>", "content": "Bài của X" }
```

**Bước 2:** U kết bạn với X:

```
POST {{gateway}}/friends
Content-Type: application/json

{ "userId": "<U>", "friendId": "<X>" }
```

**Kết quả mong đợi**: `201 Created`, body `{"friendshipId": "<uuid>"}`.

**Kiểm tra** sau 1–2 giây:

```sql
-- trong feeddb: các bài của X đã vào feed của U;
-- created_by_workflow_key = mã process instance trên Zeebe
SELECT post_id, author_id, created_by_workflow_key FROM feed_entry WHERE user_id = '<U>';
```

Trên Operate (http://localhost:8080/operate) → process **Friend backfill** → instance mới nhất: trạng thái **Completed**, đi qua `Fetch backfill posts → Bulk insert feed → Confirm backfill → Backfilled`.

Muốn tự gọi thử API nội bộ mà workflow dùng:

```
GET http://localhost:8002/internal/posts/backfill?authorId=<X>&limit=20
```

### Luồng 3: Saga bù trừ (compensation)

Giống luồng 2, nhưng U bị chặn: bước `Confirm backfill` bị feed-service từ chối (`409 USER_BLOCKED`), workflow chạy bước bù trừ **xoá các dòng feed vừa ghi**.

**Bước 1:** tạo UUID mới **U2**, đánh dấu U2 bị chặn trong `feeddb`:

```sql
INSERT INTO blocked_user (user_id) VALUES ('<U2>');
```

**Bước 2:** U2 kết bạn với X (dùng lại X từ luồng 2, vì X đã có bài):

```
POST {{gateway}}/friends
Content-Type: application/json

{ "userId": "<U2>", "friendId": "<X>" }
```

Vẫn trả `201 Created`: kết bạn thành công, còn phần lấp feed chạy bất đồng bộ phía sau.

**Kiểm tra:**

- Operate → instance mới nhất của **Friend backfill**: đi qua `Confirm backfill → User blocked → Compensate → Delete feed entries` và kết thúc ở **Compensated**.
- Log của workflow-orchestrator có dòng `business error USER_BLOCKED: feed-service answered 409`.
- Trong `feeddb`, feed của U2 **trống**: các dòng đã ghi ở bước `Bulk insert feed` đã bị xoá.

  ```sql
  SELECT count(*) FROM feed_entry WHERE user_id = '<U2>';   -- 0
  ```

## 10. Lỗi thường gặp

| Triệu chứng | Nguyên nhân / cách sửa |
|---|---|
| Gọi qua gateway nhận `An error occurred. Please try after some time or contact support team!!!` (HTTP 200) | Đây là trang fallback của circuit breaker. (1) Mới khởi động: đợi 30–60 giây rồi thử lại. (2) Service đích chưa chạy: xem Eureka dashboard. (3) Cấu hình chạy tự tạo thiếu `EUREKA_INSTANCE_HOSTNAME=localhost` (mục 7). Gọi thẳng cổng service để biết lỗi nằm ở gateway hay ở service. |
| `required variable ENCRYPT_KEY is missing a value` khi chạy `docker compose` | Thiếu `docker/.env` hoặc chưa điền `ENCRYPT_KEY` (mục 4). |
| Service báo `Connection refused` tới Postgres, hoặc `password authentication failed` | App không thấy `docker/.env` (`cwd` của cấu hình chạy khác thư mục module, xem mục 6), hoặc còn biến `setx` cũ đè giá trị. |
| `password authentication failed for user "smbp"` dù `.env` đúng | Đã đổi `DB_PASSWORD` sau khi volume Postgres được tạo (Postgres chỉ đọc mật khẩu lúc tạo volume lần đầu). Đồng bộ lại, không mất dữ liệu: `$pw=(Select-String '^DB_PASSWORD=' docker/.env).Line.Split('=',2)[1]; docker exec smbp_postgres psql -U smbp -d postgres -c "ALTER USER smbp PASSWORD '$pw'"` |
| `Port 8070/8071/8072 was already in use` | Container eureka/config/gateway cũ tự bật lại: `docker stop smbp_config_server smbp_eureka_server smbp_api_gateway`. |
| `database "postdb" does not exist` (hoặc DB khác) | Volume Postgres được tạo từ phiên bản cũ, lúc script `docker/initdb` còn ít database hơn (script chỉ chạy lần đầu tạo volume). Cách nhanh: `docker compose -f docker/compose.infra.yml down -v` rồi bật lại (**mất toàn bộ dữ liệu Postgres local**). Hoặc tạo tay: `docker exec smbp_postgres psql -U smbp -d postgres -c "CREATE DATABASE postdb"`. |
| `FlywayValidateException ... Migration checksum mismatch` | Có người đã **sửa file migration đã chạy** (`db/migration/**/V*.sql`), kể cả chỉ sửa comment. Không bao giờ sửa file migration cũ: thay đổi schema thì tạo file `V<n+1>__...sql` mới. Sửa: khôi phục file về bản gốc bằng `git checkout -- <file>`. |
| workflow-orchestrator báo lỗi kết nối `localhost:26500` / `8080` | Chưa bật `compose.workflow.yml`, hoặc Zeebe chưa `healthy`. |
| Log có `Connection refused` tới `localhost:8071` lúc khởi động | Bình thường khi không chạy config-server: app thử lấy config rồi bỏ qua (`optional:`). |

## 11. Tắt

- VS Code: bấm Stop (Shift+F5) trên thanh debug, dừng một app là dừng cả nhóm.
- Docker, theo thứ tự ngược lại:

  ```bash
  docker compose -f docker/compose.workflow.yml  down
  docker compose -f docker/compose.messaging.yml down
  docker compose -f docker/compose.infra.yml     down
  ```

  `down` giữ nguyên dữ liệu; `down -v` xoá luôn dữ liệu (volume).

## 12. Chạy test end-to-end

Module `services/messaging-e2e` chứa test end-to-end cho luồng 1 và luồng 2/3 (trên container Kafka, Postgres, Camunda thật qua Testcontainers). Cần Docker Desktop đang chạy; **không cần** bật hạ tầng ở mục 5 vì test tự tạo container riêng.

```bash
./mvnw -B -ntp -pl services/messaging-e2e -am test
```

Mất khoảng 1 phút (lần đầu lâu hơn vì phải tải image). Kết quả đúng là `BUILD SUCCESS`, với `FriendBackfillWorkflowTest` 6 test và `PostFeedOutboxTest` 4 test đều pass. Các dòng log `ERROR ... permanent failure, raising incident` trong lúc chạy là **bình thường**: đó là các ca test cố tình gây lỗi để kiểm tra nhánh xử lý lỗi.

Xem thêm: [ARCHITECTURE.md](ARCHITECTURE.md) (kiến trúc tổng thể), [docker/README.md](../docker/README.md) (chi tiết 3 file compose, RAM).
