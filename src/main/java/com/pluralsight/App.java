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
 *
 * Comments are short and each explanatory line is crafted so you can read it quickly during a demo.
 */
public class App {

    // Path to the file that stores transactions; keep the filename simple and stable.
    private static final Path transactionsFile = Paths.get("transactions.csv");

    // Formatters for date and time strings used in the file for consistent parsing and display.
    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ISO_LOCAL_TIME;

    // Single scanner for console input to keep input handling simple and reuse resources.
    private static final Scanner userInputScanner = new Scanner(System.in);

    public static void main(String[] args) {
        // Show a themed welcome screen to set context for the user.
        showStarterScreen();

        // Ensure the transactions file exists so subsequent reads/writes succeed.
        ensureTransactionsFileExists();

        // Enter the main menu loop and keep the program interactive until exit.
        runHomeLoop();

        // Close the scanner to release system resources when the app exits.
        userInputScanner.close();
    }

    // Print a short Fallout-themed starter screen to give the app personality.
    private static void showStarterScreen() {
        System.out.println("================================================================");
        System.out.println("                      VAULTLEDGER TERMINAL                      ");
        System.out.println("                 Pip-Boy Interface - VaultTec Systems           ");
        System.out.println("================================================================");
        System.out.println("Welcome, Overseer. This terminal records vault credits and debits.");
        System.out.println("There is a Presentation section (S) that explains design choices.");
        System.out.println();
    }

    // Create the transactions file if it does not already exist to avoid later IO errors.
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

    // Main menu loop that shows the Home screen and responds to user commands.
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

        // Friendly sign-off message to close the session.
        System.out.println("Signing off VaultLedger. Stay safe, Overseer.");
    }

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

    // Prompt the user for description, vendor, and amount and return a Transaction.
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

    // Append a transaction to the CSV file using FileWriter in append mode for simplicity.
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

        if (transactions.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        System.out.printf("%-12s %-8s %-30s %-20s %12s%n", "Date", "Time", "Description", "Vendor", "Amount");
        System.out.println("-------------------------------------------------------------------------------------------");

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

    // Short helper to truncate long text so table columns remain aligned and readable.
    private static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength - 3) + "...";
    }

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

    // Month-to-date report that shows transactions from the first of the month to today.
    private static void reportMonthToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);
        LocalDate endOfRange = now;
        runDateRangeReport(startOfMonth, endOfRange, "Month To Date");
    }

    // Previous month report that covers the full calendar month before the current one.
    private static void reportPreviousMonth() {
        LocalDate now = LocalDate.now();
        LocalDate firstOfThisMonth = now.withDayOfMonth(1);
        LocalDate lastOfPreviousMonth = firstOfThisMonth.minusDays(1);
        LocalDate startOfPreviousMonth = lastOfPreviousMonth.withDayOfMonth(1);
        LocalDate endOfPreviousMonth = lastOfPreviousMonth;
        runDateRangeReport(startOfPreviousMonth, endOfPreviousMonth, "Previous Month");
    }

    // Year-to-date report from January 1st to today for a broader view.
    private static void reportYearToDate() {
        LocalDate now = LocalDate.now();
        LocalDate startOfYear = now.withDayOfYear(1);
        LocalDate endOfRange = now;
        runDateRangeReport(startOfYear, endOfRange, "Year To Date");
    }

    // Previous year report covering the full calendar year before the current one.
    private static void reportPreviousYear() {
        LocalDate now = LocalDate.now();
        LocalDate startOfPreviousYear = now.minusYears(1).withDayOfYear(1);
        LocalDate endOfPreviousYear = startOfPreviousYear.withDayOfYear(startOfPreviousYear.lengthOfYear());
        runDateRangeReport(startOfPreviousYear, endOfPreviousYear, "Previous Year");
    }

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

    // Run a date range report by selecting transactions between start and end inclusive.
    private static void runDateRangeReport(LocalDate start, LocalDate end, String title) {
        List<Transaction> allTransactions = loadAllTransactions();
        List<Transaction> inRangeTransactions = new ArrayList<>();

        for (Transaction transaction : allTransactions) {
            if (transaction.getDate().compareTo(start) < 0) {
                continue;
            }
            if (transaction.getDate().compareTo(end) > 0) {
                continue;
            }
            inRangeTransactions.add(transaction);
        }

        System.out.println();
        System.out.println(title + " (" + start + " to " + end + ")");
        printTransactionsNewestFirst(inRangeTransactions);
    }

}
