package mcjty.lostcities.dimensions.world;

import mcjty.lostcities.api.IChunkPrimerFactory;
import net.minecraft.world.*;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.IChunkProvider;

/** The terrain factory and biome manager are always owned by the world being constructed. */
public final class LostWorldTypeAdapter extends LostWorldType {
    private final String target;
    public LostWorldTypeAdapter(String target){super("lc_"+target,false);this.target=target;}
    private WorldType target(){for(WorldType type:WorldType.worldTypes)if(type!=null&&target.equals(type.getWorldTypeName()))return type;throw new IllegalArgumentException("Missing adapted world type "+target);}
    @Override public WorldChunkManager getChunkManager(World world){
        if (isFlatAdapter()) {
            return WorldType.FLAT.getChunkManager(world);
        }
        WorldType previous=world.getWorldInfo().getTerrainType();
        try{WorldType type=target();world.getWorldInfo().setTerrainType(type);return LostWorldFilteredBiomeProvider.wrap(world,type.getChunkManager(world));}finally{world.getWorldInfo().setTerrainType(previous);}
    }
    public boolean isFlatAdapter() {
        return WorldType.FLAT.getWorldTypeName().equals(target);
    }

    @Override
    public boolean isCustomizable() {
        return !isFlatAdapter() && super.isCustomizable();
    }

    @Override
    public double getHorizon(World world) {
        return isFlatAdapter() ? WorldType.FLAT.getHorizon(world) : super.getHorizon(world);
    }

    @Override
    public int getMinimumSpawnHeight(World world) {
        return isFlatAdapter() ? WorldType.FLAT.getMinimumSpawnHeight(world) : super.getMinimumSpawnHeight(world);
    }

    @Override public IChunkProvider getChunkGenerator(World world,String options){
        if (isFlatAdapter()) {
            mcjty.lostcities.LostCities.setup.getLogger().warn(
                    "Skipping Lost Cities generation for lc_flat in dimension {}. Using the native Superflat generator.",
                    world.provider.dimensionId);
            return WorldType.FLAT.getChunkGenerator(world, options);
        }
        WorldType previous=world.getWorldInfo().getTerrainType();IChunkProvider nativeGenerator;
        try{WorldType type=target();world.getWorldInfo().setTerrainType(type);nativeGenerator=type.getChunkGenerator(world,options);}finally{world.getWorldInfo().setTerrainType(previous);}
        if(!(nativeGenerator instanceof IChunkPrimerFactory))throw new IllegalArgumentException("Adapted world type "+target+" must implement the native Lost Cities IChunkPrimerFactory API");
        LostCityChunkGenerator generator=new LostCityChunkGenerator(world,world.getSeed());generator.otherGenerator=(IChunkPrimerFactory)nativeGenerator;return generator;
    }
}
