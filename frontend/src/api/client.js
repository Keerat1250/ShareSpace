import axios from 'axios'
import { ApiError } from './ApiError.js'

// Same address as the page: Vite forwards /api to the Java server (see vite.config.js).
// The login cookie is therefore sent automatically.
const http = axios.create({ baseURL: '/api', timeout: 20_000 })

let sessionExpired = () => {}

/** Lets the app react when the server no longer recognises the login. */
export function onSessionExpired(handler) {
  sessionExpired = handler
}

function toApiError(error) {
  const status = error.response?.status ?? 0
  // Our API always explains a failure as { error: "..." }.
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
