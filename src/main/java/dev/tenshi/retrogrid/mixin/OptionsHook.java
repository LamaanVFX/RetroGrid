package dev.tenshi.retrogrid.mixin;
import dev.tenshi.retrogrid.MenuBridge;
import net.minecraft.unmapped.*;
import java.util.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=C_88528069.class, priority=900, remap=false)
abstract class OptionsHook extends C_85740840 {
    @Unique private boolean retrogrid$positioned;
    @Inject(method="m_41805697()V",at=@At("HEAD"),require=0,remap=false)
    private void retrogrid$reset(CallbackInfo ci) {
        retrogrid$positioned=false;
    }
    // Let the client finish its init hooks before using the positions actually drawn.
    @Inject(method="m_93956703(IIF)V",at=@At("HEAD"),require=0,remap=false)
    private void retrogrid$shaderShortcut(int mouseX,int mouseY,float ticks,CallbackInfo ci) {
        if(retrogrid$positioned)return;
        retrogrid$positioned=true;
        if (!MenuBridge.shaderAvailable()) return;
        C_85125467 packs=null,snooper=null,done=null,secret=null,shader=null,chat=null;
        for(var b:f_78519977) {
            String label=b.f_35112386==null?"":b.f_35112386.replaceAll("§.","").toLowerCase(Locale.ROOT);
            if(b.f_92999450==105)packs=b;
            if(b.f_92999450==104 || label.startsWith("snooper settings"))snooper=b;
            if(b.f_92999450==200)done=b;
            if(b.f_92999450==103)chat=b;
            if(b.f_92999450==8675309 || label.startsWith("super secret settings"))secret=b;
            if(b.f_92999450==MenuBridge.SHADERS || label.startsWith("shader packs"))shader=b;
        }
        if(packs==null)return;
        int left=packs.f_99054304, row=packs.f_24716782, w=packs.m_28570376();
        int right=chat!=null && chat.f_99054304>=left+w ? chat.f_99054304
                : snooper!=null && snooper.f_99054304>=left+w ? snooper.f_99054304 : left+w+10;
        int secretY=row+24;
        int doneY=done==null?0:Math.max(done.f_24716782,secret==null?row+24:secretY+24);
        int bottom=done!=null?doneY+20:secret!=null?secretY+20:row+20;
        int shift=Math.max(0,bottom-f_07021018);
        Map<C_85125467,Integer> xs=new LinkedHashMap<>(),ys=new LinkedHashMap<>();
        if(shift>0){
            for(var b:f_78519977)
                if(b!=done && b!=secret && b!=snooper && b!=shader && b.f_92999450>=100 && b.f_92999450<=110)
                    ys.put(b,b.f_24716782-shift);
            row-=shift;
        }
        if(secret!=null){ xs.put(secret,left); ys.put(secret,secretY-shift); }
        if(done!=null)ys.put(done,doneY-shift);
        if(right<0||right+w>f_05230747||row<0||row+20>f_07021018)return;
        for(var b:f_78519977)if(b!=snooper && b!=shader && b.f_59331544){
            int bx=xs.getOrDefault(b,b.f_99054304), by=ys.getOrDefault(b,b.f_24716782);
            int bw=b.m_28570376();
            if(bx<right+w&&bx+bw>right&&Math.abs(by-row)<20)return;
            if(ys.containsKey(b)){
                if(bx<0||bx+bw>f_05230747||by<0||by+20>f_07021018)return;
                for(var other:f_78519977){
                    if(other==b||other==snooper||other==shader||!other.f_59331544)continue;
                    int ox=xs.getOrDefault(other,other.f_99054304);
                    int oy=ys.getOrDefault(other,other.f_24716782);
                    if(bx<ox+other.m_28570376()&&bx+bw>ox&&Math.abs(by-oy)<20)return;
                }
            }
        }
        xs.forEach((b,bx)->b.f_99054304=bx);
        ys.forEach((b,by)->b.f_24716782=by);
        if(snooper!=null)f_78519977.remove(snooper);
        if(shader==null)f_78519977.add(new C_85125467(MenuBridge.SHADERS,right,row,w,20,"§6Shader Packs..."));
        else {
            shader.f_99054304=right;
            shader.f_24716782=row;
            shader.m_85987159(w);
        }
    }
    @Inject(method="m_30778170(Lnet/minecraft/unmapped/C_85125467;)V",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void retrogrid$openShaders(C_85125467 b,CallbackInfo ci) {
        if(b.f_92999450==MenuBridge.SHADERS && b.f_89460239) {
            if(MenuBridge.openShaders(f_78495264,this)) ci.cancel();
        }
    }
}
