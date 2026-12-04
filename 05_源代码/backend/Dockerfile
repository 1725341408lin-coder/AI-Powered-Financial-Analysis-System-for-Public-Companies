# 构建阶段：用 Maven + JDK 编译打包
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

# 运行阶段：仅 JRE，镜像体积小
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/financial-analysis-backend-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
