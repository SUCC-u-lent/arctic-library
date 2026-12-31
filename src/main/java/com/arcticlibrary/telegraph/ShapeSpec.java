//Human Made, AI Edited (0 created, 0 deleted, 3 modified)
package com.arcticlibrary.telegraph;

import com.arcticlibrary.ArcticLibrary;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public record ShapeSpec(
        Identifier type,
        @Nullable Identifier shader,
        int key,
        int startEntity,
        Vec3d start,
        int endEntity,
        Vec3d end,
        float size,
        float r,
        float g,
        float b,
        float a,
        int ticks,
        Fade fade
) {
    public enum Fade { NONE, IN, OUT, PULSE }

    public static Builder of(Identifier type) {
        return new Builder(type);
    }

    public void write(PacketByteBuf buf) {
        buf.writeIdentifier(type);
        if (shader != null)
            buf.writeIdentifier(shader);
        buf.writeIdentifier(ArcticLibrary.id("unidentifieddddddd"));
        buf.writeVarInt(key);
        buf.writeVarInt(startEntity + 1);
        buf.writeDouble(start.x);
        buf.writeDouble(start.y);
        buf.writeDouble(start.z);
        buf.writeVarInt(endEntity + 1);
        buf.writeDouble(end.x);
        buf.writeDouble(end.y);
        buf.writeDouble(end.z);
        buf.writeFloat(size);
        buf.writeFloat(r);
        buf.writeFloat(g);
        buf.writeFloat(b);
        buf.writeFloat(a);
        buf.writeVarInt(ticks);
        buf.writeEnumConstant(fade);
    }

    public static ShapeSpec read(PacketByteBuf buf) {
        Identifier type = buf.readIdentifier();
        Identifier shader = buf.readIdentifier();
        int key = buf.readVarInt();
        int startEntity = buf.readVarInt() - 1;
        Vec3d start = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        int endEntity = buf.readVarInt() - 1;
        Vec3d end = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        float size = buf.readFloat();
        float r = buf.readFloat();
        float g = buf.readFloat();
        float b = buf.readFloat();
        float a = buf.readFloat();
        int ticks = buf.readVarInt();
        Fade fade = buf.readEnumConstant(Fade.class);
        return new ShapeSpec(type, shader, key, startEntity, start, endEntity, end, size, r, g, b, a, ticks, fade);
    }

    public static final class Builder {
        private final Identifier type;
        private Identifier shader;
        private int key = 0;
        private int startEntity = -1;
        private Vec3d start = Vec3d.ZERO;
        private int endEntity = -1;
        private Vec3d end = Vec3d.ZERO;
        private float size = 1f;
        private float r = 1f, g = 1f, b = 1f, a = 0.5f;
        private int ticks = 20;
        private Fade fade = Fade.NONE;

        private Builder(Identifier type) {
            this.type = type;
        }

        public Builder key(int key) { this.key = key; return this; }
        public Builder from(Vec3d pos) { this.start = pos; this.startEntity = -1; return this; }
        public Builder shader(Identifier identifier) { this.shader = identifier; return this; }
        public Builder fromEntity(Entity e) { this.startEntity = e.getId(); this.start = Vec3d.ZERO; return this; }
        public Builder fromEntity(Entity e, Vec3d offset) { this.startEntity = e.getId(); this.start = offset; return this; }
        public Builder to(Vec3d pos) { this.end = pos; this.endEntity = -1; return this; }
        public Builder toEntity(Entity e) { this.endEntity = e.getId(); this.end = Vec3d.ZERO; return this; }
        public Builder toEntity(Entity e, Vec3d offset) { this.endEntity = e.getId(); this.end = offset; return this; }
        public Builder size(float size) { this.size = size; return this; }
        public Builder color(float r, float g, float b, float a) { this.r = r; this.g = g; this.b = b; this.a = a; return this; }
        public Builder ticks(int ticks) { this.ticks = ticks; return this; }
        public Builder fade(Fade fade) { this.fade = fade; return this; }

        public ShapeSpec build() {
            return new ShapeSpec(type, shader, key, startEntity, start, endEntity, end, size, r, g, b, a, ticks, fade);
        }
    }
}