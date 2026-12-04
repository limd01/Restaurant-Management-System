/**
 * Starts the program by connecting the controller to the view. It holds no
 * logic.
 */
public class Main
{
    public static void main(String[] args)
    {
        HostController controller = new HostController("line_and_dine.csv");
        ConsoleView view = new ConsoleView(controller);
        view.run();
    }
}
