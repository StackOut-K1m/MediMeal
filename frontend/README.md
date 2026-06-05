# MediMeal Frontend

Vue 3 + Vite frontend입니다.

## VSCode에서 실행

1. VSCode에서 `C:\Users\jk007\OneDrive\바탕 화면\원본\medimeal_final_gwangju_02_kl-master\frontend` 폴더를 엽니다.
2. VSCode 터미널을 엽니다.

```powershell
npm.cmd install
```

3. 개발 서버를 실행합니다.

```powershell
npm.cmd run dev
```

4. 브라우저에서 접속합니다.

```text
http://localhost:5173
```
 
## Backend 연결

Frontend에서 `/api`로 시작하는 요청은 Vite proxy를 통해 `http://localhost:8080` backend로 전달됩니다.

Backend 실행:

```text
cd "C:\Users\jk007\OneDrive\바탕 화면\원본\medimeal_final_gwangju_02_kl-master\backend"
.\mvnw.cmd spring-boot:run
```
