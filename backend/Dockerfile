# syntax=docker/dockerfile:1
# Une seule image de construction pour les 5 services ; SERVICE choisit celui à empaqueter.
FROM maven:3.9-eclipse-temurin-21 AS construction
WORKDIR /src
COPY pom.xml .
COPY commun commun
COPY souscription-service souscription-service
COPY contrat-service contrat-service
COPY sinistre-service sinistre-service
COPY quittance-service quittance-service
COPY communication-service communication-service
COPY couverture couverture
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -T 1C package -DskipTests

FROM eclipse-temurin:21-jre-alpine AS extraction
ARG SERVICE
WORKDIR /app
COPY --from=construction /src/${SERVICE}/target/app.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination couches

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S iard && adduser -S iard -G iard -u 10001
WORKDIR /app
# Couches de la plus stable à la plus changeante : une modification du code ne renvoie que quelques Ko
COPY --from=extraction /app/couches/dependencies/ ./
COPY --from=extraction /app/couches/spring-boot-loader/ ./
COPY --from=extraction /app/couches/snapshot-dependencies/ ./
COPY --from=extraction /app/couches/application/ ./
USER 10001
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
