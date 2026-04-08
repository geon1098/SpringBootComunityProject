//API 클라이언트
import axios, { AxiosError, InternalAxiosRequestConfig } from "axios";

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080";

const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true, // 쿠키 전송 (Refresh Token)
  headers: {
    "Content-Type": "application/json",
  },
});

// 메모리에 Access Token 저장
let accessToken: string | null = null;

export const setAccessToken = (token: string | null) => {
  accessToken = token;
};

export const getAccessToken = () => accessToken;

// 요청 인터셉터: Authorization 헤더에 Access Token 추가
api.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

// 응답 인터셉터: 401 시 토큰 재발급 시도
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & {
      _retry?: boolean;
    };

    // 401이고 재시도하지 않은 요청이면 토큰 재발급 시도
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const response = await axios.post(
          `${API_BASE_URL}/api/auth/reissue`,
          {},
          { withCredentials: true },
        );

        const newToken = response.data.data.accessToken;
        setAccessToken(newToken);

        originalRequest.headers.Authorization = `Bearer ${newToken}`;
        return api(originalRequest);
      } catch (reissueError) {
        // 재발급 실패 → 로그아웃 처리
        setAccessToken(null);
        if (typeof window !== "undefined") {
          window.location.href = "/login";
        }
        return Promise.reject(reissueError);
      }
    }

    return Promise.reject(error);
  },
);

export default api;

// === API 함수들 ===

// 인증
export const authApi = {
  signUp: (data: { email: string; password: string; nickname: string }) =>
    api.post("/api/auth/signup", data),

  login: (data: { email: string; password: string }) =>
    api.post("/api/auth/login", data),

  logout: () => api.post("/api/auth/logout"),

  reissue: () => api.post("/api/auth/reissue"),
};

// 회원
export const memberApi = {
  getMyInfo: () => api.get("/api/members/me"),
};

// 게시글
export const postApi = {
  create: (data: { title: string; content: string }) =>
    api.post("/api/posts", data),

  getList: (params: {
    page?: number;
    size?: number;
    sort?: string;
    keyword?: string;
    searchType?: string;
  }) => api.get("/api/posts", { params }),

  getDetail: (id: number) => api.get(`/api/posts/${id}`),

  update: (id: number, data: { title: string; content: string }) =>
    api.put(`/api/posts/${id}`, data),

  delete: (id: number) => api.delete(`/api/posts/${id}`),
};

// 댓글
export const commentApi = {
  create: (postId: number, data: { content: string }) =>
    api.post(`/api/posts/${postId}/comments`, data),

  getList: (postId: number) => api.get(`/api/posts/${postId}/comments`),

  delete: (postId: number, commentId: number) =>
    api.delete(`/api/posts/${postId}/comments/${commentId}`),
};
