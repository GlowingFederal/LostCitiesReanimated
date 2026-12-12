package mcjty.lostcities.compat;

import mcjty.lostcities.api.IChunkPrimerFactory;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.*;
import java.lang.invoke.*;
import java.util.*;

/** Optional boundary to BOP 7's actual terrain and structure instances; no provider classes are bundled. */
final class BopTerrain implements IChunkPrimerFactory {
    private final Random random;
    private final MethodHandle terrain,surface;
    private final Map<String,MapGenStructure> structures=new HashMap<>();
    BopTerrain(IChunkGenerator generator){
        try {
            Class<?> type = generator.getClass();
            random = (Random) NativeFields.instanceField(type, Random.class, "rand").get(generator);
            addStructure(generator, "stronghold", MapGenStronghold.class, "strongholdGenerator");
            addStructure(generator, "village", MapGenVillage.class, "villageGenerator");
            addStructure(generator, "mineshaft", MapGenMineshaft.class, "mineshaftGenerator");
            addStructure(generator, "temple", MapGenScatteredFeature.class, "scatteredFeatureGenerator");
            addStructure(generator, "monument", StructureOceanMonument.class, "oceanMonumentGenerator");
            addStructure(generator, "mansion", WoodlandMansion.class, "woodlandMansionGenerator");
            terrain=MethodHandles.lookup().unreflect(type.getMethod("setChunkAirStoneWater",int.class,int.class,ChunkPrimer.class)).bindTo(generator);
            surface=MethodHandles.lookup().unreflect(type.getMethod("replaceBlocksForBiome",int.class,int.class,ChunkPrimer.class,Biome[].class)).bindTo(generator);
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Unsupported Biomes O' Plenty terrain API",error);}
    }
    private void addStructure(IChunkGenerator generator, String feature, Class<? extends MapGenStructure> type,
                              String fieldName) throws ReflectiveOperationException {
        MapGenStructure structure = type.cast(NativeFields.instanceField(generator.getClass(), type, fieldName).get(generator));
        if (structure != null) structures.put(feature, structure);
    }
    private void seed(int x,int z){random.setSeed(x*341873128712L+z*132897987541L);}
    @Override public void fillChunk(int x,int z,ChunkPrimer primer){seed(x,z);try{terrain.invokeExact(x,z,primer);}catch(Throwable error){throw new IllegalStateException("BOP base terrain failed at "+x+","+z,error);}}
    @Override public boolean replaceSurface(int x,int z,ChunkPrimer primer,Biome[] biomes){seed(x,z);try{surface.invokeExact(x,z,primer,biomes);return true;}catch(Throwable error){throw new IllegalStateException("BOP biome surface failed at "+x+","+z,error);}}
    @Override public MapGenStructure getStructureGenerator(String feature){return structures.get(feature);}
    @Override public int getHeight(int x,int z,int localX,int localZ){ChunkPrimer primer=new ChunkPrimer();fillChunk(x,z,primer);for(int y=255;y>0;y--)if(primer.getBlockState(localX,y,localZ).getBlock()!=Blocks.AIR)return y;return 0;}
}
