const REFRESH_TOKEN_KEY = 'sph_rt'

export function getRefreshToken() {
  return localStorage.getItem(REFRESH_TOKEN_KEY)
}

export function setRefreshToken(token) {
  if (!token) {
    localStorage.removeItem(REFRESH_TOKEN_KEY)
    return
  }
  localStorage.setItem(REFRESH_TOKEN_KEY, token)
}

export function clearRefreshToken() {
  localStorage.removeItem(REFRESH_TOKEN_KEY)
}

export function markPendingAuthFlow() {
  localStorage.setItem('saa_auth_pending', '1')
}

export function consumePendingAuthFlowFlag() {
  const key = 'saa_auth_pending'
  const value = localStorage.getItem(key)
  if (value === '1') {
    localStorage.removeItem(key)
    return true
  }
  return false
}
