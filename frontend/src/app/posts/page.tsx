"use client";

import { useState, useEffect, useCallback } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { postApi } from "@/lib/api";
import { useAuth } from "@/context/AuthContext";
import LoadingSpinner from "@/components/LoadingSpinner";

interface PostItem {
  id: number;
  title: string;
  viewCount: number;
  authorNickname: string;
  commentCount: number;
  createdAt: string;
}

interface PageData {
  content: PostItem[];
  totalPages: number;
  totalElements: number;
  number: number; // 현재 페이지 (0-based)
}

export default function PostListPage() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { user } = useAuth();

  const [pageData, setPageData] = useState<PageData | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  // 검색
  const [keyword, setKeyword] = useState(searchParams.get("keyword") || "");
  const [searchType, setSearchType] = useState(
    searchParams.get("searchType") || ""
  );

  const currentPage = Number(searchParams.get("page") || "0");

  const fetchPosts = useCallback(async () => {
    setIsLoading(true);
    setError("");

    try {
      const response = await postApi.getList({
        page: currentPage,
        size: 10,
        sort: "createdAt,desc",
        keyword: searchParams.get("keyword") || undefined,
        searchType: searchParams.get("searchType") || undefined,
      });
      setPageData(response.data.data);
    } catch {
      setError("게시글을 불러오는데 실패했습니다.");
    } finally {
      setIsLoading(false);
    }
  }, [currentPage, searchParams]);

  useEffect(() => {
    fetchPosts();
  }, [fetchPosts]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (keyword) params.set("keyword", keyword);
    if (searchType) params.set("searchType", searchType);
    params.set("page", "0");
    router.push(`/posts?${params.toString()}`);
  };

  const goToPage = (page: number) => {
    const params = new URLSearchParams(searchParams.toString());
    params.set("page", String(page));
    router.push(`/posts?${params.toString()}`);
  };

  const formatDate = (dateStr: string) => {
    const date = new Date(dateStr);
    return date.toLocaleDateString("ko-KR", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    });
  };

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">게시판</h1>
        {user && (
          <Link
            href="/posts/new"
            className="bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700 text-sm transition"
          >
            글쓰기
          </Link>
        )}
      </div>

      {/* 검색 */}
      <form onSubmit={handleSearch} className="flex gap-2 mb-4">
        <select
          value={searchType}
          onChange={(e) => setSearchType(e.target.value)}
          className="px-3 py-2 border border-gray-300 rounded-lg text-sm"
        >
          <option value="">전체</option>
          <option value="TITLE">제목</option>
          <option value="CONTENT">내용</option>
          <option value="AUTHOR">작성자</option>
        </select>
        <input
          type="text"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="검색어 입력"
          className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm"
        />
        <button
          type="submit"
          className="px-4 py-2 bg-gray-800 text-white rounded-lg text-sm hover:bg-gray-900 transition"
        >
          검색
        </button>
      </form>

      {/* 목록 */}
      {isLoading ? (
        <LoadingSpinner />
      ) : error ? (
        <div className="text-red-600 text-center py-8">{error}</div>
      ) : !pageData || pageData.content.length === 0 ? (
        <div className="text-gray-500 text-center py-8">
          게시글이 없습니다.
        </div>
      ) : (
        <>
          <div className="bg-white rounded-lg border border-gray-200 divide-y divide-gray-200">
            {pageData.content.map((post) => (
              <Link
                key={post.id}
                href={`/posts/${post.id}`}
                className="flex items-center justify-between px-4 py-3 hover:bg-gray-50 transition"
              >
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="text-gray-900 truncate">
                      {post.title}
                    </span>
                    {post.commentCount > 0 && (
                      <span className="text-blue-600 text-xs">
                        [{post.commentCount}]
                      </span>
                    )}
                  </div>
                  <div className="flex gap-3 mt-1 text-xs text-gray-500">
                    <span>{post.authorNickname}</span>
                    <span>{formatDate(post.createdAt)}</span>
                    <span>조회 {post.viewCount}</span>
                  </div>
                </div>
              </Link>
            ))}
          </div>

          {/* 페이지네이션 */}
          {pageData.totalPages > 1 && (
            <div className="flex justify-center gap-1 mt-6">
              <button
                onClick={() => goToPage(currentPage - 1)}
                disabled={currentPage === 0}
                className="px-3 py-1.5 rounded border border-gray-300 text-sm disabled:opacity-30 hover:bg-gray-100 transition"
              >
                이전
              </button>
              {Array.from({ length: pageData.totalPages }, (_, i) => (
                <button
                  key={i}
                  onClick={() => goToPage(i)}
                  className={`px-3 py-1.5 rounded border text-sm transition ${
                    i === currentPage
                      ? "bg-blue-600 text-white border-blue-600"
                      : "border-gray-300 hover:bg-gray-100"
                  }`}
                >
                  {i + 1}
                </button>
              ))}
              <button
                onClick={() => goToPage(currentPage + 1)}
                disabled={currentPage === pageData.totalPages - 1}
                className="px-3 py-1.5 rounded border border-gray-300 text-sm disabled:opacity-30 hover:bg-gray-100 transition"
              >
                다음
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}