# BEJV27-2st-1TEAM
# MẹLink

> 학교 가정통신문을 짧게 정리해 한국어와 베트남어로 보여 주는 서비스

MẹLink는 경기도 화성시 초등학교 학부모를 위한 서비스입니다. 가정통신문에서 할 일, 준비물, 마감일을 뽑아 정리하고, 급식 알레르기와 제출 마감을 미리 알려 줍니다.

부트캠프 팀 프로젝트로 만든 시연용 서비스이며, 상업적으로 운영하지 않습니다.

## 주요 기능

| 기능 | 설명 |
|---|---|
| 가정통신문 수집 | 팔로우한 학교의 가정통신문을 평일 20시에 자동 수집하고 PDF·HWP·이미지에서 글자 추출 |
| AI 정리·번역 | 한 줄 요약, 정리문, 할 일, 준비물, 마감일을 한국어와 베트남어로 생성 |
| 사진 업로드 | 종이 가정통신문과 알림장을 사진으로 올려 정리 (JPG·PNG, 최대 3장) |
| 급식 | 나이스 급식 정보 조회, 메뉴 번역, 자녀 알레르기 표시 |
| 할 일 | 가정통신문에서 만든 할 일 관리, 구글 캘린더 동기화 |
| 알림 | 새 통신문·마감·알레르기 급식·댓글·쪽지·결제 알림 (SSE 실시간, 이메일) |
| 학교·커뮤니티 | 학교 검색·팔로우, 피드, 게시글, 댓글, 좋아요, 쪽지, 신고 |
| 회원 | 이메일·구글 로그인, 자녀와 알레르기 등록, 언어 설정 |
| 결제 | 토스페이먼츠 카드 등록, 월 정기결제, 해지 |
| 관리자 | 회원 관리, AI 결과 검수, 게시글·신고 처리 |

### 무료 / 유료

| 항목 | 무료 | 유료 (월 4,500원) |
|---|---|---|
| 학교 팔로우 | 1곳 | 여러 곳 |
| 자녀 등록 | 1명 | 여러 명 |
| 가정통신문 | 요약 | 전체 정리문, 원문 비교, 사진 업로드 |
| 급식 | 일간 | 주간, 재료 설명 |
| 할 일·구글 캘린더 | - | 이용 가능 |
| 마감 알림 | D-1 | D-1, D-3 |

## 가정통신문 처리 흐름

```mermaid
flowchart LR
    A[오늘시간표 API<br/>평일 20시] --> C[글자 추출<br/>Gemini · hwplib]
    B[사진 업로드] --> C
    C --> D[개인정보 가림]
    D --> E[(MySQL)]
    E --> F[AI 정리·번역<br/>1분 간격]
    F --> G[할 일 생성]
    F --> H[팔로워 알림]
```

- 이름, 휴대전화 번호, 주민등록번호 등은 저장하기 전에 가립니다. AI가 먼저 가리고, 정규식으로 한 번 더 확인합니다.
- 업로드한 사진은 디스크나 DB에 저장하지 않고, 글자를 읽은 뒤 버립니다.

## 기술 스택

| 분류 | 기술 |
|---|---|
| Language / Framework | Java 25, Spring Boot 4.1.3, Maven |
| 인증·보안 | Spring Security, JJWT 0.13.0, Google Identity Services |
| Database | MySQL 8.0, MyBatis |
| View | Thymeleaf, Thymeleaf Layout Dialect, JavaScript |
| AI | Spring AI 2.0.3 (Google Gemini) |
| 문서 처리 | hwplib, hwpxlib, jsoup |
| 알림 | SSE, Spring Mail |
| 외부 API | 오늘시간표, 나이스 교육정보, 토스페이먼츠, Google Calendar |
| 배포 | Docker Compose, GitHub Actions |

## 자동 실행 작업

| 시각·주기 | 작업 |
|---|---|
| 매일 03:00 | 정기결제 |
| 매일 05:00 | 팔로우한 학교의 2주치 급식 수집 |
| 매일 08:00 | 마감 D-1·D-3 알림 |
| 매일 18:00 | 다음 날 알레르기 급식 알림 |
| 평일 20:00 | 가정통신문 수집 |
| 1분 간격 | 대기 중인 가정통신문 AI 처리 |
| 10분 간격 | 급식 메뉴 번역, 구글 캘린더 동기화 |

## 실행 방법

### 로컬 실행

Java 25와 MySQL 8.0.13 이상이 필요합니다.

1. 저장소를 받습니다.

   ```bash
   git clone https://github.com/likelion-backendschool-10th/BEJV27-2st-1TEAM.git
   cd BEJV27-2st-1TEAM/MeLink-Backend
   ```

2. DB와 테이블을 만듭니다. 알레르기 항목과 요금제 데이터도 함께 들어갑니다.

   ```bash
   mysql -u root -p --default-character-set=utf8mb4 < sql/01_schema_1228.sql
   ```

3. `src/main/resources/application-secret.properties.example`을 같은 폴더에 `application-secret.properties`로 복사하고 값을 채웁니다. 로컬 HTTP 환경에서는 `jwt.cookie-secure=false`로 설정합니다.

4. 실행한 뒤 http://localhost:8080 에 접속합니다.

   ```bash
   ./mvnw spring-boot:run      # Windows PowerShell: .\mvnw.cmd spring-boot:run
   ```

학교 목록은 관리자 계정으로 `POST /api/admin/schools/sync`를 호출하면 나이스에서 불러옵니다.

### 주요 설정값

| 키 | 용도 |
|---|---|
| `spring.datasource.username` / `password` | MySQL 계정 |
| `spring.mail.username` / `password` | Gmail 발송 |
| `jwt.secret` | JWT 서명 (32바이트 이상) |
| `app.encryption-key`, `app.allergy-key` | 결제 정보·알레르기 암호화 |
| `spring.ai.google.genai.api-key` | Gemini |
| `todaytimetable.api-key` | 오늘시간표 |
| `neis.api-key` | 나이스 |
| `toss.secret-key`, `toss.client-key` | 토스페이먼츠 |
| `google.client-id` | 구글 로그인 |
| `google.calendar.*` | 구글 캘린더 |

`application-secret.properties`는 커밋하지 않습니다.

### Docker 실행

`.env`에 아래 값을 넣고, `MELINK_HOME` 폴더에 `application-secret.properties`를 둡니다.

```dotenv
DB_ROOT_PASSWORD=
DB_PASSWORD=
MELINK_HOME=/path/to/melink
```

```bash
docker compose --env-file .env up -d --build
```

## CI/CD

- `develop`, `main`에 PR을 올리거나 push하면 빌드와 테스트를 실행합니다.
- `main`에 push되면 테스트 통과 후 self-hosted runner에서 Docker Compose로 배포합니다.

## 프로젝트 구조

```
BEJV27-2st-1TEAM
├── .github/workflows    CI/CD
└── MeLink-Backend
    ├── sql              DB 스키마
    ├── compose.yml
    ├── Dockerfile
    └── src/main
        ├── java/backend/spring/melinkbackend
        │   ├── common   공통 설정, 예외, 응답, 암호화
        │   ├── member   회원, 로그인, 자녀, 알레르기
        │   ├── admin    관리자
        │   ├── school   학교 검색, 팔로우
        │   ├── notice   가정통신문 수집, 사진 업로드
        │   ├── ai       AI 정리·번역, 가정통신문 조회
        │   ├── meal     급식
        │   ├── alarm    알림
        │   ├── todo     할 일, 구글 캘린더
        │   ├── payment  결제, 구독
        │   ├── feed     피드
        │   ├── post     게시글
        │   ├── social   댓글, 좋아요
        │   ├── message  쪽지
        │   ├── report   신고
        │   └── home     홈 화면
        └── resources
            ├── mapper      MyBatis XML
            ├── templates   Thymeleaf 화면
            └── static      CSS, JavaScript
```

패키지 규칙과 코드 규칙은 [MeLink-Backend/README.md](MeLink-Backend/README.md)를 참고하세요.

## 팀 일단머지

| 이름 | 담당 |
|---|---|
| 강민하 (팀장) | 급식, 알림 |
| 김경렬 (서기) | 회원, 인증, 자녀·알레르기, 관리자 |
| 김승조 | 가정통신문 수집, 사진 업로드 |
| 권동현 | AI 정리·번역, AI 검수 |
| 이가희 | 학교, 게시글, 피드, 쪽지, 신고, 할 일·캘린더 |
| 김도윤 | 결제, 구독, 암호화 |

## 브랜치 룰

| 브랜치 | 용도 |
|---|---|
| `main` | 발표·제출용. 직접 push 금지 |
| `develop` | 개발 통합용. 직접 push 금지, PR로만 병합 |
| `feature/기능-작업` | 개인 작업용. `develop`에서 만들고 `develop`으로 병합 |
| `fix/기능-내용` | 버그 수정용 |

PR은 팀원 1명 이상이 확인한 뒤 병합합니다.

| 커밋 종류 | 쓰는 경우 |
|---|---|
| `feat` | 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 동작은 그대로, 코드 정리 |
| `docs` | 문서 수정 |
| `chore` | 설정, 라이브러리 |


---------
## 브랜치 룰

| 브랜치              | 용도                                                 |
| ------------------- | ---------------------------------------------------- |
| `main`              | 발표·제출용. 직접 push 금지                          |
| `develop`           | 개발 통합용. 직접 push 금지, PR로만 병합             |
| `feature/기능-작업` | 개인 작업용. `develop`에서 만들고 `develop`으로 병합 |
| `fix/기능-내용`     | 버그 수정용                                          |

브랜치 이름은 영어 소문자로, 기능은 패키지 이름과 같게 씁니다.
예) `feature/member-login`, `feature/meal-today`, `fix/payment-retry`

### 작업 순서

```
git switch develop
git pull
git switch -c feature/member-login

# 작업 후
git add .
git commit -m "feat: 로그인 API 추가"
git push -u origin feature/member-login
```

1. GitHub에서 `develop`으로 PR을 만듭니다.
2. 팀원 1명 이상이 확인한 뒤 병합합니다.
3. 병합한 브랜치는 삭제하고, 다음 작업은 `develop`을 pull 받은 뒤 새로 만듭니다.

### 커밋 메시지

| 종류       | 쓰는 경우                |
| ---------- | ------------------------ |
| `feat`     | 기능 추가                |
| `fix`      | 버그 수정                |
| `refactor` | 동작은 그대로, 코드 정리 |
| `docs`     | 문서 수정                |
| `chore`    | 설정, 라이브러리         |

### 지켜 주세요

- 작업을 시작하기 전에 `develop`을 pull 받습니다.
- 빌드가 되는 상태에서만 PR을 올립니다.
- `common`, `pom.xml`, `application.properties`를 고칠 때는 먼저 팀에 알립니다.
- `application-secret.properties`는 커밋하지 않습니다.
- 충돌이 나면 혼자 지우지 말고, 해당 코드 담당자와 함께 해결합니다.
