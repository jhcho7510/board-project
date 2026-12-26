import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import * as authApi from '../api/authApi.js';

/**
 * 로그인 상태를 앱 전체에서 공유하는 Context
 *
 *  const { user, loading, login, logout, signup } = useAuth();
 *   - user    : { id, username, nickname } | null
 *   - loading : 앱 시작 시 "이미 로그인돼 있나?" 확인 중이면 true
 *
 * 비밀번호나 토큰은 브라우저에 저장하지 않습니다.
 * 로그인 여부는 서버 세션이 기준이고, 여기 user 는 화면 표시용 사본입니다.
 */
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  // 새로고침해도 세션 쿠키가 남아 있으면 로그인 상태 복원
  useEffect(() => {
    authApi
      .fetchMe()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  const login = useCallback(async (username, password) => {
    const me = await authApi.login(username, password);
    setUser(me);
    return me;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null); // 서버 요청이 실패해도 화면에서는 로그아웃 처리
    }
  }, []);

  const signup = useCallback((form) => authApi.signup(form), []);

  // value 객체를 매 렌더마다 새로 만들지 않도록 useMemo (불필요한 하위 리렌더 방지)
  const value = useMemo(
    () => ({ user, loading, login, logout, signup }),
    [user, loading, login, logout, signup]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

/** 관리자인지 */
export function isAdmin(user) {
  return user?.role === 'ADMIN';
}

/**
 * 이 글의 owner(수정·삭제 가능)인지 판단
 *  - 관리자: 모든 글의 owner (서버도 관리자는 통과시킴)
 *  - 세션 백엔드(8080): 응답의 authorId 와 내 id 비교 (서버도 403 으로 막음)
 *  - JWT 백엔드(8081): authorId 가 없으므로 작성자 이름(= 로그인 아이디)으로 비교
 */
export function isOwner(post, user) {
  if (!post || !user) return false;
  if (isAdmin(user)) return true;
  if (post.authorId != null) return post.authorId === user.id;
  return post.writer === user.username;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth 는 <AuthProvider> 안에서만 사용할 수 있습니다.');
  return ctx;
}
