package org.repeato.model;

/**
 * Monitor-Geometrie zum Aufnahmezeitpunkt bzw. zur Laufzeit. {@code index} ist die
 * einzige stabile Bildschirmkennung (Javas {@code GraphicsDevice}-IDs sind es nicht),
 * {@code x}/{@code y} sind Pixel im virtuellen Desktop.
 */
public record ScreenInfo(int index, boolean primary, int x, int y, int width, int height) {
}
