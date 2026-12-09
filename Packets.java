package com.caseopener;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

public class Packets {
    private static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of("caseopener", path));
    }

    /** Client asks for the list of cases. */
    public record RequestMenu() implements CustomPayload {
        public static final CustomPayload.Id<RequestMenu> ID = id("request_menu");
        public static final PacketCodec<PacketByteBuf, RequestMenu> CODEC =
                CustomPayload.codecOf((value, buf) -> {}, buf -> new RequestMenu());

        @Override
        public CustomPayload.Id<RequestMenu> getId() { return ID; }
    }

    public record CaseInfo(String modId, String name, int price, int itemCount, String icon) {}

    public record Menu(String currency, List<CaseInfo> cases) implements CustomPayload {
        public static final CustomPayload.Id<Menu> ID = id("menu");
        public static final PacketCodec<PacketByteBuf, Menu> CODEC = CustomPayload.codecOf(
                (value, buf) -> {
                    buf.writeString(value.currency);
                    buf.writeCollection(value.cases, (out, c) -> {
                        out.writeString(c.modId());
                        out.writeString(c.name());
                        out.writeVarInt(c.price());
                        out.writeVarInt(c.itemCount());
                        out.writeString(c.icon());
                    });
                },
                buf -> new Menu(buf.readString(), buf.readList(in -> new CaseInfo(
                        in.readString(), in.readString(), in.readVarInt(), in.readVarInt(), in.readString()))));

        @Override
        public CustomPayload.Id<Menu> getId() { return ID; }
    }

    public record Buy(String modId) implements CustomPayload {
        public static final CustomPayload.Id<Buy> ID = id("buy");
        public static final PacketCodec<PacketByteBuf, Buy> CODEC = CustomPayload.codecOf(
                (value, buf) -> buf.writeString(value.modId), buf -> new Buy(buf.readString()));

        @Override
        public CustomPayload.Id<Buy> getId() { return ID; }
    }

    public record ReelEntry(String item, int tier) {}

    /** The items shown while spinning; reel.get(winner) is the prize. */
    public record Result(List<ReelEntry> reel, int winner) implements CustomPayload {
        public static final CustomPayload.Id<Result> ID = id("result");
        public static final PacketCodec<PacketByteBuf, Result> CODEC = CustomPayload.codecOf(
                (value, buf) -> {
                    buf.writeCollection(value.reel, (out, e) -> {
                        out.writeString(e.item());
                        out.writeVarInt(e.tier());
                    });
                    buf.writeVarInt(value.winner);
                },
                buf -> new Result(buf.readList(in -> new ReelEntry(in.readString(), in.readVarInt())), buf.readVarInt()));

        @Override
        public CustomPayload.Id<Result> getId() { return ID; }
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(RequestMenu.ID, RequestMenu.CODEC);
        PayloadTypeRegistry.playC2S().register(Buy.ID, Buy.CODEC);
        PayloadTypeRegistry.playS2C().register(Menu.ID, Menu.CODEC);
        PayloadTypeRegistry.playS2C().register(Result.ID, Result.CODEC);
    }
}
