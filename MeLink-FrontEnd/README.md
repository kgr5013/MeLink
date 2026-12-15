# MeLink-FrontEnd

## 개발 환경

- Node.js 22.12 이상 (20 버전은 20.19 이상)
- React, Vite
- Tailwind CSS, Axios, React-i18next, React Router

## 처음 실행하기

```
cd MeLink-FrontEnd
npm install
npm run dev
```

`http://localhost:5173`에서 확인합니다. `/api`로 시작하는 요청은 백엔드(`http://localhost:8080`)로 전달됩니다.

## 폴더 구조

```
src
├── api          axios.js, 기능별 API 호출 (memberApi.js, mealApi.js ...)
├── components   여러 화면이 같이 쓰는 컴포넌트
├── i18n         언어 설정, locales/ko.json, locales/vi.json
├── pages        기능별 화면 (백엔드 패키지와 같은 이름)
├── App.jsx      화면 주소 연결
└── main.jsx
```

아직 없는 폴더는 담당자가 작업을 시작할 때 만듭니다.

## 코드 규칙

1. API는 `src/api/axios.js`의 `api`로 호출합니다.
2. 화면 글자는 직접 쓰지 않고 `ko.json`과 `vi.json`에 함께 추가합니다. `"meal": { ... }`처럼 기능별로 묶습니다.

브랜치와 커밋 규칙은 [프로젝트 README](../README.md)를 참고하세요.
