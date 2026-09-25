-- Orchestrator chỉ cần bảng inbox cho InboxGuard. Không có bảng trạng thái workflow: Zeebe giữ toàn bộ trạng thái
-- (đang ở bước nào, còn bao nhiêu lần retry, có incident không), và tự phục hồi khi service khởi động lại.
CREATE TABLE consumed_event (
    event_id    uuid        NOT NULL,
    consumer    text        NOT NULL,
    consumed_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (event_id, consumer)
);
