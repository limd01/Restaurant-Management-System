# CS-2114-Project-3

Line and Dine – Deliverable 5 Final Build

## How to Download and Run in Eclipse

1. Go to our GitHub repository and click **Code → Download ZIP**.
2. Extract the ZIP file.
3. Open Eclipse and go to **File → Import → General → Existing Projects into Workspace**.
4. Select the project folder containing `.project` and `src`.
5. Click **Finish**.
6. Open **Build Path → Configure Build Path**.
7. Make sure Java 17 and JUnit 4 are configured. Add CS2-Support if required.
8. Right-click `Main.java` and choose **Run As → Java Application**.
9. To run all tests, right-click the `src` folder and choose **Run As → JUnit Test**.

---

## Final Features

- Add parties and manage reservations.
- Automatically assign available tables.
- Manage the waiting list using a deque.
- Register VIP members and provide priority seating.
- Cancel waiting reservations.
- Display the food menu and prices.
- Place food orders and estimate food waiting times.
- Check out tables and calculate bills.
- Save and load restaurant data using CSV files.
- Handle invalid user inputs.

## What Changed

In Deliverable 3, we had a basic restaurant management system that allowed users to add parties, view restaurant status, and check out tables.

In Deliverable 4, we added VIP registration and reservation cancellation.

For Deliverable 5, we completed food ordering, billing, food wait estimates, CSV saving and loading, and improved table management. We also added more tests and input validation.

## Change From Our Original Plan

We originally planned to implement a skip feature that would move a waiting party to the back of the line. Instead, we focused on completing VIP priority, cancellation, and the main restaurant features.

We also removed MemberRegistry and integrated VIP functionality into existing classes to simplify the design.

The manual skip feature was not implemented.

## Model, View, and Controller

- **Model:** Restaurant, WaitQueue, DLinkedDeque, Reservation, Table, MenuItem, and CsvStore.
- **View:** ConsoleView.
- **Controller:** HostController.
- **Startup:** Main.

The model handles restaurant data and logic. The view handles user input and displays results. The controller connects the model and view.

Keeping these parts separate allowed us to work on different classes and test the model independently.

## Testing

We used JUnit 4 to test our program in Eclipse.

Our tests cover the deque, waiting queue, reservations, tables, restaurant logic, controller, food ordering, seating, CSV storage, and console input.

We also ran Main.java to check that the program works.

## Stretch Goals

Completed stretch goals include:

- VIP priority.
- Reservation cancellation.
- CSV saving and loading.

We did not implement a graphical interface or the manual skip feature.

## Live Demonstration

1. Run Main.java and show the console menu.
2. Add parties and demonstrate table assignments.
3. Register a VIP member and demonstrate priority.
4. Cancel a waiting party.
5. Place a food order and check out a table.
6. Demonstrate invalid input handling.
7. Run the JUnit tests.

---

## Attribution

| Class | Who Worked on It | How |
| --- | --- | --- |
| DLinkedDeque | Anna-Maria | Wrote and revised the class |
| DLinkedDequeTest | Chandrika | Wrote tests for the deque |
| MenuItem | Chandrika | Wrote and tested the class with GenAI assistance |
| MenuItemTest | Chandrika | Wrote test cases with GenAI assistance |
| Restaurant | Anna-Maria, Chandrika | Wrote and updated the restaurant logic |
| RestaurantTest | Chandrika | Wrote test cases with GenAI assistance |
| Reservation | Chandrika | Wrote and tested the class with GenAI assistance |
| ReservationTest | Chandrika | Wrote test cases with GenAI assistance |
| Table | Chandrika | Wrote and tested the class with GenAI assistance |
| TableTest | Chandrika | Wrote test cases with GenAI assistance |
| WaitQueue | Anna-Maria | Wrote and revised the waiting queue |
| WaitQueueTest | Don, Chandrika | Wrote and updated tests with GenAI assistance |
| HostController | Don | Wrote the controller with GenAI assistance |
| HostControllerTest | Chandrika | Wrote test cases with GenAI assistance |
| ConsoleView | Don | Wrote the console menu with GenAI assistance |
| Main | Don | Wrote the startup class with GenAI assistance |
| CsvStore | Chandrika | Implemented CSV saving and loading |
| CsvStoreTest | Chandrika | Tested CSV saving and loading |
| ConsoleViewTest | Chandrika | Tested console interaction and invalid inputs |
| RestaurantOrderingTest | Chandrika | Tested food ordering and billing |
| RestaurantSeatingTest | Chandrika | Tested table assignments and seating |
| WaitQueueToListTest | Chandrika | Tested waiting queue conversion |

## Additional Contributions

| Member | Contribution |
| --- | --- |
| Don | Created and managed the GitHub repository |
| Chandrika | Created the original attribution table |
| Everyone | Group planning, testing, and presentation preparation |

## Additional Contributions

| Member | Contribution |
| --- | --- |
| Don | Created and managed the GitHub repository |
| Chandrika | Created the original attribution table |
| Everyone | Group planning, testing, and presentation preparation |

---

## Individual Writeups

Each group member's individual reflection is included in the GitHub repository.

## GenAI Note

Since Deliverable 4, we used GenAI to help review code, understand errors, improve test cases, and prepare our final documentation and presentation. We reviewed the suggestions and made changes to fit our project. We also tested the program directly in Eclipse instead of relying only on GenAI responses.
