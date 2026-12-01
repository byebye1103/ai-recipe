# 运行镜像：Spring Boot 4.2 / Java 21
# 构建：mvn -pl business package -DskipTests && docker build -t saas-backend:1.0.0 .
FROM eclipse-temurin:21-jre

ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=prod \
    JVM_OPTS=""

WORKDIR /app
COPY business/target/business-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JVM_OPTS -jar app.jar"]
