package com.aetherianartificer.pheno.compat.mca;

import com.aetherianartificer.pheno.mood.Moods;
import com.aetherianartificer.pheno.sex.Sexes;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.MoodGroup;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * MCA's genders and moods as Pheno sexes and moods. A villager's gender is entity-tracked; a player's
 * is MCA's player data (the server's save, or the client's synced copy), so tests agree on both sides.
 */
final class McaSexes {

    private McaSexes() {}

    static Sexes.Facts sex(LivingEntity entity) {
        Gender gender = genderOf(entity);
        if (gender == null || gender == Gender.UNASSIGNED) return null;
        return switch (gender) {
            case FEMALE -> new Sexes.Facts("female", Sexes.Presents.FEMININE, true, true);
            case MALE -> new Sexes.Facts("male", Sexes.Presents.MASCULINE, false, true);
            default -> new Sexes.Facts("neutral", Sexes.Presents.NEUTRAL, false, true);
        };
    }

    static Moods.Mood mood(LivingEntity entity) {
        if (!(entity instanceof VillagerEntityMCA villager)) return null;
        int value = villager.getVillagerBrain().getMoodValue();
        return new Moods.Mood(value, MoodGroup.INSTANCE.getMood(value).getName());
    }

    private static Gender genderOf(LivingEntity entity) {
        if (entity instanceof VillagerEntityMCA villager) return villager.getGenetics().getGender();
        if (entity instanceof Player player) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                return net.conczin.mca.server.world.data.PlayerSaveData.get(serverPlayer).getGender();
            }
            if (player.level().isClientSide()) return ClientPlayerGender.of(player);
        }
        return null;
    }

    /** Client-only MCAClient access, isolated so dedicated servers never load it. */
    private static final class ClientPlayerGender {
        static Gender of(Player player) {
            var data = net.conczin.mca.MCAClient.playerData.get(player.getUUID());
            return data == null ? null : data.getGenetics().getGender();
        }
    }
}
