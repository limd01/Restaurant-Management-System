import static org.junit.Assert.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import org.junit.Test;

/**
 * Model tests for the menu, ordering and food-wait estimate. No view or
 * controller involved.
 */
public class RestaurantOrderingTest
{
    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 1, 18, 0);

    private Restaurant seatedRestaurant()
    {
        Restaurant r = new Restaurant();
        r.addReservation(new Reservation("Smith", 2, false, t0), t0);
        return r;
    }


    @Test
    public void testDefaultMenuAndCopy()
    {
        Restaurant r = new Restaurant();
        ArrayList<MenuItem> menu = r.getMenu();
        assertEquals(8, menu.size());
        menu.clear();
        assertEquals(8, r.getMenu().size());
    }


    @Test
    public void testFindMenuItem()
    {
        Restaurant r = new Restaurant();
        assertEquals(
            "Caesar Salad",
            r.findMenuItem("  caesar salad ").getName());
        assertNull(r.findMenuItem("Sushi"));
        assertNull(r.findMenuItem(""));
        assertNull(r.findMenuItem(null));
    }


    @Test
    public void testOrderAddsToBill()
    {
        Restaurant r = seatedRestaurant();
        r.order(1, "steak");
        r.order(1, "Soda");
        Table t = r.getTableById(1);
        assertEquals(2, t.getOrders().size());
        assertEquals(29.0, t.getBill(), 0.001);
    }


    @Test(expected = IllegalArgumentException.class)
    public void testOrderUnknownTable()
    {
        seatedRestaurant().order(99, "Soda");
    }


    @Test(expected = IllegalArgumentException.class)
    public void testOrderUnknownDish()
    {
        seatedRestaurant().order(1, "Sushi");
    }


    @Test(expected = IllegalArgumentException.class)
    public void testOrderNullDish()
    {
        seatedRestaurant().order(1, null);
    }


    @Test(expected = IllegalStateException.class)
    public void testOrderAtEmptyTable()
    {
        new Restaurant().order(1, "Soda");
    }


    @Test
    public void testFoodWaitIsSlowestDishAtTheTable()
    {
        Restaurant r = seatedRestaurant();
        r.order(1, "Burger");
        r.order(1, "Soda");
        assertEquals(15, r.estimateFoodWaitTime(1));
    }


    @Test
    public
        void
        testFoodWaitIncludesOrdersFromEarlierTablesSharedAcrossStations()
    {
        Restaurant r = new Restaurant();
        r.addReservation(new Reservation("First", 2, false, t0), t0);
        LocalDateTime later = t0.plusMinutes(5);
        r.addReservation(new Reservation("Second", 2, false, later), later);
        r.order(1, "Steak");
        r.order(1, "Steak");
        r.order(1, "Steak");   // 60 prep minutes ahead of table 2
        r.order(2, "Soda");    // 2 min dish
        assertEquals(20, r.estimateFoodWaitTime(1));
        // 2 + ceil(60 / 3 stations) = 22
        assertEquals(22, r.estimateFoodWaitTime(2));
    }


    @Test
    public void testFoodWaitRoundsQueueDelayUp()
    {
        Restaurant r = new Restaurant();
        r.addReservation(new Reservation("First", 2, false, t0), t0);
        r.addReservation(
            new Reservation("Second", 2, false, t0.plusMinutes(1)),
            t0.plusMinutes(1));
        r.order(1, "Soda");     // 2 minutes ahead
        r.order(2, "Burger");   // 15 + ceil(2/3) = 16
        assertEquals(16, r.estimateFoodWaitTime(2));
    }


    @Test(expected = IllegalArgumentException.class)
    public void testFoodWaitUnknownTable()
    {
        new Restaurant().estimateFoodWaitTime(99);
    }


    @Test(expected = IllegalStateException.class)
    public void testFoodWaitEmptyTable()
    {
        new Restaurant().estimateFoodWaitTime(1);
    }


    @Test(expected = IllegalStateException.class)
    public void testFoodWaitBeforeAnyOrder()
    {
        seatedRestaurant().estimateFoodWaitTime(1);
    }
}
