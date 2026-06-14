# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]

### Added

- Stage 6 ("Penny saved, penny earned"): `[date] balancePerfect [open|close]`
  — minimizes the number of repayment lines while preserving everyone's net
  balance, by repeatedly settling the largest creditor against the largest
  debtor.
- Stage 5 ("Party time"): `[date] balance [open|close] (list of [+|-] names |
  GROUPS)` — the `balance` command now accepts an optional filter expression;
  only repayment lines where both people are in the evaluated set are
  printed. Prints `Group is empty` if the expression evaluates to no one, or
  `Group does not exist` if an entry looks like a group name (UPPERCASE) but
  was never created.
- Stage 4 ("Secret Santa"): the program is now a Spring Boot console
  application backed by an H2 file database, so groups and money operations
  persist across separate runs. New commands: `secretSanta GROUPNAME` (prints
  a random, non-reciprocal, no-self-gift assignment of group members),
  `[date] cashBack Person itemName amount (list of [+|-] names | GROUPS)` (the
  reverse of `purchase` — `Person` ends up owing each member their share), and
  `[date] writeOff` (deletes all stored money operations dated on/before
  `date`, default today).
- Stage 3 ("Happy birthday"): `group add`/`group remove` for modifying
  existing groups, and an expression syntax `(list of [+|-] names | GROUPS)`
  for `group create`/`add`/`remove` and `purchase` — entries may be person
  names or other group names, optionally prefixed with `+` (add) or `-`
  (remove), and groups expand to their current members. Re-creating a group
  with an existing name replaces it. Groups can be empty; `group show` and
  `purchase` print `Group is empty` in that case.
- Stage 2 ("Gift groups"): `group create`/`group show` commands for managing
  named groups of people, and `[date] purchase Person itemName amount
  (GROUP)` to split a purchase evenly among a group's members (spreading any
  rounding remainder across the first members in alphabetical order). Money
  amounts are now decimals, displayed with two decimal places.
- Stage 1 ("Friends help friends"): a text-based REPL with `help`, `borrow`,
  `repay`, `balance [open|close]`, and `exit` commands. Tracks per-pair debts
  over time and reports outstanding repayments, sorted naturally by debtor
  then creditor.
- `README.md` describing how to build/run/test the project and the current
  stage's commands.
