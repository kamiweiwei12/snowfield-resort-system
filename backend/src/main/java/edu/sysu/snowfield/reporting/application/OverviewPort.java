package edu.sysu.snowfield.reporting.application;

import java.time.LocalDate;
import java.util.List;

public interface OverviewPort {
    record Day(LocalDate date, long orders, String revenue, long bookedNights, long availableNights,
               long skiBooked, long skiUsed, long liftBooked, long liftUsed,
               long rentalSeconds, long capacitySeconds) {}

    List<Day> daily(LocalDate start, LocalDate end);
}
