package aedifi.defense;

import aedifi.bene.api.PluginContext;
import aedifi.bene.api.module.AbstractModule;
import aedifi.bene.api.module.ModuleId;
import aedifi.defense.book.BookPatchListener;
import aedifi.defense.book.BookPatchPolicy;
import aedifi.defense.book.BookPatcher;

public final class DefensorModule extends AbstractModule {
    private static final ModuleId MODULE_ID = ModuleId.of("defensor");

    @Override
    public ModuleId id() {
        return MODULE_ID;
    }

    @Override
    public boolean onEnable(final PluginContext context) {
        final BookPatchPolicy policy = BookPatchPolicy.defaults();
        final BookPatcher patcher = new BookPatcher(policy);
        context.events().registerListener(MODULE_ID, new BookPatchListener(context.logging(), MODULE_ID, policy, patcher));
        return true;
    }
}
