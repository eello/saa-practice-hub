import { useEffect } from 'react'
import { Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import './App.css'
import LoginPage from './pages/LoginPage.jsx'
import AuthCallbackPage from './pages/AuthCallbackPage.jsx'
import LandingPage from './pages/LandingPage.jsx'
import QuizPage from './pages/QuizPage.jsx'
import { useAuth } from './context/AuthContext.jsx'
import { useUser } from './context/UserContext.jsx'

function App() {
  const location = useLocation()
  const navigate = useNavigate()
  const { accessToken } = useAuth()
  const { user, status: userStatus } = useUser()

  useEffect(() => {
    const onCallback = location.pathname === '/auth/callback'
    if (onCallback) return

    if (!accessToken && location.pathname !== '/') {
      navigate('/', { replace: true })
    }
  }, [accessToken, location.pathname, navigate])

  const renderProtected = (element) => {
    if (!accessToken) {
      return <LoginPage />
    }
    if (!user || userStatus === 'loading') {
      return (
        <div className="app-loading">
          <p>사용자 정보를 불러오는 중입니다...</p>
        </div>
      )
    }
    return element
  }

  return (
    <div className="app-shell">
      <Routes>
        <Route path="/" element={renderProtected(<LandingPage />)} />
        <Route path="/auth/callback" element={<AuthCallbackPage />} />
        <Route path="/quiz" element={renderProtected(<QuizPage />)} />
      </Routes>
    </div>
  )
}

export default App
