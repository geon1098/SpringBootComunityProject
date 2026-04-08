import Link from "next/link";
//메인페이
export default function Home() {
  return (
    <div className="flex flex-col items-center justify-center py-20">
      <h1 className="text-4xl font-bold text-gray-900 mb-4">Community</h1>
      <p className="text-gray-600 mb-8">Next.js + Spring Boot 커뮤니티 플랫폼</p>
      <Link
        href="/posts"
        className="bg-blue-600 text-white px-6 py-3 rounded-lg hover:bg-blue-700 transition"
      >
        게시판 바로가기
      </Link>
    </div>
  );
}