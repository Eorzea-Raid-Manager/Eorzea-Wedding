export type AuthUser = { id: number; email: string; nickname: string; world: string | null };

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

/** 회원 탈퇴. 비밀번호를 다시 확인하고, 만든 웨딩과 사진까지 모두 지운다. */
export function withdraw(password: string) {
  return request<void>("/api/users/me/withdraw", {
    method: "POST",
    body: JSON.stringify({ password }),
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
