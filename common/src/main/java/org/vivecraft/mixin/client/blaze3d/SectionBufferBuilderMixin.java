package org.vivecraft.mixin.client.blaze3d;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.vivecraft.client.extensions.SectionBufferBuilderExtension;

@Mixin(SectionBufferBuilder.class)
public class SectionBufferBuilderMixin implements SectionBufferBuilderExtension {
    @Final
    @Shadow
    private ByteBufferBuilder buffer;

    @Override
    public void vivecraft$freeBuffer() {
        this.buffer.close();
    }

    @Override
    public long vivecraft$getBufferSize() {
        return ((ByteBufferBuilderAccessor) this.buffer).getCapacity();
    }
}
