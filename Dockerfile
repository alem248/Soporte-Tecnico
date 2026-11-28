# Dockerfile paramétrico: una sola receta para los cinco módulos.
# Se elige el módulo con el build arg MODULE, por ejemplo:
#   docker build --build-arg MODULE=ticket-service -t ticket-service .
FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /build
COPY . .
RUN test -n "$MODULE" && mvn -B -pl ${MODULE} -am clean package -DskipTests

FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
COPY --from=build /build/${MODULE}/target/*.jar /app/app.jar
# El puerto real lo define SERVER_PORT o PORT (Railway/Render lo inyectan)
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
