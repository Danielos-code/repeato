package org.repeato.element;

import java.util.List;

/**
 * Nachgebauter Accessibility-Bus für Tests (`docs/plan.md` §36). Kann die Anwendungen erst
 * ab dem n-ten Abfragen liefern — so verhält sich Firefox, der seinen Zwischenspeicher
 * verzögert füllt (§35, Befund 2b).
 */
public class FakeElementTree implements ElementTree {

    private final List<Element> applications;
    private boolean available = true;
    private boolean accessibilityEnabled = true;
    private int emptyQueries;
    private RuntimeException failure;

    /** Anzahl der Aufrufe von {@link #applications()}. */
    public int queries;

    public FakeElementTree(Element... applications) {
        this.applications = List.of(applications);
    }

    public FakeElementTree unavailable() {
        available = false;
        return this;
    }

    public FakeElementTree accessibilityDisabled() {
        accessibilityEnabled = false;
        return this;
    }

    /** Die ersten {@code count} Abfragen liefern keine Anwendungen. */
    public FakeElementTree emptyFor(int count) {
        emptyQueries = count;
        return this;
    }

    public FakeElementTree failing(RuntimeException e) {
        failure = e;
        return this;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public List<Element> applications() {
        queries++;
        if (failure != null) {
            throw failure;
        }
        return queries <= emptyQueries ? List.of() : applications;
    }

    @Override
    public boolean isAccessibilityEnabled() {
        return accessibilityEnabled;
    }

    @Override
    public void setAccessibilityEnabled(boolean enabled) {
        accessibilityEnabled = enabled;
    }
}
