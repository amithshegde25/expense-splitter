# Expense Splitter

A simple web app for splitting shared expenses between friends or roommates. Create a group, add members, log who paid for what, and the app tells you who owes whom, using the smallest possible number of payments.

Built with **Java, Spring Boot, Spring Data JPA, Thymeleaf and MySQL**.
`

## Features

- Create groups and add members
- Add expenses with three split modes:
  - **Equally** between the selected people
  - **By exact amounts** (the amounts must add up to the total)
  - **By percentages** (the percentages must add up to 100%)
- Live **balances** showing who gets money back and who owes
- **Settle up** view with the minimum number of payments needed to clear every debt
- Delete an expense, with balances recalculated automatically
- Validation messages when shares or percentages do not add up
- Unit tests for the settlement logic

## Tech stack

| Layer        | Technology                         |
|--------------|------------------------------------|
| Language     | Java 17                            |
| Framework    | Spring Boot (Web MVC, Data JPA)    |
| Templates    | Thymeleaf (server-rendered HTML)   |
| Database     | MySQL 8                            |
| Build tool   | Maven (wrapper included)           |
| Testing      | JUnit 5                            |

## Getting started

### Prerequisites

- JDK 17 or newer
- MySQL 8 running locally on port 3306
- No separate Maven install needed, the project includes the Maven wrapper (`mvnw`)

### 1. Create the database

```sql
CREATE DATABASE expense_splitter;
```

The tables are created automatically on first run (`spring.jpa.hibernate.ddl-auto=update`).

### 2. Configure the connection

Open `src/main/resources/application.properties` and set your MySQL username and password:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/expense_splitter
spring.datasource.username=root
spring.datasource.password=YOUR_PASSWORD
```

### 3. Run the app

Windows:

```
.\mvnw.cmd spring-boot:run
```

macOS / Linux:

```
./mvnw spring-boot:run
```

Then open **http://localhost:8080** in your browser.

### 4. Run the tests

```
.\mvnw.cmd test -Dtest=SettlementServiceTest
```

(Use `./mvnw` on macOS / Linux.) This runs the unit tests for the settlement logic. They need no database. Running plain `mvnw test` also starts the full application test, which requires MySQL to be running.

## How it works

### Money is stored in paise

Every amount is stored as a whole number of paise (1 rupee = 100 paise) in a `long`, never as a `double`. Floating point numbers cannot represent values like 0.10 exactly, so rounding errors would creep into the balances. With integers the totals always match to the paisa.

### Splitting and leftover paise

When an amount does not divide evenly, the leftover paise are handed out one each to the first few people, so the shares always add up exactly to the total. For example, ₹100.00 split three ways gives 33.34, 33.33 and 33.33. Percentage splits round every share down and then distribute the leftover paise the same way.

### Balances

For each member:

```
net balance = total they paid - total of their shares
```

A positive balance means they are owed money. A negative balance means they owe money. All balances in a group add up to exactly zero.

### Minimum payments (settle up)

The settle-up view uses a greedy algorithm with two max-heaps:

1. Put everyone who is owed money in a heap of creditors, and everyone who owes money in a heap of debtors.
2. Take the biggest creditor and the biggest debtor.
3. The debtor pays the smaller of the two amounts to the creditor.
4. Put back whoever still has a non-zero balance, and repeat until both heaps are empty.

Each payment fully settles at least one person, so a group of `n` people never needs more than `n - 1` payments. A randomized test checks this property for 200 random groups.

## Project structure

```
src/main/java/com/example/splitter
├── controller    GroupController, ExpenseController
├── dto           Money, Settlement, BalanceRow
├── model         ExpenseGroup, Member, Expense, ExpenseSplit (JPA entities)
├── repository    Spring Data JPA repositories
└── service       ExpenseService (splits, balances), SettlementService (settle up)

src/main/resources
└── templates     index.html, group.html

src/test/java/com/example/splitter
└── service       SettlementServiceTest
```

### Database tables

- `expense_group`: id, name
- `member`: id, name, group_id
- `expense`: id, description, amount_paise, date, paid_by_id, group_id
- `expense_split`: id, expense_id, member_id, share_paise

## Possible improvements

- Edit an existing expense
- User accounts and login (Spring Security)
- Spending charts per person and per category
- Export to CSV or PDF
- Preventing duplicate member names within a group

## Author

Built by Amith as a learning project in Java and Spring Boot.
