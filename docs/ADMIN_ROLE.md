# 관리자 권한 (role)

사용자에게 `USER` / `ADMIN` 역할을 부여하고, 관리자에게 커뮤니티 글·댓글 삭제 권한을 주는 기능입니다.

## 개요

- `users` 테이블에 `role` 컬럼을 둔다 (`USER` 기본, `ADMIN` 승격).
- 관리자 가입 화면은 만들지 않는다 — **DB에서 직접 특정 계정을 `ADMIN`으로 지정**한다(안전).
- 로그인 응답에 `role`을 실어 프론트로 전달하고, 프론트는 `role === 'ADMIN'`일 때 관리자 UI를 노출한다.

## 동작 흐름

```
DB users.role = 'ADMIN'
  → 로그인(AuthService.login) 응답에 role 포함
  → 프론트 setCurrentUser({ ..., role })  (localStorage 저장)
  → currentUser.role === 'ADMIN' → isAdmin = true
  → 게시글/댓글에 삭제 버튼 노출 (PostDetailView.vue)
```

## 변경 파일

### 백엔드
| 파일 | 변경 |
|---|---|
| `resources/schema.sql` | `users`에 `role VARCHAR(20) NOT NULL DEFAULT 'USER'` 컬럼 |
| `domain/user/dao/UserDao.java` | `findRoleByEmail` |
| `resources/mapper/UserMapper.xml` | `findRoleByEmail` select |
| `domain/auth/service/AuthService.java` | 로그인 응답에 `role` 포함(null이면 `USER`) |

### 프론트엔드
| 파일 | 변경 |
|---|---|
| `views/LoginView.vue` | 로그인 시 `currentUser.role` 저장 |
| `views/PostDetailView.vue` | `isAdmin = currentUser.role === 'ADMIN'` (이미 존재) — 글/댓글 삭제 버튼 |

## 관리자 승격 방법

### 신규 DB (schema.sql로 새로 생성하는 경우)
`schema.sql`에 `role` 컬럼이 포함되어 있으므로 별도 작업이 필요 없다.
계정을 만든 뒤 승격 쿼리를 실행한다.

```sql
UPDATE users SET role = 'ADMIN' WHERE id = 1;
```

### 기존 DB (이미 운영 중인 경우) — 팀원 필독
기존 DB에는 `role` 컬럼이 없으므로 **각자 아래 마이그레이션을 1회 실행**해야 한다.

```sql
ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER name;
UPDATE users SET role = 'ADMIN' WHERE id = 1;   -- 관리자로 만들 계정 id
```

PowerShell에서 MySQL CLI를 직접 지정해 실행하는 예:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -ussafy -pssafy medimeal -e "ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER name; UPDATE users SET role='ADMIN' WHERE id=1;"
```

## 확인 방법

승격한 계정으로 로그인 API를 호출하면 응답에 `role`이 포함된다.

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@example.com","password":"****"}'
# → {"authenticated":"true", ..., "role":"ADMIN"}
```

브라우저에서는 **로그아웃 후 재로그인**해야 한다(기존 세션의 localStorage에는 role이 없기 때문). 재로그인 후 커뮤니티에서 남의 글/댓글에도 삭제 버튼이 보이면 정상이다.

## 한계 / 후속 작업

- **소셜 로그인(카카오·네이버·구글)에는 아직 role이 실리지 않는다.** 사이트(로컬) 계정만 동작한다. 소셜 계정을 관리자로 쓰려면 각 social controller의 리다이렉트와 `HomeView`에도 role 전달을 추가해야 한다.
- 현재 권한은 **프론트의 버튼 노출 수준**이다. `SecurityConfig`는 `permitAll` 상태라 백엔드 API 자체는 막혀 있지 않다. 관리자 전용 API를 실제로 보호하려면 서버 측 권한 검사(역할 기반 인가)를 별도로 추가해야 한다.
- `/api/admin/import/**`(식품·약물 적재)도 현재 권한 검사가 없다([DB_SETUP.md](../DB_SETUP.md) 2.6 참고).
