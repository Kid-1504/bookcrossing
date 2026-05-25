export type AuthState = {
  accessToken: string | null
  refreshToken: string | null
}

const ACCESS_TOKEN_KEY = 'bookcrossing_access_token'
const REFRESH_TOKEN_KEY = 'bookcrossing_refresh_token'

const AUTH_CHANGED_EVENT = 'bookcrossing-auth-changed'

let cachedSnapshot: AuthState | null = null

function readAuthState(): AuthState {
  const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY)
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY)
  if (
    cachedSnapshot &&
    cachedSnapshot.accessToken === accessToken &&
    cachedSnapshot.refreshToken === refreshToken
  ) {
    return cachedSnapshot
  }
  cachedSnapshot = { accessToken, refreshToken }
  return cachedSnapshot
}

function invalidateSnapshot() {
  cachedSnapshot = null
}

function notifyAuthChanged() {
  invalidateSnapshot()
  window.dispatchEvent(new Event(AUTH_CHANGED_EVENT))
}

export const authStore = {
  getState: readAuthState,
  setTokens(accessToken: string, refreshToken: string) {
    localStorage.setItem(ACCESS_TOKEN_KEY, accessToken)
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken)
    notifyAuthChanged()
  },
  clear() {
    localStorage.removeItem(ACCESS_TOKEN_KEY)
    localStorage.removeItem(REFRESH_TOKEN_KEY)
    notifyAuthChanged()
  },
  subscribe(listener: () => void) {
    const handler = () => listener()
    window.addEventListener(AUTH_CHANGED_EVENT, handler)
    window.addEventListener('storage', handler)
    return () => {
      window.removeEventListener(AUTH_CHANGED_EVENT, handler)
      window.removeEventListener('storage', handler)
    }
  },
}
