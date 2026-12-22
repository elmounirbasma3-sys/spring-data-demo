# ============================================================
#  Dockerfile consumer-app — build "multi-stage" (idem producer)
# ------------------------------------------------------------
#  Stage 1 : compile le .jar avec Maven (image JDK complete)
#  Stage 2 : ne garde que le .jar dans une petite image JRE
# ============================================================

# ---- Stage 1 : compilation ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Cache des dependances tant que le pom.xml ne change pas
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Sources + packaging (tests ignores : demo rapide)
COPY src ./src
RUN mvn -B clean package -DskipTests

# ---- Stage 2 : execution ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# Pas d'EXPOSE : le consumer n'a pas de serveur web,
# il se connecte en SORTANT vers RabbitMQ (port 5672 du broker).

ENTRYPOINT ["java", "-jar", "app.jar"]
