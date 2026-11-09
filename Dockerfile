FROM gradle:9.8.2-jdk21 AS build
WORKDIR /workspace
COPY --chown=gradle:gradle . .
RUN gradle --no-daemon bootJar -x test

FROM amazoncorretto:21-alpine
WORKDIR /app
COPY --from=build /workspace/build/libs/apifutbol-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 10000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
