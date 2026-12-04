import java.io.InputStream;
import java.io.PrintStream;
import java.util.Scanner;

/**
 * The console screen. It only talks to HostController and only handles text, so
 * it never needs to know what a Table, Reservation or WaitQueue is. The model
 * never calls it: after every command the view asks for what it needs.
 */
public class ConsoleView
{
    private final HostController controller;
    private final Scanner in;
    private final PrintStream out;
    private boolean inputClosed;

    public ConsoleView(HostController controller)
    {
        this(controller, System.in, System.out);
    }


    /** Lets a test feed scripted input and capture the output. */
    public ConsoleView(
        HostController controller,
        InputStream input,
        PrintStream output)
    {
        this.controller = controller;
        this.in = new Scanner(input);
        this.out = output;
        this.inputClosed = false;
    }


    /** Loads saved data, handles commands until the host quits, then saves. */
    public void run()
    {
        showMessage(controller.loadData());
        boolean running = true;
        while (running)
        {
            showMenu();
            String choice = readChoice();

            if (choice.equals("1"))
            {
                String name = prompt("Party name: ");
                String size = prompt("Party size: ");
                String memberId =
                    prompt("Member ID (4 digits, or press Enter to skip): ");
                showMessage(controller.addParty(name, size, memberId));
            }
            else if (choice.equals("2"))
            {
                showMessage(controller.getStatus());
            }
            else if (choice.equals("3"))
            {
                showMessage(controller.getMenuText());
            }
            else if (choice.equals("4"))
            {
                String table = prompt("Table number: ");
                String dish = prompt("Dish name: ");
                showMessage(controller.placeOrder(table, dish));
            }
            else if (choice.equals("5"))
            {
                showMessage(
                    controller.getFoodWaitEstimate(prompt("Table number: ")));
            }
            else if (choice.equals("6"))
            {
                showMessage(controller.checkOut(prompt("Table number: ")));
            }
            else if (choice.equals("7"))
            {
                showMessage(
                    controller
                        .registerMember(prompt("New 4-digit Member ID: ")));
            }
            else if (choice.equals("8"))
            {
                showMessage(
                    controller.cancelParty(prompt("Party name to cancel: ")));
            }
            else if (choice.equals("9"))
            {
                running = false;
                showMessage(controller.saveData());
                showMessage("Goodbye!");
            }
            else
            {
                showMessage("Please enter a number from 1 to 9.");
            }
        }
    }


    /** Prints the main menu options. */
    private void showMenu()
    {
        out.println("=== Line and Dine ===");
        out.println("1. Add party");
        out.println("2. Show status");
        out.println("3. View menu");
        out.println("4. Place order");
        out.println("5. Food wait estimate");
        out.println("6. Check out table");
        out.println("7. Register VIP member");
        out.println("8. Cancel waiting party");
        out.println("9. Quit");
        out.print("Choose: ");
    }


    /**
     * Reads the menu selection, skipping blank lines. If the input ends,
     * behaves like Quit.
     */
    private String readChoice()
    {
        String line = readLine().trim();
        while (line.isEmpty() && !inputClosed)
        {
            line = readLine().trim();
        }
        return inputClosed ? "9" : line;
    }


    private String prompt(String text)
    {
        out.print(text);
        return readLine();
    }


    private String readLine()
    {
        if (!in.hasNextLine())
        {
            inputClosed = true;
            return "";
        }
        return in.nextLine();
    }


    private void showMessage(String message)
    {
        out.println(message);
        out.println();
    }
}
