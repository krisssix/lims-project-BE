package cz.mendelu.cenagrivet.domain.reservation;

import lombok.Data;

import java.util.List;

/**
 * Request object for defining recurrence rules when creating repeated
 * reservations.
 * Inspired by Google Calendar's simple recurrence options.
 */
@Data
public class RecurrenceRequest {
    /**
     * Type of recurrence: DAILY, WEEKLY, MONTHLY, YEARLY
     */
    private String recurrenceType;

    /**
     * Interval between occurrences (e.g., 1 = every day/week, 2 = every 2
     * days/weeks)
     */
    private Integer interval = 1;

    /**
     * End date (epoch millis). Events will generate up until this date.
     * Either 'until' or 'count' should be provided, not both.
     */
    private Long until;

    /**
     * Number of occurrences to generate.
     * Either 'until' or 'count' should be provided, not both.
     */
    private Integer count;

    /**
     * For WEEKLY recurrence: which days of the week (ISO-8601: 1=Mon, 7=Sun).
     * If empty, uses the day of the initial reservation.
     */
    private List<Integer> daysOfWeek;
}
