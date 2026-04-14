// ──────────────────────────────────────────────
// 시나리오 2: 로그인 + JWT 인증 테스트
//
// 목적: 인증 처리 부하 및 토큰 발급 성능 확인
//       BCrypt 비밀번호 검증 + JWT 생성 + Redis 저장 부하 측정
//
// 사전 조건: setup-users.js 로 테스트 계정 생성 완료
//
// 실행:
//   k6 run scripts/auth-test.js
//   k6 run scripts/auth-test.js --out json=result/auth.json
// ──────────────────────────────────────────────

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';
import { SharedArray } from 'k6/data';
import { authOptions, BASE_URL } from '../config/options.js';

export const options = authOptions;

// ── 테스트 계정 로드 ──
const users = new SharedArray('users', function () {
    return JSON.parse(open('../data/users.json'));
});

// ── 커스텀 메트릭 ──
const loginDuration = new Trend('login_duration', true);
const loginErrors = new Rate('login_errors');
const authRequestDuration = new Trend('auth_request_duration', true);
const authRequestErrors = new Rate('auth_request_errors');

export default function () {
    const user = users[__VU % users.length];
    const headers = { 'Content-Type': 'application/json' };

    // ── 1단계: 로그인 ──
    const loginRes = http.post(
        `${BASE_URL}/api/auth/login`,
        JSON.stringify({
            email: user.email,
            password: user.password,
        }),
        { headers, tags: { name: 'POST /api/auth/login' } }
    );

    loginDuration.add(loginRes.timings.duration);

    const loginSuccess = check(loginRes, {
        '로그인 성공 (200)': (r) => r.status === 200,
        '로그인 응답시간 1s 이내': (r) => r.timings.duration < 1000,
        'accessToken 존재': (r) => {
            try {
                const body = JSON.parse(r.body);
                return body.data && body.data.accessToken;
            } catch {
                return false;
            }
        },
    });

    if (!loginSuccess) {
        loginErrors.add(1);
        sleep(1);
        return; // 로그인 실패 시 이후 단계 스킵
    }
    loginErrors.add(0);

    // ── 2단계: 토큰 추출 ──
    const body = JSON.parse(loginRes.body);
    const accessToken = body.data.accessToken;
    const authHeaders = {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${accessToken}`,
    };

    // ── 3단계: 인증된 요청 — 내 정보 조회 ──
    const meRes = http.get(
        `${BASE_URL}/api/members/me`,
        { headers: authHeaders, tags: { name: 'GET /api/members/me' } }
    );

    authRequestDuration.add(meRes.timings.duration);

    const meSuccess = check(meRes, {
        '내 정보 조회 성공 (200)': (r) => r.status === 200,
        '내 정보 응답시간 300ms 이내': (r) => r.timings.duration < 300,
        '사용자 데이터 존재': (r) => {
            try {
                const b = JSON.parse(r.body);
                return b.data && b.data.email;
            } catch {
                return false;
            }
        },
    });

    if (!meSuccess) {
        authRequestErrors.add(1);
    } else {
        authRequestErrors.add(0);
    }

    // ── 4단계: 인증된 요청 — 게시글 작성 (10% 확률) ──
    if (Math.random() < 0.1) {
        const createRes = http.post(
            `${BASE_URL}/api/posts`,
            JSON.stringify({
                title: `k6 부하테스트 게시글 - VU${__VU} ITER${__ITER}`,
                content: `k6 부하 테스트로 생성된 게시글입니다. 타임스탬프: ${Date.now()}`,
            }),
            { headers: authHeaders, tags: { name: 'POST /api/posts' } }
        );

        check(createRes, {
            '게시글 작성 성공 (200)': (r) => r.status === 200,
        });
    }

    sleep(Math.random() * 1 + 0.5); // 0.5~1.5초 대기
}
