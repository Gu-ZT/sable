package dev.ryanhcode.sable.config;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.Nullable;

/**
 * Delegates Sable's in-game settings screen to AnvilLib's {@code ConfigScreenStyle.SIDEBAR} screen.
 */
public final class SubLevelSettingsScreen {
    public static final Component TITLE = Component.translatable("options.sable_menu");

    private SubLevelSettingsScreen() {
    }

    public static @Nullable Screen create(final Screen parent) {
        return ModList.get().getModContainerById(Sable.MOD_ID)
                .flatMap(container -> IConfigScreenFactory.getForMod(container.getModInfo())
                        .map(factory -> factory.createScreen(container, parent)))
                .orElse(null);
    }
}
