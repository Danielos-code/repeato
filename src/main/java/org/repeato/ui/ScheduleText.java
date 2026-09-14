package org.repeato.ui;

import org.repeato.schedule.DailySchedule;
import org.repeato.schedule.OnceSchedule;
import org.repeato.schedule.ScheduleEntry;
import org.repeato.schedule.WeeklySchedule;

import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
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
}
