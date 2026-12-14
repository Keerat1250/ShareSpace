# ShareSpace Database Documentation

## Introduction

ShareSpace uses MySQL as its relational database to maintain application information.

## Main Database Entities

| Entity | Purpose |
|---|---|
| Users | Stores user account information and roles |
| Resources | Stores information about shared resources |
| Bookings | Maintains booking requests and their statuses |
| Transactions | Records relevant transaction information |
| Reports | Stores generated administrative reports |

## Database Operations

The application uses JDBC to communicate with MySQL.

Important JDBC components include:

- **Connection:** Establishes a connection with the database.
- **PreparedStatement:** Executes parameterized SQL statements.
- **ResultSet:** Reads records returned by SELECT queries.
- **executeQuery():** Executes SELECT statements.
- **executeUpdate():** Executes INSERT, UPDATE and DELETE statements.

## Data Integrity

Database transactions help maintain consistency during operations involving multiple database changes.

The application uses commit and rollback operations to manage transactional changes.

## Security Considerations

- Use parameterized SQL queries.
- Avoid exposing database credentials.
- Validate user inputs.
- Restrict database operations according to user roles.
