import { useEffect } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

const TOKEN_ENDPOINT = 'https://api.eello.site/oauth2/token'
const REDIRECT_URI = import.meta.env.VITE_COGNITO_REDIRECT_URI

function AuthCallbackPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const { setAccessToken } = useAuth()

  useEffect(() => {
    const params = new URLSearchParams(location.search)
    const code = params.get('code')

    if (!code || !REDIRECT_URI) {
      console.error('Missing code or redirect URI')
      return
    }

    const controller = new AbortController()

    fetch(TOKEN_ENDPOINT, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        grant_type: 'authorization_code',
        code,
        redirect_uri: REDIRECT_URI,
      }),
      credentials: 'include',
      signal: controller.signal,
    })
      .then(async (response) => {
        const payload = await response.json().catch(() => null)
        console.info('Token exchange response', { status: response.status, payload })
        if (response.ok && payload?.access_token) {
          setAccessToken(payload.access_token)
          navigate('/', { replace: true })
        }
      })
      .catch((error) => {
        if (error.name === 'AbortError') return
        console.error('Failed to exchange code for tokens', error)
      })

    return () => controller.abort()
  }, [location.search, navigate])

  return <div className="auth-callback-page">로그인 처리 중입니다...</div>
}

export default AuthCallbackPage
