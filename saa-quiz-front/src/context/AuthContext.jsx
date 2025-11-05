import { createContext, useContext, useEffect, useMemo, useState, useCallback } from 'react'

const REFRESH_ENDPOINT = 'https://api.eello.site/oauth2/token'
const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [accessToken, setAccessToken] = useState(null)
  const [isRefreshing, setIsRefreshing] = useState(false)

  const authFetch = useCallback(
    (input, init = {}) => {
      const headers = new Headers(init.headers || {})
      if (accessToken) {
        headers.set('Authorization', `Bearer ${accessToken}`)
      }
      return fetch(input, { ...init, headers })
    },
    [accessToken],
  )

  const attemptRefresh = useCallback(async () => {
    if (isRefreshing) return null
    setIsRefreshing(true)
    try {
      const response = await fetch(REFRESH_ENDPOINT, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        credentials: 'include',
        body: JSON.stringify({ grant_type: 'refresh_token' }),
      })

      if (!response.ok) {
        throw new Error(`Refresh token endpoint returned ${response.status}`)
      }

      const payload = await response.json()
      if (!payload.access_token) {
        throw new Error('Refresh response missing access_token')
      }

      setAccessToken(payload.access_token)
      return payload.access_token
    } finally {
      setIsRefreshing(false)
    }
  }, [isRefreshing])

  useEffect(() => {
    if (accessToken) return
    attemptRefresh().catch(() => {})
  }, [accessToken, attemptRefresh])

  const value = useMemo(
    () => ({ accessToken, setAccessToken, authFetch, attemptRefresh }),
    [accessToken, authFetch, attemptRefresh],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider')
  }
  return context
}
