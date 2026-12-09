import { createContext, useContext } from 'react'

export const AuthContext = createContext(null)

export const useAuth = () => useContext(AuthContext)

const HOMES = { ADMIN: '/admin/dashboard', OWNER: '/owner', STUDENT: '/student' }

export const homeFor = (user) => HOMES[user?.role] ?? '/student'
