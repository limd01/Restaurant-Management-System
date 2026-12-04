import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import student.TestCase;

public class HostControllerTest
    extends TestCase
{

    private HostController controller;

    public void setUp()
    {
        controller = new HostController();
    }


    /** Fills all 10 tables: four 2-tops, four 4-tops, two 6-tops. */
    private void fillAllTables()
    {
        for (int i = 1; i <= 10; i++)
        {
            int size = 2;
            if (i > 8)
            {
                size = 6;
            }
            else if (i > 4)
            {
                size = 4;
            }
            controller.addParty("T" + i, String.valueOf(size), "");
        }
    }

    // ---- adding parties ----


    public void testAddPartySeatsImmediately()
    {
        assertEquals(
            "Smith seated at table 1.",
            controller.addParty("Smith", "2", ""));
        assertEquals(
            "Jones seated at table 2.",
            controller.addParty("Jones", "2"));
    }


    public void testSizeNotANumber()
    {
        assertEquals(
            "Party size must be a number.",
            controller.addParty("Smith", "abc", ""));
        assertEquals(
            "Party size must be a number.",
            controller.addParty("Smith", "", ""));
        assertEquals(
            "Party size must be a number.",
            controller.addParty("Smith", "abc"));
    }


    public void testSizeOutOfRange()
    {
        assertEquals(
            "Invalid party size.",
            controller.addParty("Smith", "0", ""));
        assertEquals(
            "Invalid party size.",
            controller.addParty("Smith", "7", ""));
        assertEquals(
            "Invalid party size.",
            controller.addParty("Smith", "-2", ""));
    }


    public void testBadNames()
    {
        assertEquals("Invalid name.", controller.addParty("", "2", ""));
        assertEquals(
            "Invalid name.",
            controller.addParty("Smith, John", "2", ""));
        assertEquals(
            "Invalid name.",
            controller.addParty("This name is definitely too long", "2", ""));
    }


    public void testDuplicateName()
    {
        controller.addParty("Smith", "2", "");
        String message = controller.addParty("smith", "2", "");
        assertTrue(message.contains("already"));
    }


    public void testFullWaitlistTurnsPartyAway()
    {
        fillAllTables();
        for (int i = 1; i <= 15; i++)
        {
            assertTrue(
                controller.addParty("W" + i, "6", "")
                    .startsWith("W" + i + " added to the waitlist."));
        }
        assertEquals(
            "The waitlist is full. Party turned away.",
            controller.addParty("W16", "6", ""));
    }


    public void testWaitlistedPartyIsToldTheEstimate()
    {
        fillAllTables();
        String message = controller.addParty("Wendy", "6", "");
        assertTrue(message.startsWith("Wendy added to the waitlist."));
        assertTrue(message.contains("Estimated wait: about"));
        assertTrue(message.endsWith("minutes."));
    }

    // ---- VIP members ----


    public void testRegisterMemberNormal()
    {
        assertEquals(
            "Member 1234 registered as VIP.",
            controller.registerMember("1234"));
        assertEquals(
            "Member 5678 registered as VIP.",
            controller.registerMember(" 5678 "));
        // Registering twice does not crash
        assertEquals(
            "Member 1234 registered as VIP.",
            controller.registerMember("1234"));
    }


    public void testRegisterMemberBadInput()
    {
        String expected = "Member ID must be exactly 4 digits.";
        assertEquals(expected, controller.registerMember("abc"));
        assertEquals(expected, controller.registerMember("123"));
        assertEquals(expected, controller.registerMember("12345"));
        assertEquals(expected, controller.registerMember(""));
        assertEquals(expected, controller.registerMember(null));
    }


    public void testRegisteredMemberIsSeatedAsVip()
    {
        controller.registerMember("1234");
        assertEquals(
            "Vic (VIP) seated at table 1.",
            controller.addParty("Vic", "2", "1234"));
    }


    public void testUnregisteredMemberIdIsTreatedAsRegularParty()
    {
        // A well-formed but unknown ID cannot claim VIP status
        assertEquals(
            "Smith seated at table 1.",
            controller.addParty("Smith", "2", "9999"));
    }


    public void testBlankOrNullMemberIdIsAllowed()
    {
        assertEquals(
            "Smith seated at table 1.",
            controller.addParty("Smith", "2", ""));
        assertEquals(
            "Jones seated at table 2.",
            controller.addParty("Jones", "2", "   "));
        assertEquals(
            "Lee seated at table 3.",
            controller.addParty("Lee", "2", null));
    }


    public void testBadMemberIdRejectsPartyWithoutSeating()
    {
        String expected = "Member ID must be exactly 4 digits.";
        assertEquals(expected, controller.addParty("Smith", "2", "12"));
        assertEquals(expected, controller.addParty("Smith", "2", "abcd"));
        assertEquals(expected, controller.addParty("Smith", "2", "12345"));
        assertFalse(controller.getStatus().contains("Smith"));
    }


    public void testVipMemberJumpsAheadOfRegularPartyInLine()
    {
        fillAllTables();
        assertTrue(
            controller.addParty("Reg", "6", "")
                .startsWith("Reg added to the waitlist."));
        controller.registerMember("1234");
        assertTrue(
            controller.addParty("Vic", "6", "1234")
                .startsWith("Vic (VIP) added to the waitlist."));

        String status = controller.getStatus();
        assertTrue(status.contains("Waitlist: 2 parties waiting"));
        assertTrue(status.contains("Next up: Vic (party of 6, VIP)"));
    }

    // ---- cancelling ----


    public void testCancelPartyNormal()
    {
        fillAllTables();
        controller.addParty("W1", "6", "");
        controller.addParty("W2", "6", "");

        assertEquals(
            "Removed W1 from the waitlist.",
            controller.cancelParty("W1"));
        String status = controller.getStatus();
        assertTrue(status.contains("Waitlist: 1 parties waiting"));
        assertTrue(status.contains("Next up: W2"));

        // Names are trimmed
        assertEquals(
            "Removed W2 from the waitlist.",
            controller.cancelParty(" W2 "));
        assertTrue(
            controller.getStatus().contains("Waitlist: 0 parties waiting"));
    }


    public void testCancelPartyBadInput()
    {
        // Empty waitlist
        assertEquals("Waitlist is empty.", controller.cancelParty("Anyone"));

        fillAllTables();
        controller.addParty("W1", "6", "");

        // Name not waiting
        assertEquals(
            "No reservation found under the name: Ghost",
            controller.cancelParty("Ghost"));
        // A seated party is not on the waitlist
        assertTrue(controller.cancelParty("T1").contains("T1"));
        // Blank name
        assertEquals(
            "Reservation name cannot be empty.",
            controller.cancelParty("   "));

        // The waiting party was never removed
        assertTrue(controller.getStatus().contains("Next up: W1"));
    }

    // ---- menu and ordering ----


    public void testMenuListsDishesWithPriceAndPrepTime()
    {
        String menu = controller.getMenuText();
        assertTrue(menu.startsWith("Menu:"));
        assertTrue(menu.contains("Burger - $12.50 (15 min)"));
        assertTrue(menu.contains("Cheesecake"));
    }


    public void testPlaceOrderNormal()
    {
        controller.addParty("Smith", "2", "");
        assertEquals(
            "Added Burger to table 1.",
            controller.placeOrder("1", "burger"));
        assertEquals(
            "Added Soda to table 1.",
            controller.placeOrder(" 1 ", " SODA "));
        assertEquals(
            "Table 1 checked out. Bill: $16.00\n  Burger  $12.50\n  Soda  $3.50\n"
                + "  Split 2 ways: $8.00 each",
            controller.checkOut("1"));
    }


    public void testPlaceOrderBadInput()
    {
        assertEquals(
            "Table number must be a number.",
            controller.placeOrder("x", "Burger"));
        assertEquals(
            "Table number must be a number.",
            controller.placeOrder("", "Burger"));
        assertEquals(
            "Table 99 does not exist.",
            controller.placeOrder("99", "Burger"));
        // Table 1 exists but nobody is sitting there
        assertEquals(
            "Table 1 is empty, so it cannot order.",
            controller.placeOrder("1", "Burger"));

        controller.addParty("Smith", "2", "");
        assertEquals(
            "No menu item named 'Sushi'.",
            controller.placeOrder("1", "Sushi"));
        assertEquals(
            "No menu item named ''.",
            controller.placeOrder("1", "   "));
        assertEquals(
            "No menu item named ''.",
            controller.placeOrder("1", null));
        // Nothing was added by the bad orders
        assertEquals(
            "Table 1 checked out. Bill: $0.00",
            controller.checkOut("1"));
    }


    public void testFoodWaitEstimate()
    {
        controller.addParty("Smith", "2", "");
        controller.placeOrder("1", "Burger");
        controller.placeOrder("1", "Soda");
        assertEquals(
            "Table 1 food should arrive in about 15 minutes.",
            controller.getFoodWaitEstimate("1"));
    }


    public void testFoodWaitEstimateBadInput()
    {
        assertEquals(
            "Table number must be a number.",
            controller.getFoodWaitEstimate("x"));
        assertEquals(
            "Table 99 does not exist.",
            controller.getFoodWaitEstimate("99"));
        assertEquals("Table 1 is empty.", controller.getFoodWaitEstimate("1"));
        controller.addParty("Smith", "2", "");
        assertEquals(
            "Table 1 has not ordered yet.",
            controller.getFoodWaitEstimate("1"));
    }

    // ---- checkout and status ----


    public void testCheckOutNormalAndBadInput()
    {
        controller.addParty("Smith", "2", "");
        assertEquals(
            "Table 1 checked out. Bill: $0.00",
            controller.checkOut("1"));
        assertEquals("Table 1 is already empty.", controller.checkOut("1"));
        assertEquals("Table 99 does not exist.", controller.checkOut("99"));
        assertEquals(
            "Table number must be a number.",
            controller.checkOut("x"));
        assertEquals("Table number must be a number.", controller.checkOut(""));
    }


    public void testCheckOutSeatsNextWaitingParty()
    {
        fillAllTables();
        controller.addParty("W1", "6", "");
        assertTrue(
            controller.getStatus().contains("Waitlist: 1 parties waiting"));

        assertEquals(
            "Table 9 checked out. Bill: $0.00\nNext seated: W1 at table 9.",
            controller.checkOut("9"));
        String status = controller.getStatus();
        assertTrue(status.contains("Waitlist: 0 parties waiting"));
        assertTrue(status.contains("Table 9 (seats 6): W1"));
    }


    public void testSmallPartyIsSeatedWhenOnlyASmallTableFrees()
    {
        fillAllTables();
        controller.addParty("Big", "6", "");
        controller.addParty("Small", "2", "");

        assertEquals(
            "Table 1 checked out. Bill: $0.00\nNext seated: Small at table 1.",
            controller.checkOut("1"));
        assertTrue(controller.getStatus().contains("Next up: Big"));
    }


    public void testStatusShowsTablesAndWaitlist()
    {
        controller.addParty("Smith", "2", "");
        String status = controller.getStatus();
        assertTrue(status.contains("Smith"));
        assertTrue(status.contains("Table 2 (seats 2): Available"));
        assertTrue(status.contains("Waitlist: 0 parties waiting"));
    }


    public void testStatusListsEachWaitingPartyWithEstimate()
    {
        fillAllTables();
        controller.addParty("W1", "6", "");
        controller.addParty("W2", "6", "");
        String status = controller.getStatus();
        assertTrue(status.contains("1. W1 (party of 6) - about"));
        assertTrue(status.contains("2. W2 (party of 6) - about"));
        assertFalse(status.contains("over time"));
    }

    // ---- saving and loading ----


    public void testSavingIsOffByDefault()
    {
        assertEquals("Saving is turned off.", controller.saveData());
        assertEquals("Saving is turned off.", controller.loadData());
    }


    public void testSaveAndLoadRestoresTheNightInProgress()
        throws IOException
    {
        File file = File.createTempFile("linedine", ".csv");
        file.deleteOnExit();
        file.delete();

        HostController first = new HostController(file.getPath());
        assertEquals("No saved data found. Starting fresh.", first.loadData());
        first.registerMember("1234");
        for (int i = 1; i <= 10; i++)
        {
            int size = 2;
            if (i > 8)
            {
                size = 6;
            }
            else if (i > 4)
            {
                size = 4;
            }
            first.addParty("T" + i, String.valueOf(size), "");
        }
        first.placeOrder("1", "Steak");
        first.addParty("Reg", "6", "");
        first.addParty("Vic", "6", "1234");
        assertTrue(first.saveData().startsWith("Saved to"));

        HostController second = new HostController(file.getPath());
        assertTrue(second.loadData().startsWith("Restored saved data"));
        String status = second.getStatus();
        assertTrue(status.contains("Next up: Vic (party of 6, VIP)"));
        assertTrue(status.contains("Table 1 (seats 2): T1"));
        // The restored VIP member still counts as a VIP, and the order survived
        assertTrue(
            second.addParty("Vip2", "6", "1234")
                .startsWith("Vip2 (VIP) added to the waitlist."));
        assertTrue(
            second.checkOut("1")
                .startsWith("Table 1 checked out. Bill: $25.50"));
    }


    public void testDamagedFileIsIgnored()
        throws IOException
    {
        File file = File.createTempFile("linedine", ".csv");
        file.deleteOnExit();
        FileWriter out = new FileWriter(file);
        out.write("SEATED,banana\n");
        out.close();

        HostController damaged = new HostController(file.getPath());
        assertTrue(damaged.loadData().contains("damaged at line 1"));
        // The program still works with a fresh restaurant
        assertEquals(
            "Smith seated at table 1.",
            damaged.addParty("Smith", "2", ""));
    }


    public void testUnwritableFileGivesMessageNotCrash()
    {
        HostController bad = new HostController("no_such_folder_xyz/data.csv");
        assertEquals(
            "Could not save to no_such_folder_xyz/data.csv.",
            bad.saveData());
    }
}
