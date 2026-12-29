# 1단계: 빌드
FROM amazoncorretto:25 AS build
# mvnw가 Maven을 내려받아 풀 때 필요
RUN dnf install -y unzip tar gzip findutils && dnf clean all
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN bash ./mvnw -B -ntp dependency:go-offline
COPY src src
RUN bash ./mvnw -B -ntp package -DskipTests && cp target/MeLink-Backend-*.jar app.jar

# 2단계: 실행
FROM amazoncorretto:25
WORKDIR /app
ENV TZ=Asia/Seoul
COPY --from=build /app/app.jar app.jar
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=Asia/Seoul", "-jar", "app.jar"]
