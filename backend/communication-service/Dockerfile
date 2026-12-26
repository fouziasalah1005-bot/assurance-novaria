#________________________Stage Build___________________
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
# Contexte : backend/, car le service a besoin du pom.xml parent et du module commun
COPY . .
RUN mvn clean package -pl communication-service -am -DskipTests


#________________________Stage Runtime_________________
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/communication-service/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
