package aedifi.defense.book;

import aedifi.bene.api.module.ModuleId;
import aedifi.bene.api.service.Logging;
import io.papermc.paper.event.player.PlayerInsertLecternBookEvent;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Lectern;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.player.PlayerEditBookEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.jetbrains.annotations.Nullable;

public final class BookPatchListener implements Listener {
    private final Logging logging;
    private final ModuleId moduleId;
    private final BookPatchPolicy policy;
    private final BookPatcher patcher;

    public BookPatchListener(
            final Logging logging,
            final ModuleId moduleId,
            final BookPatchPolicy policy,
            final BookPatcher patcher) {
        this.logging = Objects.requireNonNull(logging, "logging");
        this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.patcher = Objects.requireNonNull(patcher, "patcher");
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBookEdit(final PlayerEditBookEvent event) {
        if (!policy.shouldPatchCreation(event.getPlayer()::hasPermission)) {
            return;
        }

        final BookMeta newBookMeta = event.getNewBookMeta();
        final BookPatcher.BookMetaPatchResult patchResult = patcher.patchBookMeta(newBookMeta);
        if (!patchResult.modified()) {
            return;
        }

        event.setNewBookMeta(newBookMeta);
        notifyPlayer(event.getPlayer());
        logPatch("book_creation", event.getPlayer(), patchResult.removedCount(), patchResult.removedActions());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onCreativeInventory(final InventoryCreativeEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!policy.shouldPatchCreation(player::hasPermission)) {
            return;
        }

        final PatchAccumulator accumulator = new PatchAccumulator();
        patchCreativeCursor(event, accumulator);
        patchCreativeCurrentItem(event, accumulator);

        if (!accumulator.modified) {
            return;
        }

        notifyPlayer(player);
        logPatch("book_creation_creative", player, accumulator.removedCount, accumulator.removedActions);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onLecternInsert(final PlayerInsertLecternBookEvent event) {
        if (!policy.shouldPatchCreation(event.getPlayer()::hasPermission)) {
            return;
        }

        final BookPatcher.ItemPatchResult patchResult = patcher.patchBookItem(event.getBook());
        if (!patchResult.modified()) {
            return;
        }

        event.setBook(requirePatchedItem(patchResult.patchedItem()));
        notifyPlayer(event.getPlayer());
        logPatch("book_creation_lectern", event.getPlayer(), patchResult.removedCount(), patchResult.removedActions());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerInteract(final PlayerInteractEvent event) {
        if (!policy.shouldPatchReading() || !isReadAction(event.getAction())) {
            return;
        }

        final Block clickedBlock = event.getClickedBlock();
        if (clickedBlock != null && clickedBlock.getType() == Material.LECTERN) {
            patchLecternRead(event.getPlayer(), clickedBlock);
            return;
        }

        patchHeldBookRead(event);
    }

    private static boolean isReadAction(final Action action) {
        return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
    }

    private void patchHeldBookRead(final PlayerInteractEvent event) {
        final EquipmentSlot hand = event.getHand();
        if (hand == null) {
            return;
        }

        final Player player = event.getPlayer();
        final ItemStack heldItem = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        final BookPatcher.ItemPatchResult patchResult = patcher.patchBookItem(heldItem);
        if (!patchResult.modified()) {
            return;
        }

        final ItemStack patchedItem = requirePatchedItem(patchResult.patchedItem());
        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(patchedItem);
        } else {
            player.getInventory().setItemInMainHand(patchedItem);
        }

        event.setCancelled(true);
        player.updateInventory();
        notifyPlayer(player);
        logPatch("book_reading_hand", player, patchResult.removedCount(), patchResult.removedActions());
    }

    private void patchLecternRead(final Player player, final Block lecternBlock) {
        if (!(lecternBlock.getState() instanceof Lectern lectern)) {
            return;
        }

        final BookPatcher.ItemPatchResult patchResult = patcher.patchBookItem(lectern.getInventory().getItem(0));
        if (!patchResult.modified()) {
            return;
        }

        lectern.getInventory().setItem(0, requirePatchedItem(patchResult.patchedItem()));
        lectern.update();
        notifyPlayer(player);
        logPatch("book_reading_lectern", player, patchResult.removedCount(), patchResult.removedActions());
    }

    private void patchCreativeCursor(final InventoryCreativeEvent event, final PatchAccumulator accumulator) {
        final BookPatcher.ItemPatchResult cursorPatch = patcher.patchBookItem(event.getCursor());
        if (!cursorPatch.modified()) {
            return;
        }
        event.setCursor(requirePatchedItem(cursorPatch.patchedItem()));
        accumulator.merge(cursorPatch);
    }

    private void patchCreativeCurrentItem(final InventoryCreativeEvent event, final PatchAccumulator accumulator) {
        final BookPatcher.ItemPatchResult currentPatch = patcher.patchBookItem(event.getCurrentItem());
        if (!currentPatch.modified()) {
            return;
        }
        event.setCurrentItem(requirePatchedItem(currentPatch.patchedItem()));
        accumulator.merge(currentPatch);
    }

    private void notifyPlayer(final Player player) {
        player.sendMessage(policy.playerMessage());
    }

    private void logPatch(
            final String context,
            final Player player,
            final int removedCount,
            final Set<ClickEvent.Action> removedActions) {
        final String actions = removedActions.stream()
                .map(action -> action.name().toLowerCase(Locale.ROOT))
                .sorted()
                .collect(Collectors.joining(","));

        logging.warn(
                moduleId.value(),
                "Sanitized " + removedCount + " click event(s) in " + context
                        + " for " + player.getName() + " (" + player.getUniqueId() + ")"
                        + " actions=[" + actions + "]");
    }

    private static ItemStack requirePatchedItem(@Nullable final ItemStack patchedItem) {
        return Objects.requireNonNull(patchedItem, "patchedItem");
    }

    private static final class PatchAccumulator {
        private boolean modified;
        private int removedCount;
        private final EnumSet<ClickEvent.Action> removedActions = EnumSet.noneOf(ClickEvent.Action.class);

        private void merge(final BookPatcher.ItemPatchResult result) {
            modified = true;
            removedCount += result.removedCount();
            removedActions.addAll(result.removedActions());
        }
    }
}
