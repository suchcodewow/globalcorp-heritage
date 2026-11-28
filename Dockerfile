# syntax=docker/dockerfile:1
# Globalcorp Heritage UI. Multi-stage build so the image builds anywhere (laptop, Harness CI,
# any CI) with nothing but Docker. Tests run in the pipeline's Test step, not here.

FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -DskipTests package \
 && java -Djarmode=tools -jar target/heritage.jar extract --layers --launcher --destination /layers

FROM eclipse-temurin:21-jre-alpine
LABEL org.opencontainers.image.title="globalcorp-heritage" \
      org.opencontainers.image.description="Globalcorp web UI (Finance, Insurance, Retail)"
# Numeric UID so Kubernetes runAsNonRoot can verify it.
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
WORKDIR /app
COPY --from=build /layers/dependencies/ ./
COPY --from=build /layers/spring-boot-loader/ ./
COPY --from=build /layers/snapshot-dependencies/ ./
COPY --from=build /layers/application/ ./
USER 10001:10001
EXPOSE 8080
# Size the heap from the container memory limit; keeps the pod small in a shared namespace.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
