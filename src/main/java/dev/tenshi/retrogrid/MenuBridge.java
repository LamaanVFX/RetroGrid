package dev.tenshi.retrogrid;
import java.lang.reflect.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.unmapped.*;

public final class MenuBridge {
    public static final int SHADERS=0x7267;
    static final System.Logger LOG=System.getLogger("RetroGrid");
    private static boolean failed;
    private MenuBridge() {}
    public static C_85740840 replace(Minecraft mc,C_85740840 screen) {
        if (failed || Boolean.getBoolean("retrogrid.originalMenu") || screen==null
                || !(mc.f_70816363 instanceof C_88528069)
                || !screen.getClass().getName().equals("dev.rdh.argentum.impl.gui.VideoOptionsScreen")) return screen;
        try { return ClassicScreen.create(screen,mc.f_70816363); }
        catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            failed=true; LOG.log(System.Logger.Level.WARNING,"Incompatible Argentum menu; leaving original active",ex); return screen;
        }
    }
    public static boolean shaderAvailable() {
        if (!FabricLoader.getInstance().isModLoaded("sigmashaders")) return false;
        try { shaderConstructor(); return true; } catch (ReflectiveOperationException | LinkageError e) { return false; }
    }
    private static Constructor<?> shaderConstructor() throws ReflectiveOperationException {
        return Class.forName("dev.tenshi.sigmashaders.client.SigmaScreen",false,MenuBridge.class.getClassLoader())
                .getConstructor(C_85740840.class);
    }
    public static boolean openShaders(Minecraft mc,C_85740840 back) {
        try {
            C_85740840 page=(C_85740840)shaderConstructor().newInstance(back);
            mc.f_58088711.m_18664673(); mc.m_52715402(page); return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.log(System.Logger.Level.WARNING,"Could not open SigmaShaders",e);
            return false;
        }
    }
    static Field field(Class<?> owner,String name) throws ReflectiveOperationException {
        Field f=owner.getDeclaredField(name);
        if(!f.trySetAccessible()) throw new IllegalAccessException(name);
        return f;
    }
    static Method method(Class<?> owner,String name) throws ReflectiveOperationException {
        Method m=owner.getDeclaredMethod(name);
        if(!m.trySetAccessible()) throw new IllegalAccessException(name);
        return m;
    }
}
