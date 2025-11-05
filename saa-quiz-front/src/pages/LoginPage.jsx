import { useMemo } from 'react'

function LoginPage() {
  const domain = import.meta.env.VITE_COGNITO_DOMAIN
  const clientId = import.meta.env.VITE_COGNITO_CLIENT_ID
  const redirectUri = import.meta.env.VITE_COGNITO_REDIRECT_URI
  const scope = import.meta.env.VITE_COGNITO_SCOPE

  const loginUrl = useMemo(() => {
    if (!domain || !clientId || !redirectUri || !scope) {
      return null
    }

    try {
      const trimmedDomain = domain.endsWith('/') ? domain.slice(0, -1) : domain
      const query = [
        'response_type=code',
        `client_id=${clientId}`,
        `redirect_uri=${redirectUri}`,
        `scope=${scope}`,
        'identity_provider=Google',
      ].join('&')
      return `${trimmedDomain}/login?${query}`
    } catch (buildError) {
      console.error('Failed to build login URL', buildError)
      return null
    }
  }, [domain, clientId, redirectUri, scope])

  const handleGoogleLogin = () => {
    if (!loginUrl) {
      console.error('Missing Cognito configuration for login redirect', {
        domain,
        clientId,
        redirectUri,
        scope,
      })
      return
    }

    window.location.assign(loginUrl)
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <h1 className="login-card__title">로그인</h1>
        <p className="login-card__subtitle">구글 계정으로 빠르게 시작하세요.</p>
        <button
          type="button"
          className="google-login-button"
          onClick={handleGoogleLogin}
          disabled={!loginUrl}
          aria-label="Google 계정으로 로그인"
        >
          <span className="google-login-button__icon" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 18 18" xmlns="http://www.w3.org/2000/svg">
              <path
                d="M17.64 9.2045c0-.6385-.0573-1.2527-.1636-1.8386H9v3.4763h4.844c-.209 1.1252-.8438 2.0797-1.7975 2.7195v2.259h2.9087c1.7025-1.5687 2.6848-3.8816 2.6848-6.6162z"
                fill="#4285F4"
              />
              <path
                d="M9 18c2.43 0 4.467-0.8063 5.956-2.1795l-2.9087-2.259c-.8063.54-1.8404.8595-3.0473.8595-2.344 0-4.3288-1.5845-5.0365-3.7095H.957v2.3314C2.438 15.9833 5.481 18 9 18z"
                fill="#34A853"
              />
              <path
                d="M3.9635 10.7115c-.183-.54-.2875-1.1168-.2875-1.7115s.1045-1.1715.2875-1.7115V4.957H.957C.3473 6.1695 0 7.5472 0 9s.3473 2.8305.957 4.043l3.0065-2.3315z"
                fill="#FBBC05"
              />
              <path
                d="M9 3.579c1.3215 0 2.5095.4545 3.4425 1.346l2.581-2.581C13.4635.891 11.426 0 9 0 5.481 0 2.438 2.0168.957 4.957l3.0065 2.3315C4.6712 5.1635 6.656 3.579 9 3.579z"
                fill="#EA4335"
              />
            </svg>
          </span>
          <span className="google-login-button__label">Google로 로그인</span>
        </button>
        {!loginUrl && (
          <p className="login-card__error">
            로그인 설정이 준비되지 않았습니다. 환경 변수를 확인해주세요.
          </p>
        )}
      </div>
    </div>
  )
}

export default LoginPage
