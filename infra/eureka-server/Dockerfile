FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S -g 1000 appgroup && adduser -S -u 1000 -G appgroup appuser

# Múi giờ Việt Nam
ENV TZ="Asia/Ho_Chi_Minh"
RUN apk update && apk upgrade && apk add --no-cache curl tzdata \
    && cp /usr/share/zoneinfo/$TZ /etc/localtime \
    && echo $TZ > /etc/timezone \
    && apk del tzdata

# Build sẵn bằng Maven ở ngoài: ./mvnw -f infra/eureka-server/pom.xml clean package
COPY target/*.jar app.jar
RUN chown -R appuser:appgroup /app

ENV SERVER_PORT=8070
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE $SERVER_PORT

USER appuser

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD curl -fsS http://localhost:${SERVER_PORT}/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar app.jar --server.port=${SERVER_PORT}"]
