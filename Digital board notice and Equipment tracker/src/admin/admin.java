package src.admin;
import java.util.Scanner;

public class admin{

    public void admin(){
        System.out.println("Welcome Admin");
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter option: ");
        int option = sc.nextInt();
        switch(option){
            case 1:
                requestApproval();

                break;
            case 2:
                System.out.println("Add student");
                break;
            default:
                System.out.println("Invalid option");
        }
    }


    public void requestApproval(){
        System.out.println("Request approval");
    }
}

