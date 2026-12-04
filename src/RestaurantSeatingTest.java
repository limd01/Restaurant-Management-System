import static org.junit.Assert.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/**
 * Model tests for seating from the waitlist, lookups and restoring saved data.
 */
public class RestaurantSeatingTest
{
    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 1, 18, 0);

    /** Fills every table (four 2-tops, four 4-tops, two 6-tops). */
    private Restaurant fullRestaurant()
    {
        Restaurant r = new Restaurant();
        for (int i = 1; i <= 10; i++)
        {
            int size = i > 8 ? 6 : (i > 4 ? 4 : 2);
            r.addReservation(new Reservation("T" + i, size, false, t0), t0);
        }
        return r;
    }


    @Test
    public void testSmallPartyBehindBigPartyIsSeatedWhenSmallTableFrees()
    {
        Restaurant r = fullRestaurant();
        r.addReservation(new Reservation("Big", 6, false, t0), t0);
        r.addReservation(new Reservation("Small", 2, false, t0), t0);

        r.checkOutTable(1, t0.plusMinutes(30));
        assertEquals("Small", r.getTableById(1).getReservation().getName());
        assertEquals("Big", r.getWaitlist().peek().getName());
        assertEquals(1, r.getWaitlist().size());
    }


    @Test
    public void testLongestWaitingPartyWinsWhenBothFit()
    {
        Restaurant r = fullRestaurant();
        r.addReservation(new Reservation("Big", 6, false, t0), t0);
        r.addReservation(new Reservation("Small", 2, false, t0), t0);

        r.checkOutTable(9, t0.plusMinutes(30));   // a 6-top: both fit, Big
                                                  // waited longest
        assertEquals("Big", r.getTableById(9).getReservation().getName());
        assertEquals("Small", r.getWaitlist().peek().getName());
    }


    @Test
    public void testVipStillGoesFirstWhenBothFit()
    {
        Restaurant r = fullRestaurant();
        r.addReservation(new Reservation("Reg", 2, false, t0), t0);
        r.addReservation(new Reservation("Vip", 2, true, t0), t0);
        r.checkOutTable(1, t0.plusMinutes(30));
        assertEquals("Vip", r.getTableById(1).getReservation().getName());
    }


    @Test
    public void testAddWaitingReservationFalseWhenNobodyFitsOrNobodyWaits()
    {
        Restaurant r = fullRestaurant();
        assertFalse(r.addWaitingReservation(t0));
        r.addReservation(new Reservation("Big", 6, false, t0), t0);
        assertFalse(r.addWaitingReservation(t0));
        assertEquals(1, r.getWaitlist().size());
    }


    @Test
    public void testGetWaitingPartiesIsACopyInOrder()
    {
        Restaurant r = fullRestaurant();
        r.addReservation(new Reservation("A", 6, false, t0), t0);
        r.addReservation(new Reservation("B", 6, true, t0), t0);
        List<Reservation> line = r.getWaitingParties();
        assertEquals("B", line.get(0).getName());
        assertEquals("A", line.get(1).getName());
        line.clear();
        assertEquals(2, r.getWaitlist().size());
    }


    @Test
    public void testFindTableByNameAndGetTableById()
    {
        Restaurant r = new Restaurant();
        r.addReservation(new Reservation("Smith", 2, false, t0), t0);
        assertEquals(1, r.findTableByName(" SMITH ").getTableId());
        assertNull(r.findTableByName("Nobody"));
        assertNull(r.findTableByName(null));
        assertEquals(10, r.getTableById(10).getTableId());
        assertNull(r.getTableById(11));
        assertNull(r.getTableById(0));
    }


    @Test
    public void testGetMemberIdsIsACopy()
    {
        Restaurant r = new Restaurant();
        r.registerMember("1234");
        r.registerMember("5678");
        List<String> ids = r.getMemberIds();
        assertEquals(Arrays.asList("1234", "5678"), ids);
        ids.clear();
        assertTrue(r.isVipMember("1234"));
    }

    // ---- restoring saved data ----


    @Test
    public void testRestoreWaitingKeepsVipsAhead()
    {
        Restaurant r = new Restaurant();
        r.restoreWaiting(new Reservation("V1", 2, true, t0));
        r.restoreWaiting(new Reservation("V2", 2, true, t0));
        r.restoreWaiting(new Reservation("N1", 2, false, t0));
        r.restoreWaiting(new Reservation("N2", 2, false, t0));
        r.addReservation(new Reservation("FillA", 6, false, t0), t0);
        assertEquals("V1", r.getWaitingParties().get(0).getName());
        assertEquals("V2", r.getWaitingParties().get(1).getName());
        assertEquals("N1", r.getWaitingParties().get(2).getName());
    }


    @Test
    public void testRestoreSeatedPutsPartyAndDishesBack()
    {
        Restaurant r = new Restaurant();
        LocalDateTime seated = t0.minusMinutes(50);
        r.restoreSeated(
            3,
            new Reservation("Lee", 2, false, seated),
            seated,
            Arrays.asList("Steak", "Soda"));
        Table t = r.getTableById(3);
        assertEquals("Lee", t.getReservation().getName());
        assertEquals(seated, t.getSeatedTime());
        assertEquals(29.0, t.getBill(), 0.001);
    }


    @Test
    public void testRestoreRejectsBadData()
    {
        Restaurant r = new Restaurant();
        Reservation lee = new Reservation("Lee", 2, false, t0);
        List<String> none = new ArrayList<String>();
        try
        {
            r.restoreSeated(99, lee, t0, none);
            fail("unknown table");
        }
        catch (IllegalArgumentException e)
        {
            assertNull(r.findTableByName("Lee"));
        }
        try
        {
            r.restoreSeated(1, lee, t0, Arrays.asList("Sushi"));
            fail("unknown dish");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(r.getTableById(1).isAvailable());   // nothing
                                                           // half-restored
        }
        r.restoreSeated(1, lee, t0, none);
        try
        {
            r.restoreSeated(2, new Reservation("LEE", 2, false, t0), t0, none);
            fail("duplicate");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(r.getTableById(2).isAvailable());
        }
        try
        {
            r.restoreWaiting(new Reservation("lee", 2, false, t0));
            fail("duplicate waiting");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(r.getWaitlist().isEmpty());
        }
        try
        {
            r.restoreWaiting(null);
            fail("null");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(r.getWaitlist().isEmpty());
        }
        try
        {
            r.restoreSeated(2, null, t0, none);
            fail("null seated");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(r.getTableById(2).isAvailable());
        }
    }
}
