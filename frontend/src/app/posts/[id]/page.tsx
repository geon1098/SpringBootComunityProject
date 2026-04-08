"use client";

import { useState, useEffect, useCallback } from "react";
import { useParams, useRouter } from "next/navigation";
import Link from "next/link";
import { postApi, commentApi } from "@/lib/api";
import { useAuth } from "@/context/AuthContext";
import LoadingSpinner from "@/components/LoadingSpinner";

interface PostDetail {
  id: number;
  title: string;
  content: string;
  viewCount: number;
  authorNickname: string;
  authorId: number;
  createdAt: string;
  updatedAt: string;
}

interface CommentItem {
  id: number;
  content: string;
  authorNickname: string;
  authorId: number;
  createdAt: string;
}

export default function PostDetailPage() {
  const { id } = useParams();
  const router = useRouter();
  const { user } = useAuth();
  const postId = Number(id);

  const [post, setPost] = useState<PostDetail | null>(null);
  const [comments, setComments] = useState<CommentItem[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  // 댓글 입력
  const [commentContent, setCommentContent] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const fetchPost = useCallback(async () => {
    try {
      const response = await postApi.getDetail(postId);
      setPost(response.data.data);
    } catch {
      setError("게시글을 불러오는데 실패했습니다.");
    }
  }, [postId]);

  const fetchComments = useCallback(async () => {
    try {
      const response = await commentApi.getList(postId);
      setComments(response.data.data);
    } catch {
      // 댓글 로딩 실패는 조용히 처리
    }
  }, [postId]);

  useEffect(() => {
    const init = async () => {
      setIsLoading(true);
      await Promise.all([fetchPost(), fetchComments()]);
      setIsLoading(false);
    };
    init();
  }, [fetchPost, fetchComments]);

  const handleDelete = async () => {
    if (!confirm("정말 삭제하시겠습니까?")) return;

    try {
      await postApi.delete(postId);
      alert("게시글이 삭제되었습니다.");
      router.push("/posts");
    } catch {
      alert("삭제에 실패했습니다.");
    }
  };

  const handleCommentSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!commentContent.trim()) return;

    setIsSubmitting(true);
    try {
      await commentApi.create(postId, { content: commentContent });
      setCommentContent("");
      await fetchComments();
    } catch {
      alert("댓글 작성에 실패했습니다.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleCommentDelete = async (commentId: number) => {
    if (!confirm("댓글을 삭제하시겠습니까?")) return;

    try {
      await commentApi.delete(postId, commentId);
      await fetchComments();
    } catch {
      alert("댓글 삭제에 실패했습니다.");
    }
  };

  const formatDateTime = (dateStr: string) => {
    const date = new Date(dateStr);
    return date.toLocaleString("ko-KR", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      hour: "2-digit",
      minute: "2-digit",
    });
  };

  if (isLoading) return <LoadingSpinner />;
  if (error)
    return <div className="text-red-600 text-center py-8">{error}</div>;
  if (!post)
    return (
      <div className="text-gray-500 text-center py-8">
        게시글을 찾을 수 없습니다.
      </div>
    );

  const isAuthor = user?.id === post.authorId;

  return (
    <div className="max-w-3xl mx-auto">
      {/* 게시글 */}
      <article className="bg-white rounded-lg border border-gray-200 p-6 mb-6">
        <h1 className="text-2xl font-bold text-gray-900 mb-3">{post.title}</h1>

        <div className="flex items-center justify-between text-sm text-gray-500 pb-4 border-b border-gray-100">
          <div className="flex gap-3">
            <span>{post.authorNickname}</span>
            <span>{formatDateTime(post.createdAt)}</span>
          </div>
          <span>조회 {post.viewCount}</span>
        </div>

        <div className="py-6 text-gray-800 whitespace-pre-wrap leading-relaxed min-h-[200px]">
          {post.content}
        </div>

        {isAuthor && (
          <div className="flex gap-2 pt-4 border-t border-gray-100">
            <Link
              href={`/posts/${post.id}/edit`}
              className="px-4 py-1.5 text-sm border border-gray-300 rounded hover:bg-gray-50 transition"
            >
              수정
            </Link>
            <button
              onClick={handleDelete}
              className="px-4 py-1.5 text-sm border border-red-300 text-red-600 rounded hover:bg-red-50 transition"
            >
              삭제
            </button>
          </div>
        )}
      </article>

      {/* 댓글 */}
      <section className="bg-white rounded-lg border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4">
          댓글 {comments.length}
        </h2>

        {/* 댓글 목록 */}
        {comments.length > 0 ? (
          <div className="space-y-4 mb-6">
            {comments.map((comment) => (
              <div
                key={comment.id}
                className="pb-4 border-b border-gray-100 last:border-0"
              >
                <div className="flex items-center justify-between mb-1">
                  <div className="flex items-center gap-2 text-sm">
                    <span className="font-medium text-gray-900">
                      {comment.authorNickname}
                    </span>
                    <span className="text-gray-400">
                      {formatDateTime(comment.createdAt)}
                    </span>
                  </div>
                  {user?.id === comment.authorId && (
                    <button
                      onClick={() => handleCommentDelete(comment.id)}
                      className="text-xs text-gray-400 hover:text-red-500 transition"
                    >
                      삭제
                    </button>
                  )}
                </div>
                <p className="text-gray-700 text-sm">{comment.content}</p>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-gray-500 text-sm mb-6">
            아직 댓글이 없습니다.
          </p>
        )}

        {/* 댓글 작성 */}
        {user ? (
          <form onSubmit={handleCommentSubmit} className="flex gap-2">
            <input
              type="text"
              value={commentContent}
              onChange={(e) => setCommentContent(e.target.value)}
              placeholder="댓글을 입력하세요"
              maxLength={500}
              className="flex-1 px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            <button
              type="submit"
              disabled={isSubmitting || !commentContent.trim()}
              className="px-4 py-2 bg-blue-600 text-white rounded-lg text-sm hover:bg-blue-700 disabled:opacity-50 transition"
            >
              {isSubmitting ? "..." : "등록"}
            </button>
          </form>
        ) : (
          <p className="text-sm text-gray-500">
            <Link href="/login" className="text-blue-600 hover:underline">
              로그인
            </Link>
            하고 댓글을 작성하세요.
          </p>
        )}
      </section>

      <div className="mt-4">
        <Link
          href="/posts"
          className="text-sm text-gray-600 hover:text-gray-900"
        >
          ← 목록으로
        </Link>
      </div>
    </div>
  );
}