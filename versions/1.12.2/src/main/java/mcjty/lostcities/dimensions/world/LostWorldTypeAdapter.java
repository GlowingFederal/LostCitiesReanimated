package mcjty.lostcities.dimensions.world;

import mcjty.lostcities.api.IChunkPrimerFactory;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.IChunkGenerator;

public class LostWorldTypeAdapter extends LostWorldType {

    public LostWorldTypeAdapter(String other) {
        super("lc_" + other);
        this.otherWorldtype = other;
    }

    private final String otherWorldtype;
    private WorldType target(){for(WorldType type:WorldType.WORLD_TYPES)if(type!=null&&otherWorldtype.equals(type.getName()))return type;throw new IllegalArgumentException("Missing adapted world type "+otherWorldtype);}
    public boolean isFlatAdapter() {
        return WorldType.FLAT.getName().equals(otherWorldtype);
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

    @Override
    public int getSpawnFuzz(net.minecraft.world.WorldServer world, net.minecraft.server.MinecraftServer server) {
        return isFlatAdapter() ? WorldType.FLAT.getSpawnFuzz(world, server) : super.getSpawnFuzz(world, server);
    }

    @Override
    public BiomeProvider getBiomeProvider(World world) {
        return isFlatAdapter() ? WorldType.FLAT.getBiomeProvider(world) : super.getBiomeProvider(world);
    }

    @Override public IChunkGenerator getChunkGenerator(World world,String options){
        if (isFlatAdapter()) {
            mcjty.lostcities.LostCities.setup.getLogger().warn(
                    "Skipping Lost Cities generation for lc_flat in dimension {}. Using the native Superflat generator.",
                    world.provider.getDimension());
            return WorldType.FLAT.getChunkGenerator(world, options);
        }
        WorldType previous=world.getWorldInfo().getTerrainType();IChunkGenerator nativeGenerator;
        try{WorldType type=target();world.getWorldInfo().setTerrainType(type);nativeGenerator=type.getChunkGenerator(world,options);}finally{world.getWorldInfo().setTerrainType(previous);}
        if(!(nativeGenerator instanceof IChunkPrimerFactory))throw new IllegalArgumentException("Adapted world type "+otherWorldtype+" must implement IChunkPrimerFactory");
        return new LostCityChunkGenerator(world,(IChunkPrimerFactory)nativeGenerator);
    }
    @Override protected BiomeProvider getInternalBiomeProvider(World world){
        WorldType previous=world.getWorldInfo().getTerrainType();
        try{WorldType type=target();world.getWorldInfo().setTerrainType(type);return type.getBiomeProvider(world);}finally{world.getWorldInfo().setTerrainType(previous);}
    }
}
