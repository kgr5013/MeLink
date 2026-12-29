# MeLink-Backend

## 개발 환경

- Java 25
- Spring Boot 4.1.3
- Maven
- MyBatis, MySQL

## 처음 실행하기

1. MySQL에서 DB를 만듭니다.

```sql
CREATE DATABASE melink CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

2. `src/main/resources/application-secret.properties.example`을 복사해 같은 폴더에 `application-secret.properties`를 만듭니다.
3. 필요한 키를 채웁니다. 키는 담당자에게 받고, 이 파일은 커밋하지 않습니다.
4. `MeLinkBackendApplication`을 실행합니다.

## 패키지 구조

FBS의 대분류대로 패키지를 나누고, 각 패키지 안은 같은 구조로 통일합니다.

```
backend.spring.melinkbackend
├── common       공통
│   ├── config       SecurityConfig, CORS, 스케줄러 설정
│   ├── security     JWT 생성·검증 필터
│   ├── exception    공통 예외 처리
│   ├── response     공통 응답 형식
│   └── crypto       암호화 모듈 (김도윤)
├── member       회원·로그인·자녀·알레르기 (김경렬)
├── admin        관리자 (김경렬, AI 검수는 권동현)
├── school       학교 검색·팔로우·대표 학교 (이가희)
├── post         학부모 게시글 (이가희)
├── social       좋아요·댓글 (이가희)
├── feed         피드 (이가희)
├── message      쪽지 (이가희)
├── report       신고 (이가희)
├── todo         할 일·캘린더 (이가희)
├── letter       가정통신문 수집·사진 업로드·조회 (김승조)
├── ai           Gemini·번역 호출, 정리문 생성 (권동현)
├── meal         급식 (강민하)
├── alarm        알림·SSE·이메일 알림 (강민하)
└── payment      결제·구독 (김도윤)
```

`ai`는 FBS 대분류에는 없지만, 가정통신문과 급식이 함께 쓰고 담당자도 달라 따로 분리했습니다.

아직 없는 패키지는 담당자가 작업을 시작할 때 만듭니다.

### 패키지 안의 구조

`ai` 패키지를 예시로 참고하세요.

```
ai
├── controller   API 요청을 받는 곳
├── service      기능 처리
├── client       외부 API 호출 (필요한 패키지만)
├── mapper       MyBatis @Mapper 인터페이스
├── domain       테이블과 1:1인 클래스
└── dto          요청·응답 클래스
```

SQL 파일도 패키지와 같은 이름으로 나눕니다.

```
resources/mapper
├── ai/AiMapper.xml
├── member/MemberMapper.xml
├── school/SchoolMapper.xml
└── ...
```

## 코드 규칙

1. **다른 기능의 데이터는 그 기능의 Service로 가져옵니다.**
   예) `meal`에서 자녀 알레르기가 필요하면 `MemberMapper`가 아니라 `member`의 Service를 호출합니다. 피드처럼 여러 테이블을 합치는 조회는 `FeedMapper`에서 직접 JOIN해도 됩니다.
2. **클래스 이름은 프로젝트 전체에서 겹치지 않게 합니다.**
   패키지가 달라도 이름이 같으면 MyBatis 별칭이 충돌해 실행되지 않습니다. `CreateRequest` 대신 `PostCreateRequest`처럼 기능 이름을 붙입니다.
3. **`domain`을 그대로 응답하지 않습니다.**
   비밀번호 같은 값이 나갈 수 있으니 `dto`로 바꿔서 보냅니다.
4. **`common`을 고칠 때는 먼저 팀에 알립니다.**
   모두가 쓰는 코드라 충돌과 오류가 가장 많이 납니다.
5. **API 응답은 `ApiResponse`로 통일합니다.**
   성공하면 `ApiResponse.success(메시지, 데이터)`를 반환합니다.

   ```java
   return ApiResponse.success("가정통신문 조회 성공", response);
   ```
6. **오류는 `BusinessException`을 던집니다.**
   Controller에서 try-catch로 실패 응답을 직접 만들지 않습니다. `GlobalExceptionHandler`가 공통 형식으로 바꿔 줍니다.

   ```java
   throw new BusinessException(ErrorCode.NOT_FOUND, "가정통신문을 찾을 수 없습니다.");
   ```

   맞는 오류 코드가 없으면 `ErrorCode`에 추가하고 팀에 알립니다.
   공통 예외 처리는 `@RestController`에만 적용되고, 화면을 반환하는 `@Controller`에는 적용되지 않습니다.
브랜치와 커밋 규칙은 [프로젝트 README](../README.md)를 참고하세요.
