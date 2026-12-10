export type AuthUser = { id: number; email: string; nickname: string; world: string | null; emailVerified: boolean; hasPassword: boolean; replyNotify: boolean; sheetNotify: boolean };

export type ApiResult<T> = { ok: true; data: T } | { ok: false; status: number; messages: string[]; code?: string };

export async function request<T>(path: string, init?: RequestInit): Promise<ApiResult<T>> {
  try {
    const res = await fetch(path, {
      ...init,
      credentials: "same-origin",
      headers: init?.body && typeof init.body === "string" ? { "Content-Type": "application/json" } : undefined,
    });
    if (res.ok) {
      // 201/204 처럼 본문이 없는 성공 응답도 있다.
      const text = res.status === 204 ? "" : await res.text();
      const data = (text ? JSON.parse(text) : undefined) as T;
      return { ok: true, data };
    }
    let messages: string[] = [];
    let code: string | undefined;
    try {
      const body = (await res.json()) as { messages?: string[]; error?: string };
      messages = body.messages ?? [];
      code = body.error;
    } catch {
      // 본문이 없는 응답(예: 401)
    }
    return { ok: false, status: res.status, messages, code };
  } catch {
    return { ok: false, status: 0, messages: ["서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."] };
  }
}

/** 약관 동의는 가입 화면에서 확인한 뒤에만 호출한다. */
export function register(email: string, password: string, nickname: string, world: string) {
  return request<AuthUser>("/api/auth/register", {
    method: "POST",
    body: JSON.stringify({ email, password, nickname, world: world || undefined, agreedToTerms: true }),
  });
}

export function login(email: string, password: string) {
  return request<AuthUser>("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });
}

/** 닉네임과 서버를 바꾼다. 서버는 비워 둘 수 있다. */
export function updateProfile(nickname: string, world: string) {
  return request<AuthUser>("/api/users/me", {
    method: "PATCH",
    body: JSON.stringify({ nickname, world }),
  });
}

/** 보낸 항목만 바뀐다. */
export function setNotifications(changes: { replyNotify?: boolean; sheetNotify?: boolean }) {
  return request<AuthUser>("/api/users/me/notifications", {
    method: "PATCH",
    body: JSON.stringify(changes),
  });
}

/** 로그인한 상태에서 비밀번호를 바꾼다. 다른 기기는 로그아웃되고 지금 기기만 이어진다. */
export function changePassword(currentPassword: string, newPassword: string) {
  return request<AuthUser>("/api/users/me/password", {
    method: "POST",
    body: JSON.stringify({ currentPassword, newPassword }),
  });
}

/** 회원 탈퇴. 비밀번호를 다시 확인하고, 만든 웨딩과 사진까지 모두 지운다. */
export function withdraw(password: string) {
  return request<void>("/api/users/me/withdraw", {
    method: "POST",
    body: JSON.stringify({ password }),
  });
}

/** 어떤 소셜 로그인을 쓸 수 있는지. 설정이 없으면 해당 버튼을 숨긴다. */
export function fetchProviders() {
  return request<{ google: boolean }>("/api/auth/providers");
}

/** 메일로 받은 인증 링크의 토큰을 확인한다. */
export function verifyEmail(token: string) {
  return request<void>("/api/auth/verify-email", { method: "POST", body: JSON.stringify({ token }) });
}

/** 인증 메일을 다시 보낸다. */
export function resendVerification() {
  return request<void>("/api/users/me/verification/resend", { method: "POST" });
}

/** 비밀번호 재설정 메일 요청. 가입 여부와 상관없이 성공으로 응답한다. */
export function requestPasswordReset(email: string) {
  return request<void>("/api/auth/password-reset/request", { method: "POST", body: JSON.stringify({ email }) });
}

export function confirmPasswordReset(token: string, newPassword: string) {
  return request<void>("/api/auth/password-reset/confirm", {
    method: "POST",
    body: JSON.stringify({ token, newPassword }),
  });
}

export function logout() {
  return request<void>("/api/auth/logout", { method: "POST" });
}

/** 내 정보. 액세스 토큰이 만료됐으면 한 번 갱신하고 다시 시도한다. */
export async function fetchMe(): Promise<AuthUser | null> {
  let res = await request<AuthUser>("/api/users/me");
  if (!res.ok && res.status === 401) {
    const refreshed = await request<AuthUser>("/api/auth/refresh", { method: "POST" });
    if (!refreshed.ok) return null;
    res = await request<AuthUser>("/api/users/me");
  }
  return res.ok ? res.data : null;
}
