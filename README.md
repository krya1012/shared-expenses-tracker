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
