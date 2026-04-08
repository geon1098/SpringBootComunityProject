"use client";
//인증 Context

import React, { createContext, useContext, useState, useEffect, useCallback } from "react";
import { memberApi, setAccessToken, getAccessToken } from "@/lib/api";

interface User {
  id: number;
  email: string;
  nickname: string;
  role: string;
}

interface AuthContextType {
  user: User | null;
  isLoading: boolean;
  login: (accessToken: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const fetchUser = useCallback(async () => {
    try {
      const response = await memberApi.getMyInfo();
      setUser(response.data.data);
    } catch {
      setUser(null);
      setAccessToken(null);
    } finally {
      setIsLoading(false);
    }
  }, []);

  // 앱 로드 시 토큰 재발급 시도
  useEffect(() => {
    const initAuth = async () => {
      try {
        const response = await fetch(
          `${process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080"}/api/auth/reissue`,
          {
            method: "POST",
            credentials: "include",
          }
        );

        if (response.ok) {
          const data = await response.json();
          setAccessToken(data.data.accessToken);
          await fetchUser();
        } else {
          setIsLoading(false);
        }
      } catch {
        setIsLoading(false);
      }
    };

    initAuth();
  }, [fetchUser]);

  const login = async (accessToken: string) => {
    setAccessToken(accessToken);
    await fetchUser();
  };

  const logout = () => {
    setAccessToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, isLoading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return context;
}