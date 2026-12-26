import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

/**
 * 로그인 페이지
 * RequireAuth 가 넘겨준 location.state.from 이 있으면 로그인 후 그곳으로 이동
 */
export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = location.state?.from;
  const redirectTo = from ? `${from.pathname}${from.search ?? ''}` : '/posts';

  const [form, setForm] = useState({ username: '', password: '' });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  // 이미 로그인 상태로 /login 에 오면 바로 돌려보냄
  if (user) return <Navigate to={redirectTo} replace />;

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!form.username.trim() || !form.password) {
      setError('아이디와 비밀번호를 입력하세요.');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      await login(form.username.trim(), form.password);
      navigate(redirectTo, { replace: true, state: from?.state });
    } catch (err) {
      setError(err.message);
      setForm((prev) => ({ ...prev, password: '' })); // 실패 시 비밀번호만 비움
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="post-form auth-form" onSubmit={handleSubmit}>
      <h2>로그인</h2>
      {location.state?.signedUp && <p className="success">회원가입이 완료되었습니다. 로그인해 주세요.</p>}
      {error && <p className="error">{error}</p>}

      <label>
        아이디
        <input name="username" value={form.username} onChange={handleChange} autoComplete="username" autoFocus />
      </label>
      <label>
        비밀번호
        <input
          name="password"
          type="password"
          value={form.password}
          onChange={handleChange}
          autoComplete="current-password"
        />
      </label>

      <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
        {submitting ? '로그인 중...' : '로그인'}
      </button>
      <p className="auth-switch">
        계정이 없나요? <Link to="/signup" state={location.state}>회원가입</Link>
      </p>
      <p className="hint">테스트 계정: user1 / bd-sample-7Kq2x9</p>
      <p className="hint">관리자 계정: admin / bd-admin-4Rt8w2</p>
    </form>
  );
}
