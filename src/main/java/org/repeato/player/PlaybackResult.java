package org.repeato.player;

import java.util.List;

/**
 * Ergebnis eines {@link Player#play}-Aufrufs — kann über {@code repeatCount}/{@code
 * infiniteRepeat} mehrere Durchläufe umfassen (`docs/plan.md` §9, S5). {@code
 * actionsExecuted} ist die Summe über alle Durchläufe, {@code runsCompleted} die Anzahl
 * vollständig durchlaufener Wiederholungen. {@code warnings} nimmt u. a.
 * Bildschirm-Fallback-Meldungen auf (`docs/plan.md` §6), {@code log} die
 * Dry-Run-Protokollierung ("sendet aber keine echten Eingaben, sondern protokolliert nur",
 * `docs/plan.md` §9).
 */
public record PlaybackResult(PlaybackStatus status, int actionsExecuted, int runsCompleted,
                              List<String> warnings, List<String> log, String errorMessage) {
}
