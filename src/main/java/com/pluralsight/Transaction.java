package com.pluralsight;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public class Transaction {
    private final LocalDate date;
    private final LocalTime time;
    private final String description;
    private final String vendor;
    private final BigDecimal amount;

    public Transaction(LocalDate date, LocalTime time, String description, String vendor, BigDecimal amount) {
        this.date = date; // YYYY-MM-DD
        this.time = time; // HH:MM:SS
        this.description = description;
        this.vendor = vendor;
        this.amount = amount;
    }

    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public String getDescription() { return description; }
    public String getVendor() { return vendor; }
    public BigDecimal getAmount() { return amount; }

    @Override
    public String toString() {
        return date + "|" + time + "|" + description + "|" + vendor + "|" + amount.setScale(2);
    }
    //one line to write to transactions.csv

    //every transaction serialized the same way,
    // --- so reading/parsing code can rely on format

    // otherwise Crude (car.color + " " + car.year + " " + car.make + " ")
}
