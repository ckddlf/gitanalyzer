# ============================================
# 1단계: 빌드 스테이지
# ============================================
FROM maven:3.9-eclipse-temurin-17-alpine AS build
# ↑ Maven과 Java 17이 포함된 이미지 사용
# AS build: 이 단계를 "build"라고 이름 붙임

WORKDIR /app
# ↑ 작업 디렉토리를 /app으로 설정

COPY pom.xml .
# ↑ pom.xml을 먼저 복사 (의존성 캐싱)

RUN mvn dependency:go-offline -B
# ↑ 의존성 다운로드 (시간 절약)

COPY src ./src
# ↑ 소스 코드 복사

RUN mvn clean package -DskipTests -B
# ↑ JAR 파일 빌드 (테스트 스킵)

# ============================================
# 2단계: 런타임 스테이지
# ============================================
FROM eclipse-temurin:17-jre-alpine
# ↑ Java만 있는 가벼운 이미지 (Maven 불필요)

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar
# ↑ 1단계에서 빌드한 JAR 파일만 복사

EXPOSE 8080
# ↑ 8080 포트 사용을 선언

ENV SPRING_PROFILES_ACTIVE=prod
# ↑ 환경 변수 기본값 설정

ENTRYPOINT ["java", "-jar", "app.jar"]
# ↑ 컨테이너 시작 시 실행할 명령