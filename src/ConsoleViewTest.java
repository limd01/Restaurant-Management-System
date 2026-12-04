import static org.junit.Assert.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.Test;

/**
 * Drives the view with scripted keystrokes. Proves bad input never crashes the
 * screen.
 */
public class ConsoleViewTest
{

    private String run(String keystrokes)
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ConsoleView view = new ConsoleView(
            new HostController(),
            new ByteArrayInputStream(keystrokes.getBytes()),
            new PrintStream(bytes));
        view.run();
        return bytes.toString();
    }


    @Test
    public void testSeatOrderAndCheckOutFlow()
    {
        String screen = run(
            "1\nSmith\n2\n\n" + "3\n" + "4\n1\nBurger\n" + "5\n1\n" + "6\n1\n"
                + "9\n");
        assertTrue(screen.contains("Smith seated at table 1."));
        assertTrue(screen.contains("Burger - $12.50 (15 min)"));
        assertTrue(screen.contains("Added Burger to table 1."));
        assertTrue(screen.contains("food should arrive in about 15 minutes."));
        assertTrue(screen.contains("Table 1 checked out. Bill: $12.50"));
        assertTrue(screen.contains("Goodbye!"));
    }


    @Test
    public void testWaitlistVipAndCancelFlow()
    {
        StringBuilder keys = new StringBuilder("7\n1234\n");
        for (int i = 1; i <= 10; i++)
        {
            int size = i > 8 ? 6 : (i > 4 ? 4 : 2);
            keys.append("1\nT").append(i).append("\n").append(size)
                .append("\n\n");
        }
        keys.append("1\nVic\n6\n1234\n");
        keys.append("2\n");
        keys.append("8\nVic\n");
        keys.append("9\n");
        String screen = run(keys.toString());
        assertTrue(screen.contains("Member 1234 registered as VIP."));
        assertTrue(
            screen.contains(
                "Vic (VIP) added to the waitlist. Estimated wait: about"));
        assertTrue(screen.contains("Next up: Vic (party of 6, VIP)"));
        assertTrue(screen.contains("Removed Vic from the waitlist."));
    }


    @Test
    public void testBadInputIsReportedAndTheProgramKeepsRunning()
    {
        String screen = run(
            "x\n" + "1\n\nabc\n\n"            // blank name, size not a number
                + "1\nSmith\n9\n\n"          // party too big
                + "1\nSm,ith\n2\n\n"         // special character
                + "1\nSmith\n2\n12\n"        // bad member id
                + "4\n99\nBurger\n"          // order at unknown table
                + "4\n1\nBurger\n"           // order at empty table
                + "5\nabc\n"                 // food estimate, table not a
                                             // number
                + "6\n1\n"                   // check out empty table
                + "8\nGhost\n"               // cancel on empty waitlist
                + "7\nabc\n"                 // bad member id
                + "9\n");
        assertTrue(screen.contains("Please enter a number from 1 to 9."));
        assertTrue(screen.contains("Party size must be a number."));
        assertTrue(screen.contains("Invalid party size."));
        assertTrue(screen.contains("Invalid name."));
        assertTrue(screen.contains("Member ID must be exactly 4 digits."));
        assertTrue(screen.contains("Table 99 does not exist."));
        assertTrue(screen.contains("Table 1 is empty, so it cannot order."));
        assertTrue(screen.contains("Table number must be a number."));
        assertTrue(screen.contains("Table 1 is already empty."));
        assertTrue(screen.contains("Waitlist is empty."));
        assertTrue(screen.contains("Goodbye!"));
        assertFalse(screen.contains("Exception"));
    }


    @Test
    public void testBlankLinesAtTheMenuAreSkipped()
    {
        String screen = run("\n\n2\n\n9\n");
        assertTrue(screen.contains("Waitlist: 0 parties waiting"));
        assertTrue(screen.contains("Goodbye!"));
    }


    @Test
    public void testInputEndingWithoutQuitStillExitsCleanly()
    {
        String screen = run("2\n");
        assertTrue(screen.contains("Goodbye!"));
        String midPrompt = run("1\nSmith");
        assertTrue(midPrompt.contains("Goodbye!"));
        String empty = run("");
        assertTrue(empty.contains("Goodbye!"));
    }
}
