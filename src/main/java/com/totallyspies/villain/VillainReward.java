package com.totallyspies.villain;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

public record VillainReward(int xp, int spyCredits, RegistryObject<Item> trophyItem) {
}
