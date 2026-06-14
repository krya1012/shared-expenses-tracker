# Shared Expenses Tracker

Sharing a meal in a cafe or a few drinks in a bar is a great way to spend quality
time with friends, though all the fun disappears when it's time to split the bill.
Calculating who pays what and making sure it's fair and precise is just daunting.
This project solves that problem with a small text-based program that keeps track
of who owes whom and how much.

This is a [Hyperskill](https://hyperskill.org/projects/142) project, organized into
stages. Each stage adds new functionality on top of the previous one.

## Build, run, test

```bash
# Build everything
./gradlew build

# Run the current stage
./gradlew :Shared_Expenses_Tracker-task:run

# Run the stage tests
./gradlew :Shared_Expenses_Tracker-task:test
```

## Stage 1 — Friends help friends

The program is an interactive text interface. Commands have the form:

```
[date] command [arguments]
```

The `date` is optional, formatted `yyyy.mm.dd`, and defaults to the current day.

### Commands

- `help` — print the list of commands, one per line, in natural sorted order.
- `[date] borrow PersonOne PersonTwo amount` — PersonTwo lent `amount` to
  PersonOne; PersonOne now owes PersonTwo this `amount`.
- `[date] repay PersonOne PersonTwo amount` — PersonOne repaid `amount` to
  PersonTwo. The debt can be paid off partially, fully, or overpaid (in which
  case PersonTwo would now owe the difference to PersonOne).
- `[date] balance [open|close]` — print the list of outstanding repayments.
  `close` (the default) is the balance as of the given date, inclusive. `open`
  is the balance as of the first day of that month (i.e. the previous month's
  closing balance).
- `exit` — stop the program.

Unknown commands print `Unknown command. Print help to show commands list`.
Recognized commands with invalid arguments print `Illegal command arguments`.

### Example

```
> help
balance
borrow
exit
help
repay
> 2020.09.30 borrow Ann Bob 20
> 2020.10.01 repay Ann Bob 10
> 2020.10.10 borrow Bob Ann 7
> 2020.10.15 repay Ann Bob 8
> repay Bob Ann 5
> 2020.09.25 balance
No repayments
> 2020.10.30 balance open
Ann owes Bob 20
> 2020.10.20 balance close
Bob owes Ann 5
> balance close
No repayments
> exit
```

## Stage 2 — Gift groups

Money amounts are now decimals (e.g. `4.99`) and are always displayed with two
decimal places (e.g. `5.00`, `4.17`).

### Commands

- `group create GROUPNAME (list of names)` — define a group of people. The
  group name must be UPPERCASE, otherwise `Illegal command arguments` is
  printed.
- `group show GROUPNAME` — print the group's members, one per line, sorted. If
  the group doesn't exist, prints `Unknown group`.
- `[date] purchase Person itemName amount (GROUP)` — Person paid `amount` for
  `itemName` on behalf of everyone in `GROUP`. The amount is split evenly among
  the group's members (to 2 decimal places); if it doesn't divide evenly, the
  remaining cents are added one-by-one to the first members in alphabetical
  order. Every member of the group except Person ends up owing Person their
  share.

`help` now lists `balance, borrow, exit, group, help, purchase, repay`.

### Example

```
> group create BOYS (Elon, Bob, Chuck)
> group show NOTCREATEDGROUP
Unknown group
> group show BOYS
Bob
Chuck
Elon
> group create COFFEETEAM (Ann, Bob)
> purchase Bob coffee 10 (COFFEETEAM)
> balance close
Ann owes Bob 5.00
> repay Ann Bob 5.00
> balance close
No repayments
> group create FRIENDS (Ann, Bob, Chuck)
> purchase Elon chocolate 12.50 (FRIENDS)
> balance close
Ann owes Elon 4.17
Bob owes Elon 4.17
Chuck owes Elon 4.16
> exit
```

## Stage 3 — Happy birthday

Groups can now be built from an expression, not just a plain list of names,
and can be modified after creation.

### Commands

- `group create GROUPNAME (list of [+|-] names | GROUPS)` — (re)define a group.
  If a group with this name already exists, it is replaced. The group name
  must be UPPERCASE, otherwise `Illegal command arguments` is printed. The
  list may be empty, producing an empty group.
- `group add GROUPNAME (list of [+|-] names | GROUPS)` — add the evaluated
  names to an existing group. `Unknown group` if it doesn't exist.
- `group remove GROUPNAME (list of [+|-] names | GROUPS)` — remove the
  evaluated names from an existing group. `Unknown group` if it doesn't exist.
- `group show GROUPNAME` — print the group's members, one per line, sorted. If
  the group doesn't exist, prints `Unknown group`. If it exists but has no
  members, prints `Group is empty`.
- `[date] purchase Person itemName amount (list of [+|-] names | GROUPS)` —
  same as before, but the target can be any such expression. If it evaluates
  to no one, prints `Group is empty`.

### The `(list of [+|-] names | GROUPS)` expression

Each comma-separated entry may be a person's name or the name of an existing
group (groups expand to their current members), optionally prefixed with `+`
or `-`:

- entries with `+` or no sign are collected into an *additions* set
- entries with `-` are collected into a *removals* set
- the expression evaluates to *additions minus removals*

The resulting set of people is then applied to the command: it becomes the
group's members for `create`, is added to the group for `add`, is removed
from the group for `remove`, or is the set of people splitting a `purchase`.

### Example

```
> group create GIRLS (Ann, Diana)
> group create TEAM (+Bob, GIRLS, -Frank, Chuck)
> group show TEAM
Ann
Bob
Chuck
Diana
> 2020.10.20 purchase Diana flowers 15.65 (TEAM, Elon, -GIRLS)
> 2020.10.21 purchase Elon ChuckBirthdayGift 20.99 (TEAM, -Chuck)
> balance close
Ann owes Elon 7.00
Bob owes Diana 5.22
Bob owes Elon 7.00
Chuck owes Diana 5.22
Diana owes Elon 1.78
> group create SOMEGROUP (Bob, -Bob)
> group show SOMEGROUP
Group is empty
> exit
```

## Stage 4 — Secret Santa

The program is now a Spring Boot console application. Groups and money
operations (`borrow`/`repay`/`purchase`/`cashBack`) are stored in an H2 file
database (`Shared Expenses Tracker/testDB.mv.db`), so all data persists across
separate runs of the program.

### Commands

- `secretSanta GROUPNAME` — print a random gift-giving assignment for the
  group: one `"X gift to Y"` line per member, sorted by the gift-giver. No one
  gives a gift to themselves (for groups larger than 1 person), and gift pairs
  are never reciprocal (for groups larger than 2 people). `Unknown group` if
  the group doesn't exist; `Group is empty` if it has no members.
- `[date] cashBack Person itemName amount (list of [+|-] names | GROUPS)` —
  the reverse of `purchase`: `Person` ends up owing each member of the
  resulting set their share of `amount` (split the same way as `purchase`,
  i.e. evenly to 2 decimal places, with any remaining cents added one-by-one
  to the first members in alphabetical order). Think of it as a purchase with
  a negative value — the cashback is a commitment to repay, settled later with
  `repay`.
- `[date] writeOff` — delete all stored borrow/repay/purchase/cashBack
  operations dated on or before `date` (default: today).

`help` now lists `balance, borrow, cashBack, exit, group, help, purchase,
repay, secretSanta, writeOff`.

### Examples

```
> group create SOMESANTAGROUP (Gordon, Bob, Ann, Chuck, Elon, Diana, Foxy)
> secretSanta SOMESANTAGROUP
Ann gift to Gordon
Bob gift to Foxy
Chuck gift to Diana
Diana gift to Ann
Elon gift to Bob
Foxy gift to Elon
Gordon gift to Chuck
```

```
> borrow Ann Bob 1.00
> 3030.03.30 purchase Bob coffee 3.50 (Bob, Ann)
> writeOff
> balance close
No repayments
> 3030.03.30 balance close
Ann owes Bob 1.75
> 3030.03.30 writeOff
> 3030.03.30 balance close
No repayments
```

```
> group create TEAM (Bob, Ann, Frank, Chuck, Elon, Diana)
> 2020.12.25 cashBack YourCompany secretSantaGift 24.00 (TEAM)
> 2020.12.25 balance close
YourCompany owes Ann 4.00
YourCompany owes Bob 4.00
YourCompany owes Chuck 4.00
YourCompany owes Diana 4.00
YourCompany owes Elon 4.00
YourCompany owes Frank 4.00
```

## Stage 5 — Party time

### Commands

- `[date] balance [open|close] (list of [+|-] names | GROUPS)` — same as
  `balance [open|close]`, but only prints repayment lines where **both**
  people involved are in the evaluated set. If the expression evaluates to no
  one, prints `Group is empty`. If an entry looks like a group name (it's
  written in UPPERCASE) but no such group was ever created, prints `Group
  does not exist`.

### Example

```
> writeOff
> group create TEAM (Ann, Bob, Chuck, Diana, Elon, Frank)
> group create CAR (Diana, Elon)
> group create BUS (Ann, Bob, Chuck, Frank)
> purchase Chuck busTickets 5.25 (BUS, -Frank)
> purchase Elon fuel 25 (CAR, Frank)
> purchase Ann chocolate 2.99 (BUS, -Bob, CAR)
> purchase Diana soda 5.45 (TEAM, -Ann, -Chuck)
> purchase Frank bbq 29.90 (TEAM, CAR, BUS, -Frank, -Bob)
> cashBack YourCompany party 12 (TEAM, BUS)
> cashBack YourCompany tickets 3.50 (BUS)
> borrow Frank Bob 10
> repay Chuck Diana 20
> balance close
Ann owes Chuck 1.15
Ann owes Frank 6.89
Bob owes Chuck 1.75
Bob owes Diana 1.37
Chuck owes Frank 7.48
Diana owes Ann 0.60
Diana owes Chuck 20.00
Diana owes Elon 6.98
Diana owes Frank 6.11
Elon owes Ann 0.60
Frank owes Bob 10.00
Frank owes Elon 0.86
YourCompany owes Ann 2.88
YourCompany owes Bob 2.88
YourCompany owes Chuck 2.87
YourCompany owes Diana 2.00
YourCompany owes Elon 2.00
YourCompany owes Frank 2.87
> balance close (-Frank, CAR, Chuck)
Chuck owes Frank 7.48
Diana owes Ann 0.60
Diana owes Chuck 20.00
Diana owes Elon 6.98
Diana owes Frank 6.11
Elon owes Ann 0.60
```

## Stage 6 — Penny saved, penny earned

### Commands

- `[date] balancePerfect [open|close]` — same data as `balance [open|close]`,
  but the repayment lines are reduced to a minimal settlement: each person's
  net balance (total owed to them minus total owed by them) is preserved
  exactly, while the number of `"X owes Y amount"` lines is minimized by
  repeatedly settling the largest creditor against the largest debtor.
  Prints `No repayments` if everyone is even.

`help` now lists `balance, balancePerfect, borrow, cashBack, exit, group,
help, purchase, repay, secretSanta, writeOff`.

### Example

```
> writeOff
> borrow Bob Chuck 100
> borrow Chuck Diana 100
> borrow Chuck Bob 30
> borrow Diana Bob 100
> balance close
Bob owes Chuck 70.00
Chuck owes Diana 100.00
Diana owes Bob 100.00
> balancePerfect close
Chuck owes Bob 30.00
```
