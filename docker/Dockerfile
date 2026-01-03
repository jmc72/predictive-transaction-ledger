FROM eclipse-temurin:17-jre-ubi10-minimal
ARG SERVICE_PORT
ARG JAR_FILE
COPY "./build/libs/"${JAR_FILE} app.jar
EXPOSE ${SERVICE_PORT}
ENTRYPOINT ["java", "-jar", "app.jar"]

