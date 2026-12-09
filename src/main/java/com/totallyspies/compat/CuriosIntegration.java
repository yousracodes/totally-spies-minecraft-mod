package com.totallyspies.compat;

import com.totallyspies.TotallySpies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Reflection-backed optional integration with Curios so wearable hand gadgets
 * work in Curios' "hands" slot when installed without requiring a hard dependency.
 */
public final class CuriosIntegration {
    private static final String CURIOS_MOD_ID = "curios";

    private static boolean initialized;
    private static boolean available;
    private static Method getCuriosInventoryMethod;
    private static Method findFirstCurioMethod;
    private static Method slotResultStackMethod;

    private CuriosIntegration() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(CURIOS_MOD_ID);
    }

    public static boolean hasCurioEquipped(LivingEntity entity, Item item) {
        return findEquippedCurio(entity, item).isPresent();
    }

    public static Optional<ItemStack> findEquippedCurio(LivingEntity entity, Item item) {
        if (entity == null || !isLoaded() || !ensureInitialized()) {
            return Optional.empty();
        }

        try {
            Object lazyOptionalObj = getCuriosInventoryMethod.invoke(null, entity);
            if (!(lazyOptionalObj instanceof LazyOptional<?> lazyOptional)) {
                return Optional.empty();
            }
            Optional<?> handlerOpt = lazyOptional.resolve();
            if (handlerOpt.isEmpty()) {
                return Optional.empty();
            }
            Object slotResultOptObj = findFirstCurioMethod.invoke(handlerOpt.get(), item);
            if (!(slotResultOptObj instanceof Optional<?> slotResultOpt) || slotResultOpt.isEmpty()) {
                return Optional.empty();
            }
            Object stackObj = slotResultStackMethod.invoke(slotResultOpt.get());
            if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                return Optional.of(stack);
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            TotallySpies.LOGGER.debug("Curios lookup failed cleanly; falling back to vanilla slots.", ex);
        }
        return Optional.empty();
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return available;
        }
        initialized = true;
        try {
            Class<?> curiosApiClass = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Class<?> handlerClass = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Class<?> slotResultClass = Class.forName("top.theillusivec4.curios.api.SlotResult");

            getCuriosInventoryMethod = curiosApiClass.getMethod("getCuriosInventory", LivingEntity.class);
            findFirstCurioMethod = handlerClass.getMethod("findFirstCurio", Item.class);
            slotResultStackMethod = slotResultClass.getMethod("stack");
            available = true;
        } catch (ReflectiveOperationException ex) {
            TotallySpies.LOGGER.debug("Curios API classes not found; Curios integration disabled.", ex);
            available = false;
        }
        return available;
    }
}
