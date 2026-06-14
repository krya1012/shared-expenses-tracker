# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]

### Added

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
