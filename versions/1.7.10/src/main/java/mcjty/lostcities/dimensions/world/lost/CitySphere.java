package mcjty.lostcities.dimensions.world.lost;

import mcjty.lostcities.legacy.LegacyStates;

import mcjty.lostcities.dimensions.world.terraingen.LostCitiesTerrainGenerator;

import mcjty.lostcities.dimensions.world.lost.cityassets.Style;

import mcjty.lostcities.dimensions.world.lost.cityassets.CompiledPalette;

import mcjty.lostcities.LostCities;
import mcjty.lostcities.api.ILostSphere;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.dimensions.world.BiomeTranslator;
import mcjty.lostcities.dimensions.world.LostCityChunkGenerator;
import mcjty.lostcities.dimensions.world.lost.cityassets.AssetRegistries;
import mcjty.lostcities.dimensions.world.lost.cityassets.CityStyle;
import mcjty.lostcities.dimensions.world.lost.cityassets.PredefinedCity;
import mcjty.lostcities.dimensions.world.lost.cityassets.PredefinedSphere;
import mcjty.lostcities.varia.ChunkCoord;
import net.minecraft.util.ResourceLocation;
import mcjty.lostcities.legacy.BlockPos;
import net.minecraft.world.biome.BiomeGenBase;
import mcjty.lostcities.legacy.LegacyRegistries;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

public class CitySphere implements ILostSphere {

    private static Map<ChunkCoord, CitySphere> citySphereCache = new mcjty.lostcities.core.ScopedMetadataCache<>(32768);
    private static final Map<ChunkCoord,CitySphere> modernSphereChunks=new mcjty.lostcities.core.ScopedMetadataCache<>(8192);
    private static final Map<ChunkCoord,CitySphere> modernSphereCenters=new mcjty.lostcities.core.ScopedMetadataCache<>(8192);

    public static final CitySphere EMPTY = new CitySphere(new ChunkCoord(0, 0, 0), 0.0f, new BlockPos(0, 0, 0), false);

    private final ChunkCoord center;
    private final BlockPos centerPos;
    private final float radius;
    private final boolean enabled;

    private BiomeGenBase biome;

    private boolean monorailNorthCandidate;
    private boolean monorailSouthCandidate;
    private boolean monorailWestCandidate;
    private boolean monorailEastCandidate;

    private int glassBlock = 0;
    private int baseBlock = 0;
    private int sideBlock = 0;

    private CitySphere(ChunkCoord center, float radius, BlockPos centerPos, boolean enabled) {
        this.enabled = enabled;
        this.center = center;
        this.radius = radius;
        this.centerPos = centerPos;
    }

    public static void initSphere(CitySphere sphere, LostCityChunkGenerator provider) {
        if (!sphere.isEnabled() || sphere.getBaseBlock() != 0) {
            return;
        }

        ChunkCoord center = sphere.getCenter();
        // Base terrain is needed by city planning, so selecting its palette must not plan buildings.
        CityStyle cityStyle = City.getCityStyle(center.getChunkX(), center.getChunkZ(), provider, provider.getProfile());
        Style style = AssetRegistries.STYLES.get(cityStyle.getStyle());
        long seed = provider.seed + center.getChunkX() * 837971201L + center.getChunkZ() * 961744153L;
        CompiledPalette palette = new CompiledPalette(style.getRandomPalette(provider, new Random(seed)));

        Random rand = new Random(seed);
        rand.nextFloat();
        rand.nextFloat();
        Integer glass = palette.getState(cityStyle.getSphereGlassBlock(), rand);
        Integer base = palette.getState(cityStyle.getSphereBlock(), rand);
        Integer side = palette.getState(cityStyle.getSphereSideBlock(), rand);
        // Some styles use a part's hard-air character for the inner sphere setting.
        if (base == null || base == LostCitiesTerrainGenerator.hardAirChar || base == LostCitiesTerrainGenerator.airChar) {
            base = LegacyStates.IDS.get(provider.getProfile().getBaseBlock());
        }
        if (glass == null || glass == LostCitiesTerrainGenerator.hardAirChar || glass == LostCitiesTerrainGenerator.airChar) {
            glass = LostCitiesTerrainGenerator.glassChar;
        }
        if (side == null || side == LostCitiesTerrainGenerator.hardAirChar || side == LostCitiesTerrainGenerator.airChar) {
            side = base;
        }
        sphere.setBlocks(glass, base, side);
    }

    public static boolean isInSphere(int chunkX, int chunkZ, BlockPos pos, LostCityChunkGenerator provider) {
        boolean sphere = false;
        if (provider.getProfile().isSphereLandscape()) {
            CitySphere citySphere = getCitySphere(chunkX, chunkZ, provider);
            if (citySphere.isEnabled()) {
                double sqdist = squaredDistance(citySphere.getCenterPos().getX(), citySphere.getCenterPos().getZ(), pos.getX(), pos.getZ());
                if (sqdist <= citySphere.getRadius() * citySphere.getRadius()) {
                    sphere = true;
                }
            }
        }
        return sphere;
    }

    /**
     * Given a chunk coordinate return the relative distance (number between 0 and 1) for the nearest city sphere.
     * This only works for space type worlds!
     */
    public static float getRelativeDistanceToCityCenter(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        CitySphere sphere = getCitySphere(chunkX, chunkZ, provider);
        BlockPos centerPos = sphere.getCenterPos();
        float radius = sphere.getRadius();
        int cx = chunkX*16+8;
        int cz = chunkZ*16+8;
        double sqdist=squaredDistance(cx,cz,centerPos.getX(),centerPos.getZ());
        return (float) (Math.sqrt(sqdist) / radius);
    }

    private static boolean hasNonStationMonoRail(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        if (!fullyInsideCitySpere(chunkX, chunkZ, provider)) {
            return hasHorizontalMonorail(chunkX, chunkZ, provider) || hasVerticalMonorail(chunkX, chunkZ, provider);
        }
        return false;
    }

    public static boolean hasMonorailStation(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        if (fullyInsideCitySpere(chunkX, chunkZ, provider)) {
            // If there is a non enclosed monorail nearby we generate a station
            return hasNonStationMonoRail(chunkX-1, chunkZ, provider) || hasNonStationMonoRail(chunkX+1, chunkZ, provider) || hasNonStationMonoRail(chunkX, chunkZ-1, provider) || hasNonStationMonoRail(chunkX, chunkZ+1, provider);
        }
        return false;
    }

    @Override
    public ChunkCoord getCenter() {
        return center;
    }

    @Override
    public BlockPos getCenterPos() {
        return centerPos;
    }

    @Override
    public float getRadius() {
        return radius;
    }

    @Override
    @Nullable
    public BiomeGenBase getBiome() {
        return biome;
    }

    public void setBlocks(int glassBlock, int baseBlock, int sideBlock) {
        this.glassBlock = glassBlock;
        this.baseBlock = baseBlock;
        this.sideBlock = sideBlock;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public int getGlassBlock() {
        return glassBlock;
    }

    public int getBaseBlock() {
        return baseBlock;
    }

    public int getSideBlock() {
        return sideBlock;
    }

    public static void cleanCache() {
        citySphereCache.clear();modernSphereChunks.clear();modernSphereCenters.clear();
    }

    /**
     * Return true if there is a horizontal monorail here. This is the case if this chunk is on a city center multiple
     * (i.e. multiple of 16) and if there are cities left and right that both want a monorail in the correct direction
     */
    public static boolean hasHorizontalMonorail(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        if ((chunkZ & 0xf) == 8) {
            // There is a city center on this vertical chunk coordinate
            // Find the first city on the right (with a limit)
            // @todo optimize this by caching the result of this scan?
            boolean result = false;
            for (int cx = chunkX+1 ; cx < chunkX+64 ; cx++) {
                if ((cx & 0xf) == 8) {
                    // This could be a city center
                    CitySphere sphere = getCitySphere(cx, chunkZ, provider);
                    if (sphere.isEnabled()) {
                        if (!sphere.monorailWestCandidate) {
                            return false;
                        } else {
                            result = true;
                            break;  // No need to continue. We found our city
                        }
                    }
                }
            }
            if (!result) {
                return false;
            }
            result = false;
            // Find the first city on the left (with a limit)
            for (int cx = chunkX-1 ; cx > chunkX-64 ; cx--) {
                if ((cx & 0xf) == 8) {
                    // This could be a city center
                    CitySphere sphere = getCitySphere(cx, chunkZ, provider);
                    if (sphere.isEnabled()) {
                        if (!sphere.monorailEastCandidate) {
                            return false;
                        } else {
                            result = true;
                            break;  // No need to continue. We found our city
                        }
                    }
                }
            }
            return result;
        } else {
            return false;
        }
    }

    public static boolean hasVerticalMonorail(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        if ((chunkX & 0xf) == 8) {
            boolean result = false;
            for (int cz = chunkZ+1 ; cz < chunkZ+64 ; cz++) {
                if ((cz & 0xf) == 8) {
                    // This could be a city center
                    CitySphere sphere = getCitySphere(chunkX, cz, provider);
                    if (sphere.isEnabled()) {
                        if (!sphere.monorailNorthCandidate) {
                            return false;
                        } else {
                            result = true;
                            break;  // No need to continue. We found our city
                        }
                    }
                }
            }
            if (!result) {
                return false;
            }
            result = false;
            for (int cz = chunkZ-1 ; cz > chunkZ-64 ; cz--) {
                if ((cz & 0xf) == 8) {
                    // This could be a city center
                    CitySphere sphere = getCitySphere(chunkX, cz, provider);
                    if (sphere.isEnabled()) {
                        if (!sphere.monorailSouthCandidate) {
                            return false;
                        } else {
                            result = true;
                            break;  // No need to continue. We found our city
                        }
                    }
                }
            }
            return result;
        } else {
            return false;
        }
    }

    /**
     * From the center
     */
    private static float getSphereRadius(ChunkCoord center, LostCityChunkGenerator provider, Random rand) {
        PredefinedCity city = City.getPredefinedCity(center.getChunkX(), center.getChunkZ(), provider);
        LostCityProfile profile = provider.getProfile();
        if (city != null) {
            return city.getRadius() * profile.CITYSPHERE_FACTOR;
        }
        return profile.CITY_MINRADIUS + rand.nextInt(Math.max(1,profile.CITY_MAXRADIUS - profile.CITY_MINRADIUS)) * profile.CITYSPHERE_FACTOR;
    }


    /**
     * Return true if a given chunk is fully enclosed in a city sphere
     */
    public static boolean fullyInsideCitySpere(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        CitySphere sphere = getCitySphere(chunkX, chunkZ, provider);
        if (!sphere.isEnabled()) {
            return false;
        }
        float radius = sphere.getRadius();
        BlockPos cc = sphere.getCenterPos();
        double sqradiusOffset = (radius-2) * (radius-2);
        int cx = cc.getX();
        int cz = cc.getZ();
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16) > sqradiusOffset) {
            return false;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16) > sqradiusOffset) {
            return false;
        }
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16+15) > sqradiusOffset) {
            return false;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16+15) > sqradiusOffset) {
            return false;
        }
        return true;
    }

    /**
     * Return true if a given chunk is partially or fully enclosed in a city sphere
     */
    public static boolean intersectsWithCitySphere(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        CitySphere sphere = getCitySphere(chunkX, chunkZ, provider);
        if (!sphere.isEnabled()) {
            return false;
        }
        float radius = sphere.getRadius();
        BlockPos cc = sphere.getCenterPos();
        return intersectChunkWithSphere(chunkX, chunkZ, radius, cc);
    }

    private static boolean intersectChunkWithSphere(int chunkX, int chunkZ, float radius, BlockPos cc) {
        double sqradiusOffset = radius * radius;
        int cx = cc.getX();
        int cz = cc.getZ();
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16) <= sqradiusOffset) {
            return true;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16) <= sqradiusOffset) {
            return true;
        }
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16+15) <= sqradiusOffset) {
            return true;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16+15) <= sqradiusOffset) {
            return true;
        }
        return false;
    }


    /**
     * Return true if a given chunk is partially enclosed in a city sphere (i.e. on the sphere border)
     */
    public static boolean onCitySphereBorder(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        CitySphere sphere = getCitySphere(chunkX, chunkZ, provider);
        if (!sphere.isEnabled()) {
            return false;
        }
        float radius = sphere.getRadius();
        BlockPos cc = sphere.getCenterPos();
        double sqradiusOffset = radius * radius;
        int cx = cc.getX();
        int cz = cc.getZ();
        int cnt = 0;
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16) <= sqradiusOffset) {
            cnt++;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16) <= sqradiusOffset) {
            cnt++;
        }
        if (squaredDistance(cx, cz, chunkX*16, chunkZ*16+15) <= sqradiusOffset) {
            cnt++;
        }
        if (squaredDistance(cx, cz, chunkX*16+15, chunkZ*16+15) <= sqradiusOffset) {
            cnt++;
        }
        return cnt > 0 && cnt < 4;
    }



    public static double squaredDistance(int cx, int cz, int x, int z) {
        double dx=(double)cx-x,dz=(double)cz-z;return dx*dx+dz*dz;
    }

    /**
     * Return a city sphere for this city center chunk
     */
    private static CitySphere getSphereAtCenter(ChunkCoord center, LostCityChunkGenerator provider, @Nullable PredefinedSphere predef) {
        int chunkX = center.getChunkX();
        int chunkZ = center.getChunkZ();
        Random rand = new Random(provider.seed + chunkX * 961744153L + chunkZ * 837971201L);
        rand.nextFloat();
        rand.nextFloat();
        CitySphere citySphere;
        // This information is for city spheres. This information is only relevant
        // in the chunk representing the center of the city
        LostCityProfile profile = provider.getProfile();
        boolean enabled = predef != null || rand.nextFloat() < profile.CITYSPHERE_CHANCE;
        float radius = predef != null ? predef.getRadius() : getSphereRadius(center, provider, rand);
        BlockPos centerPosition = predef != null ? new BlockPos(predef.getCenterX(), profile.GROUNDLEVEL, predef.getCenterZ()) : getSphereCenterPosition(center, provider, rand);
        citySphere = new CitySphere(center, radius, centerPosition, enabled);
        if (enabled) {
            citySphere.monorailNorthCandidate = rand.nextFloat() < profile.CITYSPHERE_MONORAIL_CHANCE;
            citySphere.monorailSouthCandidate = rand.nextFloat() < profile.CITYSPHERE_MONORAIL_CHANCE;
            citySphere.monorailWestCandidate = rand.nextFloat() < profile.CITYSPHERE_MONORAIL_CHANCE;
            citySphere.monorailEastCandidate = rand.nextFloat() < profile.CITYSPHERE_MONORAIL_CHANCE;
            if (predef != null && predef.getBiome() != null) {
                citySphere.biome = mcjty.lostcities.legacy.LegacyBiomes.find(new ResourceLocation(predef.getBiome()));
                if (citySphere.biome == null) {
                    LostCities.setup.getLogger().warn("Could not find biome '" + predef.getBiome() + "'!");
                }
            } else if (profile.CITYSPHERE_SINGLE_BIOME) {
                if (profile.ALLOWED_BIOME_FACTORS.length == 0) {
                    // Just pick a random biome
                    List<ResourceLocation> biomeKeys = new ArrayList<>(LegacyRegistries.BIOMES.getKeys());
                    biomeKeys.sort((l1, l2) -> l1.toString().compareTo(l2.toString()));
                    citySphere.biome = LegacyRegistries.BIOMES.getValue(biomeKeys.get(rand.nextInt(biomeKeys.size())));
                } else {
                    List<Pair<Float, BiomeGenBase>> pairs = BiomeTranslator.parseBiomes(profile.ALLOWED_BIOME_FACTORS);
                    float total = 0.0f;
                    for (Pair<Float, BiomeGenBase> pair : pairs) {
                        total += 3.0f / pair.getKey();
                    }
                    if (total > 0.001) {
                        float f = rand.nextFloat() * total;
                        for (Pair<Float, BiomeGenBase> pair : pairs) {
                            f -= 3.0f / pair.getKey();
                            if (f <= 0) {
                                citySphere.biome = pair.getRight();
                                break;
                            }
                        }
                    }
                }
            }
        }
        return citySphere;
    }

    /**
     * Given a chunk coordinate return the nearest city sphere that affects this chunk. This can return city
     * spheres that are disabled so always test for that! If this returns EMPTY there is no sphere at all
     */
    @Nonnull
    public static CitySphere getCitySphere(int chunkX, int chunkZ, LostCityChunkGenerator provider) {
        if(!mcjty.lostcities.core.GenerationScope.owns(provider))return provider.contextual(()->getCitySphere(chunkX,chunkZ,provider));
        if(mcjty.lostcities.assets.AssetContext.modern())return modernSphere(chunkX,chunkZ,provider);
        ChunkCoord coord = new ChunkCoord(provider.dimensionId, chunkX, chunkZ);
        if (!citySphereCache.containsKey(coord)) {
            for (PredefinedSphere predef : AssetRegistries.PREDEFINED_SPHERES.getIterable()) {
                if (predef.getDimension() == provider.dimensionId) {
                    if (intersectChunkWithSphere(chunkX, chunkZ, predef.getRadius(), new BlockPos(predef.getCenterX(), 0, predef.getCenterZ()))) {
                        ChunkCoord center = new ChunkCoord(provider.dimensionId, predef.getChunkX(), predef.getChunkZ());
                        CitySphere sphere = getSphereAtCenter(center, provider, predef);
                        updateCache(coord, sphere);
                        return sphere;
                    }
                }
            }

            CitySphere sphere;
            if (provider.getProfile().CITYSPHERE_ONLY_PREDEFINED) {
                sphere = EMPTY;
            } else {
                int cx = (chunkX & ~0xf) + 8;
                int cz = (chunkZ & ~0xf) + 8;
                ChunkCoord center = new ChunkCoord(provider.dimensionId, cx, cz);
                sphere = getSphereAtCenter(center, provider, null);
            }
            updateCache(coord, sphere);
            return sphere;
        } else {
            return citySphereCache.get(coord);
        }
    }

    private static CitySphere modernCenter(ChunkCoord center,LostCityChunkGenerator provider){CitySphere sphere=modernSphereCenters.get(center);if(sphere==null){sphere=getSphereAtCenter(center,provider,null);modernSphereCenters.put(center,sphere);}return sphere;}
    private static CitySphere modernSphere(int x,int z,LostCityChunkGenerator provider){
        ChunkCoord key=new ChunkCoord(provider.dimensionId,x,z);CitySphere cached=modernSphereChunks.get(key);if(cached!=null)return cached;
        for(PredefinedSphere predef:AssetRegistries.PREDEFINED_SPHERES.getIterable())if(predef.getDimension()==provider.dimensionId&&intersectChunkWithSphere(x,z,predef.getRadius(),new BlockPos(predef.getCenterX(),0,predef.getCenterZ()))){CitySphere sphere=getSphereAtCenter(new ChunkCoord(provider.dimensionId,predef.getChunkX(),predef.getChunkZ()),provider,predef);modernSphereChunks.put(key,sphere);return sphere;}
        if(provider.getProfile().CITYSPHERE_ONLY_PREDEFINED){modernSphereChunks.put(key,EMPTY);return EMPTY;}
        int cx=(x&~15)+8,cz=(z&~15)+8;CitySphere best=modernCenter(new ChunkCoord(provider.dimensionId,cx,cz),provider);double distance=Double.POSITIVE_INFINITY;
        double maximum=Math.max(provider.getProfile().CITY_MINRADIUS,provider.getProfile().CITY_MAXRADIUS*provider.getProfile().CITYSPHERE_FACTOR);
        for(PredefinedCity city:AssetRegistries.PREDEFINED_CITIES.getIterable())if(city.getDimension()==provider.dimensionId)maximum=Math.max(maximum,city.getRadius()*provider.getProfile().CITYSPHERE_FACTOR);
        int range=(int)Math.ceil((maximum+128)/256D);
        for(int dx=-range;dx<=range;dx++)for(int dz=-range;dz<=range;dz++){
            CitySphere candidate=modernCenter(new ChunkCoord(provider.dimensionId,cx+dx*16,cz+dz*16),provider);
            if(candidate.isEnabled()&&intersectChunkWithSphere(x,z,candidate.radius,candidate.centerPos)){
                double score=squaredDistance(x*16+8,z*16+8,candidate.centerPos.getX(),candidate.centerPos.getZ());
                if(score<distance){best=candidate;distance=score;}
            }
        }
        modernSphereChunks.put(key,best);return best;
    }
    private static void updateCache(ChunkCoord coord, CitySphere sphere) {
        citySphereCache.put(coord, sphere);
        BlockPos centerPos = sphere.getCenterPos();
        int radius = (int) sphere.getRadius();
        if (radius < 0.0001f) {
            citySphereCache.put(sphere.center, sphere);
            return;
        }
        for (int cx = centerPos.getX() - radius-16 ; cx <= centerPos.getX() + radius+16 ; cx += 16) {
            for (int cz = centerPos.getZ() - radius-16 ; cz <= centerPos.getZ()+radius+16 ; cz += 16) {
                ChunkCoord cc = new ChunkCoord(sphere.getCenter().getDimension(), cx >> 4, cz >> 4);
                if (intersectChunkWithSphere(cc.getChunkX(), cc.getChunkZ(), radius, centerPos)) {
                    citySphereCache.put(cc, sphere);
                }
            }
        }
    }

    /**
     * Given a sphere center, return the actual position of the center
     */
    private static BlockPos getSphereCenterPosition(ChunkCoord center, LostCityChunkGenerator provider, Random rand) {
        int cx = center.getChunkX() * 16 + rand.nextInt(16) - 8;
        int cz = center.getChunkZ() * 16 + rand.nextInt(16) - 8;
        return new BlockPos(cx, provider.getProfile().GROUNDLEVEL, cz);
    }
}
