// ──────────────────────────────────────────────
// 테스트 사전 준비: users.json 계정 일괄 회원가입
// 실행: k6 run scripts/setup-users.js
// ──────────────────────────────────────────────

import http from 'k6/http';
import { check, sleep } from 'k6';
import { SharedArray } from 'k6/data';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8091';

const users = new SharedArray('users', function () {
    return JSON.parse(open('../data/users.json'));
});

export const options = {
    vus: 1,
    iterations: users.length,
};

export default function () {
    const user = users[__ITER];

    const res = http.post(
        `${BASE_URL}/api/auth/signup`,
        JSON.stringify({
            email: user.email,
            password: user.password,
            nickname: user.nickname,
        }),
        { headers: { 'Content-Type': 'application/json' } }
    );

    check(res, {
        '회원가입 성공 또는 이미 존재': (r) => r.status === 200 || r.status === 409,
    });

    sleep(0.1);
}
