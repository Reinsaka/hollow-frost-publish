package dev.hollowfrost.world.gen;

import dev.hollowfrost.client.CableRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Static pair of cable clamps. Sag is in tenths of a block. */
public record Cable(BlockPos a,BlockPos b,int sag) implements CustomPacketPayload {
    private static final Type<Cable> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("hollowfrost","cable"));
    private static final StreamCodec<RegistryFriendlyByteBuf,Cable> CODEC=StreamCodec.composite(
        BlockPos.STREAM_CODEC,Cable::a,BlockPos.STREAM_CODEC,Cable::b,ByteBufCodecs.VAR_INT,Cable::sag,Cable::new);
    @Override public Type<Cable> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(TYPE,CODEC,(payload,ctx)->CableRenderer.accept(payload));
    }
}
