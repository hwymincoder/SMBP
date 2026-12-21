# Image chung cho MỌI Spring Boot app (eureka-server, api-gateway, các service).
# Jar được build sẵn bằng Maven ở ngoài; build-images.sh chọn jar chạy được và đặt thành target/app.jar.
# Đừng gọi docker build trực tiếp, dùng: devops/docker/build-images.sh <prefix> <tag>
FROM eclipse-temurin:21-jre-alpine

# apk upgrade: lấy bản vá OS mới nhất lúc build (Trivy chặn CVE CRITICAL đã có bản vá).
RUN apk upgrade --no-cache && apk add --no-cache tzdata \
    && addgroup -S -g 1000 app && adduser -S -u 1000 -G app app
ENV TZ=Asia/Ho_Chi_Minh

WORKDIR /app
COPY --chown=app:app target/app.jar app.jar
USER app

# Tối ưu RAM cho máy nhỏ chạy ~10 JVM cùng lúc (xem devops/README.md, mục "Tối ưu RAM").
# Heap tính theo mem_limit của container (MaxRAMPercentage), nên chỉnh RAM ở compose.prod.yml, không phải ở đây.
#   UseSerialGC            : GC 1 luồng, tốn ít RAM nhất; đủ cho heap vài trăm MB.
#   TieredStopAtLevel=1    : chỉ dùng JIT C1 -> khởi động nhanh, code cache nhỏ; đổi lại chạy lâu chậm hơn chút.
#   Xss512k                : stack mỗi thread 512 KB thay vì 1 MB.
#   ExitOnOutOfMemoryError : hết heap thì thoát hẳn để Docker restart, thay vì treo nửa sống nửa chết.
ENV JAVA_TOOL_OPTIONS="-XX:+UseSerialGC -XX:MaxRAMPercentage=60 -XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=48m -XX:MaxMetaspaceSize=192m -Xss512k -XX:+ExitOnOutOfMemoryError"

# exec form: java là PID 1, nhận được SIGTERM khi "docker stop" -> graceful shutdown + tự huỷ đăng ký Eureka.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
