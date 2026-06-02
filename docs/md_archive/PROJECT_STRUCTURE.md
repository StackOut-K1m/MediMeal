# MediMeal Project Structure

이 문서는 현재 파일 구조와 각 파일의 역할을 기록한다.

## Root
```text
medimeal_final_gwangju_02_kl-master
├─ backend
├─ frontend
├─ AGENTS.md
├─ AI_CONTEXT.md
├─ PROJECT_STRUCTURE.md
├─ WORKLOG.md
├─ TODO.md
├─ DB_SCHEMA.md
├─ MediMeal_1차_기획_초안.pdf
├─ MediMeal_Planning.md
├─ MediMeal_README.md
├─ MediMeal_WBS_Gantt.xlsx
├─ README.md
├─ package-lock.json
└─ 화면 설계 파일 초안.pdf
```

## Backend
```text
backend/src/main/java/com/medimeal/backend
├─ BackendApplication.java
├─ domain
│  ├─ auth
│  │  ├─ controller/AuthRestController.java
│  │  ├─ dto/LoginRequest.java
│  │  ├─ dto/SignupRequest.java
│  │  └─ service/AuthService.java
│  ├─ social
│  │  ├─ controller/KakaoLoginController.java
│  │  ├─ controller/NaverLoginController.java
│  │  ├─ controller/GoogleLoginController.java
│  │  ├─ dao/SocialAccountDao.java
│  │  ├─ dto/SocialUserProfile.java
│  │  ├─ service/SocialAccountService.java
│  │  └─ service/NaverPendingSignupService.java
│  └─ user
│     └─ dao/UserDao.java
└─ global
   └─ health
      ├─ controller/HealthRestController.java
      └─ service/HealthService.java
```

## Frontend
```text
frontend/src
├─ App.vue
├─ main.js
├─ style.css
├─ api
│  └─ authApi.js
├─ components
│  └─ common
│     ├─ AppHeader.vue
│     └─ AppFooter.vue
├─ composables
│  └─ useAuth.js
├─ router
│  └─ index.js
└─ views
   ├─ HomeView.vue
   └─ LoginView.vue
```

## 실행 명령
Backend:
```powershell
cd "C:\Users\jk007\OneDrive\바탕 화면\원본\medimeal_final_gwangju_02_kl-master\backend"
.\mvnw.cmd spring-boot:run
```

Frontend:
```powershell
cd "C:\Users\jk007\OneDrive\바탕 화면\원본\medimeal_final_gwangju_02_kl-master\frontend"
npm.cmd run dev
```

## 검증 명령
Backend:
```powershell
.\mvnw.cmd clean test
```

Frontend:
```powershell
npm.cmd run build
```
