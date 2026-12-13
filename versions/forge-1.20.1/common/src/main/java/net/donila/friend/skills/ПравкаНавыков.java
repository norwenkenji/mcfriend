package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Клиент -> сервер: навыки после правки в окне (взятые узлы, потраченные очки). */
public record ПравкаНавыков(CompoundTag данные) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("skills_edit");

    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeNbt(this.данные);
    }

    public static ПравкаНавыков read(FriendlyByteBuf buf) {
        CompoundTag данные = buf.readNbt();
        return new ПравкаНавыков(данные == null ? new CompoundTag() : данные);
    }
}
