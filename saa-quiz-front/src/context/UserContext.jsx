import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext.jsx'

const UserContext = createContext(null)

const USERINFO_ENDPOINT = 'https://api.eello.site/saa/user'

export function UserProvider({ children }) {
  const { accessToken, authFetch } = useAuth()
  const navigate = useNavigate()
  const [user, setUser] = useState(null)
  const [status, setStatus] = useState('idle')
  const [error, setError] = useState(null)
  const isFetchingRef = useRef(false)

  const fetchUserInfo = useCallback(async () => {
    if (isFetchingRef.current) {
      return null
    }

    isFetchingRef.current = true
    setStatus('loading')
    setError(null)

    try {
      const response = await authFetch(USERINFO_ENDPOINT, { method: 'GET' }, { retryOnUnauthorized: true })

      if (!response.ok) {
        throw new Error(`Failed to load user info: ${response.status}`)
      }

      const payload = await response.json()
      setUser(payload)
      setStatus('success')
      return payload
    } catch (fetchError) {
      if (fetchError?.message === 'Unauthorized request') {
        navigate('/login', { replace: true })
      }
      setError(fetchError)
      setStatus('error')
      throw fetchError
    } finally {
      isFetchingRef.current = false
    }
  }, [authFetch, navigate])

  useEffect(() => {
    if (!accessToken) {
      setUser(null)
      setStatus('idle')
      return
    }

    fetchUserInfo().catch((error) => {
      console.error('Failed to load user info', error)
    })
  }, [accessToken, fetchUserInfo])

  const value = useMemo(
    () => ({
      user,
      setUser,
      status,
      error,
      isLoading: status === 'loading',
      reloadUser: fetchUserInfo,
    }),
    [error, fetchUserInfo, status, user],
  )

  return <UserContext.Provider value={value}>{children}</UserContext.Provider>
}

export function useUser() {
  const context = useContext(UserContext)
  if (!context) {
    throw new Error('useUser must be used within a UserProvider')
  }
  return context
}
