package larrytllama.pvcmappermod;

import larrytllama.pvcmappermod.utils.*;

//? if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;*///?}

import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public class MapRenderUtils {

    public static void drawTooltipComponent(
        //? if <26.1 {
        GuiGraphics
        //?} else {
        /*GuiGraphicsExtractor*///?}
        context, List<? extends Component> content, int x, int y) {
        int lines = content.size();
        Font mcfont = Minecraft.getInstance().font;
        int maxSize = 0;
        for (int i = 0; i < lines; i++) {
            int w = mcfont.width(content.get(i));
            if (w > maxSize) {
                maxSize = w;
            }
        }
        GraphicsHelper.drawTooltipBackground(context, x, y, maxSize, mcfont.lineHeight * lines);
        for (int i = 0; i < lines; i++) {
            GraphicsHelper.drawString(context, mcfont, content.get(i), x, y + (i * mcfont.lineHeight), 0xFFFFFFFF);
        }
    }

    public static void drawTooltipString(
        //? if <26.1 {
        GuiGraphics
        //?} else {
        /*GuiGraphicsExtractor*///?}
        context, List<String> content, int x, int y) {
        int lines = content.size();
        Font mcfont = Minecraft.getInstance().font;
        int maxSize = 0;
        for (int i = 0; i<lines; i++) {
            int w = mcfont.width(content.get(i));
            if(w > maxSize) {
                maxSize = w;
            }
        }
        GraphicsHelper.drawTooltipBackground(context, x, y, maxSize, mcfont.lineHeight * lines);
        for (int i = 0; i < lines; i++) {
            GraphicsHelper.drawString(context, mcfont, content.get(i), x, y + (i * mcfont.lineHeight), 0xFFFFFFFF);
        }
    }


    public static double getScale() {
        return 1 / Math.pow(2, 8);
    }

    public static double metersToPixels(double num) {
        return Math.round(num / getScale());
    }

    /**
     * Converts a raw world coordinate to the appropriate map tile coordinate.
     * Safely handles negative coordinate integer division mapping.
     */
    public static int worldToTileCoordinate(double worldCoord, int tileSize) {
        return (int) Math.floor(worldCoord / (double) tileSize);
    }

    /**
     * Converts a raw world coordinate to the local pixel offset inside its map tile.
     * Safely handles negative coordinate modulo wrapping.
     */
    public static double worldToLocalTileCoordinate(double worldCoord, int tileSize) {
        return worldCoord - (Math.floor(worldCoord / (double) tileSize) * tileSize);
    }

    // Improved drawLine
    public static void drawLine(
        //? if <26.1 {
        GuiGraphics
        //?} else {
        /*GuiGraphicsExtractor*///?}
        g, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        int currentY = y0;
        int lineMinX = x0;
        int lineMaxX = x0;

        while (true) {
            int e2 = err * 2;

            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx)  { err += dx; y0 += sy; }

            // If Y changed, draw the accumulated scanline before moving on
            if (y0 != currentY) {
                drawScanline(g, lineMinX, lineMaxX, currentY, color);
                currentY = y0;
                lineMinX = x0;
                lineMaxX = x0;
            } else {
                // Still on same Y, accumulate X
                lineMinX = Math.min(lineMinX, x0);
                lineMaxX = Math.max(lineMaxX, x0);
            }

            if (x0 == x1 && y0 == y1) {
                // Draw final scanline
                drawScanline(g, lineMinX, lineMaxX, currentY, color);
                break;
            }
        }
    }

    private static void drawScanline(
        //? if <26.1 {
        GuiGraphics
        //?} else {
        /*GuiGraphicsExtractor*///?}
        g, int minX, int maxX, int y, int color) {
        
        if (y <= 0 || y >= g.guiHeight()) return;
        
        minX = Math.max(minX, 0);
        maxX = Math.min(maxX, g.guiWidth() - 1);
        
        if (minX <= maxX) {
            g.fill(minX, y, maxX + 1, y + 1, color);
        }
    }

    public static boolean doesIntersect(double x1, double y1, double x2, double y2, double boxX, double boxY, double boxWidth, double boxHeight) {
        Rectangle2D rect = new Rectangle2D.Double(boxX, boxY, boxWidth, boxHeight);
        Line2D line = new Line2D.Double(x1, y1, x2, y2);
                                        
        // intersectsLine checks both endpoint containment and edge crossings automatically
        return rect.intersectsLine(line);
    }

    public static int networkTypeToColour(String type, String source) {
        // Source parameter included for debugging context as requested
        if (SettingsProvider.getInstance().debugMode) {
            // Very noisy debug if uncommented, leaving standard just in case
            // LogUtils.debug("[%s] Requesting colour for network type: %s", source, type);
        }
        
        // Brought these over from Full Screen Map and unified them!
        // This will prevent the biting of butts.
        switch (type) {
            case "ice":
            case "boat":
                return 0xFF13F2F2;
            case "rail":
                return 0xFF000000;
            case "pathMark":
            case "pathUnmark":
                return 0xFFFFFFFF;
            default:
                return 0x00000000;
        }
    }

    /** Source - https://stackoverflow.com/a/9462757
    * Posted by Ivan T, modified by community. See post 'Timeline' for change history
    * Retrieved 2026-06-16, License - CC BY-SA 3.0
    * (Hell yeah! I'm still using stack overflow)*/
    public static double bearing(double lat1, double lon1, double lat2, double lon2){
        double longitude1 = lon1;
        double longitude2 = lon2;
        double latitude1 = Math.toRadians(lat1);
        double latitude2 = Math.toRadians(lat2);
        double longDiff= Math.toRadians(longitude2-longitude1);
        double y= Math.sin(longDiff)*Math.cos(latitude2);
        double x=Math.cos(latitude1)*Math.sin(latitude2)-Math.sin(latitude1)*Math.cos(latitude2)*Math.cos(longDiff);    
        return (Math.toDegrees(Math.atan2(y, x))+360)%360;
    }

    public static final ResIdentifier TARGET_POINT = ResIdentifier.of("minecraft",
            "textures/map/decorations/target_point.png");

    public static void drawPinMarker(
        //? if <26.1 {
        GuiGraphics
        //?} else {
        /*GuiGraphicsExtractor*///?}
        context, float screenX, float screenY) {
        context.pose().pushMatrix();
        context.pose().translate(screenX, screenY);
        // Center 7px-wide arrow and place bottom tip on point
        context.pose().translate(-4.5f, -8.0f);
        context.blit(RenderPipelines.GUI_TEXTURED, TARGET_POINT.get(), 0, 0, 0, 0, 8, 8, 8, 8);
        context.pose().popMatrix();
    }

    public static final String OVERWORLD = "overworld";
    public static final String NETHER = "the_nether";
    public static final String END = "the_end";
    public static final String SIFT = "the_sift";

    public static final String WORLD_MONDO = "Mondo";
    public static final String WORLD_TERRA2 = "Terra2";
    public static final String WORLD_CIELO = "Cielo";
    public static final String WORLD_QUEUE = "Queue";
    public static final String DEFAULT_TILESET = "minecraft_overworld";

    public static final double OVERWORLD_BLOCKS_PER_NETHER = 8.0;

    public record DimensionConfig(
        String type,
        String tileset,
        String altTileset,
        double scaleToOverworld,
        String linkedType
    ) {}

    public record WorldConfig(
        String name,
        boolean selectableInMapViewer,
        List<DimensionConfig> dimensions
    ) {}

    public static String currentWorld = WORLD_MONDO;

    // TODO: Populate WORLDS from a server API instead of hardcoding worlds and tilesets
    public static final List<WorldConfig> WORLDS = List.of(
        new WorldConfig(WORLD_MONDO, true, List.of(
            new DimensionConfig(OVERWORLD, DEFAULT_TILESET, null, 1.0, NETHER),
            new DimensionConfig(NETHER, "minecraft_the_nether", null, OVERWORLD_BLOCKS_PER_NETHER, OVERWORLD),
            new DimensionConfig(END, null, null, 1.0, null)
        )),
        new WorldConfig(WORLD_TERRA2, true, List.of(
            new DimensionConfig(OVERWORLD, "minecraft_terra2", "minecraft_terra2_night", 1.0, NETHER),
            new DimensionConfig(NETHER, null, null, OVERWORLD_BLOCKS_PER_NETHER, OVERWORLD),
            new DimensionConfig(END, null, null, 1.0, null),
            new DimensionConfig(SIFT, null, null, 1.0, null)
        )),
        new WorldConfig(WORLD_CIELO, true, List.of(
            new DimensionConfig(OVERWORLD, "minecraft_superiorworld", null, 1.0, NETHER),
            new DimensionConfig(NETHER, null, null, OVERWORLD_BLOCKS_PER_NETHER, OVERWORLD)
        )),
        new WorldConfig(WORLD_QUEUE, false, List.of(
            new DimensionConfig(OVERWORLD, null, null, 1.0, null)
        ))
    );

    public static WorldConfig getWorldConfig(String worldOrTileset) {
        if (worldOrTileset != null) {
            for (WorldConfig worldConfig : WORLDS) {
                if (worldConfig.name().equals(worldOrTileset)) return worldConfig;
                for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
                    if (worldOrTileset.equals(dimensionConfig.tileset()) || worldOrTileset.equals(dimensionConfig.altTileset())) {
                        return worldConfig;
                    }
                }
            }
        }
        return WORLDS.get(0);
    }

    public static String getWorldName(String worldOrTileset) {
        return getWorldConfig(worldOrTileset).name();
    }

    // a mappable world is any world that has a tileset and we want in the viewer
    // (not queue and cielo for now)
    public static List<String> getMappableWorlds() {
        List<String> list = new ArrayList<>();
        for (WorldConfig worldConfig : WORLDS) {
            if (worldConfig.selectableInMapViewer() && !getWorldTilesets(worldConfig.name()).isEmpty()) {
                list.add(worldConfig.name());
            }
        }
        return list;
    }

    private static boolean isTilesetAvailable(WorldConfig worldConfig, DimensionConfig dimensionConfig) {
        if (dimensionConfig.tileset() == null) return false;
        if (worldConfig.name().equals(WORLD_CIELO) && !SettingsProvider.getInstance().enableCieloMap) {
            return false;
        }
        return true;
    }

    public static List<String> getAllTilesets() {
        List<String> list = new ArrayList<>();
        for (WorldConfig worldConfig : WORLDS) {
            for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
                if (isTilesetAvailable(worldConfig, dimensionConfig)) {
                    list.add(dimensionConfig.tileset());
                }
            }
        }
        return list;
    }

    public static List<String> getWorldTilesets(String world) {
        WorldConfig worldConfig = getWorldConfig(world);
        List<String> list = new ArrayList<>();
        for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
            if (isTilesetAvailable(worldConfig, dimensionConfig)) {
                list.add(dimensionConfig.tileset());
            }
        }
        return list;
    }

    public static String getDimensionType(String dimension) {
        if (dimension == null) return OVERWORLD;
        for (WorldConfig worldConfig : WORLDS) {
            for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
                if (dimension.equals(dimensionConfig.type()) || dimension.equals(dimensionConfig.tileset()) || dimension.equals(dimensionConfig.altTileset())) {
                    return dimensionConfig.type();
                }
            }
        }
        if (dimension.startsWith("minecraft_")) {
            return dimension.substring("minecraft_".length());
        }
        return "unknown";
    }

    public static DimensionConfig getDimensionConfig(String world, String dimension) {
        WorldConfig worldConfig = getWorldConfig(world);
        String type = getDimensionType(dimension);
        for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
            if (dimensionConfig.type().equals(type)) {
                return dimensionConfig;
            }
        }
        return worldConfig.dimensions().get(0);
    }

    public static String getActiveTileset(String world, String dimension) {
        WorldConfig worldConfig = getWorldConfig(world);
        DimensionConfig dimensionConfig = getDimensionConfig(worldConfig.name(), dimension);
        if (isTilesetAvailable(worldConfig, dimensionConfig)) {
            return dimensionConfig.tileset();
        }
        // Dimensions without their own tileset fall back to their world's Overworld tileset if mapped
        for (DimensionConfig candidate : worldConfig.dimensions()) {
            if (candidate.type().equals(OVERWORLD) && isTilesetAvailable(worldConfig, candidate)) {
                return candidate.tileset();
            }
        }
        return null;
    }

    public static double getDimensionScale(String playerWorld, String playerDimension, String mapTileset) {
        if (playerWorld == null || playerDimension == null || mapTileset == null) return 0.0;

        WorldConfig playerWorldConfig = getWorldConfig(playerWorld);
        WorldConfig mapWorldConfig = getWorldConfig(mapTileset);
        if (!playerWorldConfig.name().equals(mapWorldConfig.name())) {
            return 0.0; // Different worlds never project onto each other
        }

        DimensionConfig playerDimensionConfig = getDimensionConfig(playerWorldConfig.name(), playerDimension);
        DimensionConfig mapDimensionConfig = getDimensionConfig(mapWorldConfig.name(), mapTileset);

        if (playerDimensionConfig.type().equals(mapDimensionConfig.type())) return 1.0;

        if (mapDimensionConfig.scaleToOverworld() > 0.0) {
            return playerDimensionConfig.scaleToOverworld() / mapDimensionConfig.scaleToOverworld();
        }
        return 1.0;
    }

    public static double getDimensionScale(String playerDimension, String mapTileset) {
        if (playerDimension == null || mapTileset == null) return 0.0;
        return getDimensionScale(getWorldName(playerDimension), playerDimension, mapTileset);
    }

    // Nether is 8x smaller than Overworld, so 3 zoom steps (2^3 = 8) keeps the view matched
    public static int getDimensionZoomOffset(String dimension) {
        return getDimensionType(dimension).equals(NETHER) ? 3 : 0;
    }

    public static String prettyDimensionType(String dimension) {
        switch (getDimensionType(dimension)) {
            case NETHER:    return "Nether";
            case END:       return "End";
            case SIFT:      return "Sift";
            case OVERWORLD: return "Overworld";
            default:        return "Other";
        }
    }

    public static String prettyDimensionName(String world, String dimensionType) {
        String prettyType = prettyDimensionType(dimensionType);
        if (world != null && world.equals(WORLD_MONDO)) {
            return prettyType;
        }
        if (dimensionType != null && dimensionType.equals(OVERWORLD)) {
            return world;
        }
        return world + " " + prettyType;
    }

    public static String prettyDimensionName(String dimension) {
        if (dimension == null) return "Unknown World";
        return prettyDimensionName(getWorldName(dimension), getDimensionType(dimension));
    }

    public static String getTileUrl(String baseSource, String tileset, boolean useDarkTiles, int zoom, int tileX, int tileZ) {
        if (tileset == null) tileset = DEFAULT_TILESET;
        String resolvedTileset = tileset;
        if (useDarkTiles) {
            WorldConfig worldConfig = getWorldConfig(tileset);
            for (DimensionConfig dimensionConfig : worldConfig.dimensions()) {
                if (tileset.equals(dimensionConfig.tileset()) && dimensionConfig.altTileset() != null) {
                    resolvedTileset = dimensionConfig.altTileset();
                    break;
                }
            }
        }
        return String.format("%s%s/%d/%d_%d.png", baseSource, resolvedTileset, zoom, tileX, tileZ);
    }

    public static String getCurrentTileset() {
        if (isInQueue()) return null;
        if (Minecraft.getInstance().level == null) return DEFAULT_TILESET;
        String dimensionPath = CompatUtils.getIdentifier(Minecraft.getInstance().level.dimension()).getPath();
        return getActiveTileset(currentWorld, dimensionPath);
    }

    public static boolean isInQueue() {
        return currentWorld.equals(WORLD_QUEUE);
    }

    public static boolean isInTerra2() {
        return currentWorld.equals(WORLD_TERRA2);
    }
}

