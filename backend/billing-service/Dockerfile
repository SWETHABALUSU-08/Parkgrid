# Build from the backend folder (Railway Root Directory: /backend)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Copy the Maven reactor and all module sources so parent/module resolution works.
COPY pom.xml ./pom.xml
COPY eureka-server/pom.xml ./eureka-server/pom.xml
COPY api-gateway/pom.xml ./api-gateway/pom.xml
COPY auth-service/pom.xml ./auth-service/pom.xml
COPY parking-service/pom.xml ./parking-service/pom.xml
COPY booking-service/pom.xml ./booking-service/pom.xml
COPY billing-service/pom.xml ./billing-service/pom.xml
COPY eureka-server/src ./eureka-server/src
COPY api-gateway/src ./api-gateway/src
COPY auth-service/src ./auth-service/src
COPY parking-service/src ./parking-service/src
COPY booking-service/src ./booking-service/src
COPY billing-service/src ./billing-service/src
RUN mvn -B -pl billing-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/billing-service/target/*.jar /app/app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
