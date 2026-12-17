Improve ShareSpace project documentation
## Project Architecture

ShareSpace is a resource-sharing platform designed to connect students and resource owners through a centralized booking system.

### Main Components

- **Frontend:** Provides the user interface for interacting with the platform.
- **Java Backend:** Handles application logic, user management, resource management and booking operations.
- **API Layer:** Exposes endpoints for communication between the frontend and backend.
- **MySQL Database:** Stores users, resources, bookings and related application data.

### Application Workflow

1. Users register and log in to the platform.
2. Students browse and search for available resources.
3. Students submit booking requests.
4. Resource owners review and manage booking requests.
5. The system updates booking records and resource availability.

### Technology Stack

- Java
- MySQL
- JDBC
- JavaScript
- React (if used by the current frontend)
- Maven
# ShareSpace

A college resource sharing system. Students request equipment such as laptops, cameras
and projectors; resource owners approve the requests and record cash payments.

It has two interfaces over the same Java backend and MySQL database:

- a **console application** (Core Java, OOP, JDBC)
- a **web application** (React frontend, Javalin REST API)

There are two roles, **Student** and **Owner**. There is no administrator module.

## How it fits together

```
React (browser)  --HTTP/JSON-->  Javalin API (api/)  --Java calls-->  Backend (src/)  --JDBC-->  MySQL
                                                     Console menus (src/Main.java) --^
```

The browser never talks to MySQL. The API contains no SQL: it checks the request, then
calls the same backend methods the console menus use.

## What each role can do

| Student | Owner |
|---|---|
| Register, log in, edit profile | Register, log in, edit profile |
| Browse, search, filter and sort resources | Add resources; edit description, location, fee and stock |
| Check eligibility and request a booking | Delete a resource that has never been booked |
| Cancel a pending request | Approve or reject requests |
| Hand the item back to the owner offline | See booking history and expected returns; confirm returns |
| View payment history | Record cash payments and view them |

### Business rules

- A booking lasts 1 to 7 days and cannot start in the past.
- A student can hold 3 approved bookings at a time.
- A pending request already reserves stock. Rejecting or cancelling releases it.
- Only one pending request per student per resource.
- Cash can be recorded only for an approved booking, and the amount must match exactly.
  Once an item is returned, its payment can no longer be recorded.
- Students cannot mark an item returned. The student hands it back to the owner offline,
  then the owner confirms the return on the website and the booking becomes `RETURNED`.
- A resource with any booking history cannot be deleted.

## Requirements

- JDK 17 or newer (developed on JDK 26)
- MySQL 8
- For the web application: Apache Maven 3.9 and Node.js 22.12 or newer

## Database setup

> **Warning:** `sql/schema.sql` **drops and recreates all tables**. Run it only for a first
> setup. Running it on a database you are using erases its data.

1. From the project folder, open the MySQL command line (`mysql -u root -p`) and run
   `SOURCE sql/schema.sql;`
2. Copy `database.properties.example` to `database.properties` and fill it in:

   ```properties
   db.url=jdbc:mysql://localhost:3306/share_space
   db.user=your_mysql_user
   db.password=your_mysql_password
   db.driver=com.mysql.cj.jdbc.Driver
   ```

A database created before resource photos were added needs `sql/add_resource_image.sql` once.
It only adds a column, so existing data is kept. Uploaded photos are saved in
`uploads/resources`, which git ignores.

`database.properties` is ignored by git. Run the programs from the project folder so the
file is found.

A fresh database includes these sample accounts:

> **DEMO ONLY:** These accounts and passwords are public sample credentials created for local evaluation. Never reuse them for personal or production accounts.

| Role | Email | Password |
|---|---|---|
| Student | `rahul@college.edu`, `sneha@college.edu`, `aarav@college.edu` | `Student@123` |
| Owner | `priya@college.edu`, `amit@college.edu` | `Owner@123` |

## Run the web application

Start the API in one terminal, from the project folder:

```powershell
mvn compile exec:java
```

Start the frontend in a second terminal (the install is needed only once):

```powershell
npm --prefix frontend install
```

```powershell
npm --prefix frontend run dev
```

Open <http://localhost:5173>. The API listens on `127.0.0.1:7070`, and Vite forwards
`/api` requests to it.

## Run the console application

Maven and Node are not needed.

```powershell
javac -encoding UTF-8 -cp "lib/*" -d out src/*.java
```

```powershell
java -cp "out;lib/*" Main
```

On macOS or Linux use `out:lib/*` in the second command.

## Project layout

```
src/        Backend and console application
  Main.java                   Console menus
  User.java                   Abstract base class: login, profile
  Student.java, Owner.java    The two roles and their registration
  Resource.java               Resources: search, sort, add, update, delete
  Booking.java                Bookings, approvals, returns, cash payments
  Eligible.java               Interface: may this student borrow?
  DBConnection.java           Reads database.properties, opens JDBC connections
  *Exception.java             Custom checked exceptions
  ConcurrencyDemo.java        Standalone threading examples (not used by the menus)
api/        Web API
  ApiServer.java              Server setup, routes, error handling
  AuthRoutes.java             Register, login, logout, profile
  ResourceRoutes.java         Catalogue and owner resource management
  BookingRoutes.java          Bookings, approvals, returns, payments
  Auth.java                   Sessions and role checks
  Input.java                  Request validation
  Views.java                  The JSON sent to the browser
frontend/   React application (Vite, Tailwind CSS, Motion, Three.js)
sql/        Database schema and sample data
lib/        MySQL JDBC driver for the console application
pom.xml     Maven build for the API
```

All Java classes are in the default package. The API classes are too, because Java does
not allow a class in a named package to use classes from the default package.

## Java concepts and where to find them

| Concept | Where |
|---|---|
| Abstraction | `abstract class User` with `displayProfile()` and `getRoleSummary()` |
| Inheritance and overriding | `Student` and `Owner` extend `User` |
| Interface | `Resource implements Eligible` |
| Encapsulation | Non-public fields read through getters |
| Overloading | `Booking.createRequest(...)` and the `Booking` constructors |
| `Comparable` / `Comparator` | `Resource.compareTo`, `Resource.sortByPrice`, `sortByAvailability` |
| Collections | `ArrayList`, `HashSet` and `Iterator` in `Resource.getActiveCategories` |
| Enums | `User.Role`, `Resource.Category`, `Booking.Status`, `Booking.PaymentStatus` |
| Exceptions | `InvalidUserException`, `InvalidResourceException`, `BookingException`, with causes kept |
| JDBC | `PreparedStatement` and try-with-resources throughout |
| Transactions and locking | `commit`, `rollback` and `SELECT ... FOR UPDATE` in `Booking` |
| Database integrity | Foreign keys, check constraints and two triggers in `schema.sql` |
| Multithreading | `ConcurrencyDemo`: `synchronized`, `wait`/`notifyAll`, `ExecutorService` |

`ConcurrencyDemo` is not called by the console menus or the API.

## API reference

All paths start with `/api`. Changes are sent as JSON. Errors look like
`{ "error": "message" }`.

| Method and path | Who | Purpose |
|---|---|---|
| `POST /auth/register/student`, `/auth/register/owner` | anyone | Create an account |
| `POST /auth/login`, `/auth/logout` | anyone | Start or end a session |
| `GET /me`, `PATCH /me` | logged in | Read or update own profile |
| `GET /resources`, `/resources/{id}` | anyone | Catalogue (`search`, `category`, `availableOnly`, `sort`) |
| `GET /resources/{id}/eligibility` | student | May I borrow this? |
| `GET /owner/resources` | owner | Own resources |
| `POST /resources` | owner | Add a resource |
| `PATCH /resources/{id}`, `/resources/{id}/quantity` | that owner | Edit details or stock |
| `DELETE /resources/{id}` | that owner | Delete |
| `POST /bookings`, `GET /bookings/mine` | student | Request, list own |
| `GET /bookings/{id}` | its student or owner | One booking |
| `POST /bookings/{id}/cancel` | that student | Cancel |
| `POST /bookings/{id}/approve`, `/reject`, `/payment` | that owner | Decide or record cash |
| `POST /bookings/{id}/confirm-return`, `/return` | that owner | Confirm the item is back (students get 403) |
| `GET /owner/bookings`, `/owner/requests` | owner | History, pending requests |
| `GET /transactions` | logged in | Own payment history |

## Security

- Login uses a server session with an HTTP-only, `SameSite=Strict` cookie.
- The user ID always comes from the session, never from the request.
- Role and ownership are checked on the server.
- SQL uses parameters, which prevents SQL injection from user input.
- Passwords are never sent to the browser.

## Known limitations

This is a college project meant to run on one computer.

- **Passwords are not securely stored.** Each character is shifted by 5, which is easily
  reversed. A real system would use a slow hash such as bcrypt or PBKDF2.
- **No HTTPS.** The API accepts connections from the same computer only.
- **One request at a time.** `DBConnection` is not thread-safe and opens a new connection
  per call, so the API queues backend work. There is no connection pool.
- Login messages reveal whether an email is registered.
- Stock updates in `Resource.updateQuantity` are not in a transaction.
- Availability is a simple count: it does not consider booking dates, and pending requests
  do not expire.
- Not supported: password change or reset, renaming a resource, changing a resource's photo,
  notifications, ratings, rejection reasons and late fees.
