import io.javalin.http.Context;
import java.sql.SQLException;

/** Registration, login, logout and the signed-in user's own profile. */
public final class AuthRoutes {
    private AuthRoutes() {
    }

    public static void registerStudent(Context ctx) throws InvalidUserException {
        Input in = Input.of(ctx);
        Student student = Student.register(
                in.text("name", "Name", 100),
                in.text("email", "Email", 100),
                in.text("password", "Password", 100),
                in.text("phone", "Phone number", 20),
                in.text("rollNumber", "Roll number", 50),
                in.text("department", "Department", 100));
        ctx.status(201).json(Views.profile(student));
    }

    public static void registerOwner(Context ctx) throws InvalidUserException {
        Input in = Input.of(ctx);
        Owner owner = Owner.register(
                in.text("name", "Name", 100),
                in.text("email", "Email", 100),
                in.text("password", "Password", 100),
                in.text("phone", "Phone number", 20),
                in.text("department", "Department", 100));
        ctx.status(201).json(Views.profile(owner));
    }

    /** One login for every role. The admin is checked first because it has its own password hash. */
    public static void login(Context ctx) throws InvalidUserException, SQLException {
        Input in = Input.of(ctx);
        String email = in.text("email", "Email", 100);
        String password = in.text("password", "Password", 100);

        Admin admin = Admin.findByEmail(email);
        if (admin != null) {
            if (!admin.acceptsPassword(password)) {
                throw new ApiException(401, "Incorrect password."); // same wording as for students
            }
            Auth.signInAdmin(ctx, admin);
            ctx.json(Views.adminProfile(admin));
            return;
        }

        try {
            User user = User.login(email, password);
            Auth.signIn(ctx, user);
            ctx.json(Views.profile(user));
        } catch (InvalidUserException e) {
            if (e.getCause() instanceof SQLException) {
                throw e; // database problem, not a wrong password
            }
            throw new ApiException(401, e.getMessage());
        }
    }

    public static void logout(Context ctx) {
        Auth.signOut(ctx);
        ctx.status(204);
    }

    public static void me(Context ctx) throws SQLException {
        Admin admin = Auth.currentAdmin(ctx);
        ctx.json(admin != null ? Views.adminProfile(admin) : Views.profile(Auth.requireUser(ctx)));
    }

    /**
     * Updates any of name, email, phone, department and (students) roll number.
     * The backend saves each field separately, so everything is checked before
     * the first one is saved.
     */
    public static void updateMe(Context ctx) throws SQLException, InvalidUserException {
        User user = Auth.requireUser(ctx);
        Input in = Input.of(ctx);

        String name = in.has("name") ? in.text("name", "Name", 100) : null;
        String email = in.has("email") ? in.text("email", "Email", 100).toLowerCase() : null;
        String phone = in.has("phone") ? in.text("phone", "Phone number", 20) : null;
        String department = in.has("department") ? in.text("department", "Department", 100) : null;
        String rollNumber = in.has("rollNumber") ? in.text("rollNumber", "Roll number", 50) : null;

        if (rollNumber != null && !(user instanceof Student)) {
            throw new ApiException(400, "Only students have a roll number.");
        }
        if (phone != null && !User.isValidPhone(phone)) {
            throw new ApiException(400, "Invalid phone number. Must contain exactly 10 digits (numbers only).");
        }
        if (email != null && !User.isValidEmail(email)) {
            throw new ApiException(400, "Invalid email format (example: name@college.edu).");
        }
        boolean emailChanged = email != null && !email.equalsIgnoreCase(user.getEmail());
        if (emailChanged && User.emailExists(email)) {
            throw new ApiException(409, "An account already exists with email: " + email);
        }

        if (emailChanged) user.updateEmail(email);
        if (name != null) user.updateName(name);
        if (phone != null) user.updatePhone(phone);
        if (department != null) user.updateDepartment(department);
        if (rollNumber != null) ((Student) user).updateRollNumber(rollNumber);

        ctx.json(Views.profile(User.findById(user.getUserId())));
    }
}
