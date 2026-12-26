import { Routes, Route, Link, Navigate, useNavigate } from 'react-router-dom';
import PostList from './pages/PostList.jsx';
import PostDetail from './pages/PostDetail.jsx';
import PostForm from './pages/PostForm.jsx';
import Login from './pages/Login.jsx';
import Signup from './pages/Signup.jsx';
import RequireAuth from './components/RequireAuth.jsx';
import CategoryMenu from './components/CategoryMenu.jsx';
import CategoryAdmin from './pages/CategoryAdmin.jsx';
import TravelPostForm from './pages/TravelPostForm.jsx';
import { isAdmin, useAuth } from './context/AuthContext.jsx';

/**
 * 라우팅 구성
 *  /posts            목록 (페이징/검색)
 *  /posts/new        등록   (로그인 필요)
 *  /posts/:id        상세   (작성자·관리자에게만 수정/삭제 버튼)
 *  /posts/:id/edit   수정   (로그인 필요 + 작성자 본인 또는 관리자)
 *  /travel/new       여행(지도 연동) 글쓰기 (로그인 필요)
 *  /travel/:id/edit  여행 글 수정
 *  /login, /signup   로그인 / 회원가입
 *  /admin/categories 카테고리 관리 (관리자만)
 */
export default function App() {
  const { user, loading, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/posts');
  };

  return (
    <div className="container">
      <header className="header">
        <Link to="/posts" className="logo">📋 Houz Jia</Link>

        {/* 확인 중에는 아무것도 안 보여 줘서 깜빡임 방지 */}
        {!loading && (
          <nav className="user-menu">
            {user ? (
              <>
                <span>
                  <strong>{user.nickname}</strong>님
                  {isAdmin(user) && <span className="admin-badge">관리자</span>}
                </span>
                {isAdmin(user) && <Link to="/admin/categories" className="btn">카테고리 관리</Link>}
                <button className="btn btn-light" onClick={handleLogout}>로그아웃</button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn btn-light">로그인</Link>
                <Link to="/signup" className="btn">회원가입</Link>
              </>
            )}
          </nav>
        )}
      </header>

      <CategoryMenu />

      <Routes>
        <Route path="/" element={<Navigate to="/posts" replace />} />
        <Route path="/posts" element={<PostList />} />
        <Route path="/posts/new" element={<RequireAuth><PostForm /></RequireAuth>} />
        <Route path="/posts/:id" element={<PostDetail />} />
        <Route path="/posts/:id/edit" element={<RequireAuth><PostForm /></RequireAuth>} />
        <Route path="/travel/new" element={<RequireAuth><TravelPostForm /></RequireAuth>} />
        <Route path="/travel/:id/edit" element={<RequireAuth><TravelPostForm /></RequireAuth>} />
        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<Signup />} />
        <Route path="/admin/categories" element={<RequireAuth admin><CategoryAdmin /></RequireAuth>} />
        <Route path="*" element={<p>페이지를 찾을 수 없습니다.</p>} />
      </Routes>
    </div>
  );
}
