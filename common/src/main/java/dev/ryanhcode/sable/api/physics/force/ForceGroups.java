package dev.ryanhcode.sable.api.physics.force;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/**
 * All default force groups
 */
public class ForceGroups {
    public static final ResourceKey<Registry<ForceGroup>> REGISTRY_KEY = ResourceKey.createRegistryKey(Sable.sablePath("force_groups"));
    public static final Registry<ForceGroup> REGISTRY = new RegistryBuilder<>(REGISTRY_KEY).sync(true).create();
    private static final DeferredRegister<ForceGroup> REGISTER = DeferredRegister.create(REGISTRY_KEY, Sable.MOD_ID);

    public static final DeferredHolder<ForceGroup, ForceGroup> GRAVITY = REGISTER.register("gravity", () -> new ForceGroup(Component.translatable("force_group.sable.gravity"), null, 0x216e55, false));
    public static final DeferredHolder<ForceGroup, ForceGroup> DRAG = REGISTER.register("drag", () -> new ForceGroup(Component.translatable("force_group.sable.drag"), null, 0x834f31, false));
    public static final DeferredHolder<ForceGroup, ForceGroup> LEVITATION = REGISTER.register("levitation", () -> new ForceGroup(Component.translatable("force_group.sable.levitation"), null, 0x734480, true));
    public static final DeferredHolder<ForceGroup, ForceGroup> BALLOON_LIFT = REGISTER.register("balloon_lift", () -> new ForceGroup(Component.translatable("force_group.sable.balloon_lift"), null, 0xd2643e, true));
    public static final DeferredHolder<ForceGroup, ForceGroup> PROPULSION = REGISTER.register("propulsion", () -> new ForceGroup(Component.translatable("force_group.sable.propulsion"), null, 0x5a7c9f, true));
    public static final DeferredHolder<ForceGroup, ForceGroup> LIFT = REGISTER.register("lift", () -> new ForceGroup(Component.translatable("force_group.sable.lift"), null, 0x8cb6c6, true));
    public static final DeferredHolder<ForceGroup, ForceGroup> MAGNETIC_FORCE = REGISTER.register("magnetic_force", () -> new ForceGroup(Component.translatable("force_group.sable.magnetic_force"), null, 0xe05343, false));

    public static void register(final IEventBus modBus) {
        modBus.addListener((NewRegistryEvent event) -> event.register(REGISTRY));
        REGISTER.register(modBus);
    }

    /**
     * The count of registered force groups
     */
    public static int count() {
        return REGISTRY.size();
    }
}
