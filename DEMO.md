# ShareSpace demo script

About 10 minutes: web app, then console app on the same data, then code.

## Before the evaluation

- [ ] MySQL is running (Windows service `MySQL80`).
- [ ] Back up the database. Do **not** run `sql/schema.sql`.
- [ ] You know the password of one student and one owner account, or plan to register
      them during the demo.
- [ ] Open two browser windows: a normal one for the **owner** and a private/incognito one
      for the **student**. Two tabs of the same window share one login.
- [ ] Run through the whole script once on the computer you will present from.

Start the API (terminal 1, project folder):

```powershell
& "$HOME\tools\apache-maven-3.9.16\bin\mvn.cmd" compile exec:java
```

On a computer with Maven on the PATH, use `mvn compile exec:java`. The first run needs
internet access to download libraries, so do it before the day.

Start the frontend (terminal 2, project folder):

```powershell
npm --prefix frontend run dev
```

Open <http://localhost:5173>. Check that **Browse** shows resources.

## 1. Introduction (1 min)

On the landing page: "Colleges own equipment that sits idle. ShareSpace lets students
request it and owners lend it. It started as a Java console application; we added a web
interface without changing the Java backend."

## 2. Catalogue (1 min)

Open **Browse**. Search by a word, filter by category, sort by price, tick
**Available only**. Open one resource and point out stock, fee, location and owner.

## 3. Owner lists an item (1 min)

Owner window: register or log in, **My resources → Add resource**. Use quantity 2 and a
daily fee of 50.

## 4. Student requests it (2 min)

Student window: register or log in, find the new item, choose quantity 1 for 2 days.
Point out the calculated amount (₹100), then send the request.

Show that available stock went from 2 to 1: a pending request reserves stock.

Optional: send the same request again to show the backend refusing a duplicate.

## 5. Owner approves and takes payment (2 min)

- **Requests → Approve.**
- **Bookings & returns → Record payment.** First enter `50`: the backend rejects it
  because the amount does not match. Open **Record payment** again and enter `100`.
- Open **Payments** and show the transaction.

## 6. Student hands it back, owner confirms (1 min)

The student gives the item back to the owner in person, offline. Show that **My bookings**
in the student window has no return button: students cannot mark an item returned.

Owner window: **Bookings & returns → Confirm return**, only after checking the item is back.
The booking changes to `RETURNED`. Show the stock back at 2, then refresh the student window
to show the returned booking and the payment in the student's history.

Say this plainly if asked: record the cash **before** the return, because the backend
only accepts payment for approved bookings.

## 7. Same data in the console app (1 min)

In a third terminal:

```powershell
javac -encoding UTF-8 -cp "lib/*" -d out src/*.java
```

```powershell
java -cp "out;lib/*" Main
```

Choose **Login**, sign in as the student and open **View My Bookings** and
**View My Transaction History**. The booking made in the browser is there.

## 8. Code walkthrough (2 min)

Follow one action, approving a booking, from top to bottom:

1. `frontend/src/api/index.js` — `bookingApi.approve` sends the request.
2. `api/ApiServer.java` — the route.
3. `api/BookingRoutes.java` — `approve`: takes the owner from the session.
4. `src/Booking.java` — `approveBooking`: locks rows, checks ownership, status and borrow
   limit, updates two tables, then commits or rolls back.

Then show `User`, `Student`, `Owner` (abstraction, inheritance) and `Resource`
(interface, `Comparable`, `Comparator`).

## Likely questions

**Does React connect to the database?**
No. React calls the REST API; only the Java backend uses JDBC.

**Why Javalin?**
It is a small Java web library. Our routes are plain Java methods that call the classes
we already had, with no framework to restructure the project around.

**How do you stop two people booking the last item?**
`createRequest` runs in a transaction. It locks the resource row with
`SELECT ... FOR UPDATE`, and the update only succeeds if enough stock remains.

**How is a login remembered?**
The server keeps a session holding the user ID. The browser has only an HTTP-only
cookie, and the account is re-read from the database on every request.

**Can one owner change another owner's resource?**
No. The API compares the resource's owner with the logged-in user before updating or
deleting, as the console menu does.

**How do you prevent SQL injection?**
`PreparedStatement` parameters for everything the user types.

**Are passwords secure?**
No, and we know it. Characters are shifted by 5. We would replace this with bcrypt or
PBKDF2; we kept the original backend unchanged for this version.

**Can many users use it at once?**
They can connect, but backend work runs one request at a time because `DBConnection`
reloads shared static settings on each call. Fixing it means loading settings once and
adding a connection pool.

**Where is multithreading?**
In `ConcurrencyDemo.java`: synchronized slot reservation, producer–consumer with
`wait`/`notifyAll`, and an `ExecutorService` task. It is a standalone demonstration and
is not connected to the menus or the API, so do not present it as part of the booking
flow.

**What would you add next?**
Secure password hashing, date-aware availability, late fees and
notifications.

## If something goes wrong

| Symptom | Fix |
|---|---|
| "Cannot reach the ShareSpace server" | Start the API, or wait for it to finish starting |
| API logs "MySQL connection failed" | Start MySQL and check `database.properties` |
| "Address already in use" on port 7070 | An old API is still running: end that `java.exe` in Task Manager |
| Suddenly back on the login page | The session ended (30 minutes idle or API restart). Log in again |
| Both windows show the same user | Use a private window for the second account |
