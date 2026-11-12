-- Khoá cho tác vụ định kỳ (ShedLock). feed-service chạy nhiều pod trên Kubernetes (KEDA): mỗi tác vụ @Scheduled
-- (đồng bộ thống kê bài viết, huấn luyện model xếp hạng) chỉ được 1 pod chạy tại một thời điểm.
-- Mỗi dòng = 1 tác vụ: lock_until là lúc khoá tự hết hạn (kể cả khi pod giữ khoá chết giữa chừng).
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
