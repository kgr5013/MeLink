# BEJV27-2st-1TEAM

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
