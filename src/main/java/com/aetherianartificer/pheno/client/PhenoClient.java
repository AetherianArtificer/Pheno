package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.Pheno;
import com.aetherianartificer.pheno.client.hud.ResourceClientStore;
import com.aetherianartificer.pheno.client.hud.ResourceHudConfigScreen;
import com.aetherianartificer.pheno.client.hud.ResourceHudOverlay;
import com.aetherianartificer.pheno.client.input.KeybindDetails;
import com.aetherianartificer.pheno.client.input.SyntheticKey;
import com.aetherianartificer.pheno.client.wheel.ClientAbilityLoadout;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
//?} else {
/*import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
*///?}

/** Client-only wiring: Pheno's cues, climbing, the ability wheel, the resource meters and per-session client state. */
public final class PhenoClient {

    private PhenoClient() {}

    //? if neoforge {
    public static void registerConfigScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> ResourceHudConfigScreen.create(parent));
    }
    //?} else {
    /*public static void registerConfigScreen() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> ResourceHudConfigScreen.create(parent)));
    }
    *///?}

    public static void init(IEventBus modBus) {
        if (com.aetherianartificer.pheno.data.Mods.isLoaded("mca")) {
            com.aetherianartificer.pheno.compat.mca.McaClientIntegration.register();
        }
        PhenoClientEvents.onLoadout(ClientAbilityLoadout::accept);
        PhenoClientEvents.onResources(ResourceClientStore::set);
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(PhenoKeys.WHEEL);
            e.register(PhenoKeys.LAYER_SECOND);
            e.register(PhenoKeys.LAYER_THIRD);
            for (KeyMapping key : PhenoKeys.ABILITIES) e.register(key);
        });
        modBus.addListener((RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((ResourceManagerReloadListener) KeybindDetails::reload));
        //? if neoforge {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPre);
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPost);
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbView::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeFov);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) -> {
            event.registerAboveAll(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "screen_effects"),
                    (guiGraphics, deltaTracker) -> ScreenEffectRender.render(guiGraphics));
            event.registerAboveAll(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "resource_bars"),
                    (guiGraphics, deltaTracker) -> ResourceHudOverlay.render(guiGraphics));
        });
        //?} else {
        /*MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.TickEvent.ClientTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) tick();
        });
        MinecraftForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPre);
        MinecraftForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPost);
        MinecraftForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbView::onComputeCameraAngles);
        MinecraftForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeCameraAngles);
        MinecraftForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeFov);
        modBus.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) -> {
            event.registerAboveAll("screen_effects",
                    (gui, guiGraphics, partialTick, width, height) -> ScreenEffectRender.render(guiGraphics));
            event.registerAboveAll("resource_bars",
                    (gui, guiGraphics, partialTick, width, height) -> ResourceHudOverlay.render(guiGraphics));
        });
        *///?}
    }

    private static void tick() {
        com.aetherianartificer.pheno.client.climb.ClimbState.tick();
        com.aetherianartificer.pheno.screen.ScreenEffect.Client.tick();
        PhenoKeys.onClientTick();
    }

    private static void clear() {
        ClientToggles.clear();
        com.aetherianartificer.pheno.power.data.ClientDataPowers.clear();
        OverlayClientStore.clear();
        PhenoClientEvents.clear();
        com.aetherianartificer.pheno.client.state.StateFormClient.clear();
        com.aetherianartificer.pheno.need.NeedClientStore.clear();
        com.aetherianartificer.pheno.cosmetic.CosmeticClientBridge.clear();
        com.aetherianartificer.pheno.screen.ScreenEffect.Client.clear();
        ResourceClientStore.clear();
        ClientAbilityLoadout.clear();
        SyntheticKey.clear();
    }
}
