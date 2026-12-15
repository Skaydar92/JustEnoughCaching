package dev.justenoughcaching.mixin;
import dev.justenoughcaching.Benchmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.minecraft.client.multiplayer.ClientPacketListener",remap=false,priority=1100)
abstract class PacketTimer {
    @Inject(method="m_6327_(Lnet/minecraft/network/protocol/game/ClientboundUpdateRecipesPacket;)V",at=@At("HEAD"))
    private void jec$beginPacket(CallbackInfo ci){ Benchmark.begin("packet"); }
    @Inject(method="m_6327_(Lnet/minecraft/network/protocol/game/ClientboundUpdateRecipesPacket;)V",at=@At("RETURN"))
    private void jec$endPacket(CallbackInfo ci){ Benchmark.end("packet"); }
}
