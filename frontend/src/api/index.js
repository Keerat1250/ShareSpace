// The only file the UI imports data from.
// TEMPORARY: these point at in-browser sample data. In Phase 5 they are replaced
// by Axios calls to the Javalin API, and the `mock` folder is deleted.
export { authApi, bookingApi, paymentApi, resetSampleData, resourceApi } from './mock/server.js'
export { ApiError } from './ApiError.js'
