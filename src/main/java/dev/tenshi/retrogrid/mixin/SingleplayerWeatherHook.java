package dev.tenshi.retrogrid.mixin;
import dev.tenshi.retrogrid.WeatherSetting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.unmapped.C_29144146;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=MinecraftServer.class,remap=false)
abstract class SingleplayerWeatherHook {
    @Inject(method="m_81284093()V",at=@At("HEAD"),require=0,remap=false)
    private void retrogrid$clearPrivateWorlds(CallbackInfo ci) {
        MinecraftServer server=(MinecraftServer)(Object)this;
        if (!WeatherSetting.clear() || !(server instanceof C_29144146 integrated) || integrated.m_15599393()) return;
        // Request vanilla's own short clear-weather window. Vanilla owns rain transitions and packets.
        var worlds=server.f_58488472;
        if(worlds!=null && worlds.length>0 && worlds[0]!=null) {
            var info=worlds[0].m_67440400();
            if(info!=null && info.m_27413106()<2)info.m_96304232(2);
        }
    }
}
