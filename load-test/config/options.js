// ──────────────────────────────────────────────
// k6 공통 설정
// ──────────────────────────────────────────────

export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8091';

// ── 시나리오 1: 게시글 목록 조회 (단계적 부하 증가) ──
export const postListOptions = {
    stages: [
        { duration: '30s', target: 50 },   // 0 → 50 VUs
        { duration: '30s', target: 50 },   // 50 VUs 유지
        { duration: '30s', target: 100 },  // 50 → 100 VUs
        { duration: '30s', target: 100 },  // 100 VUs 유지
        { duration: '30s', target: 200 },  // 100 → 200 VUs
        { duration: '30s', target: 200 },  // 200 VUs 유지
        { duration: '15s', target: 0 },    // 쿨다운
    ],
    thresholds: {
        http_req_duration: ['p(95)<500'],   // 95% 요청이 500ms 이내
        http_req_failed: ['rate<0.05'],     // 에러율 5% 미만
    },
};

// ── 시나리오 2: 로그인 + JWT 인증 ──
export const authOptions = {
    stages: [
        { duration: '20s', target: 30 },   // 0 → 30 VUs
        { duration: '30s', target: 30 },   // 30 VUs 유지
        { duration: '20s', target: 60 },   // 30 → 60 VUs
        { duration: '30s', target: 60 },   // 60 VUs 유지
        { duration: '15s', target: 0 },    // 쿨다운
    ],
    thresholds: {
        http_req_duration: ['p(95)<1000'],  // 인증은 좀 더 여유 (BCrypt 연산)
        http_req_failed: ['rate<0.05'],
    },
};

// ── 시나리오 3: 게시글 상세 + 댓글 조회 (복합) ──
export const detailCommentOptions = {
    stages: [
        { duration: '30s', target: 50 },
        { duration: '30s', target: 50 },
        { duration: '30s', target: 100 },
        { duration: '30s', target: 100 },
        { duration: '30s', target: 200 },
        { duration: '30s', target: 200 },
        { duration: '15s', target: 0 },
    ],
    thresholds: {
        http_req_duration: ['p(95)<500'],
        http_req_failed: ['rate<0.05'],
    },
};
