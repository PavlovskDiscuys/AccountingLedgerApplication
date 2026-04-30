#### Navigation Flow

```text
[LEVEL 1: HOME SCREEN]
    |
    |── (Command: ADD DEPOSIT)
    |               |
    |               |(User Input: Enter date (YYYY-MM-DD))
    |               |
    |               |(User Input: Enter time (HH:mm:ss))
    |               |
    |               |(User Input: What is this deposit for? (e.g., Payroll))
    |               |
    |               |(User Input: Who is the sender? (e.g., Employer Name))
    |               |
    |               |(User Input: Enter deposit amount ($))
    |               ---------------------------------------
    |
    |── (Command: MAKE PAYMENT)
    |               |
    |               |(User Input: Enter date (YYYY-MM-DD))
    |               |
    |               |(User Input: Enter time (HH:mm:ss))
    |               |
    |               |(User Input: What is this payment for? (e.g., Payroll))
    |               |
    |               |(User Input: Who did you pay? (e.g., Employer Name))
    |               |
    |               |(User Input: Enter payment amount ($))
    |               ---------------------------------------
    |
    |── (Command: DISPLAY TRANSACTIONS)
    |              |──(Command: DISPLAY ALL ENTRIES)
    |              |
    |              |──(Command: DISPLAY ALL DEPOSITS)
    |              |
    |              |──(Command: DISPLAY ALL PAYMENTS)
    |              |
    |              |──(Command: DISPLAY CUSTOMIZED REPORTS)
    |              |             |
    |              |             |──(Command: DISPLAY MONTH TO DATE)
    |              |             |
    |              |             |──(Command: DISPLAY PREVIOUS MONTH)
    |              |             |
    |              |             |──(Command: DISPLAY YEAR TO DATE)
    |              |             |
    |              |             |──(Command: DISPLAY PREVIOUS YEAR)
    |              |             |
    |              |             |──(Command: DISPLAY BY VENDOR)
    |              |             |
    |              |             |──(Command: BACK) -> DISPLAY TRANSACTIONS
    |              |
    |              |──(Command: BACK) -> HOME SCREEN
    |
    |── (Command: SHOWCASE)
    |               |
    |               |(Placards) Advance with Enter to read design intent and talking points
    |               |
    |               |(Code Spotlight) Prints Transaction.toString and explanation
    |               |
    |               |(Demo Chooser) 1) Step-through  2) Guided  0) Skip
    |               |
    |               |(Guided Demo Steps)
    |               |       |
    |               |       |── Step 1: D) Add Deposit (press Enter to create sample)
    |               |       |
    |               |       |── Step 2: P) Add Payment (press Enter to create sample)
    |               |       |
    |               |       |── Step 3: L) Show Ledger Preview (press Enter to view newest entries)
    |               |
    |               |(Demo Safety Mode) Optional demo file or demo-tagged entries with undo helper
    |               |
    |               |──(Command: BACK) -> HOME SCREEN
    |
    |
    |
    |── (Command: EXIT APP)
