package com.aetherianartificer.pheno.need;

import com.aetherianartificer.pheno.Pheno;
import net.minecraft.network.FriendlyByteBuf;
//? if neoforge {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

//? if neoforge {
public record NeedsS2CPayload(int entityId, List<Needs.Reading> needs) implements CustomPacketPayload {
//?} else {
/*public record NeedsS2CPayload(int entityId, List<Needs.Reading> needs) {
*///?}

    public NeedsS2CPayload {
        needs = List.copyOf(needs);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(needs.size());
        for (Needs.Reading need : needs) {
            buf.writeResourceLocation(need.id());
            buf.writeFloat((float) need.value());
            buf.writeFloat((float) need.min());
            buf.writeFloat((float) need.max());
            buf.writeUtf(need.band(), 64);
        }
    }

    public static NeedsS2CPayload read(FriendlyByteBuf buf) {
        int entity = buf.readVarInt();
        int count = buf.readVarInt();
        List<Needs.Reading> needs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            needs.add(new Needs.Reading(buf.readResourceLocation(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readUtf(64)));
        }
        return new NeedsS2CPayload(entity, needs);
    }

    //? if neoforge {
    public static final Type<NeedsS2CPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "needs"));
    public static final StreamCodec<FriendlyByteBuf, NeedsS2CPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> payload.write(buf), NeedsS2CPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}
}
