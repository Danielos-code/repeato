package org.repeato.ui;

import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Klartext-Beschreibung eines Zeitplan-Eintrags (`docs/plan.md` §13) — reine Formatierung,
 * ohne Bildschirm testbar.
 *
 * <p>Mit S-UI3 nennt das Vorwarnfenster den Zeitplan („startet automatisch in 00:42 —
 * Zeitplan: täglich 07:30", Mockup 1d). Dieselben Bausteine standen bis dahin als private
 * Methoden in {@link ScheduleTableModel}; sie liegen jetzt hier, damit Tabelle, Vorwarnfenster
 * und später die Zeitplan-Übersicht (S-UI7) dieselbe Schreibweise verwenden.
 */
final class ScheduleText {

    /** „Nächster Lauf" für Einträge, denen eine Angabe fehlt (`docs/plan.md` §38). */
    static final String INCOMPLETE = "unvollständig";

    /**
     * Für den Fließtext des Vorwarnfensters wird das Datum deutsch geschrieben — die
     * Tabellenspalte bleibt bei der ISO-Form aus {@link #describeWhen}, weil dort nach Datum
     * sortiert gelesen wird.
     */
    private static final DateTimeFormatter GERMAN_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private ScheduleText() {
    }

    /** Einzeilige Beschreibung inklusive Uhrzeit — für Fließtext. */
    static String describe(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule once -> {
                String date = once.date == null ? "" : GERMAN_DATE.format(once.date);
                yield date.isEmpty() ? "einmalig " + entry.time : "einmalig " + date + " " + entry.time;
            }
            case DailySchedule ignored -> "täglich " + entry.time;
            case WeeklySchedule weekly -> {
                String days = describeWhen(weekly);
                yield days.isEmpty()
                        ? "wöchentlich " + entry.time
                        : "wöchentlich " + days + " · " + entry.time;
            }
        };
    }

    /** Typ-Spalte der Zeitplan-Tabelle. */
    static String typeLabel(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule ignored -> "EINMALIG";
            case DailySchedule ignored -> "TÄGLICH";
            case WeeklySchedule ignored -> "WÖCHENTLICH";
        };
    }

    /** „Wann"-Spalte der Zeitplan-Tabelle: Datum, Wochentage oder nichts. */
    static String describeWhen(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule once -> once.date == null ? "" : once.date.toString();
            case DailySchedule ignored -> "";
            case WeeklySchedule weekly -> weekly.daysOfWeek == null ? "" : weekly.daysOfWeek.stream()
                    .sorted()
                    .map(day -> day.getDisplayName(TextStyle.SHORT, Locale.GERMAN))
                    .collect(Collectors.joining(", "));
        };
    }

    /**
     * „Wiederholung"-Spalte der Zeitplan-Übersicht (Mockup 1e, S-UI7) — wie {@link #describe},
     * aber ohne Uhrzeit-Anteil, weil die Übersicht Uhrzeit bereits in eigenen Spalten
     * („Nächster Lauf"/„Letzter Lauf") zeigt.
     */
    static String repeatSummary(ScheduleEntry entry) {
        return switch (entry) {
            case OnceSchedule ignored -> "einmalig";
            case DailySchedule ignored -> "täglich";
            case WeeklySchedule weekly -> {
                String days = describeWhen(weekly);
                yield days.isEmpty() ? "wöchentlich" : "wöchentlich · " + days;
            }
        };
    }

    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("dd.MM.");

    /**
     * „Nächster Lauf"/„Letzter Lauf"-Spalten der Zeitplan-Übersicht (Mockup 1e, S-UI7) — die
     * Uhrzeit hängt der Aufrufer selbst an, wie bei {@link #describe}/{@link #describeWhen}
     * schon üblich. Innerhalb der laufenden Kalenderwoche (Montag–Sonntag, bezogen auf
     * {@code now}) mit Wochentags-Kürzel, sonst nur das Datum — deckt die drei
     * Mockup-Beispiele ab („heute"/„Mo. 16.09."/„20.09.").
     */
    static String relativeDate(ZonedDateTime target, ZonedDateTime now) {
        LocalDate targetDate = target.toLocalDate();
        LocalDate nowDate = now.toLocalDate();
        long diffDays = ChronoUnit.DAYS.between(nowDate, targetDate);
        if (diffDays == 0) {
            return "heute";
        }
        if (diffDays == -1) {
            return "gestern";
        }
        if (diffDays == 1) {
            return "morgen";
        }
        LocalDate monday = nowDate.with(DayOfWeek.MONDAY);
        LocalDate sunday = monday.plusDays(6);
        if (!targetDate.isBefore(monday) && !targetDate.isAfter(sunday)) {
            return targetDate.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.GERMAN)
                    + " " + DATE_ONLY.format(targetDate);
        }
        return DATE_ONLY.format(targetDate);
    }
}
