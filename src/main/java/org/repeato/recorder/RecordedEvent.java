package org.repeato.recorder;

import org.repeato.element.ElementLevel;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Ein Rohereignis samt dem, was die Aufnahme dazu erfasst hat. Beides gibt es nur bei
 * {@link RawEvent.MouseDownEvent}.
 *
 * @param thumbnail Klick-Screenshot (`docs/plan.md` §11) oder {@code null}
 * @param selector  Selektor des getroffenen Bedienelements (`docs/plan.md` §36) oder {@code null}
 */
public record RecordedEvent(RawEvent event, BufferedImage thumbnail, List<ElementLevel> selector) {
}
