package org.repeato.element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nachgebauter Knoten eines Elementbaums für Tests ohne Accessibility-Bus (`docs/plan.md`
 * §36). Wird per Builder-Methoden zusammengesteckt und protokolliert ausgelöste Aktionen.
 */
public class FakeElement implements Element {

    private final String role;
    private final String name;
    private final Map<String, String> attributes = new LinkedHashMap<>();
    private final List<Element> children = new ArrayList<>();
    private final List<String> actions = new ArrayList<>();
    private boolean showing = true;
    private boolean active;
    private int activeQueriesLeft = Integer.MAX_VALUE;
    private Bounds bounds;
    private boolean actionSucceeds = true;
    private RuntimeException failure;

    /** Indizes der per {@link #doAction} ausgelösten Aktionen, in Aufrufreihenfolge. */
    public final List<Integer> performed = new ArrayList<>();

    public FakeElement(String role, String name) {
        this.role = role;
        this.name = name;
    }

    public FakeElement add(FakeElement... kids) {
        children.addAll(List.of(kids));
        return this;
    }

    public FakeElement attr(String key, String value) {
        attributes.put(key, value);
        return this;
    }

    public FakeElement hidden() {
        showing = false;
        return this;
    }

    /** Fenster mit Tastaturfokus. */
    public FakeElement active() {
        active = true;
        return this;
    }

    /** Wie {@link #active()}, verliert den Zustand aber nach {@code queries} Abfragen. */
    public FakeElement activeFor(int queries) {
        active = true;
        activeQueriesLeft = queries;
        return this;
    }

    public FakeElement bounds(int x, int y, int width, int height) {
        bounds = new Bounds(x, y, width, height);
        return this;
    }

    public FakeElement actions(String... names) {
        actions.addAll(List.of(names));
        return this;
    }

    public FakeElement actionFails() {
        actionSucceeds = false;
        return this;
    }

    /** Jeder Zugriff auf die Kinder wirft — simuliert ein Element, das inzwischen verschwunden ist. */
    public FakeElement broken() {
        failure = new IllegalStateException("Element verschwunden");
        return this;
    }

    @Override
    public String role() {
        return role;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Map<String, String> attributes() {
        return attributes;
    }

    @Override
    public boolean isShowing() {
        return showing;
    }

    @Override
    public boolean isActive() {
        return active && activeQueriesLeft-- > 0;
    }

    @Override
    public Bounds bounds() {
        return bounds;
    }

    @Override
    public List<Element> children() {
        if (failure != null) {
            throw failure;
        }
        return children;
    }

    @Override
    public List<String> actions() {
        return actions;
    }

    @Override
    public boolean doAction(int index) {
        performed.add(index);
        return actionSucceeds;
    }

    @Override
    public String toString() {
        return role + " \"" + name + "\"";
    }
}
