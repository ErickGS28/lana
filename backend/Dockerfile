# ===== Dependencias (se cachean mientras no cambie el pom.xml) =====
FROM eclipse-temurin:21-jdk AS deps
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline

# ===== Pruebas: el pipeline construye hasta aquí con --target test =====
FROM deps AS test
COPY src src
RUN ./mvnw -q test

# ===== Compilar =====
FROM deps AS build
COPY src src
RUN ./mvnw -q package -DskipTests

# ===== Ejecutar =====
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Solo informativo: el puerto NO se publica en el host, el proxy inverso entra por la red de Docker.
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]