import static org.junit.Assert.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import org.junit.Test;

/** Tests the CSV save/load against the model only. No controller or view. */
public class CsvStoreTest
{
    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 1, 18, 0);
    private final CsvStore store = new CsvStore();

    private File tempFile(String content)
        throws IOException
    {
        File f = File.createTempFile("linedine", ".csv");
        f.deleteOnExit();
        if (content != null)
        {
            FileWriter w = new FileWriter(f);
            w.write(content);
            w.close();
        }
        return f;
    }


    private void assertLoadRejected(String content)
        throws IOException
    {
        File f = tempFile(content);
        try
        {
            store.load(new Restaurant(), f.getPath());
            fail("Expected the load to be rejected: " + content);
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(e.getMessage().contains("line 1"));
        }
    }


    @Test
    public void testRoundTripKeepsMembersLineTablesAndOrders()
        throws IOException
    {
        Restaurant r = new Restaurant();
        r.registerMember("1234");
        r.registerMember("5678");
        for (int i = 1; i <= 10; i++)
        {
            int size = i > 8 ? 6 : (i > 4 ? 4 : 2);
            r.addReservation(
                new Reservation("T" + i, size, false, t0.plusMinutes(i)),
                t0.plusMinutes(i));
        }
        r.order(1, "Steak");
        r.order(1, "Caesar Salad");
        r.addReservation(new Reservation("Reg", 6, false, t0), t0);
        r.addReservation(new Reservation("Vic", 6, true, t0), t0);

        File f = tempFile(null);
        store.save(r, f.getPath());

        Restaurant loaded = new Restaurant();
        store.load(loaded, f.getPath());

        assertEquals(r.getMemberIds(), loaded.getMemberIds());
        assertEquals(2, loaded.getWaitlist().size());
        assertEquals("Vic", loaded.getWaitingParties().get(0).getName());
        assertTrue(loaded.getWaitingParties().get(0).isVip());
        assertEquals("Reg", loaded.getWaitingParties().get(1).getName());
        for (int i = 1; i <= 10; i++)
        {
            assertEquals(
                "T" + i,
                loaded.getTableById(i).getReservation().getName());
            assertEquals(
                t0.plusMinutes(i),
                loaded.getTableById(i).getSeatedTime());
        }
        assertEquals(2, loaded.getTableById(1).getOrders().size());
        assertEquals(34.5, loaded.getTableById(1).getBill(), 0.001);

        // The restored VIP count is right: a new VIP lands behind Vic, ahead of
        // Reg
        loaded.addReservation(new Reservation("Vera", 6, true, t0), t0);
        assertEquals("Vic", loaded.getWaitingParties().get(0).getName());
        assertEquals("Vera", loaded.getWaitingParties().get(1).getName());
        assertEquals("Reg", loaded.getWaitingParties().get(2).getName());
    }


    @Test
    public void testEmptyRestaurantRoundTripAndBlankLines()
        throws IOException
    {
        File f = tempFile(null);
        store.save(new Restaurant(), f.getPath());
        Restaurant loaded = new Restaurant();
        store.load(loaded, f.getPath());
        assertTrue(loaded.getWaitlist().isEmpty());
        assertTrue(loaded.getMemberIds().isEmpty());

        File blanks = tempFile("\nMEMBER,1234\n   \n");
        store.load(loaded, blanks.getPath());
        assertEquals(1, loaded.getMemberIds().size());
    }


    @Test(expected = IOException.class)
    public void testLoadMissingFile()
        throws IOException
    {
        store.load(new Restaurant(), "definitely_not_here_123.csv");
    }


    @Test(expected = IllegalArgumentException.class)
    public void testLoadEmptyFileName()
        throws IOException
    {
        store.load(new Restaurant(), "  ");
    }


    @Test(expected = IllegalArgumentException.class)
    public void testSaveEmptyFileName()
        throws IOException
    {
        store.save(new Restaurant(), "");
    }


    @Test(expected = IllegalArgumentException.class)
    public void testLoadNullFileName()
        throws IOException
    {
        store.load(new Restaurant(), null);
    }


    @Test
    public void testLoadRejectsMalformedRows()
        throws IOException
    {
        assertLoadRejected("HELLO,1,2");
        assertLoadRejected("MEMBER,12");
        assertLoadRejected("MEMBER");
        assertLoadRejected("WAIT,Bob,2,true");
        assertLoadRejected("WAIT,Bob,two,false," + t0);
        assertLoadRejected("WAIT,Bob,9,false," + t0);
        assertLoadRejected("WAIT,Bob,2,maybe," + t0);
        assertLoadRejected("WAIT,Bob,2,false,yesterday");
        assertLoadRejected("WAIT,Bo!b,2,false," + t0);
        assertLoadRejected("SEATED,1,Bob,2,false," + t0 + "," + t0);
        assertLoadRejected("SEATED,x,Bob,2,false," + t0 + "," + t0 + ",");
        assertLoadRejected("SEATED,99,Bob,2,false," + t0 + "," + t0 + ",");
        assertLoadRejected("SEATED,1,Bob,2,false," + t0 + "," + t0 + ",Sushi");
    }


    @Test
    public void testLoadRejectsDuplicateNamesAndNamesLineNumber()
        throws IOException
    {
        File f = tempFile(
            "MEMBER,1234\nWAIT,Bob,2,false," + t0 + "\nWAIT,bob,2,false," + t0
                + "\n");
        try
        {
            store.load(new Restaurant(), f.getPath());
            fail("duplicate names should be rejected");
        }
        catch (IllegalArgumentException e)
        {
            assertTrue(e.getMessage().contains("line 3"));
        }
    }
}
