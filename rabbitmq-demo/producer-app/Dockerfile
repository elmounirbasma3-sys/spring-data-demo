# ============================================================
#  Dockerfile producer-app — build "multi-stage"
# ------------------------------------------------------------
#  Stage 1 : compile le .jar avec Maven (image JDK complete)
#  Stage 2 : ne garde que le .jar dans une petite image JRE
#  => l'image finale est legere et ne contient pas Maven.
# ============================================================

# ---- Stage 1 : compilation ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# D'abord le pom.xml seul : Docker met cette couche en cache,
# donc les dependances ne sont re-telechargees que si le pom change.
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Ensuite les sources, puis le packaging (tests ignores : demo rapide)
COPY src ./src
RUN mvn -B clean package -DskipTests

# ---- Stage 2 : execution ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# Port du serveur web (POST /api/orders)
EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
