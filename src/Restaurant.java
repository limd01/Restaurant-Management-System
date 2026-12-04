import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The model's front desk: tables, the waiting line, the menu and VIP members.
 * Holds every seating, ordering and wait-time rule. It never prints and never
 * knows about the view.
 */
public class Restaurant
{
    /**
     * How many dishes the kitchen can cook at once (used for the food wait
     * estimate).
     */
    public static final int KITCHEN_STATIONS = 3;

    private final List<Table> tables;
    private final WaitQueue waitlist;
    private final List<MenuItem> menu;
    private final List<String> vipMembers = new ArrayList<>();

    public Restaurant()
    {
        this.tables = new ArrayList<>();
        this.waitlist = new WaitQueue();
        this.menu = new ArrayList<>();
        initializeDefaultTables();
        initializeDefaultMenu();
    }


    /** Sets up the default layout: four 2-tops, four 4-tops, and two 6-tops. */
    private void initializeDefaultTables()
    {
        int id = 1;
        for (int i = 0; i < 4; i++)
        {
            tables.add(new Table(id++, 2));
        }
        for (int i = 0; i < 4; i++)
        {
            tables.add(new Table(id++, 4));
        }
        for (int i = 0; i < 2; i++)
        {
            tables.add(new Table(id++, 6));
        }
    }


    /**
     * Sets up the default menu (names use only letters, digits and spaces, so
     * CSV stays safe).
     */
    private void initializeDefaultMenu()
    {
        menu.add(new MenuItem("Burger", 12.50, 15));
        menu.add(new MenuItem("Caesar Salad", 9.00, 8));
        menu.add(new MenuItem("Margherita Pizza", 14.00, 18));
        menu.add(new MenuItem("Pasta", 13.00, 12));
        menu.add(new MenuItem("Steak", 25.50, 20));
        menu.add(new MenuItem("Soda", 3.50, 2));
        menu.add(new MenuItem("Lemonade", 3.00, 2));
        menu.add(new MenuItem("Cheesecake", 7.00, 5));
    }


    /**
     * Checks the list of tables to find the smallest empty one large enough for
     * the party size. Returns null if there isn't one available.
     */
    public Table findAvailableTable(int partySize)
    {
        if (partySize < Reservation.MIN_PARTY
            || partySize > Reservation.MAX_PARTY)
        {
            throw new IllegalArgumentException(
                "Party size must be between " + Reservation.MIN_PARTY + " and "
                    + Reservation.MAX_PARTY + ".");
        }

        Table bestFit = null;
        for (Table table : tables)
        {
            if (table.isAvailable() && table.getCapacity() >= partySize)
            {
                if (bestFit == null
                    || table.getCapacity() < bestFit.getCapacity())
                {
                    bestFit = table;
                }
            }
        }
        return bestFit;
    }


    /**
     * Checks for a table and seats the group if one is available; otherwise
     * adds the party to the queue (VIPs ahead of non-VIPs).
     */
    public void addReservation(Reservation reserve, LocalDateTime now)
    {
        if (reserve == null)
        {
            throw new IllegalArgumentException("Reservation cannot be null.");
        }
        if (isNameActive(reserve.getName()))
        {
            throw new IllegalArgumentException(
                "A party with the name '" + reserve.getName()
                    + "' is already seated or waiting.");
        }

        Table available = findAvailableTable(reserve.getSize());
        if (available != null)
        {
            available.reserve(reserve, now);
        }
        else if (reserve.isVip())
        {
            waitlist.enqueueVIP(reserve);
        }
        else
        {
            waitlist.enqueue(reserve);
        }
    }


    /**
     * Seats the longest-waiting party that fits a free table and removes it
     * from the line. A big party at the front no longer blocks a small party
     * behind it when only a small table is free. Returns true if a party was
     * seated, false otherwise.
     */
    public boolean addWaitingReservation(LocalDateTime now)
    {
        for (Reservation next : waitlist.toList())
        {
            Table available = findAvailableTable(next.getSize());
            if (available != null)
            {
                waitlist.removeReservation(next.getName());
                available.reserve(next, now);
                return true;
            }
        }
        return false;
    }


    /**
     * Clears the table, seats the next party if anyone is waiting, and returns
     * the bill. Throws an exception if the table does not exist or is already
     * empty.
     */
    public double checkOutTable(int tableId, LocalDateTime now)
    {
        Table target = getTableById(tableId);
        if (target == null)
        {
            throw new NoSuchElementException(
                "Table " + tableId + " does not exist.");
        }
        if (target.isAvailable())
        {
            throw new IllegalStateException(
                "Table " + tableId + " is already empty.");
        }

        double bill = target.getBill();
        target.clear();
        addWaitingReservation(now);
        return bill;
    }


    /**
     * Counts reservations ahead of this party and multiplies by max stay time,
     * factoring in remaining time on occupied tables of the required size.
     * Throws NoSuchElementException if the reservation does not exist in the
     * waitlist.
     */
    public int estimateWaitTime(Reservation reserve, LocalDateTime now)
    {
        if (reserve == null || !waitlist.containsName(reserve.getName()))
        {
            throw new NoSuchElementException(
                "Reservation does not exist in the waitlist.");
        }

        int requiredCapacity = getRequiredTableTier(reserve.getSize());
        int partiesAhead = 0;
        boolean found = false;

        for (Reservation r : waitlist.toList())
        {
            if (r.getName().equalsIgnoreCase(reserve.getName()))
            {
                found = true;
                break;
            }
            if (getRequiredTableTier(r.getSize()) >= requiredCapacity)
            {
                partiesAhead++;
            }
        }

        if (!found)
        {
            throw new NoSuchElementException(
                "Reservation does not exist in the waitlist.");
        }

        // Factor in the soonest-to-free occupied table of the needed size
        int minRemainingMinutes = Table.MAX_STAY_MINUTES;
        int matchingTables = 0;
        for (Table t : tables)
        {
            if (t.getCapacity() >= requiredCapacity)
            {
                matchingTables++;
                if (!t.isAvailable() && t.getSeatedTime() != null)
                {
                    long elapsed =
                        Duration.between(t.getSeatedTime(), now).toMinutes();
                    int remaining =
                        (int)Math.max(1, Table.MAX_STAY_MINUTES - elapsed);
                    if (remaining < minRemainingMinutes)
                    {
                        minRemainingMinutes = remaining;
                    }
                }
            }
        }

        if (matchingTables == 0)
        {
            return Table.MAX_STAY_MINUTES;
        }

        int turnoverCycles = partiesAhead / matchingTables;
        return minRemainingMinutes + (turnoverCycles * Table.MAX_STAY_MINUTES);
    }


    /**
     * Compares current time to seated time and returns a list of tables going
     * over time.
     */
    public List<Table> getOvertimeTables(LocalDateTime now)
    {
        List<Table> overtime = new ArrayList<>();
        for (Table table : tables)
        {
            if (table.isOvertime(now))
            {
                overtime.add(table);
            }
        }
        return overtime;
    }

    // ---- menu and ordering ----


    /** Retrieves the menu items. */
    public ArrayList<MenuItem> getMenu()
    {
        return new ArrayList<>(menu);
    }


    /**
     * Finds a dish by name (case-insensitive, extra spaces ignored), or null if
     * there is none.
     */
    public MenuItem findMenuItem(String name)
    {
        if (name == null)
        {
            return null;
        }
        String target = name.trim();
        for (MenuItem item : menu)
        {
            if (item.getName().equalsIgnoreCase(target))
            {
                return item;
            }
        }
        return null;
    }


    /**
     * Adds a dish to an occupied table's order. Throws IllegalArgumentException
     * for an unknown table or dish and IllegalStateException if the table is
     * empty.
     */
    public void order(int tableId, String itemName)
    {
        Table table = getTableById(tableId);
        if (table == null)
        {
            throw new IllegalArgumentException(
                "Table " + tableId + " does not exist.");
        }
        MenuItem item = findMenuItem(itemName);
        if (item == null)
        {
            throw new IllegalArgumentException(
                "No menu item named '"
                    + (itemName == null ? "" : itemName.trim()) + "'.");
        }
        if (table.isAvailable())
        {
            throw new IllegalStateException(
                "Table " + tableId + " is empty, so it cannot order.");
        }
        table.addOrder(item);
    }


    /**
     * Estimates minutes until this table's food arrives: the slowest dish at
     * the table, plus the prep minutes of dishes ordered by tables seated
     * earlier, shared across the kitchen stations (rounded up). Throws
     * IllegalArgumentException for an unknown table and IllegalStateException
     * if the table is empty or has not ordered.
     */
    public int estimateFoodWaitTime(int tableId)
    {
        Table table = getTableById(tableId);
        if (table == null)
        {
            throw new IllegalArgumentException(
                "Table " + tableId + " does not exist.");
        }
        if (table.isAvailable())
        {
            throw new IllegalStateException("Table " + tableId + " is empty.");
        }
        if (table.getOrders().isEmpty())
        {
            throw new IllegalStateException(
                "Table " + tableId + " has not ordered yet.");
        }

        int slowestDish = 0;
        for (MenuItem item : table.getOrders())
        {
            slowestDish = Math.max(slowestDish, item.getWaitTime());
        }

        int minutesAhead = 0;
        for (Table other : tables)
        {
            if (other != table && !other.isAvailable()
                && other.getSeatedTime().isBefore(table.getSeatedTime()))
            {
                for (MenuItem item : other.getOrders())
                {
                    minutesAhead += item.getWaitTime();
                }
            }
        }
        int queueDelay =
            (minutesAhead + KITCHEN_STATIONS - 1) / KITCHEN_STATIONS;
        return slowestDish + queueDelay;
    }

    // ---- lookups ----


    public List<Table> getTables()
    {
        return new ArrayList<>(tables);
    }


    public WaitQueue getWaitlist()
    {
        return waitlist;
    }


    /** A copy of the waiting line, next party first. */
    public List<Reservation> getWaitingParties()
    {
        return waitlist.toList();
    }


    /**
     * Enforces the "One place per name" invariant across tables and waitlist.
     */
    public boolean isNameActive(String name)
    {
        return name != null
            && (findTableByName(name) != null || waitlist.containsName(name));
    }


    /** The table a party (by name, case-insensitive) is seated at, or null. */
    public Table findTableByName(String name)
    {
        if (name == null)
        {
            return null;
        }
        String target = name.trim();
        for (Table table : tables)
        {
            if (!table.isAvailable()
                && table.getReservation().getName().equalsIgnoreCase(target))
            {
                return table;
            }
        }
        return null;
    }


    /** The table with this id, or null if there is none. */
    public Table getTableById(int tableId)
    {
        for (Table table : tables)
        {
            if (table.getTableId() == tableId)
            {
                return table;
            }
        }
        return null;
    }

    // ---- VIP members and cancelling ----


    public boolean isVipMember(String memberId)
    {
        if (memberId == null || !memberId.trim().matches("\\d{4}"))
        {
            throw new IllegalArgumentException(
                "Member ID must be exactly 4 digits.");
        }
        return vipMembers.contains(memberId.trim());
    }


    public void registerMember(String memberId)
    {
        if (memberId == null || !memberId.trim().matches("\\d{4}"))
        {
            throw new IllegalArgumentException(
                "Member ID must be exactly 4 digits.");
        }
        String cleanId = memberId.trim();
        if (!vipMembers.contains(cleanId))
        {
            vipMembers.add(cleanId);
        }
    }


    /** A copy of every registered member ID. */
    public List<String> getMemberIds()
    {
        return new ArrayList<>(vipMembers);
    }


    public void cancelReservation(String name)
    {
        waitlist.removeReservation(name);
    }

    // ---- restoring saved data (used by CsvStore) ----


    /**
     * Puts a party back on the waitlist. Call in saved order (VIPs are saved
     * first).
     */
    public void restoreWaiting(Reservation reserve)
    {
        if (reserve == null)
        {
            throw new IllegalArgumentException("Reservation cannot be null.");
        }
        if (isNameActive(reserve.getName()))
        {
            throw new IllegalArgumentException(
                "Duplicate party name: " + reserve.getName());
        }
        if (reserve.isVip())
        {
            waitlist.enqueueVIP(reserve);
        }
        else
        {
            waitlist.enqueue(reserve);
        }
    }


    /** Puts a party (and its dishes) back at a table. */
    public void restoreSeated(
        int tableId,
        Reservation reserve,
        LocalDateTime seatedTime,
        List<String> itemNames)
    {
        Table table = getTableById(tableId);
        if (table == null)
        {
            throw new IllegalArgumentException(
                "Table " + tableId + " does not exist.");
        }
        if (reserve == null)
        {
            throw new IllegalArgumentException("Reservation cannot be null.");
        }
        if (isNameActive(reserve.getName()))
        {
            throw new IllegalArgumentException(
                "Duplicate party name: " + reserve.getName());
        }
        List<MenuItem> items = new ArrayList<>();
        for (String itemName : itemNames)
        {
            MenuItem item = findMenuItem(itemName);
            if (item == null)
            {
                throw new IllegalArgumentException(
                    "Unknown menu item in saved data: " + itemName);
            }
            items.add(item);
        }
        table.reserve(reserve, seatedTime);
        for (MenuItem item : items)
        {
            table.addOrder(item);
        }
    }


    private int getRequiredTableTier(int partySize)
    {
        if (partySize <= 2)
            return 2;
        if (partySize <= 4)
            return 4;
        return 6;
    }
}
