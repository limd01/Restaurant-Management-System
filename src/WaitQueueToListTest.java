import static org.junit.Assert.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.Test;

public class WaitQueueToListTest
{
    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 1, 18, 0);

    @Test
    public void testEmptyQueueGivesEmptyList()
    {
        assertTrue(new WaitQueue().toList().isEmpty());
    }


    @Test
    public void testToListIsInLineOrderAndLeavesQueueUntouched()
    {
        WaitQueue q = new WaitQueue();
        q.enqueue(new Reservation("N1", 2, false, t0));
        q.enqueueVIP(new Reservation("V1", 2, true, t0));
        q.enqueue(new Reservation("N2", 2, false, t0));
        q.enqueueVIP(new Reservation("V2", 2, true, t0));

        List<Reservation> list = q.toList();
        assertEquals(4, list.size());
        assertEquals("V1", list.get(0).getName());
        assertEquals("V2", list.get(1).getName());
        assertEquals("N1", list.get(2).getName());
        assertEquals("N2", list.get(3).getName());

        // Asking twice changes nothing, and the real queue still dequeues in
        // the same order
        assertEquals(4, q.toList().size());
        assertEquals("V1", q.dequeue().getName());
        assertEquals("V2", q.dequeue().getName());
        assertEquals("N1", q.dequeue().getName());
        assertEquals("N2", q.dequeue().getName());
    }


    @Test
    public void testChangingTheCopyDoesNotChangeTheQueue()
    {
        WaitQueue q = new WaitQueue();
        q.enqueue(new Reservation("N1", 2, false, t0));
        q.toList().clear();
        assertEquals(1, q.size());
    }
}
