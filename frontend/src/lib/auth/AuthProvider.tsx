"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { clearDraft } from "@/lib/invitation/draft";
import { fetchMe, logout as apiLogout, type AuthUser } from "./api";

type AuthState = {
  /** undefined: 확인 중, null: 로그아웃 상태 */
  user: AuthUser | null | undefined;
  setUser: (user: AuthUser | null) => void;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null | undefined>(undefined);

  useEffect(() => {
    let alive = true;
    fetchMe().then((me) => {
      if (alive) setUser(me);
    });
    return () => {
      alive = false;
    };
  }, []);

  const logout = useCallback(async () => {
    await apiLogout();
    clearDraft();
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, setUser, logout }), [user, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth 는 AuthProvider 안에서만 쓸 수 있습니다.");
  return ctx;
}
