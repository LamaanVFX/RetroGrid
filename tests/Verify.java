package dev.tenshi.retrogrid;
import java.util.*;
import java.util.zip.ZipFile;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static dev.tenshi.retrogrid.MenuLayout.Page;

public final class Verify {
    static final Map<String,ClassNode> cache=new HashMap<>();
    static void check(boolean test,String s){if(!test)throw new AssertionError(s);}
    static ClassNode node(ZipFile z,String name)throws Exception{
        var entry=z.getEntry(name+".class");
        check(entry!=null,"Missing "+name);
        try(var in=z.getInputStream(entry)){var c=new ClassNode();new ClassReader(in).accept(c,0);return c;}
    }
    static ClassNode lookup(ZipFile z,String name)throws Exception {
        if(!cache.containsKey(name)) cache.put(name,node(z,name));
        return cache.get(name);
    }
    static MethodNode method(ClassNode c,String name,String desc) {
        return c.methods.stream().filter(m->m.name.equals(name)&&m.desc.equals(desc)).findFirst().orElseThrow(()->new AssertionError(c.name+"."+name+desc));
    }
    static void field(ClassNode c,String name,String desc){
        check(c.fields.stream().anyMatch(f->f.name.equals(name)&&f.desc.equals(desc)),c.name+"."+name+":"+desc);
    }
    static void place(String name,String id,String cat,Page page,int slot) {
        check(MenuLayout.locate(name,id,cat).equals(new MenuLayout.Place(page,slot)),name+" -> "+MenuLayout.locate(name,id,cat));
    }
    public static void main(String[] args)throws Exception{
        place("Max Framerate","max_frame_rate","argentum general",Page.VIDEO,3);
        place("Use VBOs","vbo","minecraft",Page.VIDEO,7);
        place("Random Entities","random_entities","argentum_visual_extras entities",Page.QUALITY,5);
        place("Custom Entity Models","custom_entity_models","argentum_visual_extras entities",Page.QUALITY,14);
        place("Custom Item Textures","custom_item_textures","argentum_visual_extras entities",Page.QUALITY,13);
        place("Custom Sky","custom_sky","argentum_visual_extras world",Page.QUALITY,12);
        place("Sky","sky","argentum-extras environment",Page.DETAILS,4);
        place("Lower Sky","lower_sky","argentum-extras environment",Page.DETAILS,-1);
        place("Armor Stands","armor_stands","argentum_visual_extras entities",Page.DETAILS,18);
        place("Entity Shadows","entity_shadows","argentum quality",Page.DETAILS,13);
        place("OpenGL Error Checks","check_gl_errors","argentum advanced",Page.OTHER,11);
        place("Weather","weather","minecraft",Page.OTHER,4);
        place("Animate Only Visible Textures","animate_only_visible_textures","argentum advanced",Page.PERFORMANCE,8);
        place("Safety","xyz","sarcio sarcio",Page.PERFORMANCE,-1);
        place("Unmapped","unmapped","generic",Page.MISC,-1);

        for(var name:List.of("Custom Loading Screens","HD Fonts","Custom Panorama","OptiFine Cosmetics",
                "Custom Block Layers","Enchanting Table Books","Beacon Beams","Second Name Tag Layer","Worn Heads"))
            place(name,"", "argentum_visual_extras entities",Page.MISC,-1);
        place("Armor","armor","argentum visual extras equipment",Page.DETAILS,-1);
        place("Miscellaneous Particles","miscellaneous_particles","argentum extras particles",Page.ANIMATIONS,6);
        place("Animated Textures","animated_textures","argentum extras particles",Page.MISC,-1);
        place("Hide Realms Button","hide_realms_button","argentum advanced",Page.MISC,-1);

        place("Item Frames","item_frames","argentum visual extras entities",Page.QUALITY,17);
        var grid=MenuLayout.grid(List.of("A","Slide 1","B","Slide 2","Slide 3","C"),
                name->name.startsWith("Slide"),List.of("Armor Stands","Item Frames"));
        check(grid.equals(List.of(new MenuLayout.Cell<>("Slide 1",0,0),
                new MenuLayout.Cell<>("Slide 2",0,1),new MenuLayout.Cell<>("Slide 3",1,-1),
                new MenuLayout.Cell<>("A",2,0),new MenuLayout.Cell<>("B",2,1),new MenuLayout.Cell<>("C",3,-1),
                new MenuLayout.Cell<>("Armor Stands",4,0),new MenuLayout.Cell<>("Item Frames",4,1))),
                "Sliders first, odd controls centered, requested final row");
        check(MenuLayout.grid(List.<String>of(),s->true,List.of()).isEmpty(),"empty layout");
        check(MenuLayout.classicVideoGrid(List.of("Graphics","Render Distance","Dynamic Lights")).equals(
                List.of(new MenuLayout.Cell<>("Graphics",0,0),new MenuLayout.Cell<>("Render Distance",0,1),
                new MenuLayout.Cell<>("Dynamic Lights",1,0))),"Main Video Settings preserves classic order without centered sliders");
        check(Arrays.stream(Page.values()).filter(MenuLayout::classicOnly).toList()
                .equals(List.of(Page.DETAILS,Page.QUALITY,Page.ANIMATIONS,Page.OTHER)),"Only the fixed-order pages");
        place("FPS HUD","fps_hud","argentum extras debug hud",Page.OTHER,2);
        place("Held Item Tooltips","held_item_tooltips","minecraft",Page.DETAILS,11);
        place("Spell Particles","spell_particles","argentum extras particles",Page.ANIMATIONS,1);
        place("Smoke and Flame Particles","smoke_and_flame_particles","argentum extras particles",Page.ANIMATIONS,3);
        place("Explosion Particles","explosion_particles","argentum extras particles",Page.ANIMATIONS,0);
        place("Portal Particles","portal_particles","argentum extras particles",Page.ANIMATIONS,2);
        place("Particle Culling","particle_culling","argentum performance",Page.PERFORMANCE,-1);
        place("Fast Particles","fast_particles","argentum performance",Page.PERFORMANCE,-1);
        place("Redstone Particles","redstone_particles","argentum extras particles",Page.ANIMATIONS,4);
        place("Water Particles","water_particles","argentum extras particles",Page.ANIMATIONS,5);
        check(MenuLayout.SLOTS[Page.ANIMATIONS.ordinal()].length==8,"Seven categories and the global Particles selector");
        for(int row=0;row<9;row++)for(int col=0;col<2;col++)
            check(MenuLayout.mirroredVideoColumn(row,col)==(row<6?1-col:col),"Mirror only the pictured rows");
        place("Particles","particles","argentum quality",Page.ANIMATIONS,7);
        try(var game=new ZipFile(args[0]);var arg=new ZipFile(args[1]);var sigma=new ZipFile(args[2]);
            var cel=new ZipFile(args[3]);var mod=new ZipFile(args[4])){
            String u="net/minecraft/unmapped/", screen="L"+u+"C_85740840;";
            var mc=node(game,"net/minecraft/client/Minecraft");
            var opt=node(game,u+"C_88528069");
            var server=node(game,"net/minecraft/server/MinecraftServer");
            var argScreen=node(arg,"dev/rdh/argentum/impl/gui/VideoOptionsScreen");
            var ctrl=node(cel,"org/embeddedt/embeddium/impl/gui/CeleritasVideoOptionsController");
            method(mc,"m_52715402","("+screen+")V");
            method(opt,"m_41805697","()V");
            field(node(game,u+"C_76792751"),"f_04525784","Z");
            method(opt,"m_93956703","(IIF)V");
            method(opt,"m_30778170","(L"+u+"C_85125467;)V");
            method(server,"m_81284093","()V");
            method(node(game,u+"C_29144146"),"m_15599393","()Z");
            var world=node(game,u+"C_64041439");
            method(world,"m_67440400","()L"+u+"C_64676926;");
            method(world,"m_03149087","()V");
            var info=node(game,u+"C_64676926");
            method(info,"m_27413106","()I");
            method(info,"m_96304232","(I)V");
            field(argScreen,"controller","L"+ctrl.name+";");
            field(argScreen,"context","Ldev/rdh/argentum/impl/gui/LegacyDrawContext;");
            field(ctrl,"pages","Ljava/util/List;");
            var apply=method(ctrl,"applyChanges","()V");
            check(Arrays.stream(apply.instructions.toArray()).anyMatch(i->i instanceof MethodInsnNode m&&m.name.equals("applyFlagSideEffects")),"original apply flag effects");
            var sigmaScreen=node(sigma,"dev/tenshi/sigmashaders/client/SigmaScreen");
            check((method(sigmaScreen,"<init>","("+screen+")V").access&Opcodes.ACC_PUBLIC)!=0,"Sigma picker constructor");
            check(mod.getEntry("fabric.mod.json")!=null && mod.getEntry("retrogrid.mixins.json")!=null,"Fabric metadata");
            check(mod.stream().noneMatch(e->e.getName().startsWith("net/minecraft/")||e.getName().startsWith("dev/rdh/")||
                e.getName().startsWith("org/taumc/")||e.getName().startsWith("org/polyfrost/")||e.getName().startsWith("dev/tenshi/sigmashaders/")),"doesn't ship other mods");
            var originHook=node(arg,"dev/rdh/argentum/mixin/features/options/OptionsScreenMixin");
            check(originHook.methods.stream().anyMatch(m->Arrays.stream(m.instructions.toArray()).anyMatch(i->i instanceof MethodInsnNode call&&
                call.owner.equals("net/minecraft/client/Minecraft")&&call.name.equals("m_52715402")&&call.desc.equals("("+screen+")V"))),"Argentum button opens through expected setter");
            for(String name:List.of("MinecraftMenuHook","OptionsHook","SingleplayerWeatherHook")) {
                var c=node(mod,"dev/tenshi/retrogrid/mixin/"+name);
                for(var m:c.methods){
                    if(!m.name.startsWith("retrogrid$"))continue;
                    check(m.visibleAnnotations.stream().anyMatch(a->a.desc.endsWith("/Inject;")||a.desc.endsWith("/ModifyVariable;")),m.name);
                }
            }
        }
        System.out.println("PASS: 44 layout cases, exact menu and weather hooks, original apply path, Sigma constructor, and standalone JAR.");
    }
}
