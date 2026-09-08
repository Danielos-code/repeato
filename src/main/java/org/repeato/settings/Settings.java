package org.repeato.settings;

/**
 * `~/.repeato/settings.json` (`docs/plan.md` §15) — hier bewusst nur die zwei Felder, die S8
 * (Autostart) funktional braucht. S9 erweitert diese Klasse um die übrigen §15-Felder
 * (Arbeitsverzeichnis, Hotkey-Belegung, Koordinatenmodus, …), gleicher Dateipfad, gleiches
 * Codec-Muster.
 */
public class Settings {

    public boolean autostartEnabled;
    public boolean startMinimizedToTray;
}
