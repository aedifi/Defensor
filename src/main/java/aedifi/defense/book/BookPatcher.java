package aedifi.defense.book;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;

public final class BookPatcher {
    private final BookComponentSanitizer sanitizer;

    public BookPatcher(final BookPatchPolicy policy) {
        this.sanitizer = new BookComponentSanitizer(Objects.requireNonNull(policy, "policy").filteredActions());
    }

    public BookMetaPatchResult patchBookMeta(final BookMeta bookMeta) {
        Objects.requireNonNull(bookMeta, "bookMeta");

        final List<Component> pages = bookMeta.pages();
        boolean modified = false;
        int removedCount = 0;
        final EnumSet<ClickEvent.Action> removedActions = EnumSet.noneOf(ClickEvent.Action.class);

        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            final Component originalPage = pages.get(pageIndex);
            final BookComponentSanitizer.SanitizationResult pageResult = sanitizer.sanitize(originalPage);
            if (!pageResult.modified()) {
                continue;
            }

            bookMeta.page(pageIndex + 1, pageResult.component());
            modified = true;
            removedCount += pageResult.removedCount();
            removedActions.addAll(pageResult.removedActions());
        }

        return new BookMetaPatchResult(modified, removedCount, removedActions);
    }

    public ItemPatchResult patchBookItem(@Nullable final ItemStack originalItem) {
        if (originalItem == null) {
            return ItemPatchResult.notModified();
        }

        final Material type = originalItem.getType();
        if (type != Material.WRITABLE_BOOK && type != Material.WRITTEN_BOOK) {
            return ItemPatchResult.notModified();
        }

        final ItemMeta itemMeta = originalItem.getItemMeta();
        if (!(itemMeta instanceof BookMeta bookMeta)) {
            return ItemPatchResult.notModified();
        }

        final BookMetaPatchResult metaPatch = patchBookMeta(bookMeta);
        if (!metaPatch.modified()) {
            return ItemPatchResult.notModified();
        }

        final ItemStack patchedItem = originalItem.clone();
        patchedItem.setItemMeta(bookMeta);
        return new ItemPatchResult(patchedItem, true, metaPatch.removedCount(), metaPatch.removedActions());
    }

    public record BookMetaPatchResult(
            boolean modified,
            int removedCount,
            Set<ClickEvent.Action> removedActions) {
        public BookMetaPatchResult {
            removedActions = Set.copyOf(Objects.requireNonNull(removedActions, "removedActions"));
        }
    }

    public record ItemPatchResult(
            @Nullable ItemStack patchedItem,
            boolean modified,
            int removedCount,
            Set<ClickEvent.Action> removedActions) {
        public ItemPatchResult {
            removedActions = Set.copyOf(Objects.requireNonNull(removedActions, "removedActions"));
            if (modified && patchedItem == null) {
                throw new IllegalArgumentException("patchedItem is required when modified is true.");
            }
        }

        public static ItemPatchResult notModified() {
            return new ItemPatchResult(null, false, 0, Set.of());
        }
    }
}
