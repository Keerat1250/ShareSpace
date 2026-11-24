import main.util.PasswordUtil;

public class ComputeHashes {
    public static void main(String[] args) {
        System.out.println("Admin@123: " + PasswordUtil.hashPassword("Admin@123"));
        System.out.println("Priya@123: " + PasswordUtil.hashPassword("Priya@123"));
        System.out.println("Amit@123:  " + PasswordUtil.hashPassword("Amit@123"));
        System.out.println("Rahul@123: " + PasswordUtil.hashPassword("Rahul@123"));
        System.out.println("Sneha@123: " + PasswordUtil.hashPassword("Sneha@123"));
    }
}
