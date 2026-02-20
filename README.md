# 🚀 GitPort (GitAnalyzer) - AI 프로젝트 분석 도구

> **GitHub 레포지토리를 한 번의 클릭으로 전문적인 이력서와 포트폴리오로 변환하세요.**

GitPort는 AI(Claude 3.5 Sonnet)를 활용하여 사용자의 GitHub 레포지토리를 심층 분석하고, 이력서에 바로 활용 가능한 프로젝트 설명과 상세 포트폴리오 문서를 자동으로 생성해 주는 서비스입니다.

---

## ✨ 핵심 기능

- **🎯 자동 프로젝트 분석**: 코드 구조, 사용 기술 스택, 의존성 및 핵심 비즈니스 로직을 AI가 자동으로 파악합니다.
- **📝 이력서용 프로젝트 소개 생성**: 프로젝트 개요, 핵심 기능, 기술적 특이사항, 프로젝트 성과를 포함한 전문적인 요약문을 작성합니다.
- **📚 상세 포트폴리오 문서화**: 기능 요구사항 분석, 핵심 구현 사항, 기술적 도전 과제 및 문제 해결 과정을 심도 있게 분석합니다.
- **🔐 GitHub 소셜 로그인**: GitHub 계정을 통한 간편한 회원가입 및 권한 관리 기능을 제공합니다.
- **💳 다중 결제 시스템**: 카카오페이(KakaoPay) 및 토스페이(TossPay)를 통한 구독 결제 기능을 지원합니다.
- **💎 구독 기반 서비스**: 무료 플랜(1일 1회 분석) 및 프리미엄 구독(무제한 분석 및 상세 분석) 시스템을 제공합니다.

---

## 🛠 기술 스택

### Backend

- **Core**: Java 17, Spring Boot 3.2.0
- **Security**: Spring Security (OAuth2 Client - GitHub)
- **Async API**: Spring WebFlux (WebClient)
- **Database**: MySQL, Spring Data JPA, Hibernate
- **AI Integration**: Anthropic Claude API (Claude 3.5 Sonnet)
- **Build Tool**: Maven

### Frontend

- **Structure**: Semantic HTML5
- **Logic**: Vanilla JavaScript (ES6 Modules)
- **Styling**: Vanilla CSS3 (Custom Design System, Glassmorphism UI)
- **Components**: 컴포넌트 기반 모듈 구조

---

## 🏗 프로젝트 구조

```text
src/
├── main/
│   ├── java/com/example/gitanalyzer/
│   │   ├── config/         # 보안 및 설정 (Security, WebClient)
│   │   ├── controller/     # API 엔드포인트 (Auth, Analysis, Payment)
│   │   ├── dto/            # 데이터 송수신 객체
│   │   ├── entity/         # 데이터베이스 엔티티 (User, Subscription)
│   │   ├── repository/     # 데이터 액세스 레이어
│   │   └── service/        # 비즈니스 로직 (AI 분석, 결제, GitHub 연동)
│   └── resources/
│       ├── static/         # 프론트엔드 리소스 (HTML, CSS, JS)
│       └── application.properties # 설정 파일
└── dockerfile              # 컨테이너화 설정
```

---

## 🚀 시작하기

### 📝 환경 변수 설정

프로젝트 실행을 위해 다음 환경 변수들이 필요합니다:

```properties
# GitHub OAuth
GITHUB_CLIENT_ID=your_client_id
GITHUB_CLIENT_SECRET=your_client_secret

# AI API
ANTHROPIC_API_KEY=your_claude_api_key

# Database
DB_URL=jdbc:mysql://your_db_url
DB_USERNAME=your_username
DB_PASSWORD=your_password

# Payment (Optional for testing)
KAKAOPAY_SECRET_KEY=your_key
TOSSPAY_SECRET_KEY=your_key
```

### ⚙️ 빌드 및 실행

```bash
# 빌드
./mvnw clean package

# 실행
java -jar target/gitanalyzer-backend-1.0.0.jar
```

---

## 📂 리팩토링 및 아키텍처 (2026.02)

최근 프론트엔드 코드를 **실무 관점의 모듈화 구조**로 리팩토링했습니다.

- **Modular JS**: 기능을 모듈 단위(`api.js`, `ui.js`, `payment.js`)로 분리하여 유지보수성 극대화
- **Clean CSS**: 테마 변수와 컴포넌트 스타일을 분리하여 디자인 시스템 구축
- **SEO Optimized**: 시맨틱 태그 및 메디 데이터를 활용한 검색 엔진 최적화

---

## 📄 라이선스

이 프로젝트는 MIT 라이선스 하에 배포됩니다.
