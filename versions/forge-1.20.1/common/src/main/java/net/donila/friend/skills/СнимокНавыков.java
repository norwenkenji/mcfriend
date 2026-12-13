package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Сервер -> клиент: навыки мира целиком, в том же виде, в каком они лежат в mcfriend_skills. */
public record СнимокНавыков(CompoundTag данные) implements Network.Payload {
    public static final ResourceLocation ID = McFriend.id("skills_snapshot");

    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeNbt(this.данные);
    }

    public static СнимокНавыков read(FriendlyByteBuf buf) {
        CompoundTag данные = buf.readNbt();
        return new СнимокНавыков(данные == null ? new CompoundTag() : данные);
    }
}
