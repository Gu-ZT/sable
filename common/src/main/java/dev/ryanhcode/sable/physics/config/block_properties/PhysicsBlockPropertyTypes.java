package dev.ryanhcode.sable.physics.config.block_properties;

import com.mojang.serialization.Codec;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * All default physics block properties
 */
public class PhysicsBlockPropertyTypes {
    public static final ResourceKey<Registry<PhysicsBlockPropertyType<?>>> REGISTRY_KEY = ResourceKey.createRegistryKey(Sable.sablePath("physics_block_properties"));
    public static final Registry<PhysicsBlockPropertyType<?>> REGISTRY = new RegistryBuilder<>(REGISTRY_KEY).sync(true).create();
    private static final DeferredRegister<PhysicsBlockPropertyType<?>> REGISTER = DeferredRegister.create(REGISTRY_KEY, Sable.MOD_ID);
    private static final AtomicInteger NEXT_ID = new AtomicInteger(0);

    /**
     * The mass of a block in [kpg]
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Double>> MASS = register("mass", Codec.DOUBLE, 1.0);
    /**
     * The optional 3d vector representing the principal inertia of the block
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Vec3>> INERTIA = register("inertia", Vec3.CODEC, null);
    /**
     * The volume of a block, used for buoyancy
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Double>> VOLUME = register("volume", Codec.DOUBLE, 1.0);
    /**
     * The restitution of a block
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Double>> RESTITUTION = register("restitution", Codec.DOUBLE, 0.0);
    /**
     * The friction multiplier of a block
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Double>> FRICTION = register("friction", Codec.DOUBLE, 1.0);
    /**
     * If this block is fragile
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Boolean>> FRAGILE = register("fragile", Codec.BOOL, false);
    /**
     * The floating material {@link Identifier} this block should have
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Identifier>> FLOATING_MATERIAL = register("floating_material", Identifier.CODEC, null);
    /**
     * The scale / multiplier of the effects caused by the floating material for this block
     */
    public static final DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<Double>> FLOATING_SCALE = register("floating_scale", Codec.DOUBLE, 1.0);

    public static void register(final IEventBus modBus) {
        modBus.addListener((NewRegistryEvent event) -> event.register(REGISTRY));
        REGISTER.register(modBus);
    }

    private static <T> DeferredHolder<PhysicsBlockPropertyType<?>, PhysicsBlockPropertyType<T>> register(final String path, final Codec<T> codec, final T defaultValue) {
        return REGISTER.register(path, () -> new PhysicsBlockPropertyType<>(NEXT_ID.getAndIncrement(), codec, defaultValue));
    }

    /**
     * The count of registered properties
     */
    public static int count() {
        return REGISTRY.size();
    }

    /**
     * Gets the codec for a property.
     *
     * @param id The id of the property
     * @return The codec for the property
     */
    public static Codec<Object> getPropertyCodec(final Identifier id) {
        final PhysicsBlockPropertyType<?> property = REGISTRY.getValue(id);

        if (property != null) {
            //noinspection unchecked
            return (Codec<Object>) property.codec;
        }

        throw new IllegalArgumentException("Unknown physics block property: %s".formatted(id));
    }

    /**
     * Gets a property type
     *
     * @param id The id of the property
     * @return The property type
     */
    public static PhysicsBlockPropertyType<?> getPropertyType(final Identifier id) {
        final PhysicsBlockPropertyType<?> property = REGISTRY.getValue(id);

        if (property != null) {
            return property;
        }

        throw new IllegalArgumentException("Unknown physics block property: %s".formatted(id));
    }

    public record PhysicsBlockPropertyType<T>(int id, Codec<T> codec, T defaultValue) {
    }
}
