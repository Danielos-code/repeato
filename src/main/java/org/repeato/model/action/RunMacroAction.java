package org.repeato.model.action;

/**
 * Ruft ein anderes Makro als Baustein auf (`docs/plan.md` §27). Das Untermakro läuft mit
 * seinen eigenen Koordinaten-Kopfdaten, aber den Wiedergabe-Optionen des Aufrufers, und genau
 * einmal — eine eigene Wiederholungszahl ist bewusst nicht vorgesehen.
 */
public class RunMacroAction extends Action {

    /**
     * Pfad relativ zum Makroverzeichnis, {@code /} als Trenner, mit Endung — dieselbe
     * Schreibweise wie {@code macroPath} in Zeitplänen.
     */
    public String macro;
}
