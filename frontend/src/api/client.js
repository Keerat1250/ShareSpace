import axios from 'axios'
import { ApiError } from './ApiError.js'

const http = axios.create({ baseURL: '/api', timeout: 20_000 })

let sessionExpired = () => {}

/** Lets the app react when the server no longer recognises the login. */
export function onSessionExpired(handler) {
  sessionExpired = handler
}

function toApiError(error) {
  const status = error.response?.status ?? 0
  const message = error.response?.data?.error
  if (status === 401 && !error.config.url.startsWith('/auth/')) sessionExpired()
  return new ApiError(
    message ?? 'Cannot reach the ShareSpace server. Check that the API is running.',
    status,
  )
}

http.interceptors.response.use(
  (response) => response.data,
  (error) => Promise.reject(toApiError(error)),
)

export default http
