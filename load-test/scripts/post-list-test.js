// ──────────────────────────────────────────────
// 시나리오 1: 게시글 목록 조회 API 부하 테스트
//
// 목적: 가장 빈번한 조회 API 성능 측정
//       QueryDSL 페이지네이션 + 인덱스 효과 확인
//
// 실행:
//   k6 run scripts/post-list-test.js
//   k6 run scripts/post-list-test.js --out json=result/post-list.json
// ──────────────────────────────────────────────

import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';
import { postListOptions, BASE_URL } from '../config/options.js';

export const options = postListOptions;

// ── 커스텀 메트릭 ──
const postListDuration = new Trend('post_list_duration', true);
const postListErrors = new Rate('post_list_errors');
const postListRequests = new Counter('post_list_requests');

export default function () {
    // 페이지를 랜덤하게 조회 (실제 사용 패턴 반영)
    const page = Math.floor(Math.random() * 10); // 0~9 페이지
    const sortOptions = ['createdAt,desc', 'viewCount,desc'];
    const sort = sortOptions[Math.floor(Math.random() * sortOptions.length)];

    const res = http.get(
        `${BASE_URL}/api/posts?page=${page}&size=10&sort=${sort}`,
        { tags: { name: 'GET /api/posts' } }
    );

    postListRequests.add(1);
    postListDuration.add(res.timings.duration);

    const success = check(res, {
        '상태코드 200': (r) => r.status === 200,
        '응답시간 500ms 이내': (r) => r.timings.duration < 500,
        '게시글 데이터 존재': (r) => {
            try {
                const body = JSON.parse(r.body);
                return body.data !== undefined;
            } catch {
                return false;
            }
        },
    });

    if (!success) {
        postListErrors.add(1);
    } else {
        postListErrors.add(0);
    }

    // 검색 기능 테스트 (30% 확률로 키워드 검색 포함)
    if (Math.random() < 0.3) {
        const searchTypes = ['TITLE', 'CONTENT', 'AUTHOR'];
        const searchType = searchTypes[Math.floor(Math.random() * searchTypes.length)];

        const searchRes = http.get(
            `${BASE_URL}/api/posts?page=0&size=10&sort=createdAt,desc&keyword=test&searchType=${searchType}`,
            { tags: { name: 'GET /api/posts (search)' } }
        );

        check(searchRes, {
            '검색 상태코드 200': (r) => r.status === 200,
        });
    }

    sleep(Math.random() * 0.5 + 0.5); // 0.5~1초 대기 (실제 사용자 행동 시뮬레이션)
}
