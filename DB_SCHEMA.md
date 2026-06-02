# DB Schema And Connection

현재 프로젝트의 DB 연결 정보와 사용하는 테이블을 정리한다.

## 연결 정보
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/medimeal
spring.datasource.username=ssafy
spring.datasource.password=ssafy
```

## 현재 사용하는 테이블

### users
역할:
- 사이트 회원가입 사용자 저장.
- 카카오/네이버/구글 소셜 사용자 기본 정보 저장.

현재 코드에서 사용하는 컬럼:
```text
id
email
password
name
profile_image_url
```

관련 코드:
```text
backend/src/main/java/com/medimeal/backend/domain/user/dao/UserDao.java
```

### social_accounts
역할:
- 소셜 로그인 제공자와 `users` 사용자를 연결.
- provider 값 예시: `KAKAO`, `NAVER`, `GOOGLE`

현재 코드에서 사용하는 컬럼:
```text
id
user_id
provider
provider_user_id
email
created_at
```

관련 코드:
```text
backend/src/main/java/com/medimeal/backend/domain/social/dao/SocialAccountDao.java
```

## 현재 코드에서 사용하지 않는 테이블
- `accounts`
- `profiles`

위 두 테이블은 현재 원본 프로젝트 백엔드 코드에서 사용하지 않는다. 예전 프로젝트 또는 이전 SQL 실행으로 DB에 남아 있을 수 있다.

## 참고 삭제 SQL
실행 전 MySQL Workbench에서 데이터와 외래키 관계를 확인한다.

```sql
DROP TABLE IF EXISTS profiles;
DROP TABLE IF EXISTS accounts;
```

## 추후 추가 가능 테이블
- `user_profiles`
- `foods`
- `meals`
- `meal_items`
- `nutrition_goals`
