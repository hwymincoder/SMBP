# Test tay các luồng end-to-end

Tài liệu cho thành viên nhóm: gọi API như một FE thật (Postman, qua gateway) rồi lần theo dữ liệu qua database, Kafka và Zeebe. Cài đặt máy xem [LOCAL_SETUP.intellij.md](LOCAL_SETUP.intellij.md).

| Luồng | Kiểu phối hợp | Service |
|---|---|---|
| 1. Đăng bài → feed của bạn bè | Choreography (Outbox → Kafka) | post → feed |
| 2. Gửi lời mời kết bạn → thông báo | Choreography + SSE | friend → notification |
| 3. Chấp nhận → backfill có xếp hạng | Orchestration saga trên Zeebe | friend → orchestrator → post, interaction, comment, friend, feed |
| 4. Bị chặn giữa saga → bù trừ | Compensation BPMN | orchestrator → feed |
| 5. Lỗi hạ tầng | Incident, fallback, DLT | orchestrator, gateway, Kafka |

## 0. Chuẩn bị

Chạy run configuration **SMBP - tất cả** trong IntelliJ, đợi 30–60 giây, rồi import `docs/postman/SMBP-e2e-flows.postman_collection.json`.

| Công cụ | Địa chỉ |
|---|---|
| API Gateway (cửa duy nhất của FE) | http://localhost:8072 |
| Eureka | http://localhost:8070 |
| Kafka UI | http://localhost:8090 |
| Camunda Operate | http://localhost:8080/operate (`demo` / `demo`) |
| Mailpit (đọc email OTP) | http://localhost:8025 |
| MinIO Console | http://localhost:9001 |

Xem dữ liệu: `docker exec -it smbp_postgres psql -U smbp -d <db> -c "<SQL>"`. Mỗi service một DB: `userdb`, `postdb`, `frienddb`, `feeddb`, `commentdb`, `notificationdb`, `interactiondb`, `backfilldb`.

### Tạo 2 tài khoản

Mọi API (trừ `/api/v1/auth/**`) cần `Authorization: Bearer <accessToken>`. Trong collection, mục **Auth**:

1. **Register A** rồi **Register B**: trả `201 {userId}`.
2. Mở Mailpit, lấy mã OTP 6 số, đặt vào biến `otp`, chạy **Verify A** / **Verify B** (`204`). OTP hết hạn sau 5 phút.
3. **Login A** / **Login B**: script tự lưu `tokenA`, `tokenB`, `userA`, `userB`.

Đổi biến `emailA`, `emailB` khi chạy lại, vì email là duy nhất.

## 1. Đăng bài → feed

1. (Tuỳ chọn) **Upload media**: `POST /api/v1/media`, form-data field `file`, JPEG/PNG/WEBP tối đa 10 MB. Server kiểm tra nội dung thật của file, không tin phần đuôi. Trả `mediaId` và `url` đọc được trực tiếp từ MinIO.
2. **Create post**: `POST /api/v1/posts` với `{ "content", "visibility": "PUBLIC|FRIENDS|PRIVATE", "mediaIds": [] }`.
3. Post-service ghi `post` và `outbox_event` trong cùng một transaction, publisher đẩy lên topic `post.post.created.v1`.
4. Feed-service ghi một dòng `SELF` cho tác giả, một dòng `FRIEND` cho mỗi follower (trừ bài `PRIVATE`), và thêm bài `PUBLIC` vào `system_feed_entry`.

```sql
-- feeddb
SELECT user_id, source_type, score, backfill_job_id FROM feed_entry WHERE post_id = '<postId>';
SELECT engagement, score FROM system_feed_entry WHERE post_id = '<postId>';
```

**Read feed** (`GET /api/v1/feed?limit=20&cursor=`) trả bài đã ghép tác giả, reaction, số bình luận. Tài khoản `user_type=NEW` (chưa có bạn) nhận system feed; `EXISTING` nhận feed bạn bè theo `rank_key`. Trang đầu được cache Redis 30 giây và bị xoá khi feed thay đổi.

`user_type` nằm trong JWT, nên sau khi có bạn đầu tiên phải **login lại hoặc refresh** để thấy feed bạn bè.

## 2. Gửi lời mời kết bạn

1. B mở stream: `GET /api/v1/notifications/stream` với header `Authorization`. Trình duyệt phải dùng `fetch` vì `EventSource` không gửi được header.
2. A chạy **Send request**: `POST /api/v1/friends/requests` với `{ "toUserId" }`. Lúc này **chưa** có dòng `friendship`, chỉ có `friend_request` trạng thái `PENDING`.
3. Topic `friend.request.created.v1` tới notification-service, B nhận sự kiện SSE ngay.
4. Kiểm tra: `GET /api/v1/notifications`, `GET /api/v1/notifications/unread-count`.

## 3. Chấp nhận → backfill có xếp hạng

B chạy **Accept request**: `POST /api/v1/friends/requests/{requestId}/accept`. Đây là API do người dùng bấm nút, không phải trigger từ database. Friend-service tạo `friendship` và event `friend.friendship.created.v1` trong một transaction; orchestrator nhận event và khởi động process `friend-backfill`:

```mermaid
flowchart LR
  S((friendship-created)) --> F[fetch-candidate-posts]
  F --> P{{song song}}
  P --> R[fetch-reaction-signals] --> J{{gộp}}
  P --> C[fetch-comment-signals] --> J
  P --> M[fetch-mutual-friends] --> J
  J --> I[rank-insert-feed] --> K[confirm-backfill] --> E((Backfilled))
  K -- USER_BLOCKED --> D[delete-feed-entries] --> X((Compensated))
```

Một instance xử lý cả hai chiều. Độ thân tính riêng cho mỗi chiều, nên hai người có thể nhận số bài khác nhau.

| Đại lượng | Công thức |
|---|---|
| Độ thân A | `raw = reactions + 3·comments + 2·mutual`, `A = raw / (raw + 10)` (tương tác 90 ngày) |
| Độ sôi nổi E | `e = reactions + 3·comments`, `E = e / (e + 20)` |
| Độ mới D | `0.5 ^ (số giờ / 72)` |
| Điểm | `score = (0.5·A + 0.3·E + 0.2) × D` |
| Số bài | `K = 5 + round(15·A)`; bỏ bài `score < 0.05` nhưng luôn giữ ít nhất 3 bài |
| Khoá sắp xếp | `rank_key = epoch(createdAt) + score × 259200` |

Ứng viên: bài `PUBLIC` và `FRIENDS` trong 30 ngày, tối đa 50 bài mỗi chiều. Tín hiệu lỗi hết retry thì coi là 0, saga vẫn chạy; riêng bước lấy bài lỗi thì tạo incident.

```sql
-- feeddb
SELECT status, workflow_key FROM feed_backfill_job ORDER BY created_at DESC LIMIT 3;
SELECT post_id, score, rank_key FROM feed_entry WHERE backfill_job_id IS NOT NULL ORDER BY rank_key DESC;
```

Mẫu đã đo: B có 3 reaction, 2 bình luận trên bài của A, 2 bạn chung (`raw = 13`, `A = 0.565`). Bài không có tương tác nào được `0.4826`, đúng công thức; so với `0.2` của một cặp không có tín hiệu.

Trên Operate, instance đi qua toàn bộ sơ đồ và kết thúc ở **Backfilled**.

## 4. Bị chặn giữa saga → bù trừ

Chặn trên API xong thì lời mời bị từ chối ngay, nên muốn thấy nhánh bù trừ cần giả lập việc chặn xảy ra **trong lúc** saga chạy. Trước khi Accept, ghi trực tiếp vào bản sao của feed-service:

```sql
-- feeddb
INSERT INTO blocked_pair (blocker_id, blocked_id) VALUES ('<userA>', '<userB>');
```

Sau khi Accept: `rank-insert-feed` vẫn ghi feed, `confirm-backfill` nhận `409 USER_BLOCKED`, `delete-feed-entries` xoá đúng các dòng có `backfill_job_id` của job này. Dòng do fan-out ghi trước đó không bị đụng tới. Job chuyển sang `COMPENSATED`, instance kết thúc ở **Compensated**.

## 5. Lỗi hạ tầng

| Kịch bản | Cách thử | Kết quả mong đợi |
|---|---|---|
| Post-service chết khi backfill | Tắt post-service, rồi Accept | Zeebe retry 3 lần, sau đó **incident** trên Operate, không bù trừ. Bật lại service, bấm *Retry* trên Operate |
| Tín hiệu chết | Tắt interaction-service, rồi Accept | Saga vẫn hoàn tất, log `ranking signal unavailable`, điểm tính với tín hiệu 0 |
| Feed-service chết | Tắt feed-service, gọi Read feed | Gateway chuyển sang `GET /api/v1/posts/feed`, vẫn `200`. Bản dự phòng chỉ có `authorId`, không có `author`, `reactions`, `commentCount` |
| Upstream chết | Tắt post-service, gọi Create post | `503` JSON `{ "code": "SERVICE_UNAVAILABLE", ... }` |
| Message hỏng | Gửi chuỗi không phải JSON vào `post.post.created.v1` trên Kafka UI | Thử lại 3 lần rồi chuyển sang `post.post.created.v1.DLT`, consumer chạy tiếp |
| Giao trùng | Gửi lại một event | `consumed_event` chặn, không xử lý hai lần |

## Danh sách API

Tất cả đi qua gateway. `/internal/**` không có route qua gateway.

| Service | API |
|---|---|
| Auth | `POST /api/v1/auth/{register, verify-email, resend-otp, login, refresh, logout, forgot-password, reset-password}` |
| User | `GET /api/v1/users/me`, `PUT /api/v1/users/me/profile`, `POST /api/v1/users/me/avatar`, `GET /api/v1/users/search?q=&cursor=&limit=`, `GET /api/v1/users/{userId}`, `POST /api/v1/users/profiles` (tối đa 100 id) |
| Media | `POST /api/v1/media` |
| Post | `POST /api/v1/posts`, `GET /api/v1/posts?authorId=&cursor=&limit=`, `GET /api/v1/posts/feed`, `GET`, `PUT`, `DELETE /api/v1/posts/{postId}` |
| Story | `POST /api/v1/stories`, `GET /api/v1/stories`, `DELETE /api/v1/stories/{storyId}` |
| Friend | `POST /api/v1/friends/requests`, `GET /api/v1/friends/requests?direction=INCOMING\|OUTGOING`, `POST .../{id}/accept`, `POST .../{id}/decline`, `DELETE .../{id}`, `GET /api/v1/friends?userId=`, `DELETE /api/v1/friends/{friendId}`, `POST /api/v1/friends/relationships` (tối đa 100 id, trả `SELF`, `FRIENDS`, `OUTGOING`, `INCOMING`, `NONE` hoặc `BLOCKED`) |
| Block | `GET /api/v1/blocks`, `POST`, `DELETE /api/v1/blocks/{userId}` |
| Feed | `GET /api/v1/feed?cursor=&limit=` |
| Comment | `POST`, `GET /api/v1/posts/{postId}/comments`, `GET .../comments/count`, `POST`, `GET /api/v1/comments/{commentId}/replies`, `GET`, `PUT`, `DELETE /api/v1/comments/{commentId}` (`GET` trả `postId` của bình luận) |
| Reaction | `PUT /api/v1/reactions`, `POST /api/v1/reactions/summary`, `GET /api/v1/reactions` |
| Notification | `GET /api/v1/notifications`, `GET .../unread-count`, `PATCH .../{id}/read`, `PATCH .../read-all`, `GET .../stream` |

Lỗi thống nhất dạng `{ "code", "message" }`.

## Chạy tự động

```bash
./mvnw -B -ntp -pl services/messaging-e2e -am test
```

Test dùng Kafka, Postgres và Zeebe thật qua Testcontainers, chỉ cần Docker Desktop đang chạy.
