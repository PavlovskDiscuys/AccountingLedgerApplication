package com.pluralsight;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * VaultLedger - a Fallout themed console ledger with a built-in presentation section.
 *
 * Stores transactions in transactions.csv using:
 * date|time|description|vendor|amount
 */
public class App {

    // SPEAK: File and persistence overview
    // SPEAK: This application stores every ledger entry in a single CSV file named "transactions.csv".
    // SPEAK: I chose a simple, stable filename to make the app predictable and easy to test and deploy.
    // SPEAK: Note that using one file is simple and reliable for a single-user demo, but concurrent access would need coordination.
    private static final Path transactionsFile = Paths.get("transactions.csv");

    // SPEAK: Date/time formatting rationale
    // SPEAK: We use ISO_LOCAL_DATE and ISO_LOCAL_TIME so the text is locale-independent and sorts naturally.
    // SPEAK: Having a single formatter for read/write ensures we don't accidentally write a format we can't parse later.
    // SPEAK: This reduces subtle bugs when reading the CSV back into Transaction objects.
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME;

    // SPEAK: Input handling and resource management
    // SPEAK: The app uses one Scanner for System.in to avoid multiple readers and resource leaks.
    // SPEAK: We keep it open for the app lifetime and close it only at exit to avoid breaking other input calls.
    private static final Scanner userInputScanner = new Scanner(System.in);

    public static void main(String[] args) {

        // SPEAK: Startup flow summary
        // SPEAK: First we show a themed welcome screen to orient the user and set the tone for the demo.
        // SPEAK: Then we ensure the transactions file exists, enter the interactive menu loop, and finally close resources.

        // Show a themed welcome screen to set context for the user.
        showStarterScreen();

        // Ensure the transactions file exists so subsequent reads/writes succeed.
        ensureTransactionsFileExists();

        // Enter the main menu loop and keep the program interactive until exit.
        runHomeLoop();

        // Close the scanner to release system resources when the app exits.
        userInputScanner.close();
    }

    // SPEAK: Welcome screen purpose
    // SPEAK: This small method centralizes the UI text so the presentation can highlight the app's theme.
    // SPEAK: It helps the user understand context before interacting with the ledger.
    private static void showStarterScreen() {
        System.out.println("================================================================");
        System.out.println("                      VAULTLEDGER TERMINAL                      ");
        System.out.println("                 Pip-Boy Interface - VaultTec Systems           ");
        System.out.println("================================================================");
        System.out.println("Welcome, Overseer. This terminal records vault credits and debits.");
        System.out.println("There is a Presentation section (S) that explains design choices.");
        System.out.println();
    }

    // SPEAK: File creation and failure policy
    // SPEAK: We proactively create the transactions file if it doesn't exist so later reads/writes won't fail.
    // SPEAK: If creation fails we exit because the app cannot reliably persist ledger data in that state.
    private static void ensureTransactionsFileExists() {
        try {
            if (!transactionsFile.toFile().exists()) {
                transactionsFile.toFile().createNewFile();
            }
        } catch (IOException e) {
            System.err.println("Unable to create transactions file: " + e.getMessage());
            System.exit(1);
        }
    }

    // SPEAK: Main interactive loop responsibilities
    // SPEAK: This loop prints the home menu, reads a command, and dispatches to handlers until the user exits.
    // SPEAK: Centralizing control here keeps the app flow easy to follow and makes testing menu behavior straightforward.
    private static void runHomeLoop() {
        boolean applicationRunning = true;

        while (applicationRunning) {
            printHomeMenu();
            String userChoice = userInputScanner.nextLine().trim().toUpperCase();

            switch (userChoice) {
                case "D":
                    handleAddDeposit();
                    break;
                case "P":
                    handleMakePayment();
                    break;
                case "L":
                    showLedgerScreen();
                    break;
                case "S":
                    showPresentationScreen();
                    break;
                case "X":
                    applicationRunning = false;
                    break;
                default:
                    System.out.println("Unknown option. Choose D, P, L, S, or X.");
            }
        }

        // SPEAK: Exit message
        // SPEAK: We print a friendly sign-off so the user knows the session ended cleanly.
        System.out.println("Signing off VaultLedger. Stay safe, Overseer.");
    }

    // SPEAK: Home menu layout
    // SPEAK: The menu is intentionally short and mnemonic to keep the demo fast and interactive.
    // SPEAK: Each option maps to a single responsibility to keep the UI predictable.
    private static void printHomeMenu() {
        System.out.println();
        System.out.println("[VAULTLEDGER] Home");
        System.out.println("D) Log Deposit (credit vault)");
        System.out.println("P) Log Payment (debit vault)");
        System.out.println("L) Open Ledger");
        System.out.println("S) Presentation / Showcase");
        System.out.println("X) Exit Terminal");
        System.out.print("Enter command: ");
    }

    // SPEAK: Deposit handler overview
    // SPEAK: This method prompts the user for transaction details and appends a deposit to the file.
    // SPEAK: It reports success or failure so the user knows whether the write succeeded.
    private static void handleAddDeposit() {
        System.out.println();
        System.out.println("[VAULTLEDGER] Log Deposit");
        Transaction transaction = promptForTransaction(true);
        if (transaction != null) {
            if (appendTransactionToFile(transaction)) {
                System.out.println("Deposit recorded to vault ledger.");
            } else {
                System.out.println("Failed to record deposit.");
            }
        }
    }

    // SPEAK: Payment handler overview
    // SPEAK: Similar to deposits but normalizes the amount to be negative for payments.
    // SPEAK: Keeping deposit/payment logic symmetric reduces accidental sign bugs.
    private static void handleMakePayment() {
        System.out.println();
        System.out.println("[VAULTLEDGER] Log Payment");
        Transaction transaction = promptForTransaction(false);
        if (transaction != null) {
            if (appendTransactionToFile(transaction)) {
                System.out.println("Payment recorded to vault ledger.");
            } else {
                System.out.println("Failed to record payment.");
            }
        }
    }

    // SPEAK: Transaction prompt and normalization
    // SPEAK: We collect description, vendor, and amount, then normalize the sign so deposits are positive and payments negative.
    // SPEAK: Time is captured to second precision to keep records human-readable while avoiding excessive precision.
    private static Transaction promptForTransaction(boolean isDeposit) {
        try {
            System.out.print("Description: ");
            String description = userInputScanner.nextLine().trim();

            System.out.print("Vendor: ");
            String vendor = userInputScanner.nextLine().trim();

            System.out.print("Amount (e.g. 123.45): ");
            String amountInput = userInputScanner.nextLine().trim();

            BigDecimal transactionAmount = new BigDecimal(amountInput);

            // Ensure deposits are positive and payments are negative for consistency.
            if (!isDeposit && transactionAmount.compareTo(BigDecimal.ZERO) > 0) {
                transactionAmount = transactionAmount.negate();
            } else if (isDeposit && transactionAmount.compareTo(BigDecimal.ZERO) < 0) {
                transactionAmount = transactionAmount.negate();
            }

            LocalDate transactionDate = LocalDate.now();

            // Truncate time to seconds by converting to seconds-of-day and back for readability.
            int secondsOfDay = LocalTime.now().toSecondOfDay();
            LocalTime transactionTime = LocalTime.ofSecondOfDay(secondsOfDay);

            return new Transaction(transactionDate, transactionTime, description, vendor, transactionAmount);
        } catch (Exception e) {
            System.out.println("Invalid input: " + e.getMessage());
            return null;
        }
    }

    // SPEAK: Appending transactions to disk
    // SPEAK: We open the file in append mode and write one line per transaction using Transaction.toString().
    // SPEAK: This is simple and effective for a demo, but it is not atomic; in production consider file locking or a database.
    private static boolean appendTransactionToFile(Transaction transaction) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(transactionsFile.toFile(), true))) {
            writer.write(transaction.toString());
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.err.println("Error writing transaction: " + e.getMessage());
            return false;
        }
    }

    // SPEAK: Loading transactions from disk
    // SPEAK: We read the file line-by-line, parse each pipe-delimited record, and skip malformed lines.
    // SPEAK: Returning an empty list when the file is missing keeps callers simple and avoids null checks.
    private static List<Transaction> loadAllTransactions() {
        List<Transaction> transactions = new ArrayList<>();

        if (!transactionsFile.toFile().exists()) {
            return transactions;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(transactionsFile.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                Transaction parsedTransaction = parseTransactionLine(line);
                if (parsedTransaction != null) {
                    transactions.add(parsedTransaction);
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading transactions: " + e.getMessage());
        }

        return transactions;
    }

    // SPEAK: Parsing a single CSV line
    // SPEAK: We split on pipe characters and use the shared formatters to parse date and time.
    // SPEAK: Any parse error returns null so the loader can continue processing the rest of the file.
    private static Transaction parseTransactionLine(String line) {
        String[] parts = line.split("\\|", -1);

        if (parts.length != 5) {
            return null;
        }

        try {
            LocalDate date = LocalDate.parse(parts[0], dateFormatter);
            LocalTime time = LocalTime.parse(parts[1], timeFormatter);
            String description = parts[2];
            String vendor = parts[3];
            BigDecimal amount = new BigDecimal(parts[4]);

            return new Transaction(date, time, description, vendor, amount);
        } catch (Exception e) {
            return null;
        }
    }

    // SPEAK: Ledger UI and filtering
    // SPEAK: The ledger screen offers quick filters: all entries, deposits only, payments only, and reports.
    // SPEAK: Filtering is done in-memory for simplicity; for large datasets consider server-side or indexed queries.
    private static void showLedgerScreen() {
        boolean inLedger = true;

        while (inLedger) {
            System.out.println();
            System.out.println("[VAULTLEDGER] Ledger");
            System.out.println("A) All Entries");
            System.out.println("D) Deposits Only");
            System.out.println("P) Payments Only");
            System.out.println("R) Reports");
            System.out.println("H) Return Home");
            System.out.print("Enter command: ");

            String ledgerChoice = userInputScanner.nextLine().trim().toUpperCase();

            switch (ledgerChoice) {
                case "A":
                    displayAllTransactions();
                    break;
                case "D":
                    displayDepositTransactions();
                    break;
                case "P":
                    displayPaymentTransactions();
                    break;
                case "R":
                    showReportsScreen();
                    break;
                case "H":
                    inLedger = false;
                    break;
                default:
                    System.out.println("Unknown option. Choose A, D, P, R, or H.");
            }
        }
    }

    // SPEAK: Display helpers
    // SPEAK: These methods load transactions and filter by sign to show deposits or payments.
    // SPEAK: Sorting is done so newest entries appear first, which is the most useful view for users.
    private static void displayAllTransactions() {
        List<Transaction> transactions = loadAllTransactions();
        printTransactionsNewestFirst(transactions);
    }

    private static void displayDepositTransactions() {
        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> depositTransactions = new ArrayList<>();
        for (Transaction transaction : allTransactions) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                depositTransactions.add(transaction);
            }
        }
        printTransactionsNewestFirst(depositTransactions);
    }

    private static void displayPaymentTransactions() {
        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> paymentTransactions = new ArrayList<>();
        for (Transaction transaction : allTransactions) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                paymentTransactions.add(transaction);
            }
        }
        printTransactionsNewestFirst(paymentTransactions);
    }

    // SPEAK: Purpose of this view
    // SPEAK: This method presents transactions in a compact, tabular layout so the audience can scan activity quickly.
    // SPEAK: I sort newest-first and format columns so the output reads like a simple table.
    private static void printTransactionsNewestFirst(List<Transaction> transactions) {
        Collections.sort(transactions, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction a, Transaction b) {
                int dateComparison = a.getDate().compareTo(b.getDate());
                if (dateComparison != 0) {
                    return -dateComparison; // reverse order for newest first
                }
                int timeComparison = a.getTime().compareTo(b.getTime());
                return -timeComparison; // reverse order for newest first
            }
        });

        // SPEAK: Empty-state handling
        // SPEAK: If there are no transactions we show a clear message so the user knows the ledger is empty.
        // SPEAK: This avoids printing an empty table and keeps the UI friendly during demos.
        if (transactions.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        // SPEAK: Column headings and visual separator
        // SPEAK: Fixed-width columns keep rows aligned even when descriptions vary in length.
        // SPEAK: The separator line helps the eye track across the row when presenting to a group.
        System.out.printf("%-12s %-8s %-30s %-20s %12s%n", "Date", "Time", "Description", "Vendor", "Amount");
        System.out.println("-------------------------------------------------------------------------------------------");

        // SPEAK: Row formatting choices
        // SPEAK: We truncate long text to preserve layout and format amounts to two decimals for clarity.
        // SPEAK: This loop demonstrates how each Transaction maps to a readable row in the ledger.
        for (Transaction transaction : transactions) {
            String dateText = transaction.getDate().toString();
            String timeText = transaction.getTime().toString();
            String descriptionText = truncate(transaction.getDescription(), 30);
            String vendorText = truncate(transaction.getVendor(), 20);
            String amountText = transaction.getAmount().setScale(2).toString();

            System.out.printf("%-12s %-8s %-30s %-20s %12s%n",
                    dateText, timeText, descriptionText, vendorText, amountText);
        }
    }

    // SPEAK: Why we truncate text
    // SPEAK: The truncate helper prevents long descriptions or vendor names from breaking the table layout.
    // SPEAK: It returns an empty string for nulls and appends an ellipsis when text is shortened so users know content was trimmed.
    private static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength - 3) + "...";
    }

    // SPEAK: Reports menu overview
    // SPEAK: The Reports screen offers common date ranges plus search options so users can explore the ledger quickly.
    // SPEAK: During the demo I use these presets to show how the same data can be sliced for different questions.
    private static void showReportsScreen() {
        boolean inReports = true;

        while (inReports) {
            System.out.println();
            System.out.println("[VAULTLEDGER] Reports");
            System.out.println("1) Month To Date");
            System.out.println("2) Previous Month");
            System.out.println("3) Year To Date");
            System.out.println("4) Previous Year");
            System.out.println("5) Search by Vendor");
            System.out.println("6) Custom Search");
            System.out.println("0) Back");
            System.out.print("Enter command: ");

            String reportChoice = userInputScanner.nextLine().trim();

            switch (reportChoice) {
                case "1":
                    reportMonthToDate();
                    break;
                case "2":
                    reportPreviousMonth();
                    break;
                case "3":
                    reportYearToDate();
                    break;
                case "4":
                    reportPreviousYear();
                    break;
                case "5":
                    reportSearchByVendor();
                    break;
                case "6":
                    reportCustomSearch();
                    break;
                case "0":
                    inReports = false;
                    break;
                default:
                    System.out.println("Unknown option. Choose 0-6.");
            }
        }
    }

    // SPEAK: Month-to-date logic
    // SPEAK: This report selects transactions from the first day of the current month through today.
    // SPEAK: It's useful to show current-month cashflow without needing custom dates.
    private static void reportMonthToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);   // first day of this month
        LocalDate endOfRange = now;                       // today
        runDateRangeReport(startOfMonth, endOfRange, "Month To Date");
    }

    // SPEAK: Previous month logic
    // SPEAK: This computes the full calendar month immediately before the current month.
    // SPEAK: Presenting full-month totals is a common accounting view and easy to explain.
    private static void reportPreviousMonth() {
        LocalDate now = LocalDate.now();
        LocalDate firstOfThisMonth = now.withDayOfMonth(1);       // first day of current month
        LocalDate lastOfPreviousMonth = firstOfThisMonth.minusDays(1); // last day of previous month
        LocalDate startOfPrevMonth = lastOfPreviousMonth.withDayOfMonth(1); // first day of previous month
        LocalDate endOfPrevMonth = lastOfPreviousMonth;                // last day of previous month
        runDateRangeReport(startOfPrevMonth, endOfPrevMonth, "Previous Month");
    }

    // SPEAK: Year-to-date logic
    // SPEAK: Year-to-date shows activity from January 1st through today to give a high-level view.
    // SPEAK: This is helpful for trend discussions during a demo.
    private static void reportYearToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfYear = now.withDayOfYear(1); // Jan 1 of this year
        LocalDate endOfRange = now;                   // today
        runDateRangeReport(startOfYear, endOfRange, "Year To Date");
    }

    // SPEAK: Previous year logic
    // SPEAK: This selects the full calendar year prior to the current one for historical comparison.
    // SPEAK: Use this when you want to compare last year's performance to the current year.
    private static void reportPreviousYear() {
        LocalDate startPrevYear = startOfPreviousYear(); // helper method
        LocalDate endPrevYear = endOfPreviousYear();     // helper method
        runDateRangeReport(startPrevYear, endPrevYear, "Previous Year");
    }

    // SPEAK: Vendor search behavior
    // SPEAK: This performs a case-insensitive substring match so users can find vendors quickly without exact spelling.
    // SPEAK: I intentionally keep the matching simple for the demo; in production you might add normalization or fuzzy matching.
    private static void reportSearchByVendor() {
        System.out.print("Vendor name to search: ");
        String vendorSearchInput = userInputScanner.nextLine().trim().toLowerCase();

        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> matchingTransactions = new ArrayList<>();

        for (Transaction transaction : allTransactions) {
            String vendorText = transaction.getVendor() == null ? "" : transaction.getVendor().toLowerCase();
            if (vendorText.contains(vendorSearchInput)) {
                matchingTransactions.add(transaction);
            }
        }

        System.out.println();
        System.out.println("Search results for vendor: " + vendorSearchInput);
        printTransactionsNewestFirst(matchingTransactions);
    }

    // SPEAK: Custom search UX and filters
    // SPEAK: The custom search lets the user combine date, description, vendor, and exact amount filters.
    // SPEAK: I parse inputs defensively and ignore invalid entries so the user can experiment without crashing the demo.
    private static void reportCustomSearch() {
        System.out.println();
        System.out.println("Custom Search - leave blank to skip a filter.");

        // Read raw inputs once so we can parse them into final filters.
        System.out.print("Start Date (YYYY-MM-DD): ");
        String startInput = userInputScanner.nextLine().trim();

        System.out.print("End Date (YYYY-MM-DD): ");
        String endInput = userInputScanner.nextLine().trim();

        System.out.print("Description (partial match): ");
        String descriptionInput = userInputScanner.nextLine().trim();

        System.out.print("Vendor (partial match): ");
        String vendorInput = userInputScanner.nextLine().trim();

        System.out.print("Amount (exact match, e.g. 123.45): ");
        String amountInput = userInputScanner.nextLine().trim();

        // Parse inputs into final filter variables and handle invalid entries gracefully.
        final LocalDate startDateFilter;
        if (startInput.isEmpty()) {
            startDateFilter = null;
        } else {
            LocalDate parsedStart;
            try {
                parsedStart = LocalDate.parse(startInput, dateFormatter);
            } catch (Exception e) {
                System.out.println("Invalid start date. Ignoring start date filter.");
                parsedStart = null;
            }
            startDateFilter = parsedStart;
        }

        final LocalDate endDateFilter;
        if (endInput.isEmpty()) {
            endDateFilter = null;
        } else {
            LocalDate parsedEnd;
            try {
                parsedEnd = LocalDate.parse(endInput, dateFormatter);
            } catch (Exception e) {
                System.out.println("Invalid end date. Ignoring end date filter.");
                parsedEnd = null;
            }
            endDateFilter = parsedEnd;
        }

        final String descriptionFilter = descriptionInput.isEmpty() ? null : descriptionInput.toLowerCase();
        final String vendorFilter = vendorInput.isEmpty() ? null : vendorInput.toLowerCase();

        final BigDecimal amountFilter;
        if (amountInput.isEmpty()) {
            amountFilter = null;
        } else {
            BigDecimal parsedAmount;
            try {
                parsedAmount = new BigDecimal(amountInput).setScale(2);
            } catch (Exception e) {
                System.out.println("Invalid amount. Ignoring amount filter.");
                parsedAmount = null;
            }
            amountFilter = parsedAmount;
        }

        // Load transactions and apply filters (filter = pick only items that match a condition).
        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> matchingTransactions = new ArrayList<>();

        for (Transaction t : allTransactions) {
            if (t == null) continue; // defensive

            // Date filter (inclusive = includes both start and end)
            LocalDate d = t.getDate();
            if (startDateFilter != null && (d == null || d.compareTo(startDateFilter) < 0)) continue;
            if (endDateFilter != null && (d == null || d.compareTo(endDateFilter) > 0)) continue;

            // Description filter (partial, case-insensitive)
            if (descriptionFilter != null) {
                String desc = t.getDescription() == null ? "" : t.getDescription().toLowerCase();
                if (!desc.contains(descriptionFilter)) continue;
            }

            // Vendor filter (partial, case-insensitive)
            if (vendorFilter != null) {
                String vend = t.getVendor() == null ? "" : t.getVendor().toLowerCase();
                if (!vend.contains(vendorFilter)) continue;
            }

            // Amount filter (exact match)
            if (amountFilter != null) {
                BigDecimal amt = t.getAmount();
                if (amt == null || amt.setScale(2).compareTo(amountFilter) != 0) continue;
            }

            // If we reach here, the transaction matches all provided filters.
            matchingTransactions.add(t);
        }

        // Present results
        System.out.println();
        System.out.println("Custom search results:");
        if (matchingTransactions.isEmpty()) {
            System.out.println("No transactions matched your filters.");
        } else {
            printTransactionsNewestFirst(matchingTransactions);
        }

        System.out.println();
        System.out.println("Press Enter to return to Reports.");
        userInputScanner.nextLine();
    }

    // SPEAK: Date-range report (read this block aloud before running the report).
    // SPEAK: "This shows all transactions between two dates, inclusive (inclusive = includes both the start and end day)."
    private static void runDateRangeReport(LocalDate start, LocalDate end, String title) {
        List<Transaction> allTransactions = loadAllTransactions();
        if (allTransactions == null) {
            allTransactions = new ArrayList<Transaction>();
        }

        List<Transaction> inRangeTransactions = new ArrayList<Transaction>();
        for (Transaction transaction : allTransactions) {
            if (transaction == null) continue;                 // defensive (skip if the item itself is missing)
            LocalDate d = transaction.getDate();
            if (d == null) continue;                           // defensive (skip if the date is missing)
            if (d.compareTo(start) < 0) continue;              // before start -> skip
            if (d.compareTo(end) > 0) continue;                // after end -> skip
            inRangeTransactions.add(transaction);
        }

        System.out.println();
        System.out.println(title + " — " + start.toString() + " through " + end.toString());
        System.out.println();

        if (inRangeTransactions.isEmpty()) {
            System.out.println("No transactions found for this date range.");
            return;
        }

        printTransactionsNewestFirst(inRangeTransactions);
    }

    // SPEAK: Date range helpers (paste these near your other static helpers).
    // SPEAK: "These compute the start and end dates for the previous month and previous year so callers don't need to guess the math."
    private static LocalDate startOfPreviousMonth() {
        LocalDate now = LocalDate.now();
        return now.withDayOfMonth(1).minusMonths(1); // first day of previous month
    }

    private static LocalDate endOfPreviousMonth() {
        LocalDate now = LocalDate.now();
        return now.withDayOfMonth(1).minusDays(1); // last day of previous month
    }

    private static LocalDate startOfPreviousYear() {
        LocalDate now = LocalDate.now();
        return now.withDayOfYear(1).minusYears(1); // Jan 1 of previous year
    }

    private static LocalDate endOfPreviousYear() {
        LocalDate now = LocalDate.now();
        return now.withDayOfYear(1).minusDays(1); // Dec 31 of previous year
    }

    // SPEAK: Presentation entry overview
    // SPEAK: "This short tour explains why the app is built this way, shows one clear code example, and runs a gentle live demo."
    // SPEAK: "We chose simplicity so the data is easy for anyone to read and recover (fix by hand) if needed."
    private static void showPresentationScreen() {
        System.out.println();
        System.out.println("================================================================");
        System.out.println("                      VAULTLEDGER EXHIBIT TOUR                   ");
        System.out.println("================================================================");
        System.out.println();

        String[] placards = new String[] {
                "Welcome to the VaultLedger exhibit: a compact console ledger designed to record financial events in a single, human-readable file.",
                "Design intent: keep the system simple and reliable so anyone can inspect the data directly; the file format is a single pipe-delimited line per transaction for deterministic parsing (deterministic = always the same format).",
                "Data model: each transaction stores date, time, description, vendor, and amount; this mirrors real-world receipts and makes reconciliation straightforward (reconciliation = matching records to receipts).",
                "Monetary handling: amounts use BigDecimal (BigDecimal = a Java type for precise money values) for precision and deposits are stored positive while payments are stored negative to make reporting and sums straightforward.",
                "Input flow: the app prompts for description, vendor, and amount, then timestamps the entry with the current date and time to preserve an audit trail (audit trail = a record of when things happened).",
                "File safety: the app appends (append = adds to the end) one line per transaction to avoid rewriting the whole file, which reduces the risk of accidental data loss during normal use.",
                "Display choices: ledger views show newest entries first and use fixed-width columns so the console output reads like a simple table for quick inspection.",
                "Reports: built-in ranges and a flexible custom search let you demonstrate common queries without editing the file.",
                "Error handling: parsing (parsing = code that reads and breaks a line into parts) is conservative and malformed lines are skipped so the UI remains responsive during a demo and the app never crashes on bad input.",
                "Simplicity: the implementation avoids advanced or compact APIs to keep the logic visible and explainable line-by-line during a short presentation.",
                "Extensibility notes: next steps could include a running balance column, edit/delete operations with safe file rewrite, or an export feature for spreadsheets."
        };

        for (int i = 0; i < placards.length; i++) {
            System.out.println();
            System.out.println("Placard " + (i + 1) + " of " + placards.length + ":");
            System.out.println();
            System.out.println(placards[i]);
            System.out.println();
            System.out.println("Press Enter to continue the tour.");
            userInputScanner.nextLine();
        }

        // SPEAK: Code spotlight introduction
        // SPEAK: "I'll show the Transaction.toString method — this is the one place that decides how a transaction is written as text (serialize = convert to text)."
        // SPEAK: "Read this aloud: it shows date, time, description, vendor, and amount formatted with two decimals (dollars and cents)."
        // SPEAK: "If asked 'Why show this?' say: 'Understanding this makes the rest of the app easy to follow.'"
        System.out.println();
        System.out.println("================================================================");
        System.out.println("                         CODE SPOTLIGHT                         ");
        System.out.println("================================================================");
        System.out.println();
        System.out.println("Describe / show one interesting piece of code that you wrote:");
        System.out.println();
        System.out.println("Below is the Transaction.toString method used to serialize a transaction to the file,");
        System.out.println("followed by a focused explanation you can read aloud or let the audience read.");
        System.out.println();

        String[] codeExcerpt = new String[] {
                "@Override",
                "public String toString() {",
                "    return date + \"|\" + time + \"|\" + description + \"|\" + vendor + \"|\" + amount.setScale(2);",
                "}"
        };

        for (String line : codeExcerpt) {
            System.out.println(line);
        }

        System.out.println();
        System.out.println("In-depth explanation (read this aloud or let the audience read):");
        System.out.println();

        System.out.println(
                "Why this method matters: this single-line serializer is the bridge between the in-memory Transaction object " +
                        "and the persistent CSV file; by producing a deterministic, pipe-delimited string we make the file both " +
                        "machine-parseable and human-readable, which simplifies debugging, manual inspection, and recovery."
        );
        System.out.println();

        System.out.println(
                "Why the exact format was chosen: using a fixed field order (date, time, description, vendor, amount) " +
                        "ensures every line has the same structure so parsing is simple and robust; the pipe character was chosen " +
                        "because it rarely appears in free-form text like descriptions or vendor names, reducing the need for escaping."
        );
        System.out.println();

        System.out.println(
                "Why amount.setScale(2) is used: monetary values must be precise and consistent; setting the scale to two " +
                        "decimal places guarantees a uniform representation (cents) across all entries, which avoids rounding surprises " +
                        "when comparing or summing values later."
        );
        System.out.println();

        System.out.println(
                "Why toString is preferred for serialization here: keeping serialization logic inside the model keeps the " +
                        "rest of the codebase simple — callers just call toString() and write the result to the file, which reduces " +
                        "duplication and the chance of inconsistent formats."
        );
        System.out.println();

        System.out.println(
                "Edge cases and safety: the parser intentionally treats malformed lines as ignorable so a single bad line won't " +
                        "crash the app; if you later need to support pipes in text fields, we can add quoting or a small escaping layer."
        );
        System.out.println();

        System.out.println("Press Enter to continue to the Demo options.");
        userInputScanner.nextLine();

        // SPEAK: Demo chooser narration
        // SPEAK: Explain the two demo modes: step-through for tight control, guided for a paced walkthrough with pauses.
        // SPEAK: Tell the audience what the demo will do so expectations are set: add deposit, add payment, preview ledger.
        System.out.println();
        System.out.println("================================================================");
        System.out.println("                         DEMO SHOWCASE                          ");
        System.out.println("================================================================");
        System.out.println();
        System.out.println("You can either step through the demo (press Enter to advance each action) or run a guided demo that pauses between steps.");
        System.out.println("The demo will perform: D) Add Deposit, P) Add Payment, L) Show Ledger (preview).");
        System.out.println();
        System.out.println("Choose demo mode: 1) Step-through  2) Guided (pauses between steps)  0) Skip demo");
        System.out.print("Enter choice: ");

        String demoChoice = userInputScanner.nextLine().trim();

        if ("1".equals(demoChoice) || "2".equals(demoChoice)) {
            // Both modes pause between steps to keep pace controlled for the presenter.
            runPresentationDemo(true);
        } else {
            System.out.println();
            System.out.println("Demo skipped. Press Enter to return to Home.");
            userInputScanner.nextLine();
        }

        // SPEAK: Summary & Q&A
        System.out.println();
        System.out.println("================================================================");
        System.out.println("                         SUMMARY & Q&A                          ");
        System.out.println("================================================================");
        System.out.println("Summary: VaultLedger favors clarity, deterministic file format, and safe parsing so the app is easy to explain and extend.");
        System.out.println();
        System.out.println("Q&A prep (short answers you can read if asked):");
        System.out.println("  • Why pipe-delimited? — Deterministic (always the same), human-readable, and unlikely to collide with normal text.");
        System.out.println("  • Why BigDecimal and setScale(2)? — Monetary precision and consistent cents representation.");
        System.out.println("  • What if a field contains a pipe? — We can add quoting/escaping (marking or wrapping special characters) or switch formats later.");
        System.out.println("  • How to extend? — Add fields to toString and update the loader; keep backward compatibility by versioning (versioning = tracking format changes) if needed.");
        System.out.println();
        System.out.println("End of exhibit tour. Press Enter to return to Home.");
        userInputScanner.nextLine();
    }

    // SPEAK: Run demo step 1 cue
    // SPEAK: Narrate that we are creating a deposit to demonstrate writing a positive amount to disk.
    // SPEAK: Pause to point out the serialized line appended to the file and mention the deterministic format.
    private static void runPresentationDemo(boolean pauseBetweenSteps) {
        // Step 1: Add Deposit
        System.out.println();
        System.out.println("Step 1 of 3: D) Add Deposit");
        System.out.println("Narration: We will add a deposit to demonstrate writing a positive amount to the ledger.");
        if (pauseBetweenSteps) {
            System.out.println("Press Enter to create a sample deposit entry.");
            userInputScanner.nextLine();
        }
        Transaction sampleDeposit = createSampleTransaction(true, "Vault Replenishment", "Vault-Tec Supply", "250.00");
        if (appendTransactionToFile(sampleDeposit)) {
            System.out.println("Deposit written: " + sampleDeposit.toString());
        } else {
            System.out.println("Failed to write deposit.");
        }

        // Step 2: Add Payment
        System.out.println();
        System.out.println("Step 2 of 3: P) Add Payment");
        System.out.println("Narration: Now we add a payment to demonstrate storing a negative amount for debits.");
        if (pauseBetweenSteps) {
            System.out.println("Press Enter to create a sample payment entry.");
            userInputScanner.nextLine();
        }
        Transaction samplePayment = createSampleTransaction(false, "RadAway Purchase", "Nuka-Pharm", "45.75");
        if (appendTransactionToFile(samplePayment)) {
            System.out.println("Payment written: " + samplePayment.toString());
        } else {
            System.out.println("Failed to write payment.");
        }

        // Step 3: Show Ledger Preview
        System.out.println();
        System.out.println("Step 3 of 3: L) Show Ledger (preview)");
        System.out.println("Narration: We will show a short preview of the newest entries so you can see the recent activity without scrolling the entire file.");
        if (pauseBetweenSteps) {
            System.out.println("Press Enter to display the ledger preview.");
            userInputScanner.nextLine();
        }

        List<Transaction> transactionsForPreview = loadAllTransactions();
        printTransactionsNewestFirst(transactionsForPreview);

        System.out.println();
        System.out.println("Demo complete. Press Enter to return to the presentation.");
        userInputScanner.nextLine();
    }

    // SPEAK: Sample transaction helper explanation
    // SPEAK: This helper builds demo transactions programmatically so you can show writes without typing live input.
    // SPEAK: Mention defensive parsing, sign normalization, and second-precision timestamps to keep demo data consistent.
    private static Transaction createSampleTransaction(boolean isDeposit, String description, String vendor, String amountText) {
        BigDecimal transactionAmount;
        try {
            // parse and ensure two decimal places for cents
            transactionAmount = new BigDecimal(amountText).setScale(2);
        } catch (Exception e) {
            // If parsing fails, fall back to zero so the demo can continue without crashing.
            transactionAmount = BigDecimal.ZERO.setScale(2);
        }

        // Normalize sign: deposits positive, payments negative.
        if (!isDeposit && transactionAmount.compareTo(BigDecimal.ZERO) > 0) {
            transactionAmount = transactionAmount.negate();
        } else if (isDeposit && transactionAmount.compareTo(BigDecimal.ZERO) < 0) {
            transactionAmount = transactionAmount.negate();
        }

        LocalDate transactionDate = LocalDate.now();

        // Truncate time to seconds by converting to seconds-of-day and back.
        int secondsOfDay = LocalTime.now().toSecondOfDay();
        LocalTime transactionTime = LocalTime.ofSecondOfDay(secondsOfDay);

        return new Transaction(transactionDate, transactionTime, description, vendor, transactionAmount);
    }
}
