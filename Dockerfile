# ---- build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw mvnw.cmd ./
RUN ./mvnw -q dependency:go-offline || true
COPY src src
RUN ./mvnw -q -DskipTests package

# ---- runtime stage ----
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S hrm && adduser -S hrm -G hrm
WORKDIR /app
COPY --from=build /build/target/hrm-0.0.1-SNAPSHOT.jar app.jar
RUN chown -R hrm:hrm /app
USER hrm
EXPOSE 2003
ENTRYPOINT ["java", "-jar", "app.jar"]
