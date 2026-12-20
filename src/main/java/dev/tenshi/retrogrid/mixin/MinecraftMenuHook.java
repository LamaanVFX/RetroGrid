package dev.tenshi.retrogrid.mixin;
import dev.tenshi.retrogrid.MenuBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.unmapped.C_85740840;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=Minecraft.class,remap=false)
abstract class MinecraftMenuHook {
    @ModifyVariable(method="m_52715402(Lnet/minecraft/unmapped/C_85740840;)V",
            at=@At("HEAD"), argsOnly=true, ordinal=0, require=0, remap=false)
    private C_85740840 retrogrid$replaceVideo(C_85740840 next) {
        return MenuBridge.replace((Minecraft)(Object)this,next);
    }
}
