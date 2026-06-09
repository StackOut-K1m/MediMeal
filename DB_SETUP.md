# MediMeal — 신규 개발자 DB 설정 가이드

## 1. MySQL 계정 생성

MySQL에 root로 접속한 뒤 아래 명령어를 실행하세요.

```sql
CREATE USER 'ssafy'@'localhost' IDENTIFIED BY 'ssafy';
GRANT ALL PRIVILEGES ON medimeal.* TO 'ssafy'@'localhost';
FLUSH PRIVILEGES;
```

> 이미 `ssafy` 계정이 있다면 이 단계는 건너뛰세요.

---

## 2. DB 및 테이블 생성

`backend/src/main/resources/schema.sql` 파일을 실행하세요.

```bash
mysql -u ssafy -p < backend/src/main/resources/schema.sql
```

비밀번호 입력창이 나오면 `ssafy` 를 입력하세요.

또는 MySQL Workbench / DBeaver에서 `schema.sql` 파일을 열고 실행해도 됩니다.

실행 후 생성되는 테이블:

| 테이블 | 설명 |
|--------|------|
| `users` | 사이트 계정 + 소셜 로그인 공통 사용자 (`refresh_token`에 JWT refresh 저장, `role` 컬럼 USER/ADMIN) |
| `user_profiles` | 사용자 건강 정보와 비밀번호 찾기용 연락 이메일 |
| `social_accounts` | 카카오·네이버·구글 연동 정보 |
| `posts` | 커뮤니티 게시글 (카테고리·조회수, 작성자 user_id FK) |
| `post_comments` | 게시글 댓글 (post_id·user_id FK) |

> 기존 DB를 업그레이드할 때는 `schema.sql` 재실행이 기존 데이터를 모두 삭제하므로, 데이터를 유지하려면 아래 ALTER/CREATE만 실행하세요.
>
> ```sql
> -- refresh_token 컬럼이 없으면 (JWT 도입 이전 버전)
> ALTER TABLE users ADD COLUMN refresh_token VARCHAR(512) NULL;
> -- role 컬럼이 없으면 (관리자 권한 도입 이전 버전)
> ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER';
> -- 특정 계정을 관리자로 지정 (관리자 가입 화면 없이 DB에서 직접)
> UPDATE users SET role='ADMIN' WHERE email='admin@example.com';
> ```
>
> 커뮤니티 게시판 테이블(`posts`, `post_comments`)이 없다면 `schema.sql`의 해당 `CREATE TABLE` 문만 실행하세요.

`schema.sql` 마지막에는 생성된 테이블을 확인하기 위한 `select * from ...` 쿼리가 포함되어 있습니다.

---

## 3. application.properties 확인

`backend/src/main/resources/application.properties` 의 DB 접속 정보를 확인하세요.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/medimeal?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true
spring.datasource.username=ssafy
spring.datasource.password=ssafy
```

로컬 MySQL 포트가 3306이 아니라면 URL의 포트 번호를 수정하세요.

### JWT 설정 (선택)

로그인 시 발급하는 JWT 관련 설정도 `application.properties`에 있습니다. 기본값으로 바로 동작하며, 운영 시에는 `MEDIMEAL_JWT_SECRET` 환경변수로 시크릿을 덮어쓰는 것을 권장합니다.

```properties
medimeal.jwt.secret=${MEDIMEAL_JWT_SECRET:...기본 시크릿...}   # 서버가 정하는 임의의 긴 문자열(외부 발급 아님)
medimeal.jwt.access-exp-min=30      # access 토큰 만료(분)
medimeal.jwt.refresh-exp-min=20160  # refresh 토큰 만료(분, 14일)
```

---

## 4. 소셜 로그인 키 설정

소셜 로그인을 사용하려면 각 플랫폼 개발자 콘솔에서 앱을 등록하고  
아래 항목을 `application.properties`에 입력해야 합니다.

### 카카오
- 콘솔: https://developers.kakao.com
- 앱 등록 후 **REST API 키**를 복사

```properties
kakao.client-id=발급받은_REST_API_키
kakao.client-secret=                          # 보안 강화 시 입력 (선택)
kakao.redirect-uri=http://localhost:8080/login/oauth2/code/kakao
```

카카오 콘솔 → 앱 설정 → 카카오 로그인 → Redirect URI에 아래 주소 등록:
```
http://localhost:8080/login/oauth2/code/kakao
```

---

### 네이버
- 콘솔: https://developers.naver.com
- 앱 등록 후 **Client ID / Client Secret** 복사

```properties
naver.client-id=발급받은_Client_ID
naver.client-secret=발급받은_Client_Secret
naver.redirect-uri=http://localhost:8080/login/oauth2/code/naver
```

네이버 콘솔 → 애플리케이션 → API 설정 → Callback URL에 등록:
```
http://localhost:8080/login/oauth2/code/naver
```

---

### 구글
- 콘솔: https://console.cloud.google.com
- OAuth 2.0 클라이언트 ID 생성 후 **Client ID / Client Secret** 복사

```properties
google.client-id=발급받은_Client_ID
google.client-secret=발급받은_Client_Secret
google.redirect-uri=http://localhost:8080/login/oauth2/code/google
```

구글 콘솔 → 사용자 인증 정보 → 승인된 리디렉션 URI에 등록:
```
http://localhost:8080/login/oauth2/code/google
```

---

## 5. 실행 순서

```bash
# 1. 백엔드 실행 (포트 8080)
cd backend
./mvnw spring-boot:run

# 2. 프론트엔드 실행 (포트 5173)
cd frontend
npm install
npm run dev
```

브라우저에서 http://localhost:5173 으로 접속하면 됩니다.

---

## 6. 정상 동작 확인

백엔드 서버 실행 후 콘솔 로그에서 DB 연결 오류 여부를 확인하세요.

로그에 아래와 같은 메시지가 없으면 정상입니다:
```
Communications link failure
Access denied for user
Table 'medimeal.users' doesn't exist
```
