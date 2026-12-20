package dev.tenshi.retrogrid;

import java.util.Locale;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;
import java.util.function.Predicate;

final class MenuLayout {
    enum Page {
        VIDEO("Video Settings"), DETAILS("Detail Settings"), QUALITY("Quality Settings"),
        PERFORMANCE("Performance Settings"), ANIMATIONS("Animation Settings"),
        OTHER("Other Settings"), MISC("Miscellaneous");
        final String title;
        Page(String t) { title=t; }
    }
    // Row-major positions in the supplied OptiFine/Badlion references.
    static final String[][] SLOTS={
        {"graphics graphicsmode","renderdistance","smoothlighting ao","maxframerate maxfps frameratelimit fpslimit","smoothlightinglevel","bounce viewbobbing","guiscale","usevbos vbo","brightness gamma","alternateblocks blockalternatives","dynamiclights","dynamicfov"},
        {"clouds renderclouds","cloudheight","trees leaves leafquality","rainsnow rainandsnow weatherquality","sky","stars","sunmoon sunandmoon","showcapes capes","fog","fogstart","translucentblocks","helditemtooltips","droppeditems","entityshadows","vignette","alternateblocks","swampcolors","smoothbiomes biomeblend","armorstands"},
        {"mipmaplevels","mipmaptype","anisotropicfiltering","antialiasing","clearwater","randomentities","bettergrass","bettersnow","customfonts","customcolors","connectedtextures","naturaltextures","customsky","customitems customitemtextures","customentitymodels","customguis","emissivetextures","itemframes"},
        {"smoothfps","smoothworld","fastrender","fastmath","chunkupdates","dynamicupdates","renderregions","lazychunkloading","smartanimations animateonlyvisibletextures"},
        {"explosionparticles","spellparticles","portalparticles","smokeandflameparticles","redstoneparticles","waterparticles","miscellaneousparticles","particles"},
        {"lagometer","debugprofiler","showfps fpshud","advancedtooltips","weather","time","fullscreen","fullscreenmode","3danaglyph anaglyph","autosave","screenshotsize","showglerrors checkglerrors openglerrorchecks"},
        {}
    };
    static boolean classicOnly(Page p) {
        return p==Page.QUALITY || p==Page.DETAILS || p==Page.OTHER || p==Page.ANIMATIONS;
    }
    static int mirroredVideoColumn(int row,int col) {
        return row>=0 && row<6 ? 1-col : col;
    }
    record Cell<T>(T value,int row,int col) {}
    static <T> List<Cell<T>> classicVideoGrid(List<T> ordered) {
        var cells=new ArrayList<Cell<T>>();
        for(int i=0;i<ordered.size();i++)cells.add(new Cell<>(ordered.get(i),i/2,i%2));
        return cells;
    }
    static <T> List<Cell<T>> grid(List<T> ordered,Predicate<T> slider,List<T> pinned) {
        var cells=new ArrayList<Cell<T>>();
        int row=0;
        for(var group:List.of(ordered.stream().filter(slider).toList(),
                ordered.stream().filter(slider.negate()).toList(),pinned)) {
            for(int i=0;i<group.size();i++){
                int col=i%2==0 && i==group.size()-1 ? -1 : i%2;
                cells.add(new Cell<>(group.get(i),row+i/2,col));
            }
            row+=(group.size()+1)/2;
        }
        return cells;
    }
    static String norm(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
    private static final Set<String> MISC_OVERRIDES=Set.of(
            "customloadingscreens","hdfonts","custompanorama","optifinecosmetics",
            "customblocklayers","enchantingtablebooks","beaconbeams","secondnametaglayer",
            "secondarynametaglayer","wornheads",
            "specialplayerears","stuckarrows","leashes","movingpistons",
            "paintings","armorenchantmentglint","helditems");
    record Place(Page page,int slot) {}
    static Place locate(String name,String key,String category) {
        String label=norm(name), id=norm(key), source=norm(category);
        if(MISC_OVERRIDES.contains(label)||MISC_OVERRIDES.contains(id))return new Place(Page.MISC,-1);
        for(Page p:Page.values()) {
            for(int j=0;j<SLOTS[p.ordinal()].length;j++) for(String alias:SLOTS[p.ordinal()][j].split(" "))
                if(alias.equals(label)||alias.equals(id))return new Place(p,j);
        }
        if(label.matches("hiderealmsbutton|persistentkeybindings|logserverdisconnects|releasecrashreserve"))
            return new Place(Page.MISC,-1);
        if(source.matches(".*(performance|advanced|sarcio).*") && !id.matches(".*(debug|errors|screenshot).*"))
            return new Place(Page.PERFORMANCE,-1);
        if(source.matches(".*(particles|animations).*") || id.contains("particle") || label.contains("particle"))
            return new Place(Page.MISC,-1);
        if(source.matches(".*(debughud|cameraeffects).*") || id.matches(".*(vsync|resolution|debug|screenshot|fullscreen).*"))
            return new Place(Page.OTHER,-1);
        if(source.matches(".*(environment|entities|equipment|worldobjects|cosmetic|attachments|world|interfaces).*") ||
                id.matches(".*(sky|fog|cloud|weather|armorstand|cosmetic|culling).*")) return new Place(Page.DETAILS,-1);
        if(source.contains("quality") || id.contains("texture") || source.contains("colors"))return new Place(Page.QUALITY,-1);
        return new Place(Page.MISC,-1);
    }
}
