# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

This is a Hyperskill/JetBrains Academy "Shared Expenses Tracker" educational project
(https://hyperskill.org/projects/142), written in Java 11. It's a CLI program that
tracks debts between people and reports who owes whom.

The project is organized into stages (lessons), each in its own directory under
`Shared Expenses Tracker/`:

- `Friends help friends` — core CLI loop, `borrow`/`repay`/`balance` commands
- `Gift groups` — named groups of people, `create`/`show` commands
- `Happy birthday` — group expressions with `+`/`-` exclusions
- `Secret Santa` — gift shuffling + persistence in a database, cashback
- `Party time` — splitting bills among groups using the database
- `Penny saved, penny earned` — debt-graph simplification (minimizing transaction count)

Each stage directory contains `task.html` (the stage's requirements/description) and
`task-info.yaml`/`task-remote-info.yaml` (Hyperskill metadata, not code).

## Where the actual code lives

The buildable/runnable code lives in `Shared Expenses Tracker/task/`:

- `Shared Expenses Tracker/task/src/splitter/Main.java` — entry point, package `splitter`
- `Shared Expenses Tracker/task/test/SharedBillsSplitterTest.java` — Hyperskill `hs-test`
  stage test (uses `StageTest`, `TestedProgram`, `SimpleTestCase`/`TestCase`)

This `task/` directory represents whichever stage is currently "active" — only one
stage's `src`/`test` exist as real source at a time (the rest just have `task.html`
descriptions of upcoming work).

`Shared Expenses Tracker/testDB.mv.d.mv.db` is an H2 database file used by the
database-backed stages (Secret Santa, Party time).

## Build system

This is a multi-module Gradle build driven by the `hyperskill` Gradle plugin.
`settings.gradle` walks the directory tree and auto-registers a Gradle module for
every directory containing `src/` or `test/`, sanitizing the path into a module name
(spaces/slashes → `_`, path separators → `-`). The active task module is therefore:

```
Shared_Expenses_Tracker-task
```

(from path `Shared Expenses Tracker/task`).

There is also a `util` module (shared test helpers, used as `testImplementation` by
every other module).

### Common commands

```bash
# Build everything
./gradlew build

# Run the program (reads commands from stdin until `exit`)
./gradlew :Shared_Expenses_Tracker-task:run

# Run the stage tests
./gradlew :Shared_Expenses_Tracker-task:test

# Run a single test class
./gradlew :Shared_Expenses_Tracker-task:test --tests "SharedBillsSplitterTest"

# List all available modules/tasks
./gradlew tasks --all
```

Note: `test.outputs.upToDateWhen { false }` is set, so tests always re-run.

## Architecture notes (current stage: "Friends help friends")

The program is an interactive REPL: read a line from stdin, parse it as
`[date] command [args...]`, execute, repeat until `exit`.

- **Date** is optional and formatted `yyyy.mm.dd`; defaults to the current day.
- **Commands**: `help`, `borrow`, `repay`, `balance`, `exit`.
  - `help` prints all command names, one per line, in natural sorted order
    (all lowercase).
  - `[date] borrow PersonOne PersonTwo amount` — PersonTwo lent `amount` to
    PersonOne; increases PersonOne's debt to PersonTwo.
  - `[date] repay PersonOne PersonTwo amount` — PersonOne repaid `amount` to
    PersonTwo; can overpay (reverses who owes whom).
  - `[date] balance [open|close]` — `close` (default) is the balance as of that
    date inclusive; `open` is the balance as of the first day of that month
    (i.e. the previous month's closing balance). Output is one line per
    debtor pair (only non-zero, net balances — a pair where the net is zero
    is omitted), sorted naturally first by debtor then by creditor, in the
    form `X owes Y amount`. If there's nothing to report, print
    `No repayments`.
- **Error handling**:
  - Unrecognized command → output starting with `Unknown command`.
  - Recognized command with bad/missing arguments → `Illegal command arguments`.

Later stages build on this same balance-tracking core by adding group definitions
(named/aliased sets of people with include/exclude semantics), database-backed
persistence of transactions, group-aware bill splitting, and a final post-processing
step that minimizes the number of settlement transactions for a given set of
balances.