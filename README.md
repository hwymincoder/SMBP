# SMBP

Khung base backend Java theo mô hình Maven multi-module, cùng convention với `bussiness-backend`.

Repo hiện có **base + 2 module library skeleton** (`hwymin-core`, `hwymin-common`). Chưa có service nào.

## Stack

| Thành phần | Version |
|---|---|
| JDK | 21 |
| Spring Boot | 3.5.7 |
| Spring Framework | 6.2.12 |
| Maven | 3.9+ (Wrapper 3.3.4 / Maven 3.9.16) |
| PostgreSQL (local qua Docker) | 16-alpine |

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
│   ├── hwymin-core/                     # skeleton, chưa có class
│   └── hwymin-common/                   # skeleton, chưa có class
├── services/
│   └── pom.xml                          # Aggregator (parent = root), chưa có service con
├── docker/
│   ├── docker-compose.yml               # PostgreSQL local
│   └── .env
└── README.md
```

## Nguyên tắc POM

- Root POM chỉ aggregate module, **không** kế thừa Spring Boot và **không** import BOM.
- Mỗi module tự khai báo `<parent>` và dependency của mình.
- `library/*` POM độc lập, không khai báo `<parent>`.
- Module service kế thừa `spring-boot-starter-parent` (3.5.x), `java.version` = 21.

## Bước tiếp theo khi mở rộng

Thêm library mới (`hwymin-<domain>`):

1. Tạo `library/hwymin-<domain>/` theo Maven standard layout.
2. Viết POM độc lập: `groupId` = `com.hwymin`, **không** khai báo `<parent>`.
3. Thêm `<module>` vào `library/pom.xml`.

Thêm service đầu tiên:

1. Tạo `services/smbp-service/` từ Spring Boot Initializr.
2. POM service kế thừa `spring-boot-starter-parent` (3.5.7), `java.version` = 21.
3. Thêm `<module>smbp-service</module>` vào `services/pom.xml`.

## Lệnh thường dùng

```bash
# Build toàn reactor
./mvnw -B -ntp clean verify

# Build riêng 1 library để chứng minh POM độc lập
./mvnw -B -ntp -f library/hwymin-core/pom.xml clean verify

# Chạy PostgreSQL local
docker compose -f docker/docker-compose.yml up -d
```

Không commit credential production vào `application.yaml`, `.env`, Docker Compose hoặc CI YAML.
