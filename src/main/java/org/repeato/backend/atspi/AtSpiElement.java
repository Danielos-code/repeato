package org.repeato.backend.atspi;

import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.DBusInterface;
import org.freedesktop.dbus.interfaces.Properties;
import org.freedesktop.dbus.types.UInt32;
import org.repeato.element.Bounds;
import org.repeato.element.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ein Element am Accessibility-Bus (`docs/plan.md` §36). Reine Übersetzung der
 * {@link Element}-Methoden in AT-SPI-Aufrufe (Architekturregel 4). Ein Objekt steht für einen
 * Suchlauf; Rolle und Name werden darin einmal abgefragt, weil die Suche sie je Knoten
 * mehrfach braucht.
 */
final class AtSpiElement implements Element {

    private static final String ACCESSIBLE = "org.a11y.atspi.Accessible";
    /** {@code ATSPI_STATE_ACTIVE} und {@code …_SHOWING} — Bits im ersten der beiden Zustandsfelder. */
    private static final int STATE_ACTIVE = 1;
    private static final int STATE_SHOWING = 25;
    private static final UInt32 COORD_TYPE_SCREEN = new UInt32(0);

    private final DBusConnection connection;
    private final String busName;
    private final String path;
    private String role;
    private String name;

    AtSpiElement(DBusConnection connection, String busName, String path) {
        this.connection = connection;
        this.busName = busName;
        this.path = path;
    }

    @Override
    public String role() {
        if (role == null) {
            role = accessible().GetRoleName();
        }
        return role;
    }

    @Override
    public String name() {
        if (name == null) {
            Object value = AtSpiInterfaces.unwrap(remote(Properties.class).Get(ACCESSIBLE, "Name"));
            name = value == null ? "" : value.toString();
        }
        return name;
    }

    @Override
    public Map<String, String> attributes() {
        return accessible().GetAttributes();
    }

    @Override
    public boolean isShowing() {
        return hasState(STATE_SHOWING);
    }

    @Override
    public boolean isActive() {
        return hasState(STATE_ACTIVE);
    }

    private boolean hasState(int bit) {
        List<UInt32> states = accessible().GetState();
        return !states.isEmpty() && (states.get(0).longValue() & (1L << bit)) != 0;
    }

    @Override
    public Bounds bounds() {
        try {
            AtSpiInterfaces.Extents e = remote(AtSpiInterfaces.Component.class).GetExtents(COORD_TYPE_SCREEN);
            return new Bounds(e.x, e.y, e.width, e.height);
        } catch (RuntimeException e) {
            return null; // Element ohne Component-Schnittstelle
        }
    }

    @Override
    public List<Element> children() {
        List<Element> children = new ArrayList<>();
        for (AtSpiInterfaces.ObjectRef ref : accessible().GetChildren()) {
            children.add(new AtSpiElement(connection, ref.busName, ref.path.getPath()));
        }
        return children;
    }

    @Override
    public List<String> actions() {
        try {
            AtSpiInterfaces.Action action = remote(AtSpiInterfaces.Action.class);
            int count = action.GetActions().size();
            List<String> names = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                names.add(action.GetName(i));
            }
            return names;
        } catch (RuntimeException e) {
            return List.of(); // Element ohne Action-Schnittstelle
        }
    }

    @Override
    public boolean doAction(int index) {
        return remote(AtSpiInterfaces.Action.class).DoAction(index);
    }

    private AtSpiInterfaces.Accessible accessible() {
        return remote(AtSpiInterfaces.Accessible.class);
    }

    private <I extends DBusInterface> I remote(Class<I> type) {
        try {
            return connection.getRemoteObject(busName, path, type);
        } catch (DBusException e) {
            throw new IllegalStateException("AT-SPI-Objekt nicht erreichbar: " + busName + path, e);
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AtSpiElement other && busName.equals(other.busName) && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(busName, path);
    }

    @Override
    public String toString() {
        return busName + path;
    }
}
