# 커뮤니티 프로젝트

게시글 작성, 댓글, 회원 인증 기능을 갖춘 커뮤니티 웹 애플리케이션입니다.

## 목차
- [기술 스택](#기술-스택)
- [전체 아키텍처](#전체-아키텍처)
- [프로젝트 구조](#프로젝트-구조)
- [설정 파일](#설정-파일)
- [실행 방법 (Windows)](#실행-방법-windows)
- [트러블슈팅](#트러블슈팅)
  - [1. 게시글 조회수가 2씩 증가하는 문제](#1-게시글-조회수가-2씩-증가하는-문제)
  - [2. JWT 인증 필터에서 memberId 전달 문제](#2-jwt-인증-필터에서-memberid-전달-문제)

## 기술 스택

### Frontend
- **TypeScript**
- **Next.js** 16
- **React** 19
- **Tailwind CSS** 4
- **Axios** — HTTP 클라이언트

### Backend
- **Java** 17
- **Spring Boot** 3.5
- **Spring Security** — JWT 기반 인증/인가
- **Spring Data JPA** — ORM
- **QueryDSL** 5.1 — 타입 세이프 동적 쿼리
- **Spring Data Redis** — 토큰 저장소 / 캐시
- **Spring Boot Starter Validation** — 요청 검증
- **JJWT** 0.12 — JWT 생성 및 검증
- **PostgreSQL** — RDBMS
- **Lombok** — 보일러플레이트 제거
- **Gradle** — 빌드 도구



## 전체 아키텍처

```
┌──────────────────┐        ┌──────────────────────┐        ┌─────────────┐
│   Next.js App    │  HTTP  │   Spring Boot API    │  JPA   │ PostgreSQL  │
│   (Port 3000)    │◄──────►│   (Port 8080)        │◄──────►│ (Port 5432) │
│                  │        │                      │        └─────────────┘
│  - App Router    │        │  - Spring Security   │
│  - TypeScript    │        │  - JWT Filter        │        ┌─────────────┐
│  - Tailwind CSS  │        │  - QueryDSL          │◄──────►│   Redis     │
└──────────────────┘        └──────────────────────┘        │ (Port 6379) │
                                                            └─────────────┘
```



## 프로젝트 구조

```
community-project/
├── frontend/          # Next.js 프론트엔드
└── backend/           # Spring Boot 백엔드
    └── src/main/java/com/community/backend/
        ├── auth/      # 인증 (JWT)
        ├── member/    # 회원
        ├── post/      # 게시글
        ├── comment/   # 댓글
        ├── common/    # 공통 모듈
        └── config/    # 설정
```

모노레포가 아닌 **백엔드/프론트엔드 분리 구조**를 사용한다. 실무에서 배포 파이프라인이 다르고 팀이 나뉘는 경우가 대부분이므로, 처음부터 분리해서 시작한다.



## 설정 파일

### `backend/src/main/resources/application.yml` — 공통 설정

```yaml
spring:
  profiles:
    active: dev
```

### `backend/src/main/resources/application-dev.yml` — 개발 환경

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/community_dev
    username: postgres
    password: postgres
    driver-class-name: org.postgresql.Driver

  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        format_sql: true
        default_batch_fetch_size: 100

  data:
    redis:
      host: localhost
      port: 6379

jwt:
  secret: ZGV2LXNlY3JldC1rZXktZm9yLWNvbW11bml0eS1wcm9qZWN0LW11c3QtYmUtbG9uZy1lbm91Z2g=
  access-token-validity: 1800000      # 30분 (ms)
  refresh-token-validity: 604800000   # 7일 (ms)

logging:
  level:
    org.hibernate.SQL: debug
    org.hibernate.orm.jdbc.bind: trace
```



## 실행 방법 (Windows)

### 사전 요구사항
- **Java** 17 이상
- **Node.js** 18 이상
- **Docker Desktop** (Redis, PostgreSQL 컨테이너용)

### 1. Docker 컨테이너 실행

```bash
# PostgreSQL
docker run -d --name postgres -p 5432:5432 -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=community_dev postgres:16-alpine

# Redis
docker run -d --name redis -p 6379:6379 redis:7-alpine
```

### 2. Backend 실행

```bash
cd backend

# 빌드
./gradlew build

# 실행
./gradlew bootRun
```

서버가 `http://localhost:8080` 에서 시작됩니다.

### 3. Frontend 실행

```bash
# 프로젝트 생성 (최초 1회)
npx create-next-app@latest frontend --typescript --tailwind --eslint --app --src-dir --import-alias "@/*"

cd frontend

# 패키지 설치
npm install axios

# 개발 서버 실행
npm run dev
```

개발 서버가 `http://localhost:3000` 에서 시작됩니다.

### 4. 컨테이너 관리

```bash
# 컨테이너 중지
docker stop postgres redis

# 컨테이너 재시작
docker start postgres redis

# 컨테이너 삭제
docker rm -f postgres redis
```



## 트러블슈팅

### 1. 게시글 조회수가 2씩 증가하는 문제

> **요약:** 게시글 상세 조회 시 조회수가 1이 아닌 2씩 증가하는 문제가 발생했다. React StrictMode에서 useEffect가 개발 모드에서 2번 실행되면서 동일 API가 2회 호출된 것이 직접 원인이었지만, 근본 원인은 서버에 중복 요청 방어 로직이 없는 것이었다. 초기에는 LocalStorage 기반 클라이언트 처리를 고려했으나, 클라이언트 조작 가능성과 데이터 신뢰성 문제로 인해 Redis SET NX + TTL(30분) 기반의 서버 사이드 중복 방지 구조로 전환했다. 클라이언트 IP를 식별자로 사용하여 동일 사용자의 TTL 내 중복 조회를 원자적 연산으로 차단하고, TTL 만료 후에는 자연스럽게 재조회를 허용하는 구조로 개선했다.

#### 문제 상황

게시글 상세 조회 API(`GET /api/posts/{postId}`)를 한 번 호출할 때마다 조회수가 1이 아닌 **2씩 증가**하는 현상이 발생했다.

#### 원인 분석

요청 흐름을 추적하면 문제의 구조가 드러난다.

```
Browser → GET /api/posts/1
       → Spring Security Filter Chain
       → DispatcherServlet
       → PostController.getPost()
       → PostService.getPost()     ← 여기서 viewCount +1 (Redis INCR)
       → return PostResponse

(동일 요청이 한 번 더 발생)
       → PostService.getPost()     ← viewCount +1 (Redis INCR, 총 2)
```

React `StrictMode`에서 `useEffect`가 개발 모드에서 **2번 실행**되면서 동일 API가 2회 호출되었다.
그러나 프론트엔드 이중 호출은 개발 모드 특성일 뿐이고, **근본 원인은 서버에 중복 요청 방어 로직이 없다는 것**이었다.

기존 `ViewCountService`는 요청이 들어올 때마다 무조건 `INCR`을 수행했다:

```java
// Before — ViewCountService
public void increaseViewCount(Long postId) {
    String key = "post:viewcount:" + postId;
    redisTemplate.opsForValue().increment(key);  // 호출될 때마다 무조건 +1
}
```

```java
// Before — PostService.getPost()
public PostResponse getPost(Long postId) {
    Post post = postRepository.findById(postId)...;
    viewCountService.increaseViewCount(postId);  // 읽기 메서드 안에서 상태 변경, 중복 방어 없음
    long redisCount = viewCountService.getViewCountFromRedis(postId);
    // ...
}
```

이 구조에서는 다음 상황 모두에서 조회수가 중복 증가한다:
- React `StrictMode`에서 `useEffect` 이중 실행
- 브라우저 prefetch/prerender로 동일 URL 재요청
- 프론트엔드 데이터 재검증(revalidation) 시 재호출
- 사용자가 새로고침을 반복하는 경우

#### 문제 해결 과정

1. **가설 1: DB 트랜잭션 중복 커밋**
   → `show-sql: true`로 확인한 결과, INSERT/UPDATE 쿼리는 1회만 실행 → 기각

2. **가설 2: Redis increment가 2번 호출**
   → Redis CLI에서 `MONITOR` 명령으로 확인 → `INCR post:viewcount:1` 명령이 **실제로 2회** 찍힘

3. **가설 3: 컨트롤러가 2번 호출**
   → `PostController`에 로그 추가 → 브라우저 Network 탭에서 **동일 요청 2회 확인** (React StrictMode)

4. **근본 원인 확정**
   → 프론트엔드 이중 호출은 개발 모드 특성이지만, **서버에 동일 사용자의 중복 조회를 방어하는 로직이 없는 것이 근본 원인**

#### 해결 전략 — LocalStorage에서 Redis TTL로의 전환

초기에는 **프론트엔드 LocalStorage**에 `viewed_posts` 목록을 저장하여 이미 조회한 게시글은 조회수 증가 API를 호출하지 않는 방식을 고려했다.

```
// 초기 접근 (LocalStorage)
const viewedPosts = JSON.parse(localStorage.getItem('viewed_posts') || '[]');
if (!viewedPosts.includes(postId)) {
    // API 호출
    viewedPosts.push(postId);
    localStorage.setItem('viewed_posts', JSON.stringify(viewedPosts));
}
```

그러나 이 방식에는 구조적 한계가 있었다:

| 문제 | 설명 |
|------|------|
| 클라이언트 조작 가능 | DevTools에서 LocalStorage를 삭제하면 무한 조회수 증가 가능 |
| 데이터 신뢰성 없음 | 시크릿 모드, 브라우저 변경 시 중복 방어 무력화 |
| 서버 통제 불가 | 조회수 정합성을 클라이언트에 의존하는 구조 |

**조회수는 서버 상태이므로, 중복 방어도 서버에서 통제해야 한다.**
이를 개선하기 위해 **Redis `SET NX` + TTL 기반 중복 방지** 구조로 전환했다.

#### 해결 코드

**Before** — 무조건 증가, 중복 방어 없음:

```java
// ViewCountService
public void increaseViewCount(Long postId) {
    String key = "post:viewcount:" + postId;
    redisTemplate.opsForValue().increment(key);
}

// PostService
public PostResponse getPost(Long postId) {
    Post post = postRepository.findById(postId)...;
    viewCountService.increaseViewCount(postId);
    // ...
}
```

**After** — Redis TTL 기반 서버 사이드 중복 방지:

```java
// ViewCountService
private static final String VIEW_COUNT_PREFIX = "post:viewcount:";
private static final String VIEW_LOG_PREFIX = "post:viewed:";
private static final Duration VIEW_DUPLICATE_TTL = Duration.ofMinutes(30);

public boolean increaseViewCountIfAbsent(Long postId, String clientId) {
    String viewLogKey = VIEW_LOG_PREFIX + postId + ":" + clientId;

    // SET NX: 키가 없을 때만 저장 (원자적 연산)
    Boolean isNew = redisTemplate.opsForValue()
            .setIfAbsent(viewLogKey, "1", VIEW_DUPLICATE_TTL);

    if (Boolean.TRUE.equals(isNew)) {
        String countKey = VIEW_COUNT_PREFIX + postId;
        redisTemplate.opsForValue().increment(countKey);
        return true;
    }
    return false;  // TTL(30분) 내 중복 요청 → 무시
}
```

```java
// PostController — 클라이언트 IP를 식별자로 추출
@GetMapping("/{postId}")
public ApiResponse<PostResponse> getPost(
        @PathVariable("postId") Long postId,
        HttpServletRequest request
) {
    String clientId = resolveClientId(request);
    PostResponse response = postService.getPostWithView(postId, clientId);
    return ApiResponse.success(response);
}

private String resolveClientId(HttpServletRequest request) {
    String ip = request.getHeader("X-Forwarded-For");
    if (ip == null || ip.isBlank()) {
        ip = request.getRemoteAddr();
    } else {
        ip = ip.split(",")[0].trim();
    }
    return ip;
}
```

```java
// PostService
public PostResponse getPostWithView(Long postId, String clientId) {
    Post post = postRepository.findById(postId)
            .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    viewCountService.increaseViewCountIfAbsent(postId, clientId);

    long redisCount = viewCountService.getViewCountFromRedis(postId);
    return PostResponse.builder()
            .id(post.getId())
            .viewCount(post.getViewCount() + redisCount)
            // ...
            .build();
}
```

#### Redis 키 설계

```
post:viewcount:{postId}            → 누적 조회수 (INCR)
post:viewed:{postId}:{clientId}    → 중복 방지 플래그 (SET NX, TTL 30분)
```

```
예시: 사용자 192.168.1.1이 게시글 42를 조회하는 경우

1회차 요청:
  SET post:viewed:42:192.168.1.1 "1" NX EX 1800  → OK (새 키 생성)
  INCR post:viewcount:42                          → 조회수 +1

2회차 요청 (30분 이내):
  SET post:viewed:42:192.168.1.1 "1" NX EX 1800  → nil (이미 존재)
  → INCR 실행하지 않음                              → 조회수 변동 없음

30분 경과 후 재요청:
  TTL 만료 → 키 자동 삭제
  SET post:viewed:42:192.168.1.1 "1" NX EX 1800  → OK (새 조회로 인정)
  INCR post:viewcount:42                          → 조회수 +1
```

#### 결과 및 개선 효과

| 항목 | Before | After |
|------|--------|-------|
| 중복 방어 | 없음 | Redis `SET NX` + TTL 30분 |
| 통제 주체 | 없음 (또는 클라이언트) | **서버 (Redis)** |
| 조작 가능성 | LocalStorage 삭제로 우회 가능 | 서버에서 차단, 클라이언트 조작 불가 |
| 동시성 안전 | `INCR`만 사용 | `SET NX` 원자적 연산으로 Race Condition 방지 |
| 재조회 허용 | 불가능 (또는 무제한) | TTL 만료 후 자연스럽게 재조회 허용 |

---

### 2. JWT 인증 필터에서 memberId 전달 문제

> **요약:** @AuthenticationPrincipal로 memberId를 주입받을 때 항상 null이 반환되는 문제가 발생했다. JWT 토큰 파싱과 Authentication 객체 생성은 정상이었으나, GenericFilterBean을 상속한 필터가 포워드/인클루드 시 2번 실행되면서 두 번째 실행에서 토큰 없이 SecurityContext가 덮어씌워지는 것이 원인이었다. OncePerRequestFilter로 전환하여 요청당 필터 실행을 1회로 보장하고, 토큰 블랙리스트 검증과 예외 시 SecurityContext 초기화 로직을 추가하여 해결했다.

#### 문제 상황

`@AuthenticationPrincipal Long memberId`로 컨트롤러에서 인증된 사용자 ID를 받으려 했으나, **항상 `null`이 주입**되었다.

```java
@PostMapping
public ApiResponse<PostResponse> createPost(
        @AuthenticationPrincipal Long memberId,  // ← null
        @Valid @RequestBody PostCreateRequest request
) { ... }
```

JWT 토큰은 정상적으로 발급되고, 인증 필터도 예외 없이 통과하는 상태였다.

#### 원인 분석

Spring Security의 `@AuthenticationPrincipal` 동작 흐름을 추적하면 원인이 보인다.

```
1. 요청 진입
   → JwtAuthenticationFilter.doFilterInternal()

2. Authentication 객체 생성
   → UsernamePasswordAuthenticationToken(principal, credentials, authorities)
   → principal 자리에 memberId(Long)를 넣음

3. SecurityContext에 저장
   → SecurityContextHolder.getContext().setAuthentication(authentication)

4. 컨트롤러 파라미터 리졸빙
   → @AuthenticationPrincipal
   → AuthenticationPrincipalArgumentResolver가 동작
   → SecurityContextHolder → Authentication → getPrincipal() 호출
   → 반환된 객체를 파라미터 타입(Long)으로 캐스팅
```

문제는 **3단계에서 Authentication이 SecurityContext에 저장되지 않는 경우**였다.

초기 구현에서 `JwtAuthenticationFilter`가 `OncePerRequestFilter`가 아닌 일반 `GenericFilterBean`을 상속했고, Spring Security의 필터 체인 등록 방식에 따라 **하나의 요청에서 필터가 2번 실행**되면서 두 번째 실행 시 토큰이 없는 상태로 `SecurityContextHolder`가 덮어씌워지는 상황이었다.

또 다른 원인으로는 **`UserDetails`를 구현한 객체가 아닌 `Long` 타입을 principal로 사용**할 때 발생하는 타입 불일치가 있었다. `@AuthenticationPrincipal`은 내부적으로 `Authentication.getPrincipal()`의 반환값을 파라미터 타입에 맞게 주입하는데, Spring Security의 기본 `AuthenticationPrincipalArgumentResolver`는 타입이 정확히 일치해야 주입한다.

#### 문제 해결 과정

1. **가설 1: 토큰 파싱 실패**
   → `JwtTokenProvider.parseClaims()`에 로그 추가 → claims 정상 파싱, memberId 추출 성공 → 기각

2. **가설 2: Authentication 객체가 SecurityContext에 저장되지 않음**
   → 필터 내부에서 `SecurityContextHolder.getContext().getAuthentication()` 로그 추가
   → 필터 실행 직후에는 정상 저장되어 있으나, 컨트롤러 진입 시점에는 `null` → 필터 중복 실행 의심

3. **가설 3: 필터가 중복 실행되면서 Context가 초기화됨**
   → `GenericFilterBean` → `OncePerRequestFilter`로 변경하여 요청당 1회 실행 보장
   → 여전히 `null` → 다른 원인 존재

4. **가설 4: principal 타입 문제**
   → 디버깅으로 `Authentication.getPrincipal()` 반환 타입 확인 → `Long` 객체 정상 반환
   → 그러나 `@AuthenticationPrincipal`의 내부 resolver가 `Long`을 직접 매핑하지 못하는 케이스 확인
   → **principal을 `Long`으로 넣되, Spring의 타입 리졸빙이 정상 동작하는지 확인** 필요

5. **근본 원인 확정**
   → `OncePerRequestFilter` 적용 + `UsernamePasswordAuthenticationToken`의 **첫 번째 인자(principal)에 `Long` 타입을 직접 전달**하는 방식이 올바르게 동작하려면, 필터가 정확히 1회 실행되고 SecurityContext가 유지되어야 함. 필터 중복 실행이 1차 원인이었고, 이를 해결하자 정상 동작함.

#### 해결 코드

**Before** — `GenericFilterBean` 상속, 필터 중복 실행 가능:

```java
public class JwtAuthenticationFilter extends GenericFilterBean {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        String token = resolveToken((HttpServletRequest) request);
        if (token != null && jwtTokenProvider.validateToken(token)) {
            var claims = jwtTokenProvider.parseClaims(token);
            Long memberId = Long.parseLong(claims.getSubject());
            String role = claims.get("role", String.class);

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                    memberId, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role)));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        chain.doFilter(request, response);
    }
}
```

**After** — `OncePerRequestFilter` 상속으로 요청당 1회 실행 보장:

```java
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain
                         ) throws ServletException, IOException {
        String token = resolveToken(request);

        if (token != null && jwtTokenProvider.validateToken(token)) {
            if (tokenBlacklistService.isBlacklisted(token)) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }
            try {
                var claims = jwtTokenProvider.parseClaims(token);
                Long memberId = Long.parseLong(claims.getSubject());
                String role = claims.get("role", String.class);

                UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                        memberId,  // principal → @AuthenticationPrincipal로 꺼냄
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception e) {
                log.warn("JWT 인증 실패: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
```

핵심 변경점:

| 항목 | Before | After |
|------|--------|-------|
| 상속 클래스 | `GenericFilterBean` | `OncePerRequestFilter` |
| 요청당 실행 | 보장 안 됨 (포워드/인클루드 시 재실행) | **1회 보장** |
| 블랙리스트 확인 | 없음 | `TokenBlacklistService` 추가 |
| 예외 처리 | 없음 (파싱 실패 시 500) | `try-catch`로 Context 초기화 |

#### `@AuthenticationPrincipal` 동작 흐름 (최종)

```
1. HTTP 요청 수신
   ↓
2. JwtAuthenticationFilter (OncePerRequestFilter)
   - Authorization 헤더에서 Bearer 토큰 추출
   - JwtTokenProvider.parseClaims()로 Claims 파싱
   - claims.getSubject() → memberId (Long)
   ↓
3. Authentication 객체 생성
   - new UsernamePasswordAuthenticationToken(memberId, null, authorities)
   - 첫 번째 인자(principal) = memberId (Long)
   ↓
4. SecurityContextHolder에 저장
   - SecurityContextHolder.getContext().setAuthentication(authentication)
   - 현재 스레드의 SecurityContext에 바인딩
   ↓
5. DispatcherServlet → Controller 진입
   ↓
6. @AuthenticationPrincipal Long memberId
   - AuthenticationPrincipalArgumentResolver 동작
   - SecurityContextHolder → Authentication → getPrincipal()
   - 반환된 Long 객체가 파라미터에 주입
```

#### 결과 및 개선 효과

- `OncePerRequestFilter` 적용으로 포워드/리다이렉트 시에도 필터가 **정확히 1회만 실행**
- `@AuthenticationPrincipal Long memberId`로 컨트롤러에서 안전하게 인증 사용자 ID를 주입받음
- `UserDetails` 구현 없이 `Long` 타입을 principal로 직접 사용하는 **경량 인증 구조** 유지
- 토큰 블랙리스트 검증과 예외 처리가 추가되어 필터 안정성 향상
