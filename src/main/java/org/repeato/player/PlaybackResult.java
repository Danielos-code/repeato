package org.repeato.player;

import java.util.List;

/**
 * Ergebnis eines {@link Player#play}-Durchlaufs. {@code warnings} nimmt u. a.
 * Bildschirm-Fallback-Meldungen auf (`docs/plan.md` §6), {@code log} die
 * Dry-Run-Protokollierung ("sendet aber keine echten Eingaben, sondern protokolliert nur",
 * `docs/plan.md` §9).
 */
public record PlaybackResult(PlaybackStatus status, int actionsExecuted, List<String> warnings,
                              List<String> log, String errorMessage) {
}
