# Xếp hạng bảng tin

Tài liệu này mô tả cách `feed-service` chọn và sắp bài viết khi người dùng mở bảng tin. Cách làm mô phỏng 4 bước Meta đã công bố cho News Feed: kho bài, tín hiệu, dự đoán, điểm phù hợp. Sau 4 bước đó là các bước hạ điểm vì toàn vẹn, rerank để đa dạng và trộn bài gợi ý.

Phần đưa bài cũ vào bảng tin khi kết bạn (saga `friend-backfill`) vẫn như cũ. Xem [FRIEND_BACKFILL_RANKING.md](FRIEND_BACKFILL_RANKING.md). Ở luồng mới, điểm do saga tính chỉ là một tín hiệu (`BACKFILL_PRIOR`), không còn quyết định thứ tự.

## 1. Luồng tổng thể

```
Ghi (fan-out on write)                    Đọc (ranking on read)
post.created ─► feed_entry (kho bài)      GET /api/v1/feed
reaction/comment/post events ─►            1. Kho bài: feed_entry 30 ngày + bài PUBLIC 7 ngày của người lạ
   post_stats, post_engager,               2. Tín hiệu: post_stats, affinity, bạn chung, bạn bè đã tương tác
   user_author_affinity, feed_impression   3. Dự đoán: 4 hàm logistic
FE signals ─► feed_impression,             4. Điểm: V = 1·P(react) + 4·P(comment) + 0.5·P(dwell) − 6·P(hide)
   user_format_affinity                    5. Toàn vẹn → rerank đa dạng → trộn gợi ý → thăm dò 5%
                                           6. Lưu lô 60 bài vào Redis (phiên 30 phút), ghi feed_impression
```

Code nằm ở:
- `domain/ranking`: Java thuần, có unit test.
- `application/usecase/ReadFeedUseCase` và `CandidateAssembler`.
- `infrastructure/persistence/CandidateJdbcStore`.

## 2. Kho bài (inventory)

| Nguồn | Lấy từ | Giới hạn |
|---|---|---|
| `SELF`, `FRIEND` | `feed_entry` của người xem (fan-out và saga ghi vào) | 30 ngày, 300 bài mới nhất |
| `SUGGESTED` | `post_stats` có `visibility = 'PUBLIC'`, tác giả không phải bạn, không có trong `feed_entry` | 7 ngày, 150 bài; ưu tiên bài bạn bè đã tương tác, rồi bài đang lên nhanh |

Bị loại khỏi kho bài:
- Bài đã ẩn hoặc báo cáo (`feed_feedback`).
- Tác giả đang bị tạm ẩn (`author_snooze`).
- Tác giả chặn hoặc bị chặn (`blocked_pair`, chỉ áp dụng cho bài gợi ý; bài bạn bè đã bị xóa khỏi `feed_entry` khi chặn).

## 3. Tín hiệu

| Bảng | Nội dung | Cập nhật bởi |
|---|---|---|
| `post_stats` | format (TEXT, PHOTO, ALBUM), độ dài, engagement bait, số reaction và bình luận, `velocity` (suy giảm, nửa đời 6 giờ), lượt hiển thị, lượt ẩn, lượt báo cáo | event post, reaction, comment; tín hiệu từ FE; phản hồi; job đồng bộ |
| `post_engager` | ai đã thả cảm xúc hoặc bình luận vào bài nào | event reaction, comment |
| `user_author_affinity` | mức thân của người xem với tác giả (suy giảm, nửa đời 30 ngày), tín hiệu tiêu cực, số lần lướt qua mà không tương tác | event reaction, comment; click, xem lâu; ẩn, báo cáo, tạm ẩn |
| `user_format_affinity` | người xem tương tác với từng định dạng bài nhiều đến đâu | event; tín hiệu từ FE |
| `feed_impression` | mỗi lần phục vụ: vị trí, nguồn, vector đặc trưng, lý do, phiên bản mô hình, điểm; nhãn `seen_at`, `dwell_ms`, `clicked_at`, `reacted_at`, `commented_at`, `hidden_at` | `ReadFeedUseCase`, tín hiệu từ FE, event, phản hồi |

Trọng số khi cộng điểm thân:

| Hành động | Điểm |
|---|---|
| Thích | 1.0 |
| Thả cảm xúc khác (Yêu thích, Haha, ...) | 1.5 |
| Bình luận | 3.0 |
| Trả lời bình luận của người đó | 2.0 |
| Nhắc tên người đó | 1.0 |
| Thả cảm xúc vào bình luận của người đó | 0.5 |
| Mở trang cá nhân | 1.0 |
| Click vào bài | 0.5 |
| Xem bài quá 5 giây | 0.3 |

Điểm thân giảm dần theo thời gian chứ không bị xóa khi bỏ reaction.

Tín hiệu tiêu cực: ẩn bài cộng 1, báo cáo cộng 2, tạm ẩn cộng 2.

Event được dùng: `post.post.created/updated/deleted.v1` (thêm `mediaCount`, `content`), `interaction.reaction.created/removed.v1`, `comment.comment.created.v1` và event mới `comment.comment.deleted.v1`. Listener `RankingSignalListener` dùng group riêng `feed-service-ranking`, nên khi chạy lần đầu sẽ đọc lại lịch sử Kafka còn giữ. `InboxGuard` chống xử lý trùng.

Job `RankingJobs.syncPostStats` chạy mỗi phút. Job này bổ sung cho các bài trong `post_stats` còn thiếu `visibility` hoặc `media_count`, gồm bài có từ trước khi có V4 hoặc bài nhận reaction trước event `post.created`. Dữ liệu lấy qua `PostCatalog` và `EngagementReader`.

## 4. Đặc trưng và dự đoán

`FeatureExtractor` tạo 21 đặc trưng, đều nằm trong khoảng 0–1 (dùng `x/(x+k)`, log, hoặc 0/1):

- **Quan hệ:** `AFFINITY`, `RECIPROCITY`, `FRIEND`, `MUTUAL_FRIENDS`, `SELF`
- **Bài viết:** `RECENCY` (nửa đời 24 giờ), `REACTIONS`, `COMMENTS`, `VELOCITY`, `FRIENDS_ENGAGED`, `HAS_MEDIA`, `CONTENT_LENGTH`
- **Người xem:** `FORMAT_AFFINITY`, `NEGATIVE`, `FATIGUE`
- **Toàn vẹn và trạng thái:** `HIDE_RATE`, `SEEN`, `BUMPED`, `BAIT`, `BACKFILL_PRIOR`, `SUGGESTED`

Mỗi head là một hàm `P = σ(b + w·x)`:

| Head | Nhãn khi huấn luyện |
|---|---|
| `REACT` | người xem thả cảm xúc vào bài |
| `COMMENT` | người xem bình luận |
| `DWELL` | xem bài từ 4 giây trở lên |
| `HIDE` | ẩn hoặc báo cáo bài |

Trọng số khởi đầu nằm trong `ModelPriors`. Ví dụ với `REACT`: `AFFINITY` +2.5, `NEGATIVE` −2.0, `SEEN` −1.0.

## 5. Điểm, toàn vẹn và rerank

```
V      = 1·P(react) + 4·P(comment) + 0.5·P(dwell) − 6·P(hide)
score  = V × (bait ? 0.6 : 1) × (1 − min(0.8, 5·HIDE_RATE)) × (đã xem và không bump ? 0.15 : 1)
```

- Bình luận nặng gấp 4 lần thả cảm xúc, theo tiêu chí "meaningful social interactions" của Facebook từ năm 2018.
- `EngagementBait` nhận diện câu kêu gọi tương tác tiếng Việt như "like nếu", "bình luận 'có'", "tag 3 người bạn", không phân biệt dấu.
- Bài của chính mình đăng trong 6 giờ gần nhất được ghim lên đầu (score = 10 + độ mới).
- **Story bumping:** bài đã xem được đẩy lại lên tầng bài mới khi có bạn bè tương tác sau lần xem, với lý do `NEW_ACTIVITY`.

`DiversityReranker` chọn tham lam:
1. Chia hai tầng: bài chưa xem (gồm bài được bump) xếp trước, bài đã xem xếp sau. Ở giao diện hiện vạch "Bạn đã xem hết bài viết mới".
2. Phạt 0.6^k nếu đã có k bài cùng tác giả trong 3 vị trí gần nhất. Phạt 0.85 nếu trùng định dạng với 2 bài trước.
3. Khi còn bài bạn bè có score ≥ 0.05, mỗi 4 vị trí chỉ có tối đa 1 bài gợi ý. Hết bài bạn bè tốt thì bài gợi ý được lấp đầy, nhờ đó bảng tin chạy liên tục.
4. Khoảng 5% vị trí được lấy ngẫu nhiên từ nửa dưới để thăm dò. Seed theo phiên và lô. Mục đích là có dữ liệu ít thiên lệch cho huấn luyện.

## 6. Phân trang theo phiên

- Không có cursor: tạo `sessionId`, xếp hạng một lô 60 bài, lưu vào Redis (`feed:session:{viewer}:{session}:{batch}`, TTL 30 phút).
- Cursor có dạng `base64(sessionId|batch|offset)`. Hết lô thì xếp hạng lô tiếp theo, loại trừ các bài đã phục vụ trong phiên (`feed_impression.session_id`). Lô ít hơn 60 bài nghĩa là đã hết kho, `nextCursor = null`.
- Thứ tự trong một phiên không đổi nên không bị lặp hay sót bài. Mất Redis thì lô được xếp lại từ DB, loại trừ các bài đã phục vụ.

## 7. Huấn luyện

Job `RankingJobs.trainModel` chạy mỗi 15 phút (`feed.ranking.train-interval`). Có thể gọi ngay bằng `POST /internal/feed/ranking-model/train`.

1. Lấy tối đa 20.000 dòng `feed_impression` đã được xem hoặc đã bị ẩn trong 30 ngày.
2. Mỗi head chỉ học khi có ít nhất 5 mẫu dương và 20 mẫu âm.
3. Hồi quy logistic, tối ưu bằng Adam full-batch (600 vòng). Phạt L2 kéo trọng số về giá trị khởi đầu với hệ số `1/n`, nên ít dữ liệu thì mô hình bám giá trị khởi đầu, nhiều dữ liệu thì bám dữ liệu.
4. Đánh giá trên 20% mẫu giữ lại (logloss, AUC). Version mới chỉ được kích hoạt khi AUC ≥ 0.5.
5. Mọi version được lưu vào `ranking_model`. Xem bằng `GET /internal/feed/ranking-model`.

## 8. API cho giao diện

| Method | Path | Ghi chú |
|---|---|---|
| GET | `/api/v1/feed?cursor&limit` | Trả thêm `sessionId`; mỗi item có `source` (`SELF`, `FRIEND`, `SUGGESTED`), `reasons[]`, `socialContext`, `seenBefore` |
| POST | `/api/v1/feed/signals` | `{sessionId, events:[{postId, type, dwellMs}]}`, tối đa 50 event. `type`: `IMPRESSION`, `DWELL`, `CLICK`, `OPEN_COMMENTS`, `OPEN_MEDIA`, `PROFILE_CLICK`. Trả 202 |
| POST/DELETE | `/api/v1/feed/posts/{postId}/hide` | Ẩn hoặc hoàn tác ẩn. Không ẩn được bài của mình (400 `OWN_CONTENT`) |
| POST | `/api/v1/feed/posts/{postId}/report` | Báo cáo, đồng thời ẩn bài |
| POST/DELETE | `/api/v1/feed/authors/{authorId}/snooze` | Tạm ẩn người này 30 ngày, hoặc hoàn tác |
| GET | `/api/v1/feed/posts/{postId}/explanation` | Lý do, xác suất 4 head, các đặc trưng đóng góp nhiều nhất (`x_i · ∂V/∂x_i`). Trả 404 `NOT_SERVED` nếu bài chưa từng được phục vụ cho người xem |

## 9. Giống và khác Facebook

| | Facebook | SMBP |
|---|---|---|
| Kho bài | Bạn bè, nhóm, trang, Reels, bài gợi ý | Bạn bè, của mình, bài công khai của người lạ |
| Tín hiệu | Hàng nghìn | 21 đặc trưng tổng hợp từ 5 bảng |
| Dự đoán | Mạng nơ-ron nhiều tầng, hàng chục head | 4 hàm logistic, học lại mỗi 15 phút |
| Toàn vẹn | Bộ phân loại cho clickbait, tin sai, nội dung gần vi phạm | Regex engagement bait, tỉ lệ ẩn và báo cáo |
| Phản hồi | Ẩn, tạm ẩn, báo cáo, khảo sát "đáng thời gian không" | Ẩn, tạm ẩn, báo cáo; chưa có khảo sát |
| Đã xem / bumping | Có | Có (tầng đã xem, bump khi bạn bè tương tác) |
| "Tại sao tôi thấy bài này" | Có | Có, kèm xác suất và yếu tố đóng góp |
