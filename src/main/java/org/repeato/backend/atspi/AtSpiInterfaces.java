package org.repeato.backend.atspi;

import org.freedesktop.dbus.DBusPath;
import org.freedesktop.dbus.Struct;
import org.freedesktop.dbus.annotations.DBusInterfaceName;
import org.freedesktop.dbus.annotations.Position;
import org.freedesktop.dbus.interfaces.DBusInterface;
import org.freedesktop.dbus.types.UInt32;
import org.freedesktop.dbus.types.Variant;

import java.util.List;
import java.util.Map;

/**
 * Die D-Bus-Schnittstellen von AT-SPI, soweit Repeato sie braucht (`docs/plan.md` §35/§36).
 * Methodennamen müssen exakt den D-Bus-Namen entsprechen, daher die Großschreibung.
 */
public final class AtSpiInterfaces {

    private AtSpiInterfaces() {
    }

    /** D-Bus-Properties kommen je nach Typ als {@link Variant} oder schon ausgepackt. */
    static Object unwrap(Object value) {
        return value instanceof Variant<?> variant ? variant.getValue() : value;
    }

    /** Am Session-Bus: liefert die Adresse des eigenen Accessibility-Busses. */
    @DBusInterfaceName("org.a11y.Bus")
    public interface A11yBus extends DBusInterface {
        String GetAddress();
    }

    @DBusInterfaceName("org.a11y.atspi.Accessible")
    public interface Accessible extends DBusInterface {
        List<ObjectRef> GetChildren();

        String GetRoleName();

        /** Zwei 32-Bit-Felder mit je einem Bit pro {@code AtspiStateType}. */
        List<UInt32> GetState();

        Map<String, String> GetAttributes();
    }

    @DBusInterfaceName("org.a11y.atspi.Component")
    public interface Component extends DBusInterface {
        /** @param coordType 0 = Bildschirm, 1 = Fenster */
        Extents GetExtents(UInt32 coordType);
    }

    @DBusInterfaceName("org.a11y.atspi.Action")
    public interface Action extends DBusInterface {
        /** Nur für die Anzahl: Der Name darin ist übersetzt („Klicken“), siehe {@link #GetName}. */
        List<ActionInfo> GetActions();

        /** Technischer, sprachunabhängiger Name, z. B. {@code click}. */
        String GetName(int index);

        boolean DoAction(int index);
    }

    /** {@code (so)}: Verweis auf ein Element — Busname der Anwendung plus Objektpfad. */
    public static final class ObjectRef extends Struct {
        @Position(0)
        public final String busName;
        @Position(1)
        public final DBusPath path;

        public ObjectRef(String busName, DBusPath path) {
            this.busName = busName;
            this.path = path;
        }
    }

    /** {@code (iiii)}: Rechteck. */
    public static final class Extents extends Struct {
        @Position(0)
        public final int x;
        @Position(1)
        public final int y;
        @Position(2)
        public final int width;
        @Position(3)
        public final int height;

        public Extents(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    /** {@code (sss)}: Name, Beschreibung, Tastenkürzel einer Aktion. */
    public static final class ActionInfo extends Struct {
        @Position(0)
        public final String name;
        @Position(1)
        public final String description;
        @Position(2)
        public final String keyBinding;

        public ActionInfo(String name, String description, String keyBinding) {
            this.name = name;
            this.description = description;
            this.keyBinding = keyBinding;
        }
    }
}
