package com.pluralsight;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

// SPEAK: This is the Transaction class — a simple, immutable record representing one ledger entry.
// SPEAK: Say: "Transaction holds date, time, description, vendor, and amount — a single, self-contained value object."
// SPEAK: Say: "Fields are final so instances are stable and safe to pass around during the demo."

public class Transaction {

    // SPEAK: Explain the fields briefly and why they were chosen.
    // SPEAK: Say: "Date and time are stored separately to make sorting and filtering explicit and easy to explain."
    // SPEAK: Say: "Amount uses BigDecimal for monetary precision; description and vendor are free-form text."
    private final LocalDate date;
    private final LocalTime time;
    private final String description;
    private final String vendor;
    private final BigDecimal amount;

    public Transaction(LocalDate date, LocalTime time, String description, String vendor, BigDecimal amount) {
        // SPEAK: Construction note to read aloud.
        // SPEAK: Say: "The constructor assigns values directly. In production we'd validate non-null and sane ranges."
        // SPEAK: Say: "For this demo we keep construction simple so examples are predictable."
        this.date = date; // YYYY-MM-DD
        this.time = time; // HH:MM:SS
        this.description = description;
        this.vendor = vendor;
        this.amount = amount;
    }

    // SPEAK: Accessors explanation.
    // SPEAK: Say: "Getters expose read-only access so the object remains immutable."
    // SPEAK: Say: "We keep logic out of getters; presentation and reporting code handle formatting and calculations."
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public String getDescription() { return description; }
    public String getVendor() { return vendor; }
    public BigDecimal getAmount() { return amount; }

    // SPEAK: toString purpose and what to read aloud when showing the code.
    // SPEAK: Say: "toString serializes the transaction into a single pipe-delimited line for the CSV file."
    // SPEAK: Say: "We call amount.setScale(2) so every monetary value is written with two decimal places (cents)."
    @Override
    public String toString() {
        return date + "|" + time + "|" + description + "|" + vendor + "|" + amount.setScale(2);
    }

    // SPEAK: Quick one-liners to read after showing toString.
    // SPEAK: Say: "This single line is what gets written to transactions.csv."
    // SPEAK: Say: "Because every transaction is serialized the same way, the parser can read the file deterministically."

    // SPEAK: Robustness and future-proofing to close the segment.
    // SPEAK: Say: "The parser skips malformed lines so one bad record won't crash the app."
    // SPEAK: Say: "If we need to support pipes in text later, we can add escaping or a versioned field to the format."
}
