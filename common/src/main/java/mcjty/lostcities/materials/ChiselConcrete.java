package mcjty.lostcities.materials;

/** 1.7.10 Chisel and GTNH Chisel equivalents for the 1.12.2 concrete patterns. */
public final class ChiselConcrete {
    public static BlockSpec legacyEquivalent(BlockSpec source) {
        if (!source.explicitMetadata || !source.properties.isEmpty()) return null;
        switch (source.id) {
            case "chisel:concrete_gray":
                return source.metadata == 2 ? BlockSpec.parse("chisel:concrete@2") : null;
            case "chisel:concrete_gray1":
                return source.metadata == 8 ? BlockSpec.parse("chisel:concrete@3") : null;
            case "chisel:concrete_lightgray":
                if (source.metadata == 2) return BlockSpec.parse("chisel:concrete@0");
                return source.metadata == 7 ? BlockSpec.parse("chisel:concrete@7") : null;
            case "chisel:concrete_lightgray1":
                return source.metadata == 8 ? BlockSpec.parse("chisel:concrete@1") : null;
            case "chisel:concrete_white":
                return source.metadata == 2 ? BlockSpec.parse("chisel:marble@4") : null;
            case "chisel:concrete_white1":
                return source.metadata == 8 ? BlockSpec.parse("chisel:marble@5") : null;
            default:
                return null;
        }
    }

    private ChiselConcrete() {}
}
