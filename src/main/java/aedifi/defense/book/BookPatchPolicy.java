package aedifi.defense.book;

import aedifi.bene.api.util.MessageUtil;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

public final class BookPatchPolicy {
    public static final String DEFAULT_EXEMPT_PERMISSION = "bene.defense.bp.exempt";
    public static final String DEFAULT_PLAYER_MESSAGE = "&cBP_ILLEGAL_STRING";

    private static final Set<ClickEvent.Action> DEFAULT_FILTERED_ACTIONS = Set.of(
            ClickEvent.Action.RUN_COMMAND,
            ClickEvent.Action.SUGGEST_COMMAND,
            ClickEvent.Action.OPEN_FILE,
            ClickEvent.Action.OPEN_URL);

    public enum BookPatchTrigger {
        CREATE,
        READ
    }

    private final Set<ClickEvent.Action> filteredActions;
    private final boolean checkBookCreation;
    private final boolean checkBookReading;
    private final String exemptPermission;
    private final Component playerMessage;

    public BookPatchPolicy(
            final Set<ClickEvent.Action> filteredActions,
            final boolean checkBookCreation,
            final boolean checkBookReading,
            final String exemptPermission,
            final String playerMessage) {
        Objects.requireNonNull(filteredActions, "filteredActions");
        Objects.requireNonNull(exemptPermission, "exemptPermission");
        Objects.requireNonNull(playerMessage, "playerMessage");

        final EnumSet<ClickEvent.Action> actionsCopy = filteredActions.isEmpty()
                ? EnumSet.noneOf(ClickEvent.Action.class)
                : EnumSet.copyOf(filteredActions);

        this.filteredActions = Collections.unmodifiableSet(actionsCopy);
        this.checkBookCreation = checkBookCreation;
        this.checkBookReading = checkBookReading;
        this.exemptPermission = exemptPermission;
        this.playerMessage = MessageUtil.component(playerMessage);
    }

    public static BookPatchPolicy defaults() {
        return new BookPatchPolicy(
                DEFAULT_FILTERED_ACTIONS,
                true,
                true,
                DEFAULT_EXEMPT_PERMISSION,
                DEFAULT_PLAYER_MESSAGE);
    }

    public Set<ClickEvent.Action> filteredActions() {
        return filteredActions;
    }

    public boolean shouldCheck(final BookPatchTrigger trigger) {
        return switch (trigger) {
            case CREATE -> checkBookCreation;
            case READ -> checkBookReading;
        };
    }

    public boolean shouldPatchCreation(final PermissionLookup permissionLookup) {
        Objects.requireNonNull(permissionLookup, "permissionLookup");
        return checkBookCreation && !permissionLookup.hasPermission(exemptPermission);
    }

    public boolean shouldPatchReading() {
        return checkBookReading;
    }

    public String exemptPermission() {
        return exemptPermission;
    }

    public Component playerMessage() {
        return playerMessage;
    }

    @FunctionalInterface
    public interface PermissionLookup {
        boolean hasPermission(String permissionNode);
    }
}
