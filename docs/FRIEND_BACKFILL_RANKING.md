# Use case "Kết bạn → backfill feed có xếp hạng": communication diagram và thuật toán

> **Trạng thái: thiết kế đề xuất, chưa code.** Mục 2 mô tả code đang chạy trên `dev_branch`; từ mục 3 trở đi là phần muốn xây thêm.

## 1. Mục tiêu

Khi U kết bạn với X, hệ thống đưa bài cũ của X vào feed của U. Hiện tại nó chỉ lấy 20 bài mới nhất và ghi thẳng vào feed. Thiết kế này thay bước đó bằng một bước **xếp hạng**: bài nào vào feed, bao nhiêu bài, và đứng ở đâu so với bài của người khác phụ thuộc vào ba yếu tố:

- U và X **thân nhau tới mức nào** (U từng tương tác với bài của X, có bao nhiêu bạn chung);
- bài đó **được tương tác nhiều hay ít** (reaction, bình luận);
- bài đó **mới hay cũ**.

Luồng vẫn là saga orchestration trên Zeebe, vẫn có bù trừ như hiện tại.

## 2. Trạng thái

**Đã triển khai và kiểm chứng.** Thuật toán nằm ở `RankingPolicy` (feed-service), process ở `bpmn/friend-backfill.bpmn`. Cách chạy thử xem [E2E-FLOWS.md](E2E-FLOWS.md).

## 3. Thuật toán xếp hạng

### 3.1 Tín hiệu đầu vào

| Ký hiệu | Ý nghĩa | Lấy từ |
|---|---|---|
| `r_p`, `c_p` | Số reaction, số bình luận của bài `p` | interaction-service, comment-service |
| `r_ux`, `c_ux` | Số reaction, số bình luận **U đã để lại trên bài của X** trong 90 ngày gần nhất | interaction-service, comment-service |
| `m` | Số bạn chung của U và X | friend-service |
| `t_p` | Tuổi của bài `p`, tính bằng giờ | post-service (`created_at`) |

Bài ứng viên: bài của X trong **30 ngày** gần nhất, tối đa **50** bài mới nhất.

### 3.2 Công thức

Ba thành phần, mỗi thành phần nằm trong khoảng 0 đến 1:

```
Độ thân (một giá trị cho cả cặp U, X):
    raw = 1·r_ux + 3·c_ux + 2·m
    A   = raw / (raw + 10)

Độ hấp dẫn của bài p:
    e_p = r_p + 3·c_p
    E_p = e_p / (e_p + 20)

Độ mới của bài p (cứ 72 giờ giảm một nửa):
    D_p = 0.5 ^ (t_p / 72)

Điểm:
    score_p = (0.5·A + 0.3·E_p + 0.2) × D_p
```

Giải thích các lựa chọn:

- **Bình luận nặng gấp 3 reaction**: viết bình luận tốn công hơn bấm nút, nên là tín hiệu quan tâm mạnh hơn.
- **Dạng `x / (x + k)`**: tăng nhanh lúc đầu rồi bão hoà. 10 tương tác đầu tiên có ý nghĩa hơn nhiều so với tương tác thứ 100 tới 110, và một bài viral không lấn át được mọi thứ.
- **Hằng số 0.2**: điểm sàn cho bạn mới. Hai người chưa từng tương tác (`A = 0`) thì bài mới của X vẫn có điểm và vẫn xuất hiện; nếu không có nó, kết bạn xong feed không đổi gì.
- **Nhân với `D_p`** thay vì cộng: bài cũ thì dù thân hay hot cũng phải chìm dần.

Các hệ số (trọng số 0.5 / 0.3 / 0.2, hằng số 10 và 20, chu kỳ 72 giờ, cửa sổ 30 và 90 ngày) là giá trị khởi điểm, đặt trong cấu hình để chỉnh mà không sửa code.

### 3.3 Chọn bao nhiêu bài

```
K = 5 + round(15·A)          → từ 5 bài (chưa từng tương tác) tới 20 bài (rất thân)
Lấy K bài có score cao nhất, bỏ bài có score < 0.05.
Nếu sau khi bỏ còn dưới 3 bài thì vẫn giữ 3 bài điểm cao nhất (nếu X có đủ bài).
```

Bạn càng thân thì càng nhiều bài cũ được đưa vào; người vừa quen chỉ góp vài bài tốt nhất, không làm ngập feed.

### 3.4 Ví dụ tính

U đã thả 4 reaction và viết 2 bình luận trên bài của X, hai người có 3 bạn chung:

```
raw = 4 + 3·2 + 2·3 = 16        A = 16 / 26 = 0.615        K = 5 + round(9.2) = 14
```

| Bài | Reaction | Bình luận | Tuổi | E | D | score |
|---|---|---|---|---|---|---|
| p1 | 12 | 4 | 24 giờ | 24/44 = 0.545 | 0.794 | (0.308 + 0.164 + 0.2) × 0.794 = **0.533** |
| p2 | 0 | 0 | 144 giờ | 0 | 0.25 | (0.308 + 0 + 0.2) × 0.25 = **0.127** |

p1 đứng trên p2. Cả hai đều vượt ngưỡng 0.05 nên đều được ghi vào feed của U, kèm điểm.

### 3.5 Khi thiếu tín hiệu

interaction-service, comment-service hay friend-service có thể đang chết. Tín hiệu chỉ làm thứ tự tốt hơn, không phải điều kiện để backfill, nên:

- Job lấy tín hiệu retry 3 lần như các job khác.
- Hết retry thì **không tạo incident**: workflow đi tiếp với tín hiệu đó bằng 0.
- Mất hết tín hiệu thì `A = 0`, `E = 0`, điểm chỉ còn `0.2 × D_p`: thứ tự theo thời gian, lấy 5 bài. Tức là tự lùi về gần hành vi hiện tại.

Lỗi ở post-service (không có bài ứng viên) và feed-service (không ghi được) vẫn xử lý như hiện nay: retry, rồi incident.

## 4. Communication diagram

Số thứ tự trên mũi tên là thứ tự message. `5a`, `5b`, `5c` chạy song song.

```mermaid
flowchart LR
    Client([Client])
    GW[api-gateway]
    Friend[friend-service]
    Kafka[(Kafka)]
    Orch[workflow-orchestrator]
    Zeebe[(Zeebe)]
    Post[post-service]
    Inter[interaction-service]
    Cmt[comment-service]
    Feed[feed-service]

    Client -- "1: POST /friends" --> GW
    GW -- "1.1: chuyển tiếp" --> Friend
    Friend -- "2: friend.friendship.created.v1" --> Kafka
    Kafka -- "3: nhận event" --> Orch
    Orch -- "3.1: message friendship-created" --> Zeebe
    Zeebe -- "4, 5, 6, 7, 8: giao job" --> Orch
    Orch -- "4.1: lấy bài ứng viên" --> Post
    Orch -- "5a: đếm reaction + độ thân" --> Inter
    Orch -- "5b: đếm bình luận + độ thân" --> Cmt
    Orch -- "5c: đếm bạn chung" --> Friend
    Orch -- "6.1: chấm điểm và ghi feed" --> Feed
    Orch -- "7.1: xác nhận" --> Feed
    Orch -- "8.1: xoá dòng đã ghi, chỉ khi bị chặn" --> Feed
```

### Chi tiết từng message

| # | Từ → tới | Nội dung | Ghi chú |
|---|---|---|---|
| 1 | Client → api-gateway | `POST /friends {userId: U, friendId: X}` | |
| 1.1 | api-gateway → friend-service | Chuyển tiếp qua `lb://friend-service` | friend-service ghi `friendship` và `outbox_event` trong một transaction, trả `201 {friendshipId}` |
| 2 | friend-service → Kafka | Event `friend.friendship.created.v1` | OutboxPublisher đọc `outbox_event` và gửi |
| 3 | Kafka → orchestrator | `FriendshipCreatedListener` nhận event | Chống trùng bằng bảng inbox `consumed_event` |
| 3.1 | orchestrator → Zeebe | Publish message `friendship-created`, `messageId = eventId` | Zeebe tạo process instance; biến: `userId`, `friendId` |
| 4 | Zeebe → orchestrator | Job `fetch-candidate-posts` | |
| 4.1 | orchestrator → post-service | `GET /internal/posts/backfill/candidates?authorId=X&sinceDays=30&limit=50` | Trả `[{postId, createdAt}]` |
| 5 | Zeebe → orchestrator | Ba job song song: `fetch-reaction-signals`, `fetch-comment-signals`, `fetch-mutual-friends` | |
| 5a | orchestrator → interaction-service | Số reaction của từng bài ứng viên (`r_p`), và số reaction U đã thả trên bài của X (`r_ux`) | Lỗi sau 3 lần retry: dùng 0 |
| 5b | orchestrator → comment-service | Số bình luận của từng bài (`c_p`), và số bình luận U đã viết trên bài của X (`c_ux`) | Lỗi sau 3 lần retry: dùng 0 |
| 5c | orchestrator → friend-service | Số bạn chung của U và X (`m`) | Lỗi sau 3 lần retry: dùng 0 |
| 6 | Zeebe → orchestrator | Job `rank-insert-feed` | Xếp hạng rồi ghi feed cả hai chiều |
| 6.1 | orchestrator → feed-service | `POST /internal/feed/backfill/rank-insert` kèm bài ứng viên, tín hiệu, `workflowKey`, `rankedAt` | feed-service tính điểm (mục 3), chọn top K, ghi `feed_entry` kèm `score` |
| 7 | Zeebe → orchestrator | Job `confirm-backfill` | Giữ nguyên |
| 7.1 | orchestrator → feed-service | `POST /internal/feed/backfill/confirm` | `204`: xong. `409 USER_BLOCKED`: sang bước 8 |
| 8 | Zeebe → orchestrator | Job bù trừ `delete-feed-entries` | Chỉ khi 7.1 trả `USER_BLOCKED` |
| 8.1 | orchestrator → feed-service | `DELETE /internal/feed/entries?workflowKey=...` | Giữ nguyên: chỉ xoá dòng do chính workflow này ghi |

### Process BPMN sau khi đổi

```mermaid
flowchart LR
    S((Friendship<br/>created)) --> F[Fetch candidate posts]
    F --> G1{+}
    G1 --> R[Fetch reaction signals]
    G1 --> C[Fetch comment signals]
    G1 --> M[Fetch mutual friends]
    R --> G2{+}
    C --> G2
    M --> G2
    G2 --> I[Rank + insert feed]
    I --> CF[Confirm backfill]
    CF --> E1((Backfilled))
    CF -. "USER_BLOCKED" .-> CP[Compensate:<br/>delete feed entries]
    CP --> E2((Compensated))
```

## 5. Hai quyết định thiết kế chính

**Chấm điểm nằm ở feed-service, không nằm ở orchestrator.** Orchestrator chỉ đi gom dữ liệu rồi chuyển cho feed-service; công thức ở mục 3 là một class thuần trong `domain` của feed-service (ví dụ `BackfillRankingPolicy`). Lý do: "bài nào đáng lên feed" là nghiệp vụ của feed. Sau này luồng fan-out (đăng bài mới) cũng cần chấm điểm, và nó dùng lại được đúng class đó. Orchestrator giữ vai trò điều phối, đúng với luật mà `ArchitectureTest` đang ép.

**Điểm phải tính lại ra cùng kết quả khi retry.** Tuổi bài tính theo mốc `rankedAt` do orchestrator ghi vào biến của process ngay sau bước 4, không theo `now()` của feed-service. Nếu job 6 bị retry, feed-service nhận đúng dữ liệu cũ và ra đúng điểm cũ; cộng với `ON CONFLICT DO NOTHING` đang có, ghi lặp không gây sai lệch.

## 6. Khác biệt so với thiết kế ban đầu

- **Sắp xếp theo `rank_key`, không theo `score`:** `rank_key = epoch(createdAt) + score × 259200`. Nhờ vậy bài mới của fan-out (`score` cố định `0.2`) và bài backfill nằm chung một thang, bài mới không bị chìm dưới bài cũ điểm cao.
- **Backfill hai chiều trong một process instance:** mỗi chiều có độ thân riêng.
- **Bảng `feed_backfill_job`** thay cho cột `created_by_workflow_key`: bù trừ xoá theo `backfill_job_id`.
- **`score` numeric(12,6)** theo đặc tả CSDL trong báo cáo.

## 7. Điểm còn mở

- **Điểm feed bạn bè là tĩnh.** `score` tính một lần lúc ghi, không giảm theo thời gian. System feed thì được tính lại mỗi phút.
- **Các hệ số chưa được kiểm chứng bằng dữ liệu thật.** Chúng là điểm xuất phát hợp lý, không phải kết quả đo.
