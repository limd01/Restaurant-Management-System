import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves a Restaurant to a CSV text file and restores it. Holds no state. One
 * row per fact, first column says what kind of row it is: MEMBER,id
 * WAIT,name,size,vip,reservationTime
 * SEATED,tableId,name,size,vip,reservationTime,seatedTime,dish;dish;dish Names
 * and dishes only contain letters, digits and spaces (the model rejects
 * anything else), so no row ever needs quoting or escaping.
 */
public class CsvStore
{

    /**
     * Writes the restaurant's members, waiting line and seated tables to the
     * file.
     */
    public void save(Restaurant restaurant, String filename)
        throws IOException
    {
        if (filename == null || filename.trim().isEmpty())
        {
            throw new IllegalArgumentException("File name cannot be empty.");
        }
        try (BufferedWriter out = new BufferedWriter(new FileWriter(filename)))
        {
            for (String id : restaurant.getMemberIds())
            {
                out.write("MEMBER," + id);
                out.newLine();
            }
            for (Reservation r : restaurant.getWaitingParties())
            {
                out.write(
                    "WAIT," + r.getName() + "," + r.getSize() + "," + r.isVip()
                        + "," + r.getReservationTime());
                out.newLine();
            }
            for (Table t : restaurant.getTables())
            {
                if (t.isAvailable())
                {
                    continue;
                }
                Reservation r = t.getReservation();
                StringBuilder dishes = new StringBuilder();
                for (MenuItem item : t.getOrders())
                {
                    if (dishes.length() > 0)
                    {
                        dishes.append(';');
                    }
                    dishes.append(item.getName());
                }
                out.write(
                    "SEATED," + t.getTableId() + "," + r.getName() + ","
                        + r.getSize() + "," + r.isVip() + ","
                        + r.getReservationTime() + "," + t.getSeatedTime() + ","
                        + dishes);
                out.newLine();
            }
        }
    }


    /**
     * Reads the file into the (empty) restaurant. Throws IOException if the
     * file cannot be read and IllegalArgumentException (naming the line) if a
     * row is malformed, so the caller can fall back to a fresh restaurant.
     */
    public void load(Restaurant restaurant, String filename)
        throws IOException
    {
        if (filename == null || filename.trim().isEmpty())
        {
            throw new IllegalArgumentException("File name cannot be empty.");
        }
        try (BufferedReader in = new BufferedReader(new FileReader(filename)))
        {
            String line;
            int lineNumber = 0;
            while ((line = in.readLine()) != null)
            {
                lineNumber++;
                if (line.trim().isEmpty())
                {
                    continue;
                }
                try
                {
                    loadRow(restaurant, line);
                }
                catch (RuntimeException e)
                {
                    throw new IllegalArgumentException(
                        "Saved data is damaged at line " + lineNumber + ".",
                        e);
                }
            }
        }
    }


    private void loadRow(Restaurant restaurant, String line)
    {
        String[] f = line.split(",", -1);
        if (f[0].equals("MEMBER") && f.length == 2)
        {
            restaurant.registerMember(f[1]);
        }
        else if (f[0].equals("WAIT") && f.length == 5)
        {
            restaurant.restoreWaiting(readReservation(f[1], f[2], f[3], f[4]));
        }
        else if (f[0].equals("SEATED") && f.length == 8)
        {
            List<String> dishes = new ArrayList<>();
            if (!f[7].isEmpty())
            {
                for (String dish : f[7].split(";"))
                {
                    dishes.add(dish);
                }
            }
            restaurant.restoreSeated(
                Integer.parseInt(f[1]),
                readReservation(f[2], f[3], f[4], f[5]),
                LocalDateTime.parse(f[6]),
                dishes);
        }
        else
        {
            throw new IllegalArgumentException("Unknown row.");
        }
    }


    private
        Reservation
        readReservation(String name, String size, String vip, String time)
    {
        if (!vip.equals("true") && !vip.equals("false"))
        {
            throw new IllegalArgumentException(
                "VIP flag must be true or false.");
        }
        return new Reservation(
            name,
            Integer.parseInt(size),
            Boolean.parseBoolean(vip),
            LocalDateTime.parse(time));
    }
}
