# ---------- 1. faza: build (Maven + JDK) ----------
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# najprej samo pom.xml -> odvisnosti se predpomnijo in ne prenašajo ob vsaki spremembi kode
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- 2. faza: zagon (samo JRE, alpine -> majhna slika) ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# zagon kot navaden uporabnik (ne root)
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/app.jar app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-jar", "app.jar"]
