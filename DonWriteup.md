# Project 3 – Individual Reflection

Our final project was similar to our original spec, but we made some changes during development. We removed MemberRegistry and integrated VIP functionality into existing classes to simplify the design. We also added VIP registration, reservation cancellation, food ordering, and CSV saving and loading. Instead of focusing on the original skip feature, we prioritized completing the main features. My main responsibilities were HostController, ConsoleView, Main, testing, and managing the GitHub repository.

At the beginning of the project, I did not fully understand the importance of separation of concerns. Now I understand that each part of the program should have its own responsibility. Keeping the model and view separate allowed us to work on different classes independently. It also allowed us to test the model without running the console.

Adding VIP priority and cancellation showed me why a deque was useful for managing the waiting line. If I started over, I would plan the queue operations and connections between classes more carefully from the beginning.

MVC sometimes felt like extra work because adding a new feature required changes to multiple classes. Connecting the different parts of the program was also challenging. We handled this by testing the classes separately and running the complete program in Eclipse.

Across the three projects, my approach to using GenAI changed. In Project 1, I mainly used it to understand code, fix errors, and generate small code snippets. In Project 2, I focused more on testing directly in Eclipse. In Project 3, I used GenAI more to review parts of the program and understand how different classes worked together. I did not experience major problems with the generated code itself. Most of my difficulties came from integration and configuration issues involving CS2-Support, Java JDK, and the Eclipse build path. I learned that running and testing the actual program is still important even when using GenAI.
