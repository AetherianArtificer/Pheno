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
import java.util.Map;

/**
 * Server to client: every data power's id and normalized config, sent at login and after each data
 * reload. The client parses the configs with the same power types, so it can predict data powers
 * (movement abilities, dig speed) the way the server applies them.
 */
//? if neoforge {
public record DataPowerCatalogS2CPayload(List<Entry> entries) implements CustomPacketPayload {
//?} else {
/*public record DataPowerCatalogS2CPayload(List<Entry> entries) {
*///?}

    public record Entry(String id, String json) {}

    //? if neoforge {
    public static final Type<DataPowerCatalogS2CPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Pheno.MOD_ID, "data_power_catalog"));

    public static final StreamCodec<FriendlyByteBuf, DataPowerCatalogS2CPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), DataPowerCatalogS2CPayload::read);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    /** The current catalog. */
    public static DataPowerCatalogS2CPayload snapshot() {
        List<Entry> entries = new ArrayList<>();
        for (Map.Entry<net.minecraft.resources.ResourceLocation, DataPower> e : DataPowers.powers().entrySet()) {
            entries.add(new Entry(e.getKey().toString(), e.getValue().json().toString()));
        }
        return new DataPowerCatalogS2CPayload(entries);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entries.size());
        for (Entry entry : entries) {
            buf.writeUtf(entry.id());
            buf.writeUtf(entry.json(), 262144);
        }
    }

    public static DataPowerCatalogS2CPayload read(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) entries.add(new Entry(buf.readUtf(), buf.readUtf(262144)));
        return new DataPowerCatalogS2CPayload(entries);
    }

    /** Client side: replace the catalog. */
    public static void accept(DataPowerCatalogS2CPayload payload) {
        ClientDataPowers.setCatalog(payload.entries());
    }
}
