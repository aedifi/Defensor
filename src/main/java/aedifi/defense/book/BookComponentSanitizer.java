package aedifi.defense.book;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

public final class BookComponentSanitizer {
    private final Set<ClickEvent.Action> filteredActions;

    public BookComponentSanitizer(final Set<ClickEvent.Action> filteredActions) {
        this.filteredActions = Set.copyOf(Objects.requireNonNull(filteredActions, "filteredActions"));
    }

    public SanitizationResult sanitize(final Component component) {
        Objects.requireNonNull(component, "component");
        final MutableStats stats = new MutableStats();
        final Component sanitized = sanitizeComponent(component, stats);
        return new SanitizationResult(
                sanitized,
                stats.modified,
                stats.removedCount,
                stats.removedActions);
    }

    private Component sanitizeComponent(final Component component, final MutableStats stats) {
        Component sanitized = component;

        final ClickEvent clickEvent = sanitized.clickEvent();
        if (clickEvent != null && filteredActions.contains(clickEvent.action())) {
            sanitized = sanitized.clickEvent((ClickEvent) null);
            stats.modified = true;
            stats.removedCount++;
            stats.removedActions.add(clickEvent.action());
        }

        final List<Component> children = sanitized.children();
        List<Component> patchedChildren = null;
        for (int index = 0; index < children.size(); index++) {
            final Component originalChild = children.get(index);
            final Component sanitizedChild = sanitizeComponent(originalChild, stats);
            if (sanitizedChild != originalChild) {
                if (patchedChildren == null) {
                    patchedChildren = new ArrayList<>(children);
                }
                patchedChildren.set(index, sanitizedChild);
            }
        }

        if (patchedChildren != null) {
            sanitized = sanitized.children(patchedChildren);
        }

        return sanitized;
    }

    public record SanitizationResult(
            Component component,
            boolean modified,
            int removedCount,
            Set<ClickEvent.Action> removedActions) {
        public SanitizationResult {
            component = Objects.requireNonNull(component, "component");
            removedActions = Set.copyOf(Objects.requireNonNull(removedActions, "removedActions"));
        }
    }

    private static final class MutableStats {
        private boolean modified = false;
        private int removedCount = 0;
        private final EnumSet<ClickEvent.Action> removedActions = EnumSet.noneOf(ClickEvent.Action.class);
    }
}
