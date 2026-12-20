package dev.tenshi.retrogrid;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.io.IOException;

/** RetroGrid owns only this setting; vanilla 1.8.9 has no persistent weather toggle. */
public final class WeatherSetting {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("retrogrid-weather.txt");
    private static volatile boolean enabled=read();
    private WeatherSetting(){}
    private static boolean read(){
        try{return Files.isRegularFile(FILE)&&Files.readString(FILE).trim().equals("clear");}
        catch(IOException e){MenuBridge.LOG.log(System.Logger.Level.WARNING,"Cannot read RetroGrid weather option",e);return false;}
    }
    public static boolean clear(){return enabled;}
    public static void set(boolean clear) throws IOException {
        if(clear==enabled)return;
        if(clear){
            Files.createDirectories(FILE.getParent());
            Path temp=Files.createTempFile(FILE.getParent(),"retrogrid-weather-",".tmp");
            try {
                Files.writeString(temp,"clear\n");
                try{Files.move(temp,FILE,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
                catch(AtomicMoveNotSupportedException e){Files.move(temp,FILE,StandardCopyOption.REPLACE_EXISTING);}
            } finally {Files.deleteIfExists(temp);}
        } else Files.deleteIfExists(FILE);
        enabled=clear;
    }
}
