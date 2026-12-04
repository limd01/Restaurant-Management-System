import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Sits between the view and the model. It turns the text the host typed into
 * numbers, calls Restaurant, and turns the results into messages. It holds no
 * seating or pricing rules of its own.
 */
public class HostController
{
    private Restaurant restaurant;
    private final CsvStore store;
    private final String dataFile;

    /** A controller with saving turned off (used by the tests). */
    public HostController()
    {
        this(null);
    }


    /** A controller that saves to and loads from the given CSV file. */
    public HostController(String dataFile)
    {
        this.restaurant = new Restaurant();
        this.store = new CsvStore();
        this.dataFile = dataFile;
    }

    // ---- parties ----


    /**
     * Seats the party if a table is free, otherwise puts them on the waitlist.
     */
    public String addParty(String name, String sizeText)
    {
        return addParty(name, sizeText, "");
    }


    /**
     * Seats the party if a table is free, otherwise puts them on the waitlist
     * and says roughly how long the wait is. A blank member ID means a regular
     * party; an ID that is not registered is also treated as a regular party.
     */
    public String addParty(String name, String sizeText, String memberIdText)
    {
        int size;
        try
        {
            size = Integer.parseInt(sizeText.trim());
        }
        catch (NumberFormatException e)
        {
            return "Party size must be a number.";
        }

        try
        {
            boolean isVip = false;
            if (memberIdText != null && !memberIdText.trim().isEmpty())
            {
                isVip = restaurant.isVipMember(memberIdText);
            }

            LocalDateTime now = LocalDateTime.now();
            Reservation party = new Reservation(name, size, isVip, now);
            Table table = restaurant.findAvailableTable(size);
            restaurant.addReservation(party, now);

            String vipLabel = isVip ? " (VIP)" : "";
            if (table != null)
            {
                return party.getName() + vipLabel + " seated at table "
                    + table.getTableId() + ".";
            }
            return party.getName() + vipLabel
                + " added to the waitlist. Estimated wait: about "
                + restaurant.estimateWaitTime(party, now) + " minutes.";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage();
        }
        catch (IllegalStateException e)
        {
            return "The waitlist is full. Party turned away.";
        }
    }


    /** Registers a 4-digit member ID with VIP status. */
    public String registerMember(String memberIdText)
    {
        try
        {
            restaurant.registerMember(memberIdText);
            return "Member " + memberIdText.trim() + " registered as VIP.";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage();
        }
    }


    /**
     * Cancels a party from the waitlist and returns a confirmation or error
     * message.
     */
    public String cancelParty(String name)
    {
        try
        {
            restaurant.cancelReservation(name);
            return "Removed " + name.trim() + " from the waitlist.";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage();
        }
        catch (NoSuchElementException e)
        {
            return e.getMessage();
        }
    }

    // ---- menu and ordering ----


    /** Returns the menu, one dish per line, with price and prep time. */
    public String getMenuText()
    {
        String text = "Menu:\n";
        for (MenuItem item : restaurant.getMenu())
        {
            text += "  " + item + "\n";
        }
        return text;
    }


    /** Adds a dish to a seated table's order. */
    public String placeOrder(String tableText, String itemName)
    {
        int id;
        try
        {
            id = Integer.parseInt(tableText.trim());
        }
        catch (NumberFormatException e)
        {
            return "Table number must be a number.";
        }

        try
        {
            restaurant.order(id, itemName);
            return "Added " + restaurant.findMenuItem(itemName).getName()
                + " to table " + id + ".";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage();
        }
        catch (IllegalStateException e)
        {
            return e.getMessage();
        }
    }


    /** Estimates how long until a table's food arrives. */
    public String getFoodWaitEstimate(String tableText)
    {
        int id;
        try
        {
            id = Integer.parseInt(tableText.trim());
        }
        catch (NumberFormatException e)
        {
            return "Table number must be a number.";
        }

        try
        {
            return "Table " + id + " food should arrive in about "
                + restaurant.estimateFoodWaitTime(id) + " minutes.";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage();
        }
        catch (IllegalStateException e)
        {
            return e.getMessage();
        }
    }

    // ---- checkout and status ----


    /**
     * Checks out a table and returns the bill as a message (itemized if the
     * table ordered anything). If that frees a table for a waiting party, says
     * who was seated.
     */
    public String checkOut(String tableText)
    {
        int id;
        try
        {
            id = Integer.parseInt(tableText.trim());
        }
        catch (NumberFormatException e)
        {
            return "Table number must be a number.";
        }

        try
        {
            Table table = restaurant.getTableById(id);
            String receipt = "";
            if (table != null && !table.isAvailable()
                && !table.getOrders().isEmpty())
            {
                for (MenuItem item : table.getOrders())
                {
                    receipt += "\n  " + item.getName() + "  $"
                        + String.format("%.2f", item.getPrice());
                }
                receipt +=
                    "\n  Split " + table.getReservation().getSize() + " ways: $"
                        + String.format("%.2f", table.splitBill()) + " each";
            }

            List<Reservation> waitingBefore = restaurant.getWaitingParties();
            double bill = restaurant.checkOutTable(id, LocalDateTime.now());
            String text = "Table " + id + " checked out. Bill: $"
                + String.format("%.2f", bill) + receipt;

            for (Reservation party : waitingBefore)
            {
                Table seatedAt = restaurant.findTableByName(party.getName());
                if (seatedAt != null)
                {
                    text += "\nNext seated: " + party.getName() + " at table "
                        + seatedAt.getTableId() + ".";
                }
            }
            return text;
        }
        catch (NoSuchElementException e)
        {
            return e.getMessage();
        }
        catch (IllegalStateException e)
        {
            return e.getMessage();
        }
    }


    /**
     * Returns a text summary of every table, overtime warnings and the waitlist
     * with wait estimates.
     */
    public String getStatus()
    {
        LocalDateTime now = LocalDateTime.now();
        String text = "Tables:\n";
        for (Table table : restaurant.getTables())
        {
            text += "  " + table + "\n";
        }

        for (Table table : restaurant.getOvertimeTables(now))
        {
            text += "  ** Table " + table.getTableId() + " is over time **\n";
        }

        List<Reservation> waiting = restaurant.getWaitingParties();
        text += "Waitlist: " + waiting.size() + " parties waiting\n";
        if (!waiting.isEmpty())
        {
            text += "  Next up: " + waiting.get(0) + "\n";
            for (int i = 0; i < waiting.size(); i++)
            {
                text += "    " + (i + 1) + ". " + waiting.get(i) + " - about "
                    + restaurant.estimateWaitTime(waiting.get(i), now)
                    + " min\n";
            }
        }
        return text;
    }

    // ---- saving and loading ----


    /**
     * Loads saved data if the file exists. A damaged file is ignored and the
     * program starts fresh.
     */
    public String loadData()
    {
        if (dataFile == null)
        {
            return "Saving is turned off.";
        }
        if (!new File(dataFile).exists())
        {
            return "No saved data found. Starting fresh.";
        }
        try
        {
            Restaurant loaded = new Restaurant();
            store.load(loaded, dataFile);
            restaurant = loaded;
            return "Restored saved data from " + dataFile + ".";
        }
        catch (IOException e)
        {
            return "Could not read " + dataFile + ". Starting fresh.";
        }
        catch (IllegalArgumentException e)
        {
            return e.getMessage() + " Starting fresh.";
        }
    }


    /**
     * Saves the current state so the next run can pick up where this one
     * stopped.
     */
    public String saveData()
    {
        if (dataFile == null)
        {
            return "Saving is turned off.";
        }
        try
        {
            store.save(restaurant, dataFile);
            return "Saved to " + dataFile + ".";
        }
        catch (IOException e)
        {
            return "Could not save to " + dataFile + ".";
        }
    }
}
