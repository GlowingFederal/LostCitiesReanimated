package mcjty.lostcities.dimensions.world.terraingen;

import mcjty.lostcities.config.LostCityConfiguration;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.dimensions.world.LostCityChunkGenerator;
import mcjty.lostcities.dimensions.world.driver.IPrimerDriver;
import mcjty.lostcities.dimensions.world.driver.OptimizedDriver;
import mcjty.lostcities.dimensions.world.driver.SafeDriver;
import mcjty.lostcities.dimensions.world.lost.CitySphere;
import mcjty.lostcities.legacy.LegacyStates;
import mcjty.lostcities.legacy.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import mcjty.lostcities.legacy.ChunkPrimer;
import net.minecraft.world.gen.NoiseGeneratorPerlin;

public class SpaceTerrainGenerator {
    private LostCityChunkGenerator provider;

    private NoiseGeneratorPerlin surfaceNoise;
    private double[] surfaceBuffer = new double[256];
    private IPrimerDriver driver;

    public void setup(World world, LostCityChunkGenerator provider) {
        this.provider = provider;
        this.surfaceNoise = new NoiseGeneratorPerlin(provider.rand, 4);
        driver = LostCityConfiguration.OPTIMIZED_CHUNKGEN ? new OptimizedDriver() : new SafeDriver();
    }


    public void generate(int chunkX, int chunkZ, ChunkPrimer primer, LostCitiesTerrainGenerator terrainGenerator) {
        driver.setPrimer(primer);

        // Find the city center and get the city style for the center of the city
        CitySphere sphere = CitySphere.getCitySphere(chunkX, chunkZ, provider);
        CitySphere.initSphere(sphere, provider);   // Make sure city sphere information is complete

        LostCityProfile profile = provider.getProfile();
        LostCityProfile profileOut = provider.getOutsideProfile();
        boolean outsideLandscape = profile.CITYSPHERE_LANDSCAPE_OUTSIDE;
        int outsideBase = LegacyStates.IDS.get(profileOut.getBaseBlock());
        int outsideLiquid = LegacyStates.IDS.get(profileOut.getLiquidBlock());
        int air = LostCitiesTerrainGenerator.airChar;

        this.surfaceBuffer = this.surfaceNoise.func_151599_a(this.surfaceBuffer, (chunkX * 16), (chunkZ * 16), 16, 16, 1.0 / 16.0, 1.0 / 16.0, 1.0D);

        if (sphere.isEnabled()) {
            float radius = sphere.getRadius();
            BlockPos cc = sphere.getCenterPos();
            int cx = cc.getX() - chunkX * 16;
            int cz = cc.getZ() - chunkZ * 16;
            fillSphere(cx, profile.GROUNDLEVEL, cz, (int) radius, sphere.getGlassBlock(), sphere.getBaseBlock(), sphere.getSideBlock(), terrainGenerator.liquidChar, outsideBase, outsideLiquid, outsideLandscape);
        } else if (outsideLandscape) {
            int waterLevel = profileOut.GROUNDLEVEL - profileOut.WATERLEVEL_OFFSET;
            for (int x = 0 ; x < 16 ; x++) {
                for (int z = 0 ; z < 16 ; z++) {
                    double vr = profile.CITYSPHERE_OUTSIDE_SURFACE_VARIATION < 0.01f ? 0 : surfaceBuffer[x + z * 16] / profile.CITYSPHERE_OUTSIDE_SURFACE_VARIATION;
                    driver.current(x, 0, z);
                    for (int y = 0; y <= Math.min(255, Math.max(waterLevel, (int) (vr + profileOut.GROUNDLEVEL))) ; y++) {
                        if (y == 0) {
                            driver.add(LostCitiesTerrainGenerator.bedrockChar);
                        } else if (y <= vr + profileOut.GROUNDLEVEL) {
                            driver.add(outsideBase);
                        } else if (y <= waterLevel) {
                            driver.add(outsideLiquid);
                        } else {
                            driver.add(air);
                        }
                    }
                }
            }
        }
    }

    private void fillSphere(int centerx, int centery, int centerz, int radius,
                            int glass, int block, int sideBlock, int liquidChar, int outsideBase, int outsideLiquid, boolean outsideLandscape) {
        double sqradius = radius * radius;
        double sqradiusOffset = (radius-2) * (radius-2);
        LostCityProfile profile = provider.getProfile();
        LostCityProfile profileOut = provider.getOutsideProfile();
        int waterLevelOut = profileOut.GROUNDLEVEL - profileOut.WATERLEVEL_OFFSET;
        int waterLevel = profile.GROUNDLEVEL - profile.WATERLEVEL_OFFSET;

        for (int x = 0 ; x < 16 ; x++) {
            double dxdx = (x-centerx) * (x-centerx);
            for (int z = 0 ; z < 16 ; z++) {
                double dzdz = (z-centerz) * (z-centerz);
                double vo = profile.CITYSPHERE_OUTSIDE_SURFACE_VARIATION < 0.01f ? 0 : surfaceBuffer[x + z * 16] / profile.CITYSPHERE_OUTSIDE_SURFACE_VARIATION;
                double vr = profile.CITYSPHERE_SURFACE_VARIATION < 0.01f ? 0 : surfaceBuffer[x + z * 16] / profile.CITYSPHERE_SURFACE_VARIATION;
                if (outsideLandscape) {
                    driver.current(x, 0, z);
                    int top = Math.max(centery + radius, Math.max(waterLevelOut, (int) (vo + profileOut.GROUNDLEVEL)));
                    for (int y = 0; y <= Math.min(top, 255); y++) {
                        double dydy = (y-centery) * (y-centery);
                        double sqdist = dxdx + dydy + dzdz;
                        if (y == 0) {
                            driver.block(LostCitiesTerrainGenerator.bedrockChar);
                        } else if (sqdist <= sqradius) {
                            if (sqdist >= sqradiusOffset) {
                                if (y > centery) {
                                    driver.block(glass);
                                } else {
                                    driver.block(sideBlock);
                                }
                            } else {
                                if (y < centery + vr) {
                                    driver.block(block);
                                } else if (y < waterLevel) {
                                    driver.block(liquidChar);
                                }
                            }
                        } else if (y <= vo + profileOut.GROUNDLEVEL) {
                            driver.block(outsideBase);
                        } else if (y <= waterLevelOut) {
                            driver.block(outsideLiquid);
                        }
                        driver.incY();
                    }
                } else {
                    int starty = Math.max(centery - radius, 0);
                    driver.current(x, starty, z);
                    for (int y = starty; y <= Math.min(centery+radius, 255) ; y++) {
                        double dydy = (y-centery) * (y-centery);
                        double sqdist = dxdx + dydy + dzdz;
                        if (sqdist <= sqradius) {
                            if (sqdist >= sqradiusOffset) {
                                if (y > centery) {
                                    driver.block(glass);
                                } else {
                                    driver.block(sideBlock);
                                }
                            } else {
                                if (y < centery + vr) {
                                    driver.block(block);
                                } else if (y < waterLevel) {
                                    driver.block(liquidChar);
                                }
                            }
                        }
                        driver.incY();
                    }
                }
            }
        }
    }

    public void replaceBlocksForBiome(int chunkX, int chunkZ, ChunkPrimer primer, BiomeGenBase[] biomes, LostCitiesTerrainGenerator terrainGenerator) {
        driver.setPrimer(primer);
        CitySphere sphere = CitySphere.getCitySphere(chunkX, chunkZ, provider);
        LostCityProfile inside = provider.getProfile();
        LostCityProfile outside = provider.getOutsideProfile();
        int radius = (int) sphere.getRadius();
        BlockPos center = sphere.getCenterPos();
        int centerX = center.getX() - chunkX * 16;
        int centerZ = center.getZ() - chunkZ * 16;
        int outerRadiusSquared = radius * radius;
        int innerRadiusSquared = Math.max(0, radius - 2) * Math.max(0, radius - 2);
        int outsideBase = LegacyStates.IDS.get(outside.getBaseBlock());

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int horizontalDistance = (x - centerX) * (x - centerX) + (z - centerZ) * (z - centerZ);
                BiomeGenBase biome = biomes[x + z * 16];
                if (sphere.isEnabled() && horizontalDistance < innerRadiusSquared) {
                    surfaceColumn(biome, x, z, inside, sphere.getBaseBlock(),
                            horizontalDistance, innerRadiusSquared, inside.GROUNDLEVEL, true);
                }
                if (inside.CITYSPHERE_LANDSCAPE_OUTSIDE) {
                    surfaceColumn(biome, x, z, outside, outsideBase,
                            horizontalDistance, sphere.isEnabled() ? outerRadiusSquared : -1, inside.GROUNDLEVEL, false);
                }
            }
        }
    }

    private void surfaceColumn(BiomeGenBase biome, int x, int z, LostCityProfile profile, int baseBlock,
                               int horizontalDistance, int radiusSquared, int centerY, boolean inside) {
        int waterLevel = profile.GROUNDLEVEL - profile.WATERLEVEL_OFFSET;
        int filler = LegacyStates.IDS.get(LegacyStates.state(biome.fillerBlock));
        int top = LegacyStates.IDS.get(LegacyStates.state(biome.topBlock));
        int depth = 0;
        for (int y = Math.min(255, profile.GROUNDLEVEL + 20); y >= Math.max(1, profile.GROUNDLEVEL - 8); y--) {
            int dy = y - centerY;
            int distance = horizontalDistance + dy * dy;
            if (inside ? distance >= radiusSquared : distance <= radiusSquared) continue;
            driver.current(x, y, z);
            if (driver.getState() != baseBlock) continue;
            if (y < waterLevel) {
                driver.block(LostCitiesTerrainGenerator.gravelChar);
            } else if (depth == 0) {
                driver.block(top);
            } else if (depth < 3) {
                driver.block(filler);
            } else {
                break;
            }
            depth++;
        }
    }
}
