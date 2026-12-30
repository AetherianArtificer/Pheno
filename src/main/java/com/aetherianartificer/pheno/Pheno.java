package com.aetherianartificer.pheno;

import net.minecraft.server.level.ServerPlayer;
//? if neoforge {
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.function.Supplier;
//?} else if forge {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
*///?}
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pheno: the data-driven behavior framework (powers, conditions, actions, values, selectors and
 * entity states). Other mods register their own types into the registries in
 * {@code com.aetherianartificer.pheno.*} from their common setup.
 */
@Mod(Pheno.MOD_ID)
public class Pheno {
    public static final String MOD_ID = "pheno";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Data-authored keybind wheel actions: an assignable provider and a reload listener. */
    private static final com.aetherianartificer.pheno.assign.WheelActions WHEEL_ACTIONS =
            new com.aetherianartificer.pheno.assign.WheelActions();

    //? if neoforge {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);

    /** Player data that survives death (markers, loadouts and other per-player Pheno state). */
    public static final Supplier<AttachmentType<CompoundTag>> PLAYER_ROOT_DATA = ATTACHMENTS.register(
            "player_data",
            () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC)
                    .copyOnDeath()
                    .build());

    public Pheno(IEventBus modBus, ModContainer modContainer) {
        ATTACHMENTS.register(modBus);
        com.aetherianartificer.pheno.particle.DataParticleTypes.TYPES.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> {
            var pack = com.aetherianartificer.pheno.data.KubeJsPackSource.create(e.getPackType());
            if (pack != null) e.addRepositorySource(c -> c.accept(pack));
        });
        modBus.addListener(this::registerPayloads);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            com.aetherianartificer.pheno.client.PhenoClientConfig.takeOldSettings(
                    net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
            modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,
                    com.aetherianartificer.pheno.client.PhenoClientConfig.SPEC);
            com.aetherianartificer.pheno.client.PhenoClient.registerConfigScreen(modContainer);
            com.aetherianartificer.pheno.client.PhenoClient.init(modBus);
        }
        registerAssignables();
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(this::addReloadListeners);

        bus.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> PhenoEvents.serverTick(e.getServer()));
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> PhenoEvents.serverStopping(e.getServer()));
        bus.addListener((net.neoforged.neoforge.event.level.SleepFinishedTimeEvent e) -> {
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel level) PhenoEvents.nightSkipped(level, e.getNewTime());
        });
        bus.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> PhenoEvents.entityJoin(e.getEntity()));
        bus.addListener((net.neoforged.neoforge.event.tick.EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof net.minecraft.world.entity.LivingEntity living) PhenoEvents.livingTick(living);
        });
        bus.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) PhenoEvents.playerTick(sp);
        });
        bus.addListener((PlayerEvent.Clone e) -> PhenoEvents.clone(e.getOriginal(), e.getEntity(), e.isWasDeath()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayer(sp, com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.snapshot());
                PhenoEvents.login(sp);
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> PhenoEvents.logout(e.getEntity()));
        bus.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) PhenoEvents.startTracking(sp, e.getTarget());
        });
        bus.addListener((net.neoforged.neoforge.event.OnDatapackSyncEvent e) ->
                PhenoEvents.datapackSync(e.getPlayer(), e.getPlayerList().getPlayers()));
        bus.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> {
            if (!townsteadHasOwnCopy()) com.aetherianartificer.pheno.lang.command.PhenoCommand.register(e.getDispatcher(), e.getBuildContext());
        });
        bus.addListener((net.neoforged.neoforge.event.entity.EntityMountEvent e) -> {
            if (e.isMounting() && !com.aetherianartificer.pheno.state.StateForms.canRide(e.getEntityMounting())) {
                e.setCanceled(true);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) ->
                com.aetherianartificer.pheno.event.AttackCharge.record(e.getEntity()));
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) -> {
            float modified = PhenoEvents.incomingDamage(e.getEntity(), e.getSource(), e.getAmount());
            if (modified <= 0f) e.setCanceled(true);
            else e.setAmount(modified);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (PhenoEvents.preventDeath(e.getEntity(), e.getSource())) {
                e.setCanceled(true);
                return;
            }
            PhenoEvents.death(e.getEntity(), e.getSource());
        });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Start e) -> {
            if (PhenoEvents.blocksItemUse(e.getEntity(), e.getItem())) e.setCanceled(true);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish e) ->
                PhenoEvents.itemUseFinished(e.getEntity(), e.getItem()));
        bus.addListener((net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent e) -> {
            if (e.getProblem() == null && PhenoEvents.blocksSleep(e.getEntity())) {
                e.setProblem(net.minecraft.world.entity.player.Player.BedSleepingProblem.OTHER_PROBLEM);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent e) -> {
            if (PhenoEvents.ignoresTarget(e.getEntity(), e.getNewAboutToBeSetTarget())) e.setCanceled(true);
        });
        bus.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity e) -> {
            if (e.getSound() != null && PhenoEvents.blocksSound(e.getEntity(),
                    e.getSound().unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null))) {
                e.setCanceled(true);
            }
        });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingFallEvent e) -> PhenoEvents.fall(e.getEntity()));
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent e) -> PhenoEvents.jump(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> PhenoEvents.changedDimension(e.getEntity(), e.getFrom()));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent e) ->
                PhenoEvents.struckByLightning(e.getEntity()));
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent e) ->
                PhenoEvents.equipmentChanged(e.getEntity()));
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent e) -> {
            float scaled = PhenoEvents.knockback(e.getEntity(), e.getStrength());
            if (scaled <= 0f) e.setCanceled(true);
            else e.setStrength(scaled);
        });
        bus.addListener((PlayerEvent.ItemCraftedEvent e) -> PhenoEvents.crafted(e.getEntity(), e.getCrafting()));
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingHealEvent e) -> {
            float scaled = PhenoEvents.heal(e.getEntity(), e.getAmount());
            if (scaled <= 0f) e.setCanceled(true);
            else e.setAmount(scaled);
        });
        bus.addListener((PlayerEvent.BreakSpeed e) ->
                e.setNewSpeed(PhenoEvents.breakSpeed(e.getEntity(), e.getState(), e.getNewSpeed())));
        bus.addListener((PlayerEvent.HarvestCheck e) -> {
            if (!e.canHarvest() && PhenoEvents.allowsHarvest(e.getEntity(), e.getTargetBlock())) e.setCanHarvest(true);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerXpEvent.XpChange e) ->
                e.setAmount(PhenoEvents.xp(e.getEntity(), e.getAmount())));
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(MOD_ID).versioned("1");
        registrar.playToClient(
                com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload.TYPE,
                com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.aetherianartificer.pheno.screen.ScreenEffectS2CPayload.accept(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.TYPE,
                com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.accept(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.state.StateFormS2CPayload.TYPE,
                com.aetherianartificer.pheno.state.StateFormS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.state.StateFormClient.set(
                                payload.entityId(), payload.rig(), payload.talk(), payload.variants())));
        registrar.playToClient(
                com.aetherianartificer.pheno.cosmetic.CosmeticWearS2CPayload.TYPE,
                com.aetherianartificer.pheno.cosmetic.CosmeticWearS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.cosmetic.CosmeticClientBridge.apply(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload.TYPE,
                com.aetherianartificer.pheno.ability.AbilityLoadoutS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.PhenoClientEvents.acceptLoadout(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload.TYPE,
                com.aetherianartificer.pheno.ability.ResourceSyncS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.PhenoClientEvents.acceptResources(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.ability.AbilityTogglesS2CPayload.TYPE,
                com.aetherianartificer.pheno.ability.AbilityTogglesS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.ClientToggles.set(payload.entityId(), payload.geneIds())));
        registrar.playToClient(
                com.aetherianartificer.pheno.fx.OverlayActiveS2CPayload.TYPE,
                com.aetherianartificer.pheno.fx.OverlayActiveS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.OverlayClientStore.set(payload.geneIds())));
        registrar.playToClient(
                com.aetherianartificer.pheno.ability.EntityGlowS2CPayload.TYPE,
                com.aetherianartificer.pheno.ability.EntityGlowS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.client.EntityGlowClient.apply(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload.TYPE,
                com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.power.data.DataPowerCatalogS2CPayload.accept(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload.TYPE,
                com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.power.data.EntityDataPowersS2CPayload.accept(payload)));
        registrar.playToClient(
                com.aetherianartificer.pheno.need.NeedsS2CPayload.TYPE,
                com.aetherianartificer.pheno.need.NeedsS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() ->
                        com.aetherianartificer.pheno.need.NeedClientStore.accept(payload)));
        registrar.playToServer(
                com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload.TYPE,
                com.aetherianartificer.pheno.ability.ActivateAbilityC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.aetherianartificer.pheno.ability.ActiveAbilities.activate(sp, payload.slot());
                    }
                }));
        registrar.playToServer(
                com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload.TYPE,
                com.aetherianartificer.pheno.ability.AbilityViewRequestC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.aetherianartificer.pheno.ability.ActiveAbilities.syncView(sp);
                    }
                }));
        registrar.playToServer(
                com.aetherianartificer.pheno.ability.AbilityLoadoutC2SPayload.TYPE,
                com.aetherianartificer.pheno.ability.AbilityLoadoutC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.aetherianartificer.pheno.ability.ActiveAbilities.prepare(sp, payload.bySlot());
                    }
                }));
        registrar.playToServer(
                com.aetherianartificer.pheno.trigger.KeyPressC2SPayload.TYPE,
                com.aetherianartificer.pheno.trigger.KeyPressC2SPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer sp) {
                        com.aetherianartificer.pheno.trigger.PowerTriggers.firePress(sp, payload.key());
                    }
                }));
    }
    //?} else if forge {
    /*public Pheno() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        com.aetherianartificer.pheno.particle.DataParticleTypes.TYPES.register(modBus);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener((net.minecraftforge.event.AddPackFindersEvent e) -> {
            var pack = com.aetherianartificer.pheno.data.KubeJsPackSource.create(e.getPackType());
            if (pack != null) e.addRepositorySource(c -> c.accept(pack));
        });
        PhenoNetwork.register();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            com.aetherianartificer.pheno.client.PhenoClientConfig.takeOldSettings(
                    net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get());
            net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
                    com.aetherianartificer.pheno.client.PhenoClientConfig.SPEC);
            com.aetherianartificer.pheno.client.PhenoClient.registerConfigScreen();
            com.aetherianartificer.pheno.client.PhenoClient.init(modBus);
        }
        registerAssignables();
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(this::addReloadListeners);

        bus.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) PhenoEvents.serverTick(e.getServer());
        });
        bus.addListener((net.minecraftforge.event.server.ServerStoppingEvent e) -> PhenoEvents.serverStopping(e.getServer()));
        bus.addListener((net.minecraftforge.event.level.SleepFinishedTimeEvent e) -> {
            if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel level) PhenoEvents.nightSkipped(level, e.getNewTime());
        });
        bus.addListener((net.minecraftforge.event.entity.EntityJoinLevelEvent e) -> PhenoEvents.entityJoin(e.getEntity()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent e) -> PhenoEvents.livingTick(e.getEntity()));
        bus.addListener((net.minecraftforge.event.TickEvent.PlayerTickEvent e) -> {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && e.player instanceof ServerPlayer sp) {
                PhenoEvents.playerTick(sp);
            }
        });
        bus.addListener((PlayerEvent.Clone e) -> PhenoEvents.clone(e.getOriginal(), e.getEntity(), e.isWasDeath()));
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                PhenoNetwork.sendToPlayer(sp, com.aetherianartificer.pheno.particle.DataParticlesS2CPayload.snapshot());
                PhenoEvents.login(sp);
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> PhenoEvents.logout(e.getEntity()));
        bus.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) PhenoEvents.startTracking(sp, e.getTarget());
        });
        bus.addListener((net.minecraftforge.event.OnDatapackSyncEvent e) ->
                PhenoEvents.datapackSync(e.getPlayer(), e.getPlayerList().getPlayers()));
        bus.addListener((net.minecraftforge.event.RegisterCommandsEvent e) -> {
            if (!townsteadHasOwnCopy()) com.aetherianartificer.pheno.lang.command.PhenoCommand.register(e.getDispatcher(), e.getBuildContext());
        });
        bus.addListener((net.minecraftforge.event.entity.EntityMountEvent e) -> {
            if (e.isMounting() && !com.aetherianartificer.pheno.state.StateForms.canRide(e.getEntityMounting())) {
                e.setCanceled(true);
            }
        });
        bus.addListener((net.minecraftforge.event.entity.player.AttackEntityEvent e) ->
                com.aetherianartificer.pheno.event.AttackCharge.record(e.getEntity()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingHurtEvent e) -> {
            float modified = PhenoEvents.incomingDamage(e.getEntity(), e.getSource(), e.getAmount());
            if (modified <= 0f) e.setCanceled(true);
            else e.setAmount(modified);
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingDeathEvent e) -> {
            if (PhenoEvents.preventDeath(e.getEntity(), e.getSource())) {
                e.setCanceled(true);
                return;
            }
            PhenoEvents.death(e.getEntity(), e.getSource());
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start e) -> {
            if (PhenoEvents.blocksItemUse(e.getEntity(), e.getItem())) e.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish e) ->
                PhenoEvents.itemUseFinished(e.getEntity(), e.getItem()));
        bus.addListener((net.minecraftforge.event.entity.player.PlayerSleepInBedEvent e) -> {
            if (e.getResultStatus() == null && PhenoEvents.blocksSleep(e.getEntity())) {
                e.setResult(net.minecraft.world.entity.player.Player.BedSleepingProblem.OTHER_PROBLEM);
            }
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingChangeTargetEvent e) -> {
            if (PhenoEvents.ignoresTarget(e.getEntity(), e.getNewTarget())) e.setCanceled(true);
        });
        bus.addListener((net.minecraftforge.event.PlayLevelSoundEvent.AtEntity e) -> {
            if (e.getSound() != null && PhenoEvents.blocksSound(e.getEntity(),
                    e.getSound().unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null))) {
                e.setCanceled(true);
            }
        });
        bus.addListener((net.minecraftforge.event.entity.living.LivingFallEvent e) -> PhenoEvents.fall(e.getEntity()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) -> PhenoEvents.jump(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> PhenoEvents.changedDimension(e.getEntity(), e.getFrom()));
        bus.addListener((net.minecraftforge.event.entity.EntityStruckByLightningEvent e) ->
                PhenoEvents.struckByLightning(e.getEntity()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent e) ->
                PhenoEvents.equipmentChanged(e.getEntity()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingKnockBackEvent e) -> {
            float scaled = PhenoEvents.knockback(e.getEntity(), e.getStrength());
            if (scaled <= 0f) e.setCanceled(true);
            else e.setStrength(scaled);
        });
        bus.addListener((PlayerEvent.ItemCraftedEvent e) -> PhenoEvents.crafted(e.getEntity(), e.getCrafting()));
        bus.addListener((net.minecraftforge.event.entity.living.LivingHealEvent e) -> {
            float scaled = PhenoEvents.heal(e.getEntity(), e.getAmount());
            if (scaled <= 0f) e.setCanceled(true);
            else e.setAmount(scaled);
        });
        bus.addListener((PlayerEvent.BreakSpeed e) ->
                e.setNewSpeed(PhenoEvents.breakSpeed(e.getEntity(), e.getState(), e.getNewSpeed())));
        bus.addListener((PlayerEvent.HarvestCheck e) -> {
            if (!e.canHarvest() && PhenoEvents.allowsHarvest(e.getEntity(), e.getTargetBlock())) e.setCanHarvest(true);
        });
        bus.addListener((net.minecraftforge.event.entity.player.PlayerXpEvent.XpChange e) ->
                e.setAmount(PhenoEvents.xp(e.getEntity(), e.getAmount())));
    }
    *///?}

    private static void registerAssignables() {
        com.aetherianartificer.pheno.assign.Assignables.register(
                new com.aetherianartificer.pheno.assign.AbilityAssignableProvider());
        com.aetherianartificer.pheno.assign.Assignables.register(WHEEL_ACTIONS);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            PhenoBootstrap.registerAll();
            // Powers from data: power files, power grants and command grants, with their names and icons.
            com.aetherianartificer.pheno.power.Powers.register(com.aetherianartificer.pheno.power.data.DataPowers.INSTANCE);
            com.aetherianartificer.pheno.power.PowerDefinitions.register(com.aetherianartificer.pheno.power.data.DataPowers.INSTANCE);
            // Powers an action gave someone for a while (pheno:grant_power)
            com.aetherianartificer.pheno.power.Powers.register(com.aetherianartificer.pheno.power.TimedPowers.INSTANCE);
            PhenoHooks.addCarrier(com.aetherianartificer.pheno.power.TimedPowers::has);
            PhenoHooks.addCarrier(entity -> com.aetherianartificer.pheno.power.data.DataPowers.targets(entity)
                    || com.aetherianartificer.pheno.power.data.CommandGrants.has(entity));
            com.aetherianartificer.pheno.resource.ResourceStores.register(
                    new com.aetherianartificer.pheno.ability.ResourceValues.Store());
            com.aetherianartificer.pheno.capability.Capabilities.register(
                    new com.aetherianartificer.pheno.capability.PowerCapabilitySource());
            com.aetherianartificer.pheno.capability.Capabilities.register(
                    new com.aetherianartificer.pheno.capability.ModifierAuraSource());
            com.aetherianartificer.pheno.lang.schema.PhenoSchemas.registerAll();
            // Any Townstead registers its own Tough As Nails influence; two would double every warming.
            if (!com.aetherianartificer.pheno.data.Mods.isLoaded("townstead")) com.aetherianartificer.pheno.compat.temperature.PlayerWarmth.register();
            // Other mods' kinds (pheno.api.v1), after all of Pheno's own so none of them can shadow one.
            com.aetherianartificer.pheno.api.impl.v1.Extensions.builtinsReady();
        });
    }

    private static volatile Boolean townsteadCopy;

    /**
     * Whether a Townstead that still carries its own copy of Pheno is installed. Its copy then owns the
     * {@code /pheno} command and the data folders both copies read, so content runs once. A Townstead without
     * a copy uses this one and sets the host hooks itself.
     */
    public static boolean townsteadHasOwnCopy() {
        Boolean known = townsteadCopy;
        if (known == null) {
            boolean found = false;
            if (com.aetherianartificer.pheno.data.Mods.isLoaded("townstead")) {
                try {
                    Class.forName("com.aetherianartificer.townstead.pheno.action.ActionTypes", false, Pheno.class.getClassLoader());
                    found = true;
                } catch (ClassNotFoundException | LinkageError ignored) {
                }
            }
            townsteadCopy = known = found;
        }
        return known;
    }

    private void addReloadListeners(AddReloadListenerEvent event) {
        // Data loads from here on, so another mod's kinds can no longer be registered.
        com.aetherianartificer.pheno.api.impl.v1.Extensions.close();
        if (!townsteadHasOwnCopy()) {
            event.addListener(WHEEL_ACTIONS);
            event.addListener(new com.aetherianartificer.pheno.particle.DataParticles.Loader());
            event.addListener(new com.aetherianartificer.pheno.collection.CollectionJsonLoader());
            event.addListener(new com.aetherianartificer.pheno.state.EntityStateLoaders.Definitions());
            event.addListener(new com.aetherianartificer.pheno.state.EntityStateLoaders.Backings());
            event.addListener(new com.aetherianartificer.pheno.state.EntityStateLoaders.Effects());
        } else {
            LOGGER.info("[pheno] Townstead is installed; its own Pheno loads entity states, collections, "
                    + "wheel actions and data particles, and owns /pheno");
        }
        // Pheno's own folders, never shared with Townstead's copy.
        event.addListener(new com.aetherianartificer.pheno.need.NeedLoader());
        event.addListener(new com.aetherianartificer.pheno.power.data.DataPowerLoaders.Powers());
        event.addListener(new com.aetherianartificer.pheno.power.data.DataPowerLoaders.Grants());
        event.addListener(new com.aetherianartificer.pheno.ability.ResourceHudDefinitions.ColorThemeLoader());
        event.addListener(new com.aetherianartificer.pheno.ability.ResourceHudDefinitions.FrameLoader());
    }
}
