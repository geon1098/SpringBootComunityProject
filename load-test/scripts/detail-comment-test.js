// ──────────────────────────────────────────────
// 시나리오 3: 게시글 상세 + 댓글 조회 (복합 시나리오)
//
// 목적: 실제 사용자 행동 패턴 반영
//       DB + Redis 조회수 + N+1 해결 구조 검증
//       게시글 상세 조회 → 댓글 목록 조회 순차 호출
//
// 실행:
//   k6 run scripts/detail-comment-test.js
//   k6 run scripts/detail-comment-test.js --out json=result/detail-comment.json
// ──────────────────────────────────────────────

import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';
import { detailCommentOptions, BASE_URL } from '../config/options.js';

export const options = detailCommentOptions;

// ── 커스텀 메트릭 ──
const postDetailDuration = new Trend('post_detail_duration', true);
const commentListDuration = new Trend('comment_list_duration', true);
const combinedDuration = new Trend('combined_duration', true);
const scenarioErrors = new Rate('scenario_errors');

// ── 사전 준비: 게시글 ID 목록 수집 ──
export function setup() {
    const res = http.get(`${BASE_URL}/api/posts?page=0&size=50&sort=createdAt,desc`);

    if (res.status !== 200) {
        console.error('setup 실패: 게시글 목록을 가져올 수 없습니다.');
        return { postIds: [1, 2, 3, 4, 5] }; // 폴백
    }

    try {
        const body = JSON.parse(res.body);
        const posts = body.data.content || [];
        const postIds = posts.map((p) => p.id);

        if (postIds.length === 0) {
            console.warn('게시글이 없습니다. 기본 ID를 사용합니다.');
            return { postIds: [1, 2, 3, 4, 5] };
        }

        console.log(`테스트 대상 게시글 ${postIds.length}개 로드 완료`);
        return { postIds };
    } catch {
        return { postIds: [1, 2, 3, 4, 5] };
    }
}

export default function (data) {
    const postIds = data.postIds;
    const postId = postIds[Math.floor(Math.random() * postIds.length)];
    const scenarioStart = Date.now();

    // ── 사용자 행동: 게시글 상세 페이지 진입 ──
    group('게시글 상세 조회', function () {

        // 1단계: 게시글 상세 조회 (조회수 증가 포함)
        const postRes = http.get(
            `${BASE_URL}/api/posts/${postId}`,
            { tags: { name: 'GET /api/posts/{id}' } }
        );

        postDetailDuration.add(postRes.timings.duration);

        const postSuccess = check(postRes, {
            '게시글 조회 성공 (200)': (r) => r.status === 200,
            '게시글 응답시간 300ms 이내': (r) => r.timings.duration < 300,
            '게시글 데이터 정상': (r) => {
                try {
                    const body = JSON.parse(r.body);
                    return body.data && body.data.id && body.data.title;
                } catch {
                    return false;
                }
            },
            '조회수 필드 존재': (r) => {
                try {
                    const body = JSON.parse(r.body);
                    return body.data.viewCount !== undefined;
                } catch {
                    return false;
                }
            },
        });

        if (!postSuccess) {
            scenarioErrors.add(1);
            return;
        }

        // 2단계: 댓글 목록 조회 (게시글 조회 직후, 실제 사용자 행동)
        sleep(Math.random() * 0.2 + 0.1); // 100~300ms 대기 (렌더링 시뮬레이션)

        const commentRes = http.get(
            `${BASE_URL}/api/posts/${postId}/comments`,
            { tags: { name: 'GET /api/posts/{id}/comments' } }
        );

        commentListDuration.add(commentRes.timings.duration);

        const commentSuccess = check(commentRes, {
            '댓글 조회 성공 (200)': (r) => r.status === 200,
            '댓글 응답시간 300ms 이내': (r) => r.timings.duration < 300,
            '댓글 데이터 배열': (r) => {
                try {
                    const body = JSON.parse(r.body);
                    return Array.isArray(body.data);
                } catch {
                    return false;
                }
            },
        });

        if (!commentSuccess) {
            scenarioErrors.add(1);
        } else {
            scenarioErrors.add(0);
        }
    });

    // ── 복합 시나리오 전체 소요 시간 ──
    combinedDuration.add(Date.now() - scenarioStart);

    // 다음 게시글 조회 전 대기 (실제 사용자의 읽기 시간)
    sleep(Math.random() * 2 + 1); // 1~3초 대기
}
