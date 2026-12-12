package mcjty.lostcities.compat;

import cpw.mods.fml.common.registry.GameRegistry;
import mcjty.lostcities.legacy.LegacyState;
import mcjty.lostcities.legacy.LegacyStates;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Underground Biomes Constructs 0.9 uses the same rock index across its architectural shapes. */
final class UndergroundBiomesMasonry {
    private static final String MOD_ID = "UndergroundBiomes";
    private static final String STONE = "igneousStone";
    private static final String BRICK = "igneousStoneBrick";
    private static final int ANDESITE = 3;

    static LegacyState substitute(LegacyState original) {
        Block block = original.getBlock();
        int meta = original.meta;
        if (block == Blocks.stonebrick && meta == 0) {
            return find(BRICK, ANDESITE, original);
        }
        if (block == Blocks.stone) {
            return find(STONE, ANDESITE, original);
        }
        if (block == Blocks.stone_slab || block == Blocks.double_stone_slab) {
            int material = meta & 7;
            if (material != 0 && material != 5) return original;
            String family = material == 5 ? BRICK : STONE;
            boolean doubleSlab = block == Blocks.double_stone_slab;
            return find(family + (doubleSlab ? "FullSlab" : "HalfSlab"),
                    ANDESITE | (doubleSlab ? 0 : meta & 8), original);
        }
        if (block == Blocks.stone_brick_stairs) {
            // Each registered block contains two rock variants. Bit 3 selects the odd rock.
            return find("stairs.tile." + BRICK + ANDESITE / 2, (meta & 7) | ((ANDESITE & 1) << 3), original);
        }
        if (block == Blocks.cobblestone_wall && meta == 0) {
            return find("wall.tile." + BRICK, ANDESITE, original);
        }
        return original;
    }

    private static LegacyState find(String name, int meta, LegacyState fallback) {
        Block block = GameRegistry.findBlock(MOD_ID, name);
        return block == null || block == Blocks.air ? fallback : LegacyStates.state(block, meta);
    }

    private UndergroundBiomesMasonry() {}
}
