FROM eclipse-temurin:17
EXPOSE 8082
ADD target/content-service-1.0.0.jar content-service.jar
ENTRYPOINT ["java", "-jar", "content-service.jar"]
