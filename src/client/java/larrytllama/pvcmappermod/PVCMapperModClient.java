package larrytllama.pvcmappermod;

import larrytllama.pvcmappermod.utils.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import larrytllama.pvcmappermod.Terra2MapUpload;
import larrytllama.pvcmappermod.mixin.client.TabListMixin;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if <26.1 {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?} else {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;*///?}
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ModifyGame;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents.LiteralContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
//?if >=26.1{
/* import net.fabricmc.fabric.api.client.screen.v1.Screens; */
//?}

public class PVCMapperModClient implements ClientModInitializer {
    public Category MOD_CATEGORY = Category.register(ResIdentifier.of("pvcmappermod", "category").get());
    public KeyMapping OPEN_MAP = new KeyMapping("pvcmappermod.open_map", InputConstants.KEY_M, MOD_CATEGORY);
    public KeyMapping OPEN_SHOPS = new KeyMapping("pvcmappermod.open_shops", InputConstants.KEY_COMMA, MOD_CATEGORY);
    public KeyMapping MINIMAP_ZOOM_IN = new KeyMapping("pvcmappermod.minimap_zoom_in", InputConstants.KEY_EQUALS,
            MOD_CATEGORY);
    public KeyMapping MINIMAP_ZOOM_OUT = new KeyMapping("pvcmappermod.minimap_zoom_out", InputConstants.KEY_MINUS,
            MOD_CATEGORY);

    public FullScreenMap fsm;
    public ShopsScreen shopsScreen = new ShopsScreen(Component.literal("PVC Mapper - Shops View"));
    public Minimap minimap;
    public DirectionsProvider dp;
    public SettingsProvider sp;
    public PlayerFetchUtils pfu;
    public Terra2MapUpload t2mu;

    public static PVCMapperModClient INSTANCE;

    // Brigadier commands execute synchronously inside ChatScreen's text field handler.
    // Setting screen synchronously gets instantly closed/overwritten by the chat screen closing,
    // so we queue the screen/task to open on the very next client tick instead.
    private static net.minecraft.client.gui.screens.Screen NEXT_SCREEN = null;
    private static Runnable NEXT_TICK_TASK = null;

    public static void setScreenOnNextTick(net.minecraft.client.gui.screens.Screen screen) {
        NEXT_SCREEN = screen;
    }
    public static void setScreenOnNextTick(net.minecraft.client.gui.screens.Screen screen, Runnable callback) {
        NEXT_SCREEN = screen;
        NEXT_TICK_TASK = callback;
    }

    public boolean isInPVC = false;

    private static boolean seenMainMenu = false;

    private float inLevelTicks = 0;
    private String pendingQueueWorld = null;
    private String joinedWorld = MapRenderUtils.WORLD_MONDO;
    private int terra2BatchTicks = 0;
    private static final int TERRA2_BATCH_TICKS = 30 * 20; // 30s at 20tps
    private static final int AREA_BORDER_CHECK_TICKS = 20; 

    public ShortArea[] shortAreas = new ShortArea[0];

    MutableComponent[] orwellMessagePrefixes = {
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal("|").withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GRAY)))
            .append(Component.literal(" «Bot» ").withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GOLD)))
            .append(Component.literal("OrwellBeta").withStyle(Style.EMPTY))
            .append(Component.literal(" › ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal(" «Bot» ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("OrwellBeta").withStyle(Style.EMPTY))
            .append(Component.literal(" › ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal("[").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("OrwellBeta").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
            .append(Component.literal(" -> ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("me").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
            .append(Component.literal("] ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal("|").withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.GRAY)))
            .append(Component.literal(" «Bot» ").withStyle(Style.EMPTY.withBold(false).withColor(ChatFormatting.GOLD)))
            .append(Component.literal("Orwell").withStyle(Style.EMPTY))
            .append(Component.literal(" › ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal(" «Bot» ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("Orwell").withStyle(Style.EMPTY))
            .append(Component.literal(" › ").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal("[").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("Orwell").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
            .append(Component.literal(" -> ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD)))
            .append(Component.literal("me").withStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
            .append(Component.literal("] ").withStyle(Style.EMPTY.withColor(ChatFormatting.GOLD))),
        Component.empty().withStyle(Style.EMPTY)
            .append(Component.literal("[").withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY)))
            .append(Component.literal("AFK").withStyle(Style.EMPTY.withBold(true).withColor(ChatFormatting.RED)))
            .append(Component.literal("] ").withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY)))
    };


    boolean wasInPortal = false;
    Entity lastInteractedEntity = null;
    long lastInteractTimestamp = 0;

    public boolean isInPVC() {
        return Minecraft.getInstance().getConnection().getServerData() != null && Minecraft.getInstance().getConnection().getServerData().ip.contains("peacefulvanilla.club");
    }

    @Override
    public void onInitializeClient() {
        // Maybe I'll make this a button for people to press or something
        INSTANCE = this;
        // Settings provider
        SettingsProvider sp = SettingsProvider.getInstance();
        sp.updateSettings();
        this.sp = sp;
        // Set up player fetchererer
        PlayerFetchUtils pfu = new PlayerFetchUtils();
        pfu.fetchOrwellMuteCases().thenAccept((omc) -> {
            pfu.omc = omc;
            LogUtils.debug("Fetch orwell mute cases. Let the chaos begin!");
        });
        pfu.fetchShortAreasAsync().thenAccept(areas -> {
            this.shortAreas = areas;
        });
        new MapperCmdHandler(pfu, this);
        this.pfu = pfu;

        this.t2mu = new Terra2MapUpload();
        // (ClientLevel, LevelChunk)
        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            if(sp.t2TileUploads && isInPVC() && MapRenderUtils.isInTerra2() && CompatUtils.getIdentifier(Minecraft.getInstance().level.dimension()).getPath().equals(MapRenderUtils.OVERWORLD)) {  
                pfu.publishTerra2Chunk(t2mu.getChunkData(chunk), sp.t2maptoken);
            }
        });


        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if(sp.collectData && isInPVC()) {
                lastInteractedEntity = entity;
                lastInteractTimestamp = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
        
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if(screen instanceof MerchantScreen merchantScreen && sp.collectData && isInPVC()) {
                if(lastInteractedEntity != null && (System.currentTimeMillis() - lastInteractTimestamp < 2000)) {
                    AtomicBoolean processed = new AtomicBoolean(); // Thread-safe cos it might run in another one
                    // Trades come after the shop menu instruction for some reason
                    // Add a pre-render check to see if the trades are there yet
                    ScreenEvents.afterTick(merchantScreen)
                    .register((scr) -> { 
                        if(processed.get()) return;
                        if(merchantScreen.getMenu().getOffers() != null && !merchantScreen.getMenu().getOffers().isEmpty()) {
                            AdminShop as = ShopsHandler.decodeShops(merchantScreen, lastInteractedEntity);
                            pfu.publishAdminShop(as);
                            processed.set(true);
                        }
                    });
                }
            }

            if (!seenMainMenu && screen instanceof Screen) {
                seenMainMenu = true;
                // Check for updates
                if(sp.checkForUpdates) {
                    CompletableFuture.runAsync(() -> {
                        pfu.checkForUpdates();
                    });
                }
            }
        });
        this.dp = new DirectionsProvider(pfu, minimap);
        this.minimap = Minimap.attach(pfu, sp, dp);

        HttpClient http = NetworkUtils.HTTP_CLIENT;
        // A daemon thread factory prevents background uploads from being force-killed by JVM when you exit the game
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("pvc-mapper-rank-upload").factory()
        );
        scheduler.scheduleAtFixedRate(() -> {
            if(sp.collectData) {
                CompletableFuture.runAsync(() -> {
                    if(!this.isInPVC || this.minimap.isLoadingIn || !MapRenderUtils.currentWorld.equals(MapRenderUtils.WORLD_MONDO)) return; // I love when borrowing old code just works <3
                    String jsonString = "[";
                    ClientPacketListener connection = Minecraft.getInstance().getConnection();
                    if(connection == null) return;
                    Collection<PlayerInfo> players = connection.getOnlinePlayers();
                    for (PlayerInfo player : players) {
                        // Get the player's username
                        String name = player.getProfile().name();
                        String tabListName = player.getTabListDisplayName().toString();
                        jsonString = jsonString + String.format("{\"n\": \"%s\", \"tln\": \"%s\"},", name, tabListName);
                    }
                    
                    // Trim trailing comma otherwise JSON formatting will have a fit
                    // (And add array enderer too)
                    jsonString = jsonString.substring(0, jsonString.length() - 1) + "]";

                    // Hey you! Yes you, the one trying to scan the source code to see if you can change your rank on the mapper.
                    // It's actually pretty impossible to hide this stuff. I researched, but it's pretty impossible.
                    // So you *could* just change your ranks, but if you do:
                    //   A) You'll annoy the heck out of me
                    //   B) Your entries will probably (hopefully) be updated by another client 5s later
                    //   C) You're mean :(
                    // So, eh, please don't. Thanks <3
                    HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(NetworkUtils.API_V2 + "/rank-upload/setPlayerRanks?me=" + Minecraft.getInstance().player.getGameProfile().name()))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonString))
                        .header("Content-Type", "application/json")
                        .build();
                    try {
                        http.send(req, HttpResponse.BodyHandlers.ofString());
                    } catch(Exception e) {
                        // No bother, we'll just log to console and ignore!
                        // Who actually cares about HTTP error codes? Nothing wrong with ignoring them! *foreshadowing*
                        LogUtils.error("Oh naur! Uploading data to mapper failed. Here's the error:", e);
                    }
                });
            }
        }, 0, 60000, TimeUnit.MILLISECONDS );

        OPEN_MAP = CompatUtils.registerKey(OPEN_MAP);
        OPEN_SHOPS = CompatUtils.registerKey(OPEN_SHOPS);
        MINIMAP_ZOOM_IN = CompatUtils.registerKey(MINIMAP_ZOOM_IN);
        MINIMAP_ZOOM_OUT = CompatUtils.registerKey(MINIMAP_ZOOM_OUT);
        fsm = FullScreenMap.createScreen(Component.literal("PVC Mapper - Map View"), pfu, sp);

        ArrayList<Integer> insideIDs = new ArrayList<Integer>();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Auto-upload nether portals
            if(sp.collectData == true && client.player != null && client.level != null && client.level.getBlockState(client.player.blockPosition()).is(Blocks.NETHER_PORTAL)) {
                LogUtils.debug("Found in portal!");
                if(!this.wasInPortal) {
                    LogUtils.debug("Uploading portal!");
                    this.wasInPortal = true;
                    pfu.publishNetherPortal(client.player.getStringUUID(), client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
                }
            } else {
                this.wasInPortal = false;
            }

            while (OPEN_MAP.consumeClick()) {
                if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                    continue;
                }
                // Alt+M (or Alt+Full-screen-map-key) to hide minimap
                if(CompatUtils.isKeyDown(InputConstants.KEY_LALT) || CompatUtils.isKeyDown(InputConstants.KEY_RALT)) {
                    if(sp.miniMapEnabled) sp.miniMapEnabled = false;
                    else sp.miniMapEnabled = true;
                    sp.saveSettings();
                } else { 
                    CompatUtils.setScreen(fsm);
                }
            }

            while (OPEN_SHOPS.consumeClick()) {
                if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                    continue;
                }
                CompatUtils.setScreen(new ShopsScreen(Component.literal("PVC Mapper - Shops View")));
            }

            while (MINIMAP_ZOOM_IN.consumeClick()) {
                if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                    continue;
                }
                if (this.minimap.zoomlevel != 15) {
                    this.minimap.zoomlevel += 1;
                    this.minimap.resetTileImageCache();
                }
            }

            while (MINIMAP_ZOOM_OUT.consumeClick()) {
                if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                    continue;
                }
                if (this.minimap.zoomlevel != 1) {
                    this.minimap.zoomlevel -= 1;
                    this.minimap.resetTileImageCache();
                }
            }

            // Open queued screen or run queued task
            if (NEXT_SCREEN != null) {
                CompatUtils.setScreen(client, NEXT_SCREEN);
                NEXT_SCREEN = null;
                if (NEXT_TICK_TASK != null) {
                    NEXT_TICK_TASK.run();
                    NEXT_TICK_TASK = null;
                }
            }

            if (client.level == null) return;
            if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                return;
            }

            // Batch and upload chunks every 30 seconds
            if(!pfu.chunkBatch.isEmpty()) {
                terra2BatchTicks++;
                if(terra2BatchTicks >= TERRA2_BATCH_TICKS) {
                    terra2BatchTicks = 0;
                    pfu.uploadTerra2Batch();
                }
            } else {
                terra2BatchTicks = 0;
            }

            inLevelTicks++;
            if(inLevelTicks == 40) {
                inLevelTicks = 0;
                // Janky AF Terra2 detector with the tab list (of all things)
                PlayerTabOverlay tabList = Minecraft.getInstance().gui.
                    //? if >=26.2 {
                    /*hud.*/
                    //?}
                    getTabList();
                
                String previousWorld = MapRenderUtils.currentWorld;

                // Check against IP if in server
                if( Minecraft.getInstance().getConnection().getServerData() != null && 
                    Minecraft.getInstance().getConnection().getServerData().ip.contains("peacefulvanilla.club")) { // Just in case they change the subdomain
                    // If null, we're in Terra2
                    if(((TabListMixin) tabList).getHeader() == null || ((TabListMixin) tabList).getFooter() == null) {
                        MapRenderUtils.currentWorld = MapRenderUtils.WORLD_TERRA2;
                    } else {
                        String footerText = ((TabListMixin) tabList).getFooter().getString();
                        // Missing footer text, in Queue
                        if (!footerText.contains("Visit the website for more info")) {
                            MapRenderUtils.currentWorld = MapRenderUtils.WORLD_QUEUE;
                            if (footerText.startsWith(MapRenderUtils.WORLD_CIELO)) {
                                pendingQueueWorld = MapRenderUtils.WORLD_CIELO;
                            } else if (footerText.startsWith(MapRenderUtils.WORLD_TERRA2)) {
                                pendingQueueWorld = MapRenderUtils.WORLD_TERRA2;
                            } else if (footerText.startsWith(MapRenderUtils.WORLD_MONDO)) {
                                pendingQueueWorld = MapRenderUtils.WORLD_MONDO;
                            }
                        // Otherwise keep the world we transferred into (Mondo by default, or Cielo from Queue)
                        } else {
                            MapRenderUtils.currentWorld = joinedWorld;
                        }
                    }
                    isInPVC = true;
                } else {
                    // Just assume they want mondo, I don't care lol
                    MapRenderUtils.currentWorld = MapRenderUtils.WORLD_MONDO;
                    isInPVC = false; // Prevent sending ranks when not in server
                }
                minimap.isLoadingIn = false;

                if (!previousWorld.equals(MapRenderUtils.currentWorld)) {
                    insideIDs.clear();
                }
            } 
            if(inLevelTicks % AREA_BORDER_CHECK_TICKS == 0) {
                // Update less! :)
                if (Minecraft.getInstance().player == null || Minecraft.getInstance().level == null) return;
                String currentTileset = MapRenderUtils.getCurrentTileset();
                if (MapRenderUtils.isInQueue() || this.minimap.isLoadingIn || currentTileset == null) {
                    insideIDs.clear();
                    return;
                }
    
                int x = Minecraft.getInstance().player.getBlockX();
                int z = Minecraft.getInstance().player.getBlockZ();
    
                // Start up area popups
                for (int i = 0; i < this.shortAreas.length; i++) {
                    if (
                        this.shortAreas[i].dimension.equals(currentTileset) &&
                        this.shortAreas[i].maxX > x &&
                        this.shortAreas[i].maxY > z &&
                        this.shortAreas[i].minX < x &&
                        this.shortAreas[i].minY < z &&
                        this.shortAreas[i].polygon.contains(x, z)
                    ) {
                        if (insideIDs.contains(this.shortAreas[i].id)) continue;
                        if (sp.showWelcomePopup) CompatUtils.addToast(new WelcomeToast(Component.literal("Welcome to:"), Component.literal(this.shortAreas[i].name)));
                        insideIDs.add(this.shortAreas[i].id);
                    } else {
                        if(insideIDs.remove(Integer.valueOf(this.shortAreas[i].id))) {
                            if (sp.showLeavingPopup) CompatUtils.addToast(new WelcomeToast( Component.literal("Now leaving:"), Component.literal(this.shortAreas[i].name)));
                        }
                    }
                }
            }
        });
        ClientPlayConnectionEvents.JOIN.register((a, b, c) -> {
            joinedWorld = pendingQueueWorld != null ? pendingQueueWorld : MapRenderUtils.WORLD_MONDO;
            pendingQueueWorld = null;
            MapRenderUtils.currentWorld = joinedWorld;
            minimap.isLoadingIn = true;
            inLevelTicks = 0;
            insideIDs.clear();
            pfu.startUpdates(); // TODO: Renable when in PVC
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            pendingQueueWorld = null;
            joinedWorld = MapRenderUtils.WORLD_MONDO;
            MapRenderUtils.currentWorld = MapRenderUtils.WORLD_MONDO;
            insideIDs.clear();
            pfu.stopUpdates();
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            scheduler.shutdownNow();
            fsm.executor.shutdownNow();
            pfu.stopUpdates();
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
                return true;
            }
            if (Minecraft.getInstance().player == null) return true;
            String text = message.getString();
            if(text.trim().length() == 0) return false;
            if (text.contains("[PVC QUEUE] Connecting ")) {
                String playerName = Minecraft.getInstance().player.getGameProfile().name();
                String prefix = "Connecting " + playerName + " to ";
                int index = text.indexOf(prefix);
                if (index != -1) {
                    String destination = text.substring(index + prefix.length()).replace(".", "").trim();
                    if (destination.equalsIgnoreCase(MapRenderUtils.WORLD_CIELO)) {
                        pendingQueueWorld = MapRenderUtils.WORLD_CIELO;
                    } else if (destination.equalsIgnoreCase(MapRenderUtils.WORLD_TERRA2)) {
                        pendingQueueWorld = MapRenderUtils.WORLD_TERRA2;
                    } else if (destination.equalsIgnoreCase(MapRenderUtils.WORLD_MONDO)) {
                        pendingQueueWorld = MapRenderUtils.WORLD_MONDO;
                    }
                }
            }
            boolean isOtherPlayerMention = this.isOtherPlayerMention(text);
            boolean isBotMsg = false;
            for (int i = 0; i < orwellMessagePrefixes.length; i++) {
                if(text.startsWith(orwellMessagePrefixes[i].getString())) isBotMsg = true;
            }
            if (!isBotMsg) return true;
            if(sp.orwellMeter == OrwellianMeter.FULL_MUTE ||
               ((sp.orwellMeter == OrwellianMeter.SMART || sp.orwellMeter == OrwellianMeter.ANGY) && isOtherPlayerMention)) {
                    for (int ii = 0; ii < pfu.omc.length; ii++) { // Apply our custom case if present
                        if(text.contains(pfu.omc[ii].includes)) return true;
                    }
                    return false;
               }
            return true;
        });

        // Get rid of Orwell to make him angy
        ClientReceiveMessageEvents.MODIFY_GAME.register(this.messageRunner);
    }

    private boolean isOtherPlayerMention(String text) {
        if (!text.contains("@")) return false;
        if (Minecraft.getInstance().player == null) return false;
        String playerName = Minecraft.getInstance().player.getPlainTextName();
        for (String word : text.split("\\s+")) {
            if (word.startsWith("@")) {
                String mentionName = word.substring(1).replaceAll("[^A-Za-z0-9_]", "");
                if (!mentionName.equals(playerName)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Crawl through a string and add hover details to player names
    private Component addPlayerDetailsToChat(Component message) {
        MutableComponent out = Component.empty(); // Start with empty message
        // Don't override existing hovering
        if (out.getStyle().getHoverEvent() == null) {
            // If the message has siblings, move down the tree
            if (message.getContents() instanceof TranslatableContents translatable) {
                if(!translatable.getKey().equals("%s")) { // Ignore non-chat messages
                    return message;
                }
                for (Object arg : translatable.getArgs()) {
                    if (arg instanceof Component component) {
                        out.append(addPlayerDetailsToChat(component));
                    } else if (arg instanceof String string) {
                        out.append(Component.literal(string));
                    }
                }
            } else if (message.getSiblings().size() > 0) {
                if (message.getContents() instanceof LiteralContents literal) {
                    out = Component.literal(literal.text()).withStyle(message.getStyle());
                }
                for (Component child : message.getSiblings()) {
                    out.append(addPlayerDetailsToChat(child));
                }
            // If the message doesn't have siblings, check its text for players
            } else {

                // Do a check to see if any player names are in this message
                PlayerFetch foundplayer = null;
                for (PlayerFetch player : pfu.getPlayers()) {
                    if (
                        message.getString().contains(player.name) ||
                        (player.nickname != null && message.getString().contains(player.nickname))
                    ) {
                        foundplayer = player;
                        break;
                    }
                }
                
                if(foundplayer != null) {
                    out.append(message.copy().withStyle(message.getStyle().withHoverEvent(
                        new HoverEvent.ShowText(Component.empty()
                            .append(Component.literal(foundplayer.name).withStyle(Style.EMPTY.withBold(true)))
                            .append(Component.literal( (foundplayer.nickname!=null?" ("+foundplayer.nickname+")":"") + "\n" ).setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)))
                            .append(Component.literal(String.format("%d, %d, %d in %s\n",foundplayer.x,foundplayer.y,foundplayer.z, MapRenderUtils.prettyDimensionName(foundplayer.world))))
                            .append(Component.literal(
                                foundplayer.isAFK 
                                ? String.format("AFK for %d mins", (Instant.now().toEpochMilli() - Instant.parse(foundplayer.afksince).toEpochMilli()) / 60000)
                                : "Currently Active" 
                            )
                        )
                        )
                    )));
                } else {
                    out.append(message);
                }
            }
        }
        return out;
    }

    private ModifyGame messageRunner = (message, overlay) -> {
        if(!sp.showInOtherPlaces && !pfu.isInPVC()) {
            return message;
        }
        
        // If a game chat message
        if(message.getContents() instanceof TranslatableContents translatable) {
            // Helpfully, PVC's chat system adds this in for anti-chat reporting. Thank you Nem <3
            // P.S Please don't change it
            if(translatable.getKey().equals("%s")) { 
                return addPlayerDetailsToChat(message);
            }
        }
        
        if(sp.orwellMeter == OrwellianMeter.ALL) {
            Component out = message;
            return out;
        }
        // Orwell message types:
        
        String text = message.getString();
        int applicablePrefix = -1;
        for (int i = 0; i < orwellMessagePrefixes.length; i++) {
            if(text.startsWith(orwellMessagePrefixes[i].getString())) {
                applicablePrefix = i;
                break;
            }
        }
        if(applicablePrefix != -1) {
            if(pfu.omc == null) return message;
            for (int i = 0; i < pfu.omc.length; i++) {
                if(pfu.omc[i] == null || pfu.omc[i].includes == null) continue;
                if(sp.orwellMeter == OrwellianMeter.SMART && pfu.omc[i].replacewith == null) continue;
                if(sp.orwellMeter == OrwellianMeter.ANGY && pfu.omc[i].angyreplace == null) continue;
                String otherplayer = "player";
                if(text.contains(pfu.omc[i].includes)) {
                    for (String word : text.split("\\s+")) {
                        if(word.startsWith("@") && word.length() > 1) {
                            otherplayer = word.substring(1);
                            break;
                        }
                    }
                    if(sp.orwellMeter == OrwellianMeter.SMART) {
                        String outputtext = pfu.omc[i].replacewith
                            .replaceAll("%player%", Minecraft.getInstance().player.getPlainTextName())
                            .replaceAll("%otherplayer%", otherplayer);
                        if(pfu.omc[i].important) {
                            return orwellMessagePrefixes[applicablePrefix].append(Component.literal(outputtext).withStyle(Style.EMPTY)).withStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(Component.literal("Original message content:\n").append(message))));
                        } else {
                            return Component.literal(outputtext).withStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY).withItalic(true).withHoverEvent(new HoverEvent.ShowText(Component.literal("Original message content:\n").append(message))));
                        }
                    } else if(sp.orwellMeter == OrwellianMeter.ANGY) {
                        String outputtext = pfu.omc[i].angyreplace
                            .replaceAll("%player%", Minecraft.getInstance().player.getPlainTextName())
                            .replaceAll("%otherplayer%", otherplayer);
                        return orwellMessagePrefixes[applicablePrefix].append(Component.literal(outputtext).withStyle(Style.EMPTY)).withStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(Component.literal("Original message content:\n").append(message))));
                    }
                } else if(sp.orwellMeter == OrwellianMeter.ANGY) {
                    String outputtext = pfu.omc[i].angyreplace
                        .replaceAll("%player%", Minecraft.getInstance().player.getPlainTextName())
                        .replaceAll("%otherplayer%", otherplayer);
                    return orwellMessagePrefixes[applicablePrefix].append(Component.literal(outputtext).withStyle(Style.EMPTY)).withStyle(Style.EMPTY.withHoverEvent(new HoverEvent.ShowText(Component.literal("Modified by PVC Mapper Mod\nOriginal message content:\n").append(message))));
                }
            }
            // If Orwell is mentioning someone, but not us: ignore
            if(text.contains("@")) {
                if(text.contains(Minecraft.getInstance().player.getPlainTextName())) {
                    return message;
                }
            }
            return message;
        }
        return message;
    };
}
