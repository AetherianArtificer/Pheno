package com.aetherianartificer.pheno.compat.mca;

import com.aetherianartificer.pheno.ability.Ability;
import com.aetherianartificer.pheno.client.ClientPowers;
import com.aetherianartificer.pheno.locomotion.FallStyle;
import net.conczin.mca.MCAClient;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** Client side of the MCA integration: a player draws the body their powers describe only in MCA's villager model. */
public final class McaClientIntegration {

    private McaClientIntegration() {}

    public static void register() {
        ClientPowers.View base = ClientPowers.view();
        ClientPowers.setView(new ClientPowers.View() {
            @Override public boolean isActive(LivingEntity entity, Ability ability) { return base.isActive(entity, ability); }
            @Override public boolean swimsLikeFish(LivingEntity entity) { return base.swimsLikeFish(entity); }
            @Override public boolean drifts(LivingEntity entity) { return base.drifts(entity); }
            @Override public FallStyle fallStyle(LivingEntity entity) { return base.fallStyle(entity); }
            @Override public boolean isToggled(int entityId, String powerId) { return base.isToggled(entityId, powerId); }
            @Override public boolean allowsHarvest(Player player, BlockState state) { return base.allowsHarvest(player, state); }
            @Override public float breakSpeed(Player player, BlockState state, float current) { return base.breakSpeed(player, state, current); }
            @Override public List<TagKey<Fluid>> ignoredFluids(LivingEntity entity) { return base.ignoredFluids(entity); }
            @Override public boolean stuckImmune(LivingEntity entity, BlockState state) { return base.stuckImmune(entity, state); }

            @Override
            public boolean expresses(LivingEntity entity) {
                if (entity instanceof Player player) {
                    try {
                        return MCAClient.isPlayerRendererAllowed() && MCAClient.getPlayerData(player.getUUID())
                                .filter(data -> data.getPlayerModel() == VillagerLike.PlayerModel.VILLAGER).isPresent();
                    } catch (Throwable ignored) {
                        return true;
                    }
                }
                return base.expresses(entity);
            }
        });
    }
}
