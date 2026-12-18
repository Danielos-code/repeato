package org.repeato.backend.atspi;

import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder;
import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.Properties;
import org.repeato.element.Element;
import org.repeato.element.ElementTree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/**
 * {@link ElementTree} über AT-SPI, die Linux-Barrierefreiheits-Schnittstelle
 * (`docs/plan.md` §35/§36). Die Adresse des Accessibility-Busses kommt per
 * {@code org.a11y.Bus.GetAddress} vom Session-Bus. Verbindungen werden beim ersten Bedarf
 * aufgebaut; scheitert das, verhält sich der Baum wie {@link ElementTree#NONE}, und der
 * nächste Aufruf versucht es erneut. Reine Übersetzung, keine Suchlogik.
 */
public final class AtSpiElementTree implements ElementTree, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(AtSpiElementTree.class);

    private static final String A11Y_BUS_NAME = "org.a11y.Bus";
    private static final String A11Y_BUS_PATH = "/org/a11y/bus";
    private static final String STATUS_INTERFACE = "org.a11y.Status";
    private static final String REGISTRY = "org.a11y.atspi.Registry";
    private static final String ROOT_PATH = "/org/a11y/atspi/accessible/root";

    private DBusConnection session;
    private DBusConnection accessibilityBus;

    @Override
    public boolean isAvailable() {
        return accessibilityBus() != null;
    }

    @Override
    public List<Element> applications() {
        DBusConnection bus = accessibilityBus();
        if (bus == null) {
            return List.of();
        }
        try {
            return new AtSpiElement(bus, REGISTRY, ROOT_PATH).children();
        } catch (RuntimeException e) {
            dropAccessibilityBus();
            throw e;
        }
    }

    @Override
    public boolean isAccessibilityEnabled() {
        DBusConnection s = session();
        if (s == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(AtSpiInterfaces.unwrap(statusProperties(s).Get(STATUS_INTERFACE, "IsEnabled")));
        } catch (RuntimeException e) {
            log.debug("org.a11y.Status.IsEnabled nicht lesbar", e);
            return false;
        }
    }

    @Override
    public void setAccessibilityEnabled(boolean enabled) {
        DBusConnection s = session();
        if (s == null) {
            throw new IllegalStateException("Session-Bus nicht erreichbar");
        }
        statusProperties(s).Set(STATUS_INTERFACE, "IsEnabled", enabled);
        log.info("Barrierefreiheit systemweit {}", enabled ? "eingeschaltet" : "ausgeschaltet");
    }

    private static Properties statusProperties(DBusConnection s) {
        try {
            return s.getRemoteObject(A11Y_BUS_NAME, A11Y_BUS_PATH, Properties.class);
        } catch (DBusException e) {
            throw new IllegalStateException("org.a11y.Bus nicht erreichbar", e);
        }
    }

    private synchronized DBusConnection session() {
        if (session == null) {
            try {
                session = DBusConnectionBuilder.forSessionBus().withShared(false).build();
            } catch (DBusException | RuntimeException e) {
                log.debug("Session-Bus nicht erreichbar", e);
                return null;
            }
        }
        return session;
    }

    private synchronized DBusConnection accessibilityBus() {
        if (accessibilityBus == null) {
            DBusConnection s = session();
            if (s == null) {
                return null;
            }
            try {
                String address = s.getRemoteObject(A11Y_BUS_NAME, A11Y_BUS_PATH, AtSpiInterfaces.A11yBus.class)
                        .GetAddress();
                accessibilityBus = DBusConnectionBuilder.forAddress(address).withShared(false).build();
                log.info("Accessibility-Bus verbunden");
            } catch (DBusException | RuntimeException e) {
                log.debug("Accessibility-Bus nicht erreichbar", e);
                return null;
            }
        }
        return accessibilityBus;
    }

    private synchronized void dropAccessibilityBus() {
        if (accessibilityBus != null) {
            accessibilityBus.disconnect();
            accessibilityBus = null;
        }
    }

    @Override
    public synchronized void close() throws IOException {
        dropAccessibilityBus();
        if (session != null) {
            session.close();
            session = null;
        }
    }
}
