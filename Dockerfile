FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
# Las dependencias van en su propia capa: solo se descargan de nuevo si cambia el pom.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package \
    && java -Djarmode=tools -jar target/ordearly-0.0.1-SNAPSHOT.jar extract --destination app

# Con las librerías fuera del .jar arranca antes, y el plan gratis lo despierta a menudo.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system ordearly && useradd --system --gid ordearly --home-dir /app ordearly
COPY --from=build --chown=ordearly:ordearly /workspace/app/lib lib
COPY --from=build --chown=ordearly:ordearly /workspace/app/ordearly-0.0.1-SNAPSHOT.jar ordearly.jar
USER ordearly
EXPOSE 8081
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70.0"
ENTRYPOINT ["java", "-jar", "/app/ordearly.jar"]
