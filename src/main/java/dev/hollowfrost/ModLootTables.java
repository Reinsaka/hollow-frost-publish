package dev.hollowfrost;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Vanilla loot tables shipped by the mod. Chests only ever use these. */
public final class ModLootTables {
	private ModLootTables() {
	}

	public static final ResourceKey<LootTable> CITY_SUPPLY = create("chests/city_supply");
	public static final ResourceKey<LootTable> INDUSTRIAL_SUPPLY = create("chests/industrial_supply");
	public static final ResourceKey<LootTable> SHELTER_SUPPLY = create("chests/shelter_supply");
	public static final ResourceKey<LootTable> WILDERNESS_CACHE = create("chests/wilderness_cache");

	private static ResourceKey<LootTable> create(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(HollowFrost.MOD_ID, path));
	}
}
