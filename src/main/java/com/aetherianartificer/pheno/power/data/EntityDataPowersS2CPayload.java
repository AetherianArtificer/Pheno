package com.aetherianartificer.pheno.power.data;

import com.aetherianartificer.pheno.Pheno;
import net.minecraft.network.FriendlyByteBuf;
//? if neoforge {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
//?}

import java.util.ArrayList;
import java.util.List;

/** Server to client: the data-power ids an entity carries now, sent when they change and when a player starts tracking it. */
//? if neoforge {
public record EntityDataPowersS2CPayload(int entityId, List<String> ids) implements CustomPacketPayload {
//?} else {
/*public record EntityDataPowersS2CPayload(int entityId, List<String> ids) {
*///?}

    //? if neoforge {
    public static final Type<EntityDataPowersS2CPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "entity_data_powers"));

    public static final StreamCodec<FriendlyByteBuf, EntityDataPowersS2CPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), EntityDataPowersS2CPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(ids.size());
        for (String id : ids) buf.writeUtf(id);
    }

    public static EntityDataPowersS2CPayload read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int count = buf.readVarInt();
        List<String> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) ids.add(buf.readUtf());
        return new EntityDataPowersS2CPayload(entityId, ids);
    }

    /** Client side: record what the entity carries. */
    public static void accept(EntityDataPowersS2CPayload payload) {
        ClientDataPowers.setEntity(payload.entityId(), payload.ids());
    }
}
