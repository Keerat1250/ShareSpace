import { useCallback, useEffect, useMemo, useState } from 'react'
import { authApi, onSessionExpired } from '../api'
import { disablePush } from '../utils/push.js'
import { AuthContext } from './AuthContext.js'

export default function AuthProvider({ children }) {
  // undefined = still checking the session, null = logged out
  const [user, setUser] = useState(undefined)

  const refresh = useCallback(() => authApi.me().then(setUser, () => setUser(null)), [])

  useEffect(() => {
    // If the session ends (timeout or server restart), protected pages go to login.
    onSessionExpired(() => setUser(null))
    refresh()
  }, [refresh])

  const value = useMemo(
    () => ({
      user,
      loading: user === undefined,
      refresh,
      async login(credentials) {
        const loggedIn = await authApi.login(credentials)
        setUser(loggedIn)
        return loggedIn
      },
      async logout() {
        // While still signed in, stop this browser receiving the account's alerts.
        await disablePush().catch(() => {})
        await authApi.logout()
        setUser(null)
      },
      async updateProfile(changes) {
        setUser(await authApi.updateProfile(changes))
      },
    }),
    [user, refresh],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
