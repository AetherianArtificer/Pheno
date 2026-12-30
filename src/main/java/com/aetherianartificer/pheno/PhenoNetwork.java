package com.aetherianartificer.pheno;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
//? if forge {
/*import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Function;
*///?}

/** Pheno's server-to-client packets. NeoForge registers payloads in {@link Pheno}; Forge uses this channel. */
public final class PhenoNetwork {
    private PhenoNetwork() {}

    //? if neoforge {
    public static void sendToPlayer(ServerPlayer player, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sendToTrackingEntity(Entity entity, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(entity, payload);
    }

    public static void sendToServer(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
    }
    //?} else if forge {
    /*private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Pheno.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    static void register() {
        registerS2C(com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload.class,
                (p, buf) -> com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload.write(buf, p),
                com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload::read,
                com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload::accept);
        registerS2C(com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.class,
                (p, buf) -> com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.write(buf, p),
                com.aetherianartificer.pheno.particle.DataParticlesS2CPayload::read,
                com.aetherianartificer.pheno.particle.DataParticlesS2CPayload::accept);
        registerS2C(com.aetherianartificer.pheno.state.StateFormS2CPayload.class,
                com.aetherianartificer.pheno.state.StateFormS2CPayload::write,
                com.aetherianartificer.pheno.state.StateFormS2CPayload::read,
                payload -> com.aetherianartificer.pheno.client.state.StateFormClient.set(
                        payload.entityId(), payload.rig(), payload.talk(), payload.variants()));
        registerS2C(com.aetherianartificer.pheno.cosmetic.CosmeticWearS2CPayload.class,
                com.aetherianartificer.pheno.cosmetic.CosmeticWearS2CPayload::write,
                com.aetherianartificer.pheno.cosmetic.CosmeticWearS2CPayload::read,
                com.aetherianartificer.pheno.cosmetic.CosmeticClientBridge::apply);
        registerS2C(com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload.class,
                com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload::write,
                com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload::read,
                com.aetherianartificer.pheno.client.PhenoClientEvents::acceptLoadout);
        registerS2C(com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload.class,
                com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload::write,
                com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload::read,
                com.aetherianartificer.pheno.client.PhenoClientEvents::acceptResources);
        registerS2C(com.aetherianartificer.pheno.ability.AbilityTogglesS2CPayload.class,
                com.aetherianartificer.pheno.ability.AbilityTogglesS2CPayload::write,
                com.aetherianartificer.pheno.ability.AbilityTogglesS2CPayload::read,
                payload -> com.aetherianartificer.pheno.client.ClientToggles.set(payload.entityId(), payload.geneIds()));
        registerS2C(com.aetherianartificer.pheno.fx.OverlayActiveS2CPayload.class,
                com.aetherianartificer.pheno.fx.OverlayActiveS2CPayload::write,
                com.aetherianartificer.pheno.fx.OverlayActiveS2CPayload::read,
                payload -> com.aetherianartificer.pheno.client.OverlayClientStore.set(payload.geneIds()));
        registerS2C(com.aetherianartificer.pheno.ability.EntityGlowS2CPayload.class,
                com.aetherianartificer.pheno.ability.EntityGlowS2CPayload::write,
                com.aetherianartificer.pheno.ability.EntityGlowS2CPayload::read,
                payload -> com.aetherianartificer.pheno.client.EntityGlowClient.apply(payload));
        registerS2C(com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload.class,
                com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload::write,
                com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload::read,
                com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload::accept);
        registerS2C(com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload.class,
                com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload::write,
                com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload::read,
                com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload::accept);
        registerS2C(com.aetherianartificer.pheno.need.NeedsS2CPayload.class,
                com.aetherianartificer.pheno.need.NeedsS2CPayload::write,
                com.aetherianartificer.pheno.need.NeedsS2CPayload::read,
                com.aetherianartificer.pheno.need.NeedClientStore::accept);
        registerC2S(com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload.class,
                com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload::write,
                com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload::read,
                (payload, sp) -> com.aetherianartificer.pheno.ability.ActiveAbilities.activate(sp, payload.slot()));
        registerC2S(com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload.class,
                com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload::write,
                com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload::read,
                (payload, sp) -> com.aetherianartificer.pheno.ability.ActiveAbilities.syncView(sp));
        registerC2S(com.aetherianartificer.pheno.ability.AbilityLoadoutC2SPayload.class,
                com.aetherianartificer.pheno.ability.AbilityLoadoutC2SPayload::write,
                com.aetherianartificer.pheno.ability.AbilityLoadoutC2SPayload::read,
                (payload, sp) -> com.aetherianartificer.pheno.ability.ActiveAbilities.prepare(sp, payload.bySlot()));
        registerC2S(com.aetherianartificer.pheno.trigger.KeyPressC2SPayload.class,
                com.aetherianartificer.pheno.trigger.KeyPressC2SPayload::write,
                com.aetherianartificer.pheno.trigger.KeyPressC2SPayload::read,
                (payload, sp) -> com.aetherianartificer.pheno.trigger.PowerTriggers.firePress(sp, payload.key()));
    }

    public static <T> void sendToServer(T payload) {
        CHANNEL.sendToServer(payload);
    }

    public static <T> void sendToPlayer(ServerPlayer player, T payload) {
        CHANNEL.sendTo(payload, player.connection.connection, NetworkDirection.PLAY_TO_CLIENT);
    }

    public static <T> void sendToTrackingEntity(Entity entity, T payload) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), payload);
    }

    private static <T> void registerS2C(Class<T> clazz,
                                        java.util.function.BiConsumer<T, FriendlyByteBuf> encoder,
                                        Function<FriendlyByteBuf, T> decoder,
                                        java.util.function.Consumer<T> handler) {
        CHANNEL.registerMessage(nextId++, clazz,
                encoder::accept,
                decoder::apply,
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> handler.accept(msg));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static <T> void registerC2S(Class<T> clazz,
                                        java.util.function.BiConsumer<T, FriendlyByteBuf> encoder,
                                        Function<FriendlyByteBuf, T> decoder,
                                        java.util.function.BiConsumer<T, ServerPlayer> handler) {
        CHANNEL.registerMessage(nextId++, clazz,
                encoder::accept,
                decoder::apply,
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        ServerPlayer sp = ctx.get().getSender();
                        if (sp != null) handler.accept(msg, sp);
                    });
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    *///?}
}
