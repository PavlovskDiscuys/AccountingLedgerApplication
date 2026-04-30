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

    // Path to the file that stores transactions; keep the filename simple and stable.
    // This file is the single persistent store for all ledger entries produced by the app.
    // Using a fixed filename simplifies testing and deployment but means multiple instances
    // of the app will share the same file and must coordinate access if run concurrently.
    private static final Path transactionsFile = Paths.get("transactions.csv");

    // SPEAK: Date/time formatting rationale
    // SPEAK: We use ISO_LOCAL_DATE and ISO_LOCAL_TIME so the text is locale-independent and sorts naturally.
    // SPEAK: Having a single formatter for read/write ensures we don't accidentally write a format we can't parse later.
    // SPEAK: This reduces subtle bugs when reading the CSV back into Transaction objects.

    // Formatters for date and time strings used in the file for consistent parsing and display.
    // ISO_LOCAL_DATE and ISO_LOCAL_TIME are chosen to produce locale-independent, sortable text.
    // Keeping a single formatter per type ensures read/write symmetry and reduces parsing errors.
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME;

    // SPEAK: Input handling and resource management
    // SPEAK: The app uses one Scanner for System.in to avoid multiple readers and resource leaks.
    // SPEAK: We keep it open for the app lifetime and close it only at exit to avoid breaking other input calls.

    // Single scanner for console input to keep input handling simple and reuse resources.
    // Reusing one Scanner avoids resource leaks and prevents conflicting reads from System.in.
    // Note: Scanner is closed at program exit; do not close it earlier or other input calls will fail.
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

    // Show a themed welcome screen to set context for the user.
    // This method centralizes UI text so it can be updated without touching logic.
    // It improves first-run clarity and gives the app a consistent tone for users.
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

    // Create the transactions file if it does not already exist to avoid later IO errors.
    // Ensures subsequent reads and writes succeed without requiring the caller to handle file creation.
    // If creation fails the app exits because it cannot reliably persist ledger data.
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

    // Main menu loop that shows the Home screen and responds to user commands.
    // Keeps the application interactive until the user explicitly chooses to exit.
    // All user-driven actions are dispatched from this loop to keep control flow centralized.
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

        // Friendly sign-off message to close the session.
        System.out.println("Signing off VaultLedger. Stay safe, Overseer.");
    }

    // SPEAK: Home menu layout
    // SPEAK: The menu is intentionally short and mnemonic to keep the demo fast and interactive.
    // SPEAK: Each option maps to a single responsibility to keep the UI predictable.

    // Print the Home menu options in a clear, themed layout to reduce cognitive load.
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

    // Handle adding a deposit by prompting the user and saving the transaction.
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

    // Handle making a payment by prompting the user and saving the transaction.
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

    // Prompt the user for description, vendor, and amount and return a Transaction.
    // Validates and normalizes the amount so deposits are positive and payments negative.
    // Captures current date/time with second precision to create reproducible, human-readable records.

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

    // Append a transaction to the CSV file using FileWriter in append mode for simplicity.
    // Writes a single line per transaction using the Transaction.toString() representation.
    // Using append mode is simple but does not provide atomicity; consider file locking for concurrency.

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

    // Load all transactions from the file into a list of Transaction objects.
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

    // Parse a single pipe-delimited line into a Transaction object and skip malformed lines.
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

    // Show the ledger menu where the user can view all, deposits, payments, or reports.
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

    // Display every transaction with newest entries first so recent activity is visible immediately.
    private static void displayAllTransactions() {
        List<Transaction> transactions = loadAllTransactions();
        printTransactionsNewestFirst(transactions);
    }

    // Display only deposit transactions by selecting positive amounts to audit incoming funds.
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

    // SPEAK: Sorting rationale
    // SPEAK: We sort in-memory by date and time, reversing comparisons so the newest entries appear first.
    // SPEAK: For the demo this is fast and keeps the most relevant information at the top of the list.

    // Display only payment transactions by selecting negative amounts to audit outgoing funds.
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
    // SPEAK: I sort newest entries first so recent activity appears at the top, and I truncate long text to keep columns aligned.
    // SPEAK: Rationale: fixed-width columns and truncation preserve readability during a live demo; the full text remains in the file.
    // SPEAK: If asked about performance: for small demo datasets in-memory sorting is fine; for very large files consider streaming or indexing.d

    // Print transactions sorted newest first with aligned columns for readability during the demo.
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

    // Short helper to truncate long text so table columns remain aligned and readable.
    private static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength - 3) + "...";
    }


    // SPEAK: Reports menu overview
    // SPEAK: The Reports screen offers common date ranges plus search options so users can explore the ledger quickly.
    // SPEAK: During the demo I use these presets to show how the same data can be sliced for different questions.

    // Reports screen with predefined ranges and a custom search option for flexible queries.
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

    // Month-to-date report that shows transactions from the first of the month to today.
    private static void reportMonthToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);
        LocalDate endOfRange = now;
        runDateRangeReport(startOfMonth, endOfRange, "Month To Date");
    }

    // SPEAK: Previous month logic
    // SPEAK: This computes the full calendar month immediately before the current month.
    // SPEAK: Presenting full-month totals is a common accounting view and easy to explain.

    // Previous month report that covers the full calendar month before the current one.
    private static void reportPreviousMonth() {
        LocalDate now = LocalDate.now();
        LocalDate firstOfThisMonth = now.withDayOfMonth(1);
        LocalDate lastOfPreviousMonth = firstOfThisMonth.minusDays(1);
        LocalDate startOfPreviousMonth = lastOfPreviousMonth.withDayOfMonth(1);
        LocalDate endOfPreviousMonth = lastOfPreviousMonth;
        runDateRangeReport(startOfPreviousMonth, endOfPreviousMonth, "Previous Month");
    }

    // SPEAK: Year-to-date logic
    // SPEAK: Year-to-date shows activity from January 1st through today to give a high-level view.
    // SPEAK: This is helpful for trend discussions during a demo.

    // Year-to-date report from January 1st to today for a broader view.
    private static void reportYearToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfYear = now.withDayOfYear(1);
        LocalDate endOfRange = now;
        runDateRangeReport(startOfYear, endOfRange, "Year To Date");
    }

    // SPEAK: Previous year logic
    // SPEAK: This selects the full calendar year prior to the current one for historical comparison.
    // SPEAK: Use this when you want to compare last year's performance to the current year.

    // Previous year report covering the full calendar year before the current one.
    private static void reportPreviousYear() {
        LocalDate now = LocalDate.now();
        LocalDate startOfPreviousYear = now.minusYears(1).withDayOfYear(1);
        LocalDate endOfPreviousYear = startOfPreviousYear.withDayOfYear(startOfPreviousYear.lengthOfYear());
        runDateRangeReport(startOfPreviousYear, endOfPreviousYear, "Previous Year");
    }

    // SPEAK: Vendor search behavior
    // SPEAK: This performs a case-insensitive substring match so users can find vendors quickly without exact spelling.
    // SPEAK: I intentionally keep the matching simple for the demo; in production you might add normalization or fuzzy matching.

    // Search by vendor using a case-insensitive substring match without explicit Locale usage.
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

    // Custom search that prompts for start date, end date, description, vendor, and amount.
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

        final String descriptionFilter = descriptionInput.isEmpty()
                ? null
                : descriptionInput.toLowerCase();

        final String vendorFilter = vendorInput.isEmpty()
                ? null
                : vendorInput.toLowerCase();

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

        // SPEAK: Filtering approach
        // SPEAK: I apply each active filter in sequence and skip transactions that fail any check.

        // Apply filters using explicit loops so the logic is easy to explain in one sentence each.
        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> filteredTransactions = new ArrayList<>();

        for (Transaction transaction : allTransactions) {

            // If a start date was provided, skip transactions before it.
            if (startDateFilter != null) {
                if (transaction.getDate().compareTo(startDateFilter) < 0) {
                    continue;
                }
            }

            // If an end date was provided, skip transactions after it.
            if (endDateFilter != null) {
                if (transaction.getDate().compareTo(endDateFilter) > 0) {
                    continue;
                }
            }

            // If a description filter was provided, require the description to contain it.
            if (descriptionFilter != null) {
                String transactionDescription = transaction.getDescription() == null ? "" : transaction.getDescription().toLowerCase();
                if (!transactionDescription.contains(descriptionFilter)) {
                    continue;
                }
            }

            // If a vendor filter was provided, require the vendor to contain it.
            if (vendorFilter != null) {
                String transactionVendor = transaction.getVendor() == null ? "" : transaction.getVendor().toLowerCase();
                if (!transactionVendor.contains(vendorFilter)) {
                    continue;
                }
            }

            // If an amount filter was provided, require an exact match to two decimal places.
            if (amountFilter != null) {
                BigDecimal transactionAmount = transaction.getAmount().setScale(2);
                if (transactionAmount.compareTo(amountFilter) != 0) {
                    continue;
                }
            }

            // Transaction passed all active filters, include it in results.
            filteredTransactions.add(transaction);
        }

        System.out.println();
        System.out.println("Custom search results:");
        printTransactionsNewestFirst(filteredTransactions);
    }

    // SPEAK: Presentation entry overview
    // SPEAK: "This short tour explains why the app is built this way, shows one clear code example, and runs a gentle live demo."
    // SPEAK: "We chose simplicity so the data is easy for anyone to read and recover (fix by hand) if needed."
    // SPEAK: "If asked about trade-offs: 'We prioritized clarity over advanced features; those can be added later.'"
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

        // SPEAK: Code excerpt to read
        // SPEAK: Read these lines exactly, then read the explanation that follows.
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

        // SPEAK: What this method does (short)
        // SPEAK: "This method turns a Transaction into one readable text line with five fields: date, time, description, vendor, amount."
        // SPEAK: "We write one line per transaction so anyone can open the file and understand each entry without special tools."
        // SPEAK: "If asked 'Why one line?' say: 'It keeps the file simple to read and easy to fix by hand.'"
        System.out.println(
                "Why this method matters: this single-line serializer is the bridge between the in-memory Transaction object " +
                        "and the persistent CSV file; by producing a deterministic, pipe-delimited string we make the file both " +
                        "machine-parseable and human-readable, which simplifies debugging, manual inspection, and recovery."
        );
        System.out.println();

        // SPEAK: Why the format and pipe character
        // SPEAK: "Fields are always in the same order so the reader code can split the line reliably (split = break the line into parts)."
        // SPEAK: "We use a pipe (|) because it rarely appears in normal descriptions or vendor names, which keeps parsing simple."
        // SPEAK: "If asked about pipes in text: 'We can add escaping (marking special characters) or quoting later; for the demo we assume normal text.'"
        System.out.println(
                "Why the exact format was chosen: using a fixed field order (date, time, description, vendor, amount) " +
                        "ensures every line has the same structure so parsing is simple and robust; the pipe character was chosen " +
                        "because it rarely appears in free-form text like descriptions or vendor names, reducing the need for escaping."
        );
        System.out.println();

        // SPEAK: Why amount.setScale(2)
        // SPEAK: "We force two decimal places so every money value looks like dollars and cents and compares cleanly."
        // SPEAK: "If asked about rounding: 'setScale(2) ensures consistent cents; for special rounding rules we would add a rounding mode (rounding mode = how to round numbers).' "
        System.out.println(
                "Why amount.setScale(2) is used: monetary values must be precise and consistent; setting the scale to two " +
                        "decimal places guarantees a uniform representation (cents) across all entries, which avoids rounding surprises " +
                        "when comparing or summing values later."
        );
        System.out.println();

        // SPEAK: Why serialization lives in the model
        // SPEAK: "Putting this code in Transaction means callers simply call toString() and write the result — no duplication (duplication = repeating the same code)."
        // SPEAK: "If asked about separation: 'For larger systems we might use a dedicated serializer (serializer = code that converts objects to text), but this keeps the demo simple and clear.'"
        System.out.println(
                "Why toString is preferred for serialization here: keeping serialization logic inside the model keeps the " +
                        "rest of the codebase simple — callers just call toString() and write the result to the file, which reduces " +
                        "duplication and the chance of inconsistent formats."
        );
        System.out.println();

        // SPEAK: Edge cases and safety — answer likely questions
        // SPEAK: "If a line is malformed (badly formed), the loader skips it so the app keeps running; this prevents one bad entry from crashing the demo."
        // SPEAK: "If you need stronger guarantees (atomic write = all-or-nothing write, concurrency = many users at once), we would add file locking (prevent others writing at the same time) or use a database in production."
        System.out.println(
                "Edge cases and safety: the parser intentionally treats malformed lines as ignorable so a single bad line won't " +
                        "crash the app; if you later need to support pipes in text fields, we can add quoting or a small escaping layer."
        );
        System.out.println();

        System.out.println("Press Enter to continue to the Demo options.");
        userInputScanner.nextLine();

        // SPEAK: Demo chooser narration
        // SPEAK: "Choose step-through for tight control or guided for a paced walkthrough. The demo will add a deposit, add a payment, then preview the ledger."
        // SPEAK: "If asked about timing: 'Guided mode pauses so you can inspect the file and ask questions between steps.'"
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
            // SPEAK: Demo start confirmation
            // SPEAK: "Starting guided demo. I will pause between steps so you can follow along and ask questions."
            // SPEAK: "If asked: 'Will the demo change real data?' — say: 'It writes sample lines to the same file used by the app; you can delete them after.'"
            runPresentationDemo(true);
        } else {
            System.out.println();
            System.out.println("Demo skipped. Press Enter to return to Home.");
            userInputScanner.nextLine();
        }

        // SPEAK: Summary & Q&A cue
        // SPEAK: "Summary: we favored clarity, consistent formatting, and safe parsing so the app is easy to explain and extend."
        // SPEAK: "If asked about next steps: mention running balance, edit/delete with safe rewrite, or moving to a database for concurrency (many users)."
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
    // SPEAK: "We will create a deposit to demonstrate writing a positive amount to the ledger. After the write, open transactions.csv and point to the new line."
    // SPEAK: "If asked: 'Is the write atomic (all-or-nothing)?' — say: 'No. Appending is simple and fine for demos; for production we'd add file locking (prevent others writing at the same time) or use a database.'"
    // SPEAK: "If asked: 'Will this corrupt data?' — say: 'No for single-user demos; concurrent writes need coordination which we would add for production.'"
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
            // SPEAK: "Open the file now and point to the line. Explain: date, time, description, vendor, amount (two decimals)."
        } else {
            System.out.println("Failed to write deposit.");
            // SPEAK: "If write fails, explain: we log the error and continue; in production we'd surface the failure and retry or alert."
        }

        // SPEAK: Run demo step 2 cue
        // SPEAK: "Next we add a payment to show how debits are stored as negative amounts and how that simplifies reporting."
        // SPEAK: "If asked: 'Why negative for payments?' — say: 'It makes summing deposits and payments straightforward: a simple sum gives the net balance.'"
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

        // SPEAK: Run demo step 3 cue
        // SPEAK: "Now show a short ledger preview to highlight newest-first ordering, truncation (shortening long text), and two-decimal formatting."
        // SPEAK: "If asked: 'How do you compute running balance?' — say: 'We can compute it by summing amounts in memory or persist it safely with a rewrite; both are straightforward additions.'"
        System.out.println();
        System.out.println("Step 3 of 3: L) Show Ledger (preview)");
        System.out.println("Narration: We will show a short preview of the newest entries so you can see the recent activity without scrolling the entire file.");
        if (pauseBetweenSteps) {
            System.out.println("Press Enter to display the ledger preview.");
            userInputScanner.nextLine();
        }

        List<Transaction> transactionsForPreview = loadAllTransactions();
        printLedgerPreview(transactionsForPreview, 5);

        System.out.println();
        System.out.println("Demo complete. Press Enter to return to the presentation.");
        userInputScanner.nextLine();
    }

    // SPEAK: Ledger preview purpose
    // SPEAK: "This prints the N most recent transactions in a neat table so the audience can scan dates, descriptions, and amounts quickly."
    // SPEAK: "We make a defensive copy (a separate list so we don't change the original) and sort in memory (in the program) so the original data is safe."
    // SPEAK: "If asked: 'Why truncate descriptions?' — say: 'Truncation (shortening) keeps columns aligned for readability; the full text is still in the file.'"
    private static void printLedgerPreview(List<Transaction> transactions, int previewCount) {
        // Defensive copy to avoid mutating caller list
        List<Transaction> copy = new ArrayList<Transaction>(transactions);

        // SPEAK: Sorting rationale
        // SPEAK: "We sort by date then time and reverse the comparison so newest entries appear first — that's the most useful view for users."
        // SPEAK: "If asked about performance: for small demo datasets this is fine; for large datasets we'd stream (process in parts) or index (pre-organize) instead of loading everything."
        Collections.sort(copy, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction a, Transaction b) {
                int dateComparison = a.getDate().compareTo(b.getDate());
                if (dateComparison != 0) {
                    return -dateComparison; // reverse for newest first
                }
                int timeComparison = a.getTime().compareTo(b.getTime());
                return -timeComparison; // reverse for newest first
            }
        });

        if (copy.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        System.out.printf("%-12s %-8s %-30s %-20s %12s%n", "Date", "Time", "Description", "Vendor", "Amount");
        System.out.println("-------------------------------------------------------------------------------------------");

        int shown = 0;
        for (Transaction transaction : copy) {
            System.out.printf("%-12s %-8s %-30s %-20s %12s%n",
                    transaction.getDate().toString(),
                    transaction.getTime().toString(),
                    truncate(transaction.getDescription(), 30),
                    truncate(transaction.getVendor(), 20),
                    transaction.getAmount().setScale(2).toString());
            shown++;
            if (shown >= previewCount) break;
        }

        if (copy.size() > previewCount) {
            System.out.println();
            System.out.println("Showing " + previewCount + " of " + copy.size() + " entries (newest first).");
            System.out.println("Open Ledger -> All to view the full list.");
        }
    }

    // SPEAK: Sample transaction helper explanation
    // SPEAK: "This builds demo transactions programmatically so you don't have to type during the demo; it is predictable and safe."
    // SPEAK: "If amount parsing fails we fall back to zero so the demo continues; in production we'd require correction instead."
    // SPEAK: "It also normalizes sign so deposits are positive and payments are negative, which makes sums straightforward."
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

    // SPEAK: Date-range report (read this block aloud before running the report).
    // SPEAK: "This shows all transactions between two dates, inclusive (inclusive = includes both the start and end day)."
    // SPEAK: "We load all transactions (List = a collection of items), filter by date, and print the results in newest-first order."
    private static void runDateRangeReport(LocalDate start, LocalDate end, String title) {
        // SPEAK: Load transactions and handle missing data (null = no value).
        // SPEAK: "We call loadAllTransactions() to get every saved transaction; if it returns null (no list), we treat it as empty so the app doesn't crash."
        List<Transaction> allTransactions = loadAllTransactions();
        if (allTransactions == null) {
            allTransactions = new ArrayList<Transaction>();
        }

        // SPEAK: Build the filtered list (filter = pick only items that match a condition).
        // SPEAK: "We iterate each transaction, check its date, and include it if the date is between start and end (inclusive)."
        List<Transaction> inRangeTransactions = new ArrayList<Transaction>();
        for (Transaction transaction : allTransactions) {
            if (transaction == null) continue;                 // defensive (skip if the item itself is missing)
            LocalDate d = transaction.getDate();
            if (d == null) continue;                           // defensive (skip if the date is missing)
            // compareTo: returns negative if d is before start, positive if after; we use it to test range
            if (d.compareTo(start) < 0) continue;              // before start -> skip
            if (d.compareTo(end) > 0) continue;                // after end -> skip
            inRangeTransactions.add(transaction);
        }

        // SPEAK: Print a clear header so non-coders understand what they see.
        // SPEAK: "We print the title and the date range so the audience knows exactly what was requested."
        System.out.println();
        System.out.println(title + " — " + start.toString() + " through " + end.toString());
        System.out.println();

        // SPEAK: Show results or a friendly message if none found.
        // SPEAK: "If no transactions match, we say so; otherwise we print them newest-first so recent activity is visible immediately."
        if (inRangeTransactions.isEmpty()) {
            System.out.println("No transactions found for this date range.");
            return;
        }

        // SPEAK: Print the transactions in newest-first order.
        // SPEAK: "We call printTransactionsNewestFirst (prints a List in a readable table). If your project uses printLedgerPreview instead, replace this call."
        printTransactionsNewestFirst(inRangeTransactions);

        // SPEAK: Closing answers to likely questions (read if asked).
        // SPEAK: "Inclusive (includes both dates). Null (no value) checks prevent crashes. For very large files we would stream (process in parts) instead of loading everything into memory (List)."
    }


}
