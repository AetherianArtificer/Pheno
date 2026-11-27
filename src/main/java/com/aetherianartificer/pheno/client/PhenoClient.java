package com.aetherianartificer.pheno.client;

import com.aetherianartificer.pheno.Pheno;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
//?} else {
/*import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
*///?}

/** Client-only wiring: Pheno's cues, climbing, and per-session client state. */
public final class PhenoClient {

    private PhenoClient() {}

    public static void init(IEventBus modBus) {
        if (com.aetherianartificer.pheno.data.Mods.isLoaded("mca")) {
            com.aetherianartificer.pheno.compat.mca.McaClientIntegration.register();
        }
        //? if neoforge {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPre);
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbRender::onRenderLivingPost);
        NeoForge.EVENT_BUS.addListener(com.aetherianartificer.pheno.client.climb.ClimbView::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(ScreenEffectRender::onComputeFov);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) ->
                event.registerAboveAll(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "screen_effects"),
                        (guiGraphics, deltaTracker) -> ScreenEffectRender.render(guiGraphics)));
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
        modBus.addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll("screen_effects",
                        (gui, guiGraphics, partialTick, width, height) -> ScreenEffectRender.render(guiGraphics)));
        *///?}
    }

    private static void tick() {
        com.aetherianartificer.pheno.client.climb.ClimbState.tick();
        com.aetherianartificer.pheno.screen.ScreenEffect.Client.tick();
    }

    private static void clear() {
        ClientToggles.clear();
        com.aetherianartificer.pheno.power.data.ClientDataPowers.clear();
        OverlayClientStore.clear();
        PhenoClientEvents.clear();
        com.aetherianartificer.pheno.client.state.StateFormClient.clear();
        com.aetherianartificer.pheno.cosmetic.CosmeticClientBridge.clear();
        com.aetherianartificer.pheno.screen.ScreenEffect.Client.clear();
    }
}
