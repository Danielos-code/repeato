package org.repeato.recorder;

import org.repeato.element.ElementLevel;
import org.repeato.element.ElementTree;
import org.repeato.element.SelectorCapture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * {@link ElementProbe} über einen {@link Executor} (`docs/plan.md` §36, S22). Das Budget zählt
 * ab dem Klick, nicht ab Suchbeginn: Nach einer Wartezeit in der Schlange hätte die Oberfläche
 * auf den Klick schon reagiert.
 */
public final class BackgroundElementProbe implements ElementProbe {

    private static final Logger log = LoggerFactory.getLogger(BackgroundElementProbe.class);

    static final long BUDGET_MS = 1000;

    private final ElementTree tree;
    private final Executor executor;
    private final Clock clock;

    public BackgroundElementProbe(ElementTree tree, Executor executor, Clock clock) {
        this.tree = tree;
        this.executor = executor;
        this.clock = clock;
    }

    @Override
    public Pending start(int x, int y) {
        long deadline = clock.millis() + BUDGET_MS;
        CompletableFuture<List<ElementLevel>> search =
                CompletableFuture.supplyAsync(() -> search(x, y, deadline), executor);
        return () -> await(search, deadline);
    }

    private List<ElementLevel> search(int x, int y, long deadline) {
        if (clock.millis() >= deadline) {
            return null;
        }
        return SelectorCapture.at(tree, x, y, () -> clock.millis() >= deadline).orElse(null);
    }

    private List<ElementLevel> await(CompletableFuture<List<ElementLevel>> search, long deadline) {
        try {
            return search.get(Math.max(0, deadline - clock.millis()), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            return null; // Budget aufgebraucht — der Schritt bleibt ein gewöhnlicher Klick
        } catch (ExecutionException e) {
            log.warn("Bedienelement unter dem Klick nicht ermittelbar, speichere gewöhnlichen Klick", e.getCause());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}
