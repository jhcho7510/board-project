import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.jsx';

/**
 * 회원가입 페이지
 * 프론트 검증은 사용자 편의용이고, 서버(SignupRequest 의 @Valid)가 최종 검증합니다.
 */
export default function Signup() {
  const { user, signup } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [form, setForm] = useState({ username: '', password: '', passwordConfirm: '', nickname: '' });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  if (user) return <Navigate to="/posts" replace />;

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const validate = () => {
    if (!/^[a-z0-9]{4,20}$/.test(form.username)) return '아이디는 영문 소문자·숫자 4~20자로 입력하세요.';
    if (form.password.length < 8) return '비밀번호는 8자 이상 입력하세요.';
    if (form.password !== form.passwordConfirm) return '비밀번호가 일치하지 않습니다.';
    const nick = form.nickname.trim();
    if (nick.length < 2 || nick.length > 20) return '닉네임은 2~20자로 입력하세요.';
    return '';
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const msg = validate();
    if (msg) {
      setError(msg);
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      // passwordConfirm 은 화면 확인용이므로 서버에 보내지 않음
      const { passwordConfirm, ...payload } = form;
      await signup({ ...payload, nickname: payload.nickname.trim() });
      // 가입 후 로그인 페이지로 (원래 가려던 곳 정보 from 도 유지)
      navigate('/login', { replace: true, state: { ...location.state, signedUp: true } });
    } catch (err) {
      setError(err.message); // 예: "이미 사용 중인 아이디입니다."
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="post-form auth-form" onSubmit={handleSubmit}>
      <h2>회원가입</h2>
      {error && <p className="error">{error}</p>}

      <label>
        아이디 <small>영문 소문자·숫자 4~20자</small>
        <input name="username" value={form.username} onChange={handleChange} maxLength={20} autoComplete="username" autoFocus />
      </label>
      <label>
        비밀번호 <small>8자 이상</small>
        <input name="password" type="password" value={form.password} onChange={handleChange} maxLength={64} autoComplete="new-password" />
      </label>
      <label>
        비밀번호 확인
        <input name="passwordConfirm" type="password" value={form.passwordConfirm} onChange={handleChange} maxLength={64} autoComplete="new-password" />
      </label>
      <label>
        닉네임 <small>게시글 작성자로 표시됩니다</small>
        <input name="nickname" value={form.nickname} onChange={handleChange} maxLength={20} />
      </label>

      <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
        {submitting ? '가입 중...' : '회원가입'}
      </button>
      <p className="auth-switch">
        이미 계정이 있나요? <Link to="/login" state={location.state}>로그인</Link>
      </p>
    </form>
  );
}
