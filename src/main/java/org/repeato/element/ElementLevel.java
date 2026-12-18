package org.repeato.element;

/**
 * Eine Ebene eines Element-Selektors (`docs/plan.md` §36): Rolle und Name, wie AT-SPI sie
 * meldet, optional ergänzt um die HTML-{@code id}, die Firefox als Attribut mitliefert. Im
 * JSON ein kleines Objekt, damit Namen mit {@code >} oder {@code "} beim Editieren von Hand
 * nicht maskiert werden müssen.
 *
 * @param role Rolle exakt wie von AT-SPI gemeldet, z. B. {@code "push button"}
 * @param name zugänglicher Name; {@code null} passt nur auf einen leeren Namen
 * @param id   HTML-{@code id}; {@code null}, wenn sie nicht verglichen werden soll
 */
public record ElementLevel(String role, String name, String id) {
}
