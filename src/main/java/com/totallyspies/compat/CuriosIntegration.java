package com.totallyspies.compat;

import com.totallyspies.TotallySpies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Reflection-backed optional integration with Curios so wearable hand gadgets
 * work in Curios' "hands" slot when installed without requiring a hard dependency.
 * Results are cached per-player, per-tick on each thread so render layers and tick handlers
 * avoid repeating reflective lookups every frame.
 */
public final class CuriosIntegration {
    private static final String CURIOS_MOD_ID = "curios";

    private static volatile Boolean loadedCache;
    private static volatile boolean initialized;
    private static volatile boolean available;
    private static Method getCuriosInventoryMethod;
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
            return queryReflective(entity, item);
        }

        long gameTime = level.getGameTime();
        boolean clientSide = level.isClientSide;
        Map<Integer, EntityTickCache> cacheMap = PER_THREAD_CACHE.get();
        EntityTickCache entry = cacheMap.get(entity.getId());
        if (entry == null || entry.gameTime != gameTime || entry.clientSide != clientSide) {
            if (cacheMap.size() > 16) {
                cacheMap.clear();
            }
            entry = new EntityTickCache(gameTime, clientSide);
            cacheMap.put(entity.getId(), entry);
        } else {
            ItemStack cached = entry.items.get(item);
            if (cached != null) {
                return cached.isEmpty() ? Optional.empty() : Optional.of(cached);
            }
        }

        Optional<ItemStack> result = queryReflective(entity, item);
        entry.items.put(item, result.orElse(ItemStack.EMPTY));
        return result;
    }

    private static Optional<ItemStack> queryReflective(LivingEntity entity, Item item) {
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
        final long gameTime;
        final boolean clientSide;
        final IdentityHashMap<Item, ItemStack> items = new IdentityHashMap<>(16);

        EntityTickCache(long gameTime, boolean clientSide) {
            this.gameTime = gameTime;
            this.clientSide = clientSide;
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
