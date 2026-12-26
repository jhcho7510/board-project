import { Navigate, useLocation } from 'react-router-dom';
import { isAdmin, useAuth } from '../context/AuthContext.jsx';

/**
 * 로그인해야 볼 수 있는 페이지를 감싸는 가드
 *   <RequireAuth><PostForm /></RequireAuth>
 *   <RequireAuth admin><CategoryAdmin /></RequireAuth>   ← 관리자만
 *
 * 비로그인 → /login 으로 보내면서 원래 가려던 위치(from)를 state 로 전달
 *          → 로그인 성공 후 그 페이지로 되돌아옴
 *
 * ※ 화면만 막는 것이고, 실제 보안은 서버(SecurityConfig)가 담당합니다.
 */
export default function RequireAuth({ children, admin = false }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) return <p>로그인 상태 확인 중...</p>;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  if (admin && !isAdmin(user)) return <p className="error">관리자만 접근할 수 있습니다.</p>;
  return children;
}
