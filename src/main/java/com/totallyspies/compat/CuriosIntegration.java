package com.totallyspies.compat;

import com.totallyspies.TotallySpies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Reflection-backed optional integration with Curios so wearable hand gadgets
 * work in Curios' slots when installed without requiring a hard dependency.
 * Populates a reused per-player, per-tick IdentityHashMap in a single snapshot pass
 * (via getEquippedCurios) so all 18+ render layers and tick handlers share O(1) lookups
 * with zero per-tick map allocations.
 */
public final class CuriosIntegration {
    private static final String CURIOS_MOD_ID = "curios";

    private static volatile Boolean loadedCache;
    private static volatile boolean initialized;
    private static volatile boolean available;
    private static Method getCuriosInventoryMethod;
    private static Method getEquippedCuriosMethod;
    private static Method findFirstCurioMethod;
    private static Method slotResultStackMethod;

    private static final ThreadLocal<Map<Integer, EntityTickCache>> PER_THREAD_CACHE =
            ThreadLocal.withInitial(HashMap::new);

    private CuriosIntegration() {
    }

    public static boolean isLoaded() {
        Boolean cached = loadedCache;
        if (cached != null) {
            return cached;
        }
        ModList modList = ModList.get();
        if (modList == null) {
            return false;
        }
        boolean loaded = modList.isLoaded(CURIOS_MOD_ID);
        loadedCache = loaded;
        return loaded;
    }

    public static boolean hasCurioEquipped(LivingEntity entity, Item item) {
        return findEquippedCurio(entity, item).isPresent();
    }

    public static Optional<ItemStack> findEquippedCurio(LivingEntity entity, Item item) {
        if (!(entity instanceof Player) || item == null || !isLoaded() || !ensureInitialized()) {
            return Optional.empty();
        }

        Level level = entity.level();
        if (level == null) {
            return queryReflectiveSingle(entity, item);
        }

        long gameTime = level.getGameTime();
        boolean clientSide = level.isClientSide;
        Map<Integer, EntityTickCache> cacheMap = PER_THREAD_CACHE.get();
        EntityTickCache entry = cacheMap.get(entity.getId());
        if (entry == null) {
            if (cacheMap.size() > 32) {
                cacheMap.clear();
            }
            entry = new EntityTickCache();
            cacheMap.put(entity.getId(), entry);
        }

        if (entry.gameTime != gameTime || entry.clientSide != clientSide) {
            entry.reset(gameTime, clientSide);
            if (getEquippedCuriosMethod != null) {
                snapshotAllEquipped(entity, entry);
            }
        }

        if (entry.snapshotted) {
            ItemStack cached = entry.items.get(item);
            return (cached == null || cached.isEmpty()) ? Optional.empty() : Optional.of(cached);
        }

        ItemStack cached = entry.items.get(item);
        if (cached != null) {
            return cached.isEmpty() ? Optional.empty() : Optional.of(cached);
        }

        Optional<ItemStack> result = queryReflectiveSingle(entity, item);
        entry.items.put(item, result.orElse(ItemStack.EMPTY));
        return result;
    }

    private static void snapshotAllEquipped(LivingEntity entity, EntityTickCache entry) {
        try {
            Object lazyOptionalObj = getCuriosInventoryMethod.invoke(null, entity);
            if (!(lazyOptionalObj instanceof LazyOptional<?> lazyOptional)) {
                entry.snapshotted = true;
                return;
            }
            Optional<?> handlerOpt = lazyOptional.resolve();
            if (handlerOpt.isEmpty()) {
                entry.snapshotted = true;
                return;
            }
            Object equippedObj = getEquippedCuriosMethod.invoke(handlerOpt.get());
            if (equippedObj instanceof IItemHandler itemHandler) {
                int slots = itemHandler.getSlots();
                for (int i = 0; i < slots; i++) {
                    ItemStack stack = itemHandler.getStackInSlot(i);
                    if (!stack.isEmpty()) {
                        entry.items.putIfAbsent(stack.getItem(), stack);
                    }
                }
                entry.snapshotted = true;
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            TotallySpies.LOGGER.debug("Curios snapshot failed; falling back to per-item lookup.", ex);
        }
    }

    private static Optional<ItemStack> queryReflectiveSingle(LivingEntity entity, Item item) {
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

    private static final class EntityTickCache {
        long gameTime = Long.MIN_VALUE;
        boolean clientSide;
        boolean snapshotted;
        final IdentityHashMap<Item, ItemStack> items = new IdentityHashMap<>(16);

        void reset(long gameTime, boolean clientSide) {
            this.gameTime = gameTime;
            this.clientSide = clientSide;
            this.snapshotted = false;
            this.items.clear();
        }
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
            try {
                getEquippedCuriosMethod = handlerClass.getMethod("getEquippedCurios");
            } catch (NoSuchMethodException ignored) {
                getEquippedCuriosMethod = null;
            }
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
