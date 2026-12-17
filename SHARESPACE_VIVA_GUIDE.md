# ShareSpace viva guide

Everything here is based on the code in this repository. Code snippets are copied from the
files named above them; `// ...` marks lines left out to keep a snippet short.

For setup and run commands see [README.md](README.md). For the live demo see
[DEMO.md](DEMO.md).

## Contents

1. [Project architecture](#1-project-architecture)
2. [React components, props and state](#2-react-components-props-and-state)
3. [React hooks](#3-react-hooks)
4. [React Router and protected routes](#4-react-router-and-protected-routes)
5. [Motion and Three.js](#5-motion-and-threejs)
6. [Axios and API communication](#6-axios-and-api-communication)
7. [Javalin and REST APIs](#7-javalin-and-rest-apis)
8. [HTTP sessions and cookies](#8-http-sessions-and-cookies)
9. [Java backend integration](#9-java-backend-integration)
10. [JDBC and MySQL](#10-jdbc-and-mysql)
11. [Authentication and authorization](#11-authentication-and-authorization)
12. [Resource management](#12-resource-management)
13. [Booking lifecycle](#13-booking-lifecycle)
14. [Payment processing](#14-payment-processing)
15. [Exception handling](#15-exception-handling)
16. [Last-minute revision](#16-last-minute-revision)

## The project in 30 seconds

ShareSpace lets college **students** borrow equipment that **owners** list. A student sends
a booking request, the owner approves or rejects it, cash is paid offline and recorded by
the owner, and the student hands the item back offline. The owner then confirms the return on
the website.

It began as a Java console application (Core Java, OOP, JDBC, MySQL). We added a React web
frontend and a small Javalin REST API. The backend classes in `src/` were not changed to do
this. There are two roles, Student and Owner. There is no Admin module.

---

## 1. Project architecture

### Files

| Layer | Where | Job |
|---|---|---|
| Frontend | `frontend/src/` | Screens, forms, animation |
| Web API | `api/` | HTTP, JSON, sessions, input checks |
| Backend | `src/` | Business rules and SQL |
| Database | MySQL `share_space`, defined in `sql/schema.sql` | Stores data |
| Console app | `src/Main.java` | Second interface to the same backend |

### In simple words

- The browser runs React. React never touches the database.
- React sends HTTP requests with JSON to the Java API.
- The API checks who you are and what you sent, then calls a backend method.
- The backend applies the rules and runs SQL through JDBC.
- The console app calls the same backend methods, so both show the same data.

```text
Browser (React, port 5173)
   |  HTTP + JSON  (/api/..., forwarded by the Vite dev server)
   v
Javalin API (api/, 127.0.0.1:7070)
   |  normal Java method calls
   v
Backend (src/)  <---- Console menus (src/Main.java)
   |  JDBC
   v
MySQL (share_space)
```

### Code

`frontend/vite.config.js` joins the two servers during development:

```js
  server: {
    // Requests to /api go to the Javalin server, so no CORS setup is needed.
    proxy: {
      '/api': 'http://127.0.0.1:7070',
    },
  },
```

`pom.xml` compiles the old and new Java folders together:

```xml
        <!-- Existing backend classes stay where they are. -->
        <sourceDirectory>src</sourceDirectory>
```

The `build-helper-maven-plugin` then adds `api/` as a second source folder.

### Execution flow (example: owner approves a booking)

1. `Requests.jsx`: the owner clicks **Approve** and confirms.
2. `api/index.js`: `bookingApi.approve(id)` sends `POST /api/bookings/{id}/approve`.
3. `ApiServer.java`: the route calls `BookingRoutes::approve`.
4. `BookingRoutes.approve`: `Auth.requireOwner(ctx)` finds the logged-in owner.
5. `Booking.approveBooking(bookingId, ownerId)`: checks rules and updates MySQL.
6. The API returns the updated booking as JSON; React reloads the list.

### Viva questions

**Q. What type of architecture is this?**
A layered, client–server architecture: presentation (React, console), API, business logic,
database.

**Q. Why not connect React directly to MySQL?**
Code in the browser can be read and changed by anyone. Database passwords and rules must
stay on the server.

**Q. Did you rewrite the Java application for the web?**
No. The API calls the existing classes. All new Java code is in `api/`.

**Q. Why are the Java classes in the default package?**
The original code had no packages. Java does not allow a class in a named package to import
a default-package class, so the API classes are in the default package too.

---

## 2. React components, props and state

### Files

- `main.jsx` renders `<App />` inside `<StrictMode>`.
- `components/ui/`: `Button`, `Field`, `Modal`, `ConfirmModal`, `Tabs`, `StatusBadge`,
  `Stat`, `TiltCard`, `ToastProvider`, `states.jsx`.
- `components/resources/ResourceCard.jsx`, `components/bookings/BookingCard.jsx`.
- `pages/`: one file per screen.

All paths in sections 2 to 6 are inside `frontend/src/`.

### In simple words

- A **component** is a function that returns the HTML-like markup (JSX) for part of a page.
- **Props** are inputs a parent gives a component. The child must not change them.
- **State** is data a component remembers. When it changes, React draws the component again.

### Code

Props, with a default value and `children` (`components/bookings/BookingCard.jsx`):

```jsx
export default function BookingCard({ booking, viewer = 'STUDENT', children }) {
```

The same card serves both roles. The owner page passes different props and buttons
(`pages/owner/Requests.jsx`):

```jsx
            <BookingCard key={booking.bookingId} booking={booking} viewer="OWNER">
```

State in a controlled form (`pages/public/Login.jsx`):

```jsx
  const [form, setForm] = useState({ email: state?.email ?? '', password: '' })
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)
  // ...
  const set = (key) => (event) => setForm((f) => ({ ...f, [key]: event.target.value }))
```

A callback prop lets a child tell its parent something (`components/ui/Tabs.jsx`):

```jsx
export default function Tabs({ options, value, onChange }) {
  // ...
          onClick={() => onChange(option)}
```

### Execution flow (typing in the login form)

1. The user presses a key in the email box.
2. `onChange` calls `set('email')`.
3. `setForm` creates a **new** object with the new email.
4. React renders `Login` again.
5. The input shows `form.email`, so screen and state always match.

### Viva questions

**Q. What is the difference between props and state?**
Props come from the parent and are read-only. State belongs to the component and can change.

**Q. What is a controlled component?**
An input whose value comes from state and is updated through `onChange`.

**Q. Why `{ ...f, [key]: value }` and not `f.email = value`?**
React notices a change when it gets a new object. Editing the old one would not re-render
reliably.

**Q. Why does each list item need a `key`?**
So React can tell items apart when the list changes. We use IDs such as `bookingId`.

**Q. What is `children`?**
Whatever is written between a component's opening and closing tags. `BookingCard` shows it
as the card's action buttons.

**Q. Give an example of reuse.**
`Catalogue` is used on the public page and the student dashboard; only the `basePath` prop
differs.

---

## 3. React hooks

### Files

| Hook | Used in | Why |
|---|---|---|
| `useState` | most pages | Form values, open dialogs, selected tab |
| `useEffect` | `AuthProvider`, `useAsync`, `Modal`, `CountUp`, `ScrollManager` | Work after rendering |
| `useCallback` | `AuthProvider`, `useAsync`, `Catalogue`, `ResourceDetails`, `ToastProvider` | Keep the same function |
| `useMemo` | `AuthProvider` | Keep the same context object |
| `useRef` | `Modal`, `ToastProvider`, `HeroScene`, `CountUp` | Hold an element or value without re-rendering |
| `useContext` | `useAuth()`, `useToast()` | Read shared values |
| `useId` | `Field` | Unique ID linking label and input |
| `useAsync` | data pages | **Our own** hook for loading data |

### In simple words

Hooks are functions that let a function component remember things and react to changes.
They must be called at the top level of a component or another hook, never inside `if` or
loops.

### Code

Our custom hook (`hooks/useAsync.js`):

```js
export default function useAsync(loader) {
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState({})

  useEffect(() => {
    let cancelled = false
    loader().then(
      (data) => !cancelled && setResult({ loader, version, data }),
      (error) => !cancelled && setResult({ loader, version, error }),
    )
    return () => {
      cancelled = true
    }
  }, [loader, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  // ...
}
```

Using it with filters (`pages/resources/Catalogue.jsx`):

```jsx
  const [filters, setFilters] = useState(initialFilters)
  const loader = useCallback(() => resourceApi.list(filters), [filters])
  const { data: resources, error, loading, reload } = useAsync(loader)
```

Shared login state (`context/AuthContext.js`):

```js
export const AuthContext = createContext(null)

export const useAuth = () => useContext(AuthContext)
```

### Execution flow (changing the category filter)

1. `setFilters` stores the new category.
2. `filters` changed, so `useCallback` makes a new `loader`.
3. `useAsync` sees a new `loader` and runs its effect.
4. The effect's cleanup first marks the old request `cancelled`, so a late old answer
   cannot overwrite the new one.
5. The new data is stored and the cards are drawn.

### Viva questions

**Q. When does `useEffect` run?**
After rendering. It runs again only when a value in its dependency array changes.

**Q. What is the function returned from `useEffect`?**
Cleanup. It runs before the next effect and when the component is removed.

**Q. Why `useCallback` around `loader`?**
Without it every render creates a new function, the effect runs again, and we get an
endless loop of requests.

**Q. `useState` against `useRef`?**
Changing state re-renders. Changing a ref does not.

**Q. What problem does Context solve?**
It shares the logged-in user with any component without passing props through every level.

**Q. Why do effects seem to run twice in development?**
`StrictMode` deliberately mounts components twice to expose missing cleanup. It does not do
this in the production build.

---

## 4. React Router and protected routes

### Files

- `App.jsx` wraps the app in `<BrowserRouter>`.
- `routes/AppRoutes.jsx` lists every URL.
- `routes/ProtectedRoute.jsx` guards the dashboards.
- `routes/navigation.js` holds the sidebar links (`studentNav`, `ownerNav`).
- `layouts/PublicLayout.jsx`, `layouts/DashboardLayout.jsx`.

### In simple words

- React Router shows a different component for each URL without reloading the page.
- A **layout route** draws the frame (menu, sidebar) and puts the page in `<Outlet />`.
- A **protected route** checks the logged-in user before showing the page.

| Area | URLs |
|---|---|
| Public | `/`, `/resources`, `/resources/:id`, `/login`, `/register` |
| Student | `/student`, `/student/browse`, `/student/browse/:id`, `/student/bookings`, `/student/transactions`, `/student/profile` |
| Owner | `/owner`, `/owner/resources`, `/owner/requests`, `/owner/bookings`, `/owner/transactions`, `/owner/profile` |

### Code

`routes/ProtectedRoute.jsx`:

```jsx
export default function ProtectedRoute({ role }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
  // ...
  }
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />
  if (user.role !== role) return <Navigate to={homeFor(user)} replace />
  return <Outlet />
}
```

`routes/AppRoutes.jsx`:

```jsx
      <Route element={<ProtectedRoute role="OWNER" />}>
        <Route element={<DashboardLayout role="Owner" items={ownerNav} />}>
          <Route path="owner" element={<OwnerDashboard />} />
```

Reading a URL parameter (`pages/resources/ResourceDetails.jsx`):

```jsx
  const { id } = useParams()
  const loader = useCallback(() => resourceApi.get(id), [id])
```

### Execution flow (a logged-out user opens `/student/bookings`)

1. `ProtectedRoute` shows a loading placeholder while `/api/me` is checked.
2. There is no user, so it redirects to `/login` and remembers the page in `state.from`.
3. After login, `Login.jsx` runs this line and returns the user to that page:

```jsx
  if (user) return <Navigate to={state?.from ?? homeFor(user)} replace />
```

### Viva questions

**Q. Is a protected route real security?**
No. It only controls what is shown. Someone can change browser code. The server checks the
session and role on every protected API call.

**Q. Why is `loading` needed?**
On refresh we do not yet know whether the user is logged in. Without it a logged-in user
would be sent to the login page for a moment.

**Q. `Link` against `<a href>`?**
`Link` changes the page inside React. `<a href>` reloads the whole application.

**Q. What does `NavLink` add?**
It knows whether it is the current page, which we use to highlight the sidebar.

**Q. What does `replace` do?**
It replaces the history entry, so Back does not bounce to the guarded page again.

---

## 5. Motion and Three.js

### Files

- Motion (`motion/react`): `App.jsx`, `components/motion/` (`PageTransition`, `Reveal`,
  `CountUp`), `components/ui/` (`Button`, `Modal`, `TiltCard`, `ToastProvider`),
  `pages/public/Landing.jsx`.
- Three.js: `components/three/HeroScene.jsx` and `HeroVisual.jsx`, using
  `@react-three/fiber` (Three.js written as React components) and `@react-three/drei`
  (ready-made helpers).

### In simple words

- **Motion** animates normal page elements: fade, slide, hover, tap.
- **Three.js** draws 3D graphics in a `<canvas>` using WebGL. We use it only for the
  floating objects on the landing page.
- The 3D models (laptop, camera, books, projector, flask) are built from basic shapes.
  There are no downloaded model files.

### Code

Fade up on scroll (`components/motion/Reveal.jsx`):

```jsx
      initial={{ opacity: 0, y: 28 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.2 }}
```

Respecting the operating system's reduced-motion setting (`App.jsx`):

```jsx
    <MotionConfig reducedMotion="user">
```

Loading Three.js only when needed (`components/three/HeroVisual.jsx`):

```jsx
const HeroScene = lazy(() => import('./HeroScene.jsx'))
```

The 3D scene (`components/three/HeroScene.jsx`):

```jsx
    <Canvas
      frameloop={frameloop}
      dpr={[1, 1.75]}
      camera={{ position: [0, 0, 7.5], fov: 40 }}
      style={{ touchAction: 'pan-y' }}
    >
      <ambientLight intensity={0.8} />
      <directionalLight position={[4, 5, 6]} intensity={2.2} />
```

Animation on every frame:

```jsx
  useFrame((_, delta) => {
    const group = ref.current
    const scale = MathUtils.damp(group.scale.x, hovered ? 1.15 : 1, 8, delta)
    group.scale.setScalar(scale)
    group.rotation.y = MathUtils.damp(group.rotation.y, spin.current, 4, delta)
  })
```

### Execution flow (landing page)

1. `HeroVisual` checks for WebGL 2 with `hasWebGL()`.
2. `Suspense` shows a placeholder while the 3D code downloads.
3. `HeroScene` creates the canvas, camera, lights and objects.
4. `useFrame` runs before each frame: hover enlarges an object, click spins it.
5. When the scene scrolls out of view, `frameloop` becomes `'never'` to save power.
6. If 3D fails, the error boundary `SceneBoundary` shows the placeholder instead.

### Viva questions

**Q. What are the basic parts of a 3D scene?**
Scene, camera, lights and meshes. A mesh is a geometry (shape) plus a material (surface).

**Q. Why update objects through a ref in `useFrame`, not state?**
It runs many times a second. Updating state each time would re-render React constantly.

**Q. What is `delta`?**
Time since the last frame. It keeps animation speed the same on fast and slow computers.

**Q. What is lazy loading?**
Downloading a part of the code only when it is first needed.

**Q. What is `AnimatePresence`?**
It lets an element finish its exit animation before React removes it (used for toasts and
the mobile menu).

**Q. Is `SceneBoundary` a class? Why?**
Yes. React error boundaries still have to be class components.

---

## 6. Axios and API communication

### Files

- `api/client.js`: one Axios instance, `onSessionExpired`, `toApiError`.
- `api/index.js`: `authApi`, `resourceApi`, `bookingApi`, `paymentApi`.
- `api/ApiError.js`: the error shape used by the UI.

(`frontend/src/api/` is JavaScript. The Java API is the separate top-level `api/` folder.)

### In simple words

- Axios sends HTTP requests from the browser.
- All requests go through one file, so pages never write URLs.
- An **interceptor** processes every response in one place.

### Code

`api/client.js`:

```js
const http = axios.create({ baseURL: '/api', timeout: 20_000 })
// ...
function toApiError(error) {
  const status = error.response?.status ?? 0
  // Our API always explains a failure as { error: "..." }.
  const message = error.response?.data?.error
  if (status === 401 && !error.config.url.startsWith('/auth/')) sessionExpired()
  // ...
}

http.interceptors.response.use(
  (response) => response.data,
  (error) => Promise.reject(toApiError(error)),
)
```

`api/index.js`:

```js
const bookingAction = (id, action) => http.post(`/bookings/${path(id)}/${action}`, {})

export const bookingApi = {
  mine: () => http.get('/bookings/mine'),
  create: (request) => http.post('/bookings', request),
```

Calling it with `async`/`await` (`pages/resources/BookingForm.jsx`):

```jsx
    try {
      const booking = await bookingApi.create({
        resourceId: resource.resourceId,
        quantity,
        startDate: form.startDate,
        durationDays,
        purpose: form.purpose,
      })
      toast(`Request ${booking.bookingId} submitted.`)
      onBooked(booking)
    } catch (error) {
      toast(error.message, 'error')
    } finally {
```

### Execution flow (a request)

1. A page calls, for example, `bookingApi.create(...)`.
2. Axios turns the object into JSON and sends it to `/api/bookings`.
3. The browser attaches the session cookie by itself, because the address is the same site.
4. **Success:** the interceptor returns only `response.data`.
5. **Failure:** it builds an `ApiError` with the server's message and status.
6. A `401` outside `/auth/` means the session ended, so the user is set to logged out.

### Viva questions

**Q. Why Axios instead of `fetch`?**
It converts JSON automatically, rejects on error status codes, and supports interceptors
and timeouts with little code. `fetch` could also do the job.

**Q. What is a Promise?**
An object for a result that arrives later: it either succeeds or fails. `await` waits for it.

**Q. What is CORS and why is it not configured?**
A browser rule restricting calls to a different origin. The browser only talks to the Vite
server, which forwards `/api`, so it sees one origin.

**Q. Where is the token stored?**
There is no token. We use a session cookie that JavaScript cannot read.

**Q. Why does `logout` send `{}`?**
The API requires every `POST` to be JSON.

**Q. Why `encodeURIComponent` on IDs?**
So an ID cannot change the shape of the URL.

---

## 7. Javalin and REST APIs

### Files

- `api/ApiServer.java`: `main`, `configure`, `requireJson`, `inTurn`, error handlers.
- `api/AuthRoutes.java`, `ResourceRoutes.java`, `BookingRoutes.java`: the handlers.
- `api/Input.java`: reads and validates JSON.
- `api/Views.java`: the JSON sent back.

### In simple words

- **Javalin** is a small Java web library with a built-in server (Jetty).
- A **route** connects a method and path to a Java method.
- **REST** means URLs name things (resources, bookings) and HTTP methods name actions.
- **Jackson** converts between Java objects and JSON.

| Method and path | Who | Handler |
|---|---|---|
| `POST /api/auth/register/student`, `/register/owner` | anyone | `AuthRoutes.registerStudent`, `registerOwner` |
| `POST /api/auth/login`, `/auth/logout` | anyone | `login`, `logout` |
| `GET /api/me`, `PATCH /api/me` | logged in | `me`, `updateMe` |
| `GET /api/resources`, `/resources/{id}` | anyone | `ResourceRoutes.list`, `get` |
| `GET /api/resources/{id}/eligibility` | student | `eligibility` |
| `GET /api/owner/resources`, `POST /api/resources` | owner | `mine`, `create` |
| `PATCH /api/resources/{id}`, `/{id}/quantity`, `DELETE /{id}` | that owner | `updateDetails`, `updateQuantity`, `delete` |
| `POST /api/bookings`, `GET /api/bookings/mine` | student | `BookingRoutes.create`, `mine` |
| `GET /api/bookings/{id}` | its student or owner | `get` |
| `POST /api/bookings/{id}/cancel` | that student | `cancel` |
| `POST /api/bookings/{id}/approve`, `/reject`, `/payment` | that owner | `approve`, `reject`, `recordPayment` |
| `POST /api/bookings/{id}/confirm-return`, `/return` | that owner | `confirmReturn` |
| `GET /api/owner/bookings`, `/owner/requests` | owner | `forOwner`, `pendingForOwner` |
| `GET /api/transactions` | logged in | `transactions` |

### Code

`api/ApiServer.java`:

```java
        config.jetty.host = "127.0.0.1"; // this computer only
        config.jetty.port = PORT;
        // ...
        config.routes.before(ApiServer::requireJson);
        // ...
        config.routes.post("/api/bookings/{id}/approve", inTurn(BookingRoutes::approve));
```

Requests take turns:

```java
    private static Handler inTurn(Handler handler) {
        return ctx -> {
            synchronized (BACKEND_LOCK) {
                handler.handle(ctx);
            }
        };
    }
```

Only safe fields are returned (`api/Views.java`):

```java
    public record ResourceView(String resourceId, String name, String category, String description,
                               String ownerId, String ownerName, int totalQuantity,
                               int availableQuantity, String location, double pricePerDay) {
    }
```

### Execution flow (inside the server)

1. Jetty receives the request.
2. `before` filter: a `POST` or `PATCH` that is not JSON gets status 415.
3. The route's handler waits for `BACKEND_LOCK`.
4. The handler checks the session, validates input and calls the backend.
5. The result is copied into a record and sent as JSON.
6. If anything throws, an exception handler turns it into `{ "error": "..." }`.

| Status | Meaning here |
|---|---|
| 200 / 201 / 204 | Success / created / success with no body |
| 400 | Bad input or a business rule refused it |
| 401 | Not logged in |
| 403 | Wrong role |
| 404 | Not found, or not yours |
| 409 | Email already registered |
| 415 | Not sent as JSON |
| 500 | Server or database failure |

### Viva questions

**Q. Why Javalin and not Spring Boot?**
It is small and needs no restructuring. A route is just a Java method calling our classes.

**Q. `POST` against `PATCH`?**
`POST` creates or performs an action. `PATCH` changes part of something that exists.

**Q. Why is approve a `POST` on `/approve`?**
It is an action with several effects (status, counts), not a simple field edit.

**Q. Path parameter against query parameter?**
`/resources/{id}` identifies one item. `?search=...&sort=price` filters a list.

**Q. What does `synchronized (BACKEND_LOCK)` do, and why?**
Only one request runs backend code at a time. `DBConnection` reloads shared static fields
on every call, which is not thread-safe, and we did not change it. The cost is speed under
load.

**Q. What is a Java record?**
A short way to declare a class that only carries data.

---

## 8. HTTP sessions and cookies

### Files

- `api/ApiServer.java`: cookie settings in `configure`.
- `api/Auth.java`: `signIn`, `signOut`, `requireUser`.
- `frontend/src/context/AuthProvider.jsx`: asks "who am I?" on start.

### In simple words

- HTTP does not remember anything between requests.
- At login the server creates a **session** in its memory and stores the user ID in it.
- The browser gets a **cookie** holding only the session's random ID.
- The browser sends the cookie back each time, so the server knows who is asking.

### Code

`api/ApiServer.java`:

```java
            SessionHandler sessions = handler.getSessionHandler();
            sessions.setHttpOnly(true);
            sessions.setSameSite(HttpCookie.SameSite.STRICT);
            sessions.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
            sessions.setMaxInactiveInterval(30 * 60);
```

`api/Auth.java`:

```java
    public static void signIn(Context ctx, User user) {
        signOut(ctx);
        ctx.req().getSession(true).setAttribute(USER_ID, user.getUserId());
    }
```

| Setting | Protects against |
|---|---|
| `HttpOnly` | JavaScript reading the cookie (limits damage from XSS) |
| `SameSite=Strict` | Other websites sending our cookie (CSRF) |
| Cookie-only tracking | Session ID appearing in URLs |
| 30-minute idle limit | A forgotten, unused login staying open |
| New session at login | Session fixation |
| JSON-only `POST`/`PATCH` | Simple cross-site form submissions |

### Execution flow

1. Login succeeds; `signIn` discards any old session and creates a new one.
2. The response sets the session cookie.
3. Each later request carries it; `requireUser` reads `userId` from the session.
4. The user is re-read from the database with `User.findById`.
5. Logout calls `session.invalidate()`.
6. On page refresh `AuthProvider` calls `GET /api/me` to restore the user:

```jsx
  const refresh = useCallback(() => authApi.me().then(setUser, () => setUser(null)), [])
```

### Viva questions

**Q. Session against cookie?**
The session is data kept on the server. The cookie is the small ID kept in the browser that
points to it.

**Q. Why keep only the user ID in the session?**
The rest is read fresh each time, so a deactivated account is rejected immediately.

**Q. What happens when the API restarts?**
Sessions are in memory, so everyone must log in again.

**Q. Why not JWT?**
One server and one browser app: sessions are simpler and logout really ends them.

**Q. Is the cookie marked `Secure`?**
No. We run on plain HTTP on one computer. With HTTPS it should be.

**Q. Why do two tabs share one login?**
They share cookies. Use a private window for a second account.

---

## 9. Java backend integration

### Files

- `src/User.java` (abstract), `Student.java`, `Owner.java`
- `src/Resource.java`, `Booking.java`, `Eligible.java`, `DBConnection.java`
- `src/Main.java` (console), `ConcurrencyDemo.java`
- `api/*Routes.java` (the bridge to the web)

### In simple words

The API is a second "menu". Where `Main.java` reads from the keyboard and prints text, the
API reads JSON and returns JSON. Both call the same methods.

### Code

Same method, two callers. Console (`src/Main.java`):

```java
            Booking b = Booking.createRequest(student, r, startDate, days, quantity, purpose);
```

Web (`api/BookingRoutes.java`):

```java
        Booking booking = Booking.createRequest(
                student,
                resource,
                parseDate(in.text("startDate", "Start date", 10)),
                in.wholeNumber("durationDays", "Duration", 1, Booking.MAX_BOOKING_DAYS),
                in.wholeNumber("quantity", "Quantity", 1, 500),
                in.text("purpose", "Purpose", 1000));
```

OOP (`src/User.java`, `src/Resource.java`):

```java
public abstract class User {
    // ...
    public abstract void displayProfile();

    public abstract String getRoleSummary();
```

```java
public class Resource implements Eligible, Comparable<Resource> {
```

| Concept | Example in our code |
|---|---|
| Abstraction | `abstract class User` |
| Inheritance | `Student extends User`, `Owner extends User` |
| Polymorphism | `User.mapRow` returns a `Student` or an `Owner`; each overrides `displayProfile` |
| Encapsulation | `private` fields with getters |
| Interface | `Eligible`, implemented by `Resource` |
| Overloading | Two `Booking.createRequest` methods, two `Booking` constructors |
| `Comparable` | `Resource.compareTo` (by name) |
| `Comparator` | `Resource.sortByPrice`, `sortByAvailability` (anonymous classes) |
| Collections | `ArrayList`, `HashSet`, `Iterator` in `Resource.getActiveCategories` |
| Enums | `User.Role`, `Resource.Category`, `Booking.Status`, `PaymentStatus` |

### Execution flow (web request to Java object)

1. The route gets the user from the session as a `Student` or `Owner`.
2. `Input` validates the JSON values.
3. The backend method runs and returns objects such as `Booking`.
4. `Views` copies chosen fields into a record.
5. Jackson turns the record into JSON.

### Viva questions

**Q. Difference between an abstract class and an interface?**
An abstract class can hold fields and shared code and you extend only one. An interface
describes abilities and a class can implement many.

**Q. Why is `User` abstract?**
Nobody is just a "user"; every account is a student or an owner.

**Q. Did the integration need backend changes?**
No. Where the backend left a check to the console menu (resource ownership), the API does
that check itself.

**Q. Where is multithreading?**
In `ConcurrencyDemo.java` (`synchronized`, `wait`/`notifyAll`, `ExecutorService`). It is a
standalone demonstration that neither the menus nor the API call. The API's own use of
threads is Jetty serving requests, which we serialise with `synchronized`.

---

## 10. JDBC and MySQL

### Files

- `src/DBConnection.java`: `loadConfiguration`, `getConnection`, `testConnection`.
- `database.properties`: local connection settings, not committed to git.
- `sql/schema.sql`: tables, constraints, triggers, sample data.
- SQL lives in `User`, `Student`, `Owner`, `Resource`, `Booking`.

### In simple words

- **JDBC** is Java's standard way to talk to a database.
- Steps: get a connection, prepare SQL, set parameters, execute, read the `ResultSet`, close.
- A **transaction** makes several changes succeed or fail together.

| Table | Holds | Key links |
|---|---|---|
| `users` | Students and owners | `email` unique |
| `resources` | Listed items | `owner_id` → `users` |
| `bookings` | Requests and their status | student, resource, owner |
| `transactions` | Cash payments | `booking_id` unique → `bookings` |
| `reports` | Present in the schema, not used by the current code | `generated_by` → `users` |

### Code

Connecting (`src/DBConnection.java`):

```java
            Class.forName(dbDriver);
        // ...
            Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
```

Query with try-with-resources (`src/User.java`):

```java
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId.trim());
            try (ResultSet rs = ps.executeQuery()) {
```

Transaction pattern (`src/Booking.java`):

```java
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            // ...
            conn.commit();
            committed = true;
        } catch (SQLException e) {
            rollbackQuietly(conn);
```

Rules enforced by the database (`sql/schema.sql`):

```sql
    CONSTRAINT chk_available_quantity CHECK (available_quantity >= 0 AND available_quantity <= total_quantity),
```

Two triggers (`trg_resources_validate_owner_ins`, `trg_resources_validate_owner_upd`) stop
a resource being given to anyone who is not an owner.

### Execution flow (a transaction)

1. `setAutoCommit(false)` starts it.
2. `SELECT ... FOR UPDATE` locks the rows being checked.
3. Updates and inserts run.
4. All fine → `commit()`. Any problem → `rollback()`.
5. `finally` closes the connection.

### Viva questions

**Q. `Statement` against `PreparedStatement`?**
`PreparedStatement` sends values separately from the SQL, which prevents SQL injection.

**Q. `executeQuery` against `executeUpdate`?**
`executeQuery` returns rows. `executeUpdate` returns how many rows changed.

**Q. What is try-with-resources?**
Resources declared in `try(...)` are closed automatically, even after an error.

**Q. What is ACID?**
Atomicity (all or nothing), Consistency (rules stay true), Isolation (transactions do not
disturb each other), Durability (committed data survives).

**Q. One SQL line builds a column name by joining strings. Is that injection?**
`executeSingleFieldUpdate` joins a column name, but only fixed names written in the code.
User values still go through `?`.

**Q. Why is there `ADMIN` in the schema if there is no Admin module?**
It is left over from an earlier version: the `role` enum, one check in
`recordCashPayment`, and the `reports` table. No Admin can register or log in, because
`User.Role` has only `STUDENT` and `OWNER` and `login` rejects other roles.

**Q. How are IDs like `BKG-1001` made?**
The code reads existing IDs with a lock, takes the largest number and adds one. An
auto-increment column would be more efficient.

> **Never run `sql/schema.sql` on your evaluation database.** It drops every table.

---

## 11. Authentication and authorization

### Files

- `src/User.java`: `login`, `encodePassword`, `decodePassword`, `isValidEmail`,
  `isValidPhone`.
- `src/Student.java`, `Owner.java`: `register`.
- `api/AuthRoutes.java`, `api/Auth.java`.
- `frontend/src/context/AuthProvider.jsx`, `pages/public/Login.jsx`, `Register.jsx`.

### In simple words

- **Authentication:** who are you? (email and password)
- **Authorization:** what are you allowed to do? (role and ownership)

### Code

Role checks (`api/Auth.java`):

```java
    public static Owner requireOwner(Context ctx) throws SQLException {
        if (requireUser(ctx) instanceof Owner owner) {
            return owner;
        }
        throw new ApiException(403, "Only resource owners can do this.");
    }
```

Password check (`src/User.java`):

```java
                String decodedPassword = decodePassword(user.getEncodedPassword());
                if (!decodedPassword.equals(password)) {
                    throw new InvalidUserException("Incorrect password.");
                }
```

The password "encoding":

```java
            encoded.append((char) (password.charAt(i) + 5));
```

Ownership check (`api/ResourceRoutes.java`):

```java
        Owner owner = Auth.requireOwner(ctx);
        Resource resource = Resource.findById(ctx.pathParam("id"));
        if (resource == null || !resource.getOwnerId().equalsIgnoreCase(owner.getUserId())) {
            throw new ApiException(404, "Resource not found or not owned by you.");
        }
```

### Execution flow

**Registration:** form checks (`validateAccountFields`) → API (`Input.text`) →
`Student.register` or `Owner.register` (email, phone, password at least 6 characters,
duplicate email, transaction) → redirect to login. Registering does not log you in.

**Login:** `Login.jsx` → `AuthProvider.login` → `AuthRoutes.login` → `User.login` →
`Auth.signIn` → profile returned → dashboard for that role.

**Each protected request:** session → `User.findById` → active? → right role? → owns the
item?

### Viva questions

**Q. Authentication against authorization?**
Proving identity, against checking permission.

**Q. Are passwords secure?**
**No.** Each character is shifted by 5, which anyone with the database can reverse. This is
encoding, not hashing. A real system should use a slow, salted hash such as bcrypt or
PBKDF2.

**Q. Encoding, encryption and hashing?**
Encoding changes format and is reversible by anyone. Encryption is reversible with a key.
Hashing is one-way.

**Q. Can a student call an owner API with a tool?**
They get 403, because the role comes from their session.

**Q. Can someone send another user's ID in the request?**
It is ignored. The acting user's ID always comes from the session.

**Q. What other security gaps exist?**
No HTTPS, no limit on login attempts, login messages reveal whether an email is registered,
and anyone can register as an owner.

---

## 12. Resource management

### Files

- `src/Resource.java`: `addResource`, `findAll`, `findAvailable`, `findByOwner`,
  `findByCategory`, `search`, `updateDetails`, `updateQuantity`, `deleteResource`,
  `sortByName`, `sortByPrice`, `sortByAvailability`, `isAvailable`, `isEligible`.
- `api/ResourceRoutes.java`.
- `frontend/src/pages/resources/Catalogue.jsx`, `pages/owner/MyResources.jsx`,
  `ResourceForms.jsx`.

### In simple words

- Anyone can browse, search, filter and sort.
- An owner adds resources and edits description, location, fee and total stock.
- Name and category cannot be changed.
- A resource with any booking history cannot be deleted.
- `totalQuantity` is what the owner has; `availableQuantity` is what is free now.

### Code

Stock update (`src/Resource.java`):

```java
            int checkedOut = Math.max(0, current.getTotalQuantity() - current.getAvailableQuantity());
            if (newTotalQuantity < checkedOut) {
                throw new InvalidResourceException("Total quantity cannot be less than borrowed units (" + checkedOut + ").");
            }
            int newAvailable = newTotalQuantity - checkedOut;
```

Delete rule:

```java
            if (Booking.hasActiveBookingsForResource(resourceId)) {
                throw new InvalidResourceException("Cannot delete resource with PENDING or APPROVED bookings.");
            }
            if (Booking.hasAnyBookingsForResource(resourceId)) {
                throw new InvalidResourceException("Cannot delete resource with existing booking history.");
            }
```

Sorting with `Comparator`:

```java
        copy.sort(new Comparator<Resource>() {
            @Override
            public int compare(Resource a, Resource b) {
                return Double.compare(a.getPricePerDay(), b.getPricePerDay());
            }
        });
```

Filtering with streams (`api/ResourceRoutes.java`):

```java
        found = found.stream()
                .filter(r -> category == null || r.getCategory() == category)
                .filter(r -> !availableOnly || r.isAvailable())
                .toList();
```

### Execution flow (owner adds a resource)

1. `AddResourceForm` collects the values and calls `resourceApi.create`.
2. `ResourceRoutes.create`: requires an owner; checks quantity 1–500, fee 0–50,000.
3. `Resource.addResource`: starts a transaction, checks the owner is active
   (`validateActiveOwner`), creates the next `RES-` ID, inserts the row, commits.
4. Available quantity starts equal to total quantity.
5. The form closes and `reload()` refreshes the list.

### Viva questions

**Q. How does search work?**
`LIKE %word%` on name, description and location, ignoring case.

**Q. `Comparable` against `Comparator`?**
`Comparable` is the class's own natural order (name). `Comparator` is an extra order
defined outside it (price, availability).

**Q. Why sort a copy?**
So the caller's original list is not changed.

**Q. Why can't a booked resource be deleted?**
Bookings and payments refer to it. Deleting it would lose history; the foreign key also
blocks it.

**Q. Can one owner edit another's resource?**
No. `ownedResource` compares the owner ID before calling the backend, because
`updateDetails`, `updateQuantity` and `deleteResource` do not check ownership themselves.

**Q. Any weakness here?**
`updateQuantity` reads and then writes without a transaction, so a booking made in between
could make the count wrong. The API's lock prevents this among web requests, but not
between the web and a console running at the same time.

---

## 13. Booking lifecycle

### Files

- `src/Booking.java`: `createRequest`, `approveBooking`, `rejectBooking`, `cancelBooking`,
  `returnBooking`, `restoreReservedQuantity`.
- `api/BookingRoutes.java`.
- `frontend/src/pages/resources/BookingForm.jsx`, `pages/student/MyBookings.jsx`,
  `pages/owner/Requests.jsx`, `pages/owner/OwnerBookings.jsx`,
  `components/bookings/BookingCard.jsx`.

### In simple words

```text
                 approve (owner)         confirm return (owner)
   PENDING  ---------------------> APPROVED -----------------> RETURNED
      |
      |-- reject (owner) --------> REJECTED
      |-- cancel (student) ------> CANCELLED
```

| Step | Available stock | Student's active count |
|---|---|---|
| Request | decreases | no change |
| Approve | no change | +1 |
| Reject or cancel | restored | no change |
| Return | restored | −1 |

Rules: 1 to 7 days, no past start date, at most 3 approved bookings, one pending request
per student per resource.

### Code

Enum (`src/Booking.java`):

```java
    public enum Status {
        PENDING, APPROVED, REJECTED, CANCELLED, RETURNED
    }
```

Locking and reserving stock in `createRequest`:

```java
        String reserveSql = "UPDATE resources SET available_quantity = available_quantity - ? " +
                "WHERE resource_id = ? AND available_quantity >= ?";
```

```java
                if (psReserve.executeUpdate() != 1) {
                    throw new BookingException("Sorry, this resource is no longer available in the requested quantity.");
                }
```

The amount is calculated on the server from the database price:

```java
            double calculatedAmount = Math.round(dbPricePerDay * durationDays * requestedQuantity * 100.0) / 100.0;
```

Borrow limit in `approveBooking`:

```java
                    if (active >= limit) {
                        throw new BookingException("Student reached borrow limit (" + active + "/" + limit + ").");
                    }
```

Eligibility (`src/Resource.java`):

```java
        if (student == null || !student.isActive()) {
            return false;
        }
        return student.getActiveBookingsCount() < student.getBorrowLimit();
```

### Execution flow

**Request**

1. `BookingForm.review` checks the values and shows a confirmation.
2. `POST /api/bookings` → `BookingRoutes.create`.
3. `createRequest`: validate → eligibility → transaction → duplicate check → lock the
   resource → reduce stock → insert `PENDING` / `UNPAID` → commit.

**Approve**

1. Lock the booking.
2. Check the owner owns both the booking and the resource, and it is `PENDING`.
3. Lock the student and check the account and borrow limit.
4. Set `APPROVED`, increase the active count, commit.

**Return**

1. The student hands the item back to the owner offline. Students cannot mark it returned.
2. The owner checks the item and clicks **Bookings & returns → Confirm return**.
3. The API checks the user is an owner (students get 403) and that the booking is theirs.
4. Lock the owner's booking and check it is `APPROVED`.
5. Set `RETURNED`, restore stock, decrease the student's active count, commit.

### Viva questions

**Q. Two students want the last item. What happens?**
Creation runs in a transaction that locks rows, and the update succeeds only when
`available_quantity >= ?`. The second request changes no row and gets "no longer
available".

**Q. Why reserve stock while still pending?**
So the owner never approves more than exists. The downside: a forgotten request holds stock
because pending requests do not expire.

**Q. Why is the borrow limit checked at approval too?**
A student may have several pending requests. The limit counts approved bookings.

**Q. Why not trust the amount shown in the browser?**
It can be altered. The server uses the database price.

**Q. Who can mark an item returned?**
Only the owner of that resource, through the website. The student hands the item back offline;
once the owner confirms it, the booking becomes `RETURNED`. Hiding the button is not the
protection: the server refuses a student's request with 403.

**Q. Does availability consider dates?**
No. It is a simple count; a booking for next month reduces stock now. There are no late
fees; overdue items are only shown on screen (`DueNote`).

---

## 14. Payment processing

### Files

- `src/Booking.java`: `recordCashPayment`, `getTransactionsByStudent`,
  `getTransactionsByOwner`.
- `api/BookingRoutes.java`: `recordPayment`, `transactions`.
- `api/Views.java`: `transaction`.
- `frontend/src/pages/owner/OwnerBookings.jsx` (`PaymentModal`),
  `pages/shared/Transactions.jsx`.

### In simple words

- There is **no online payment**. Cash is handed over in person.
- The owner records it, which creates a `TXN-` row and marks the booking `PAID`.
- Only for an `APPROVED`, unpaid booking owned by that owner, with the exact amount.

### Code

Checks (`src/Booking.java`):

```java
            if (Math.abs(amount - expectedAmount) > 0.01) {
                throw new BookingException(String.format(
                        "Payment amount ₹%.2f does not match booking amount ₹%.2f.", amount, expectedAmount));
            }
```

Duplicate protection:

```java
            if (e.getErrorCode() == 1062) {
                throw new BookingException("Duplicate payment prevented for booking " + cleanBookingId + ".", e);
            }
```

The web side (`api/BookingRoutes.java`):

```java
        Owner owner = Auth.requireOwner(ctx);
        double amount = Input.of(ctx).amount("amount", "Amount", 500000);
        String transactionId = Booking.recordCashPayment(ctx.pathParam("id"), owner.getUserId(), amount);
```

### Execution flow

1. Owner opens **Bookings & returns → Record payment** and enters the cash received.
2. `paymentApi.record` → `POST /api/bookings/{id}/payment`.
3. `recordCashPayment`, in one transaction: check the recorder → lock the booking → check
   owner, status and not paid → check no existing transaction → check the amount → insert
   the transaction → set `PAID` → commit.
4. The API finds the new record and returns it.
5. Both owner and student see it under **Payments**.

The backend returns payment history as text lines. `Views.transaction` splits each line
into JSON fields with a regular expression (`TRANSACTION_LINE`).

### Viva questions

**Q. How is a double payment prevented?**
Three ways: the `PAID` status check, a check for an existing transaction, and a `UNIQUE`
constraint on `transactions.booking_id` (MySQL error 1062).

**Q. Why compare money with a tolerance of 0.01?**
`double` is not exact. `BigDecimal` would be the better type for money.

**Q. Why must the insert and the update be in one transaction?**
Otherwise a failure between them could leave a payment recorded but the booking unpaid.

**Q. Can payment be recorded after return?**
No. Only `APPROVED` bookings. This is a known gap: an unpaid item can be returned and then
never recorded. The owner sees a warning before confirming the return.

**Q. Is splitting text with a regular expression a good design?**
No, it is fragile: changing the text format would break it. Returning objects would be
better, but that means changing the backend.

---

## 15. Exception handling

### Files

- `src/InvalidUserException.java`, `InvalidResourceException.java`,
  `BookingException.java`.
- `api/ApiException.java`, `ApiServer.java` (`backendError`, `serverError`, `error`).
- `frontend/src/api/client.js` (`toApiError`), `ApiError.js`,
  `components/ui/states.jsx` (`ErrorState`), `components/ui/ToastProvider.jsx`,
  `components/three/HeroVisual.jsx` (`SceneBoundary`).

### In simple words

- The backend throws a custom exception with a readable message.
- The API turns it into an HTTP status and JSON.
- The frontend shows the message to the user.

### Code

Custom **checked** exception, keeping the cause (`src/BookingException.java`):

```java
public class BookingException extends Exception {
    public BookingException(String message) {
        super(message);
    }

    public BookingException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

**Unchecked** exception for the API (`api/ApiException.java`):

```java
public class ApiException extends RuntimeException {
```

Mapping to HTTP (`api/ApiServer.java`):

```java
        if (message.startsWith("An account already exists")) {
            error(ctx, 409, message);
        } else if (e.getCause() instanceof SQLException) {
            serverError(ctx, e); // do not show database details to the browser
        } else if (message.startsWith("Resource not found")) {
            error(ctx, 404, message);
        } else {
            error(ctx, 400, message);
        }
```

Rollback and cleanup (`src/Booking.java`):

```java
        } catch (BookingException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (!committed) {
                rollbackQuietly(conn);
            }
            closeConnection(conn);
        }
```

### Execution flow (wrong payment amount)

1. `recordCashPayment` throws `BookingException`.
2. It rolls back and closes the connection.
3. The API's handler sends status 400 with `{ "error": "Payment amount ... does not match ..." }`.
4. Axios rejects; the interceptor builds an `ApiError`.
5. `ConfirmModal` catches it and shows a red toast.

### Viva questions

**Q. Checked against unchecked exceptions?**
Checked (extends `Exception`) must be caught or declared. Unchecked (extends
`RuntimeException`) need not be.

**Q. `throw` against `throws`?**
`throw` raises an exception. `throws` declares that a method may raise one.

**Q. When does `finally` run?**
Whether or not an exception happens, so it is the place for cleanup.

**Q. Why wrap `SQLException` in `BookingException`?**
Callers deal with one meaningful type, and the original is kept as the cause.

**Q. Why hide database errors from the browser?**
They can reveal table or server details. The full error is logged on the server.

**Q. Any weak spot?**
`backendError` chooses the status by looking at the start of the message, so rewording a
message could change the status.

---

## 16. Last-minute revision

### One action from top to bottom (practise this)

| Step | File | Method |
|---|---|---|
| Click | `frontend/src/pages/owner/Requests.jsx` | `DECISIONS.approve` |
| Request | `frontend/src/api/index.js` | `bookingApi.approve` |
| Route | `api/ApiServer.java` | `/api/bookings/{id}/approve` |
| Handler | `api/BookingRoutes.java` | `approve` |
| Identity | `api/Auth.java` | `requireOwner` |
| Rules and SQL | `src/Booking.java` | `approveBooking` |
| Response | `api/Views.java` | `booking` |

### Answer these honestly if asked

| Topic | Truth |
|---|---|
| Passwords | Shifted by 5, not hashed |
| HTTPS | None; the API accepts connections from this computer only |
| Concurrency | One backend request at a time; no connection pool |
| Payments | Cash records only; no payment gateway |
| Deployment | Runs locally with the Vite development server; not hosted |
| Tests | No automated tests in the repository; checked with linting, builds and trial runs during development |
| `ConcurrencyDemo` | Not connected to the application |
| Admin | No Admin module; a few leftovers remain in the schema and code |
| `getRoleSummary`, `Booking.compareTo` | Defined, but no screen currently relies on them |
| Large amounts | From reading the code: a booking above ₹5,00,000 cannot be recorded as paid |
| Missing features | Password reset, images, notifications, ratings, rejection reason, late fees |

### If asked "what would you improve?"

1. Hash passwords with bcrypt or PBKDF2.
2. Add HTTPS and a `Secure` cookie, and limit login attempts.
3. Load database settings once and use a connection pool.
4. Make availability depend on dates and expire old pending requests.
5. Let owners record late fees.
6. Use `BigDecimal` for money and add automated tests.

### Tips

- Say which file and method you are talking about.
- If you do not know, say what you would check. Do not invent a feature.
- Do not present a limitation as a feature.
- Sample logins are in `README.md` and are for demonstration only.
