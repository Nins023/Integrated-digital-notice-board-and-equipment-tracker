
package src.Main.java;

import src.admin.admin;
import java.util.Scanner;

public class main {

    public static void main(String[] args) {
        try {
            DatabaseInitializer.initialize();

        } catch (RuntimeException e) {

            System.out.println(
                "Application startup cancelled."
            );

            return;
        }

        System.out.println();
        System.out.println(
            "Welcome to Digital Notice Board and Equipment Tracker"
        );

        Scanner sc = new Scanner(System.in);

        System.out.println("1. Admin");
        System.out.println("2. Student");
        System.out.println("3. Faculty/Staff");
        System.out.println("4. Exit");

        System.out.print("Enter option: ");

        int option = sc.nextInt();

        switch (option) {

            case 1:
                admin adminAccount = new admin();
                adminAccount.admin();
                break;

            case 2:
                System.out.println("Student");
                break;

            case 3:
                System.out.println("Faculty/Staff");
                break;

            case 4:
                System.out.println("Exiting...");
                break;

            default:
                System.out.println("Invalid option");
        }

        sc.close();
    }
}
