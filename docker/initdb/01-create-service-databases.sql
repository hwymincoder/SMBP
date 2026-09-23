-- Mỗi service một database riêng trên CÙNG một Postgres container (DB-per-service). Service này không đọc bảng của
-- service kia, và không có khoá ngoại xuyên database.
--
-- userdb/frienddb/commentdb/notificationdb: khung rỗng theo sơ đồ MSS_G7, chưa có bảng nào (Flyway của từng service
-- tự tạo bảng khi có migration đầu tiên). interaction-service CHƯA có DB ở đây - sơ đồ ghi rõ "DB TBD", thêm dòng
-- CREATE DATABASE khi quyết định xong.
--
-- Được Postgres tự chạy MỘT LẦN, chỉ khi volume dữ liệu còn trống (docker-entrypoint-initdb.d). Nếu volume
-- postgres-data đã có từ trước thì script KHÔNG chạy; tạo tay:
--   docker exec smbp_postgres psql -U smbp -d smbp -c "CREATE DATABASE <ten_db>"
-- (đổi -U theo DB_USER trong docker/.env). Không xoá volume chỉ vì việc này: nó chứa dữ liệu.
CREATE DATABASE userdb;
CREATE DATABASE postdb;
CREATE DATABASE frienddb;
CREATE DATABASE feeddb;
CREATE DATABASE commentdb;
CREATE DATABASE notificationdb;
CREATE DATABASE backfilldb;
