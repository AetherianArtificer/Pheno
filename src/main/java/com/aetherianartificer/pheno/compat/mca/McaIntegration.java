package com.aetherianartificer.pheno.compat.mca;

import com.aetherianartificer.pheno.PhenoHooks;
import com.aetherianartificer.pheno.condition.ConditionTypes;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * MCA Reborn facts, active only when MCA is installed: who a villager is (gender, mood, hearts,
 * residency, children, traits, personality, village), what can be built, a player's chosen skin and
 * model, MCA's body scale, and MCA villagers as power carriers. Nothing outside this package touches
 * MCA classes, so Pheno loads without it.
 */
public final class McaIntegration {

    private McaIntegration() {}

    public static void register() {
        ConditionTypes.register(new HasChildConditionType());
        ConditionTypes.register(new HeartsConditionType());
        com.aetherianartificer.pheno.sex.Sexes.registerReader(McaSexes::sex);
        com.aetherianartificer.pheno.mood.Moods.registerReader(McaSexes::mood);
        ConditionTypes.register(new ResidentConditionType());
        ConditionTypes.register(new CanBuildConditionType());
        ConditionTypes.register(new WearingSkinConditionType());
        ConditionTypes.register(new TraitConditionType());
        ConditionTypes.register(new PersonalityConditionType());
        ConditionTypes.register(new VillageConditionType());
        com.aetherianartificer.pheno.selector.SelectorTypes.register(new VillageSelectorType());
        // Both sides live in the same village: the tighter "my people" test, for abilities that
        // should reach neighbours but not passing strangers.
        com.aetherianartificer.pheno.condition.bientity.BiEntityConditionTypes.register(
                new com.aetherianartificer.pheno.condition.bientity.types.SimpleBiConditionType(
                        "pheno:same_village", McaVillages::shareAVillage));

        PhenoHooks.addCarrier(entity -> entity instanceof VillagerEntityMCA);
        com.aetherianartificer.pheno.lifestage.LifeStages.registerReader(McaIntegration::ageStage);
        PhenoHooks.setEmbodiment(McaIntegration::embodied);

        PhenoHooks.Scale vanilla = PhenoHooks.scale();
        PhenoHooks.setScale(new PhenoHooks.Scale() {
            @Override
            public float horizontal(LivingEntity entity) {
                if (!(entity instanceof VillagerLike<?> villager)) return vanilla.horizontal(entity);
                //? if >=1.21 {
                return villager.getPhysicalHorizontalScaleFactor();
                //?} else {
                /*return villager.getHorizontalScaleFactor();
                *///?}
            }

            @Override
            public float vertical(LivingEntity entity) {
                if (!(entity instanceof VillagerLike<?> villager)) return vanilla.vertical(entity);
                // 1.20.1 MCA has no separate vertical scale; the horizontal factor is uniform there.
                //? if >=1.21 {
                return villager.getPhysicalVerticalScaleFactor();
                //?} else {
                /*return villager.getHorizontalScaleFactor();
                *///?}
            }
        });
    }

    /** MCA's age state for its villagers; null for anyone else. */
    static com.aetherianartificer.pheno.lifestage.LifeStage ageStage(LivingEntity entity) {
        if (!(entity instanceof VillagerEntityMCA villager)) return null;
        return switch (net.conczin.mca.entity.ai.relationship.AgeState.byCurrentAge(villager.getAge())) {
            case BABY -> com.aetherianartificer.pheno.lifestage.LifeStage.BABY;
            case TODDLER -> com.aetherianartificer.pheno.lifestage.LifeStage.TODDLER;
            case CHILD -> com.aetherianartificer.pheno.lifestage.LifeStage.CHILD;
            case TEEN -> com.aetherianartificer.pheno.lifestage.LifeStage.TEEN;
            case ADULT -> com.aetherianartificer.pheno.lifestage.LifeStage.ADULT;
            default -> villager.isBaby() ? com.aetherianartificer.pheno.lifestage.LifeStage.BABY
                    : com.aetherianartificer.pheno.lifestage.LifeStage.ADULT;
        };
    }

    /**
     * Whether an entity wears the body its powers describe: always for a villager; for a player only
     * in MCA's "Villager" model mode, since "Player" and "Vanilla" draw a plain player. Defaults to
     * embodied when the lookup fails.
     */
    static boolean embodied(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return true;
        try {
            int model = net.conczin.mca.server.world.data.PlayerSaveData.get(player)
                    .getEntityData().getInt("PlayerModel");
            return model == VillagerLike.PlayerModel.VILLAGER.ordinal();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
