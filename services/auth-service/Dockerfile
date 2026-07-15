# ================= DEPENDENCY CACHE STAGE =================
FROM maven:3.9-eclipse-temurin-21 AS deps
WORKDIR /app

COPY mvnw .
COPY pom.xml .
COPY .mvn .mvn
RUN chmod +x mvnw

# Cache Maven dependencies
RUN ./mvnw -B -DskipTests dependency:go-offline

# ================= BUILD STAGE =================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Reuse cached Maven repo
COPY --from=deps /root/.m2 /root/.m2

COPY mvnw .
COPY pom.xml .
COPY .mvn .mvn
COPY src ./src

# NO CLEAN (important!)
RUN ./mvnw -B -DskipTests package

# ================= RUNTIME STAGE =================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk --no-cache upgrade

COPY --from=build /app/target/*jar app.jar

RUN mkdir -p static/uploads

EXPOSE 8081

CMD ["java","-XX:+UseContainerSupport","-XX:MaxRAMPercentage=75.0","-jar","app.jar"]
