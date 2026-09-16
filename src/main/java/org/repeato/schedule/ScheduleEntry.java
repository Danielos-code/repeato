package org.repeato.schedule;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.LocalTime;
import java.time.OffsetDateTime;

/**
 * Ein geplanter Start (`docs/plan.md` §13). Anders als {@link org.repeato.model.action.Action}
 * (Architekturregel 3, offene Registry) ist das hier bewusst eine geschlossene Hierarchie —
 * es gibt genau die drei in §13 genannten Wiederholungsarten, keine weiteren sind vorgesehen.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = OnceSchedule.class, name = "ONCE"),
        @JsonSubTypes.Type(value = DailySchedule.class, name = "DAILY"),
        @JsonSubTypes.Type(value = WeeklySchedule.class, name = "WEEKLY"),
})
public sealed abstract class ScheduleEntry permits OnceSchedule, DailySchedule, WeeklySchedule {

    /** Identität innerhalb von {@code schedule.json} — anders als bei Makros kein Dateiname verfügbar. */
    public String id;

    /**
     * Pfad des Makros relativ zu {@code Store.macrosRoot()}, als String statt {@link
     * java.nio.file.Path} — Jacksons Standard-Konverter für {@code Path} rundläuft über eine
     * {@code file:}-URI und macht daraus einen absoluten, CWD-abhängigen Pfad.
     */
    public String macroPath;

    public LocalTime time;

    /** Vom {@link Scheduler} beim Auslösen respektiert — pausierte Einträge lösen nichts aus. */
    public boolean active = true;

    /** Vom {@link Scheduler} nach jedem ausgelösten Lauf gesetzt; {@code null} = noch nie gelaufen. */
    public OffsetDateTime lastRunAt;
}
