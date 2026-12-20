package dev.tenshi.retrogrid;

import org.embeddedt.embeddium.impl.gui.framework.TextComponent;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.unmapped.*;
import org.embeddedt.embeddium.impl.gui.CeleritasVideoOptionsController;
import org.taumc.celeritas.api.options.control.*;
import org.taumc.celeritas.api.options.structure.*;
import static dev.tenshi.retrogrid.MenuLayout.Page;

public final class ClassicScreen extends C_85740840 {
    private final Session session;
    private final Page page;
    private final ClassicScreen root;
    private int scroll, maxScroll;
    private boolean rebuild;
    private String error;
    private int hoverX,hoverY;
    private long hoverSince;
    private static final String ON="§aON", OFF="§cOFF";

    private ClassicScreen(Session ui,Page page,ClassicScreen root) {
        this.session=ui; this.page=page; this.root=root==null?this:root;
    }
    public static ClassicScreen create(C_85740840 original,C_85740840 back) throws ReflectiveOperationException {
        return new ClassicScreen(new Session(original,back),Page.VIDEO,null);
    }
    record Entry(String label,String tip,Supplier<String> value,BooleanSupplier available,
                 Runnable step,IntConsumer slide,IntSupplier position,Consumer<Boolean> bulk) {}
    record Assigned(Entry entry,int slot) {}

    static final class Session {
        final C_85740840 original, back;
        final Object controller;
        final Object text;
        final Method extract;
        final Method apply;
        final List<Option<?>> options=new ArrayList<>();
        final EnumMap<Page,List<Assigned>> pages=new EnumMap<>(Page.class);
        final boolean[] vanillaDirty=new boolean[4];
        boolean vbo, tooltips, clearWeather, heldTooltips;
        boolean unsupported;
        Session(C_85740840 original,C_85740840 back) throws ReflectiveOperationException {
            this.original=original; this.back=back;
            controller=MenuBridge.field(original.getClass(),"controller").get(original);
            apply=MenuBridge.method(CeleritasVideoOptionsController.class,"applyChanges");
            text=MenuBridge.field(original.getClass(),"context").get(original);
            extract=text.getClass().getDeclaredMethod("extractString",TextComponent.class);
            if(!extract.trySetAccessible())throw new IllegalAccessException("extractString");
            for(Page p:Page.values()) pages.put(p,new ArrayList<>());
            List<?> all=(List<?>)MenuBridge.field(CeleritasVideoOptionsController.class,"pages").get(controller);
            if(all.isEmpty())throw new IllegalStateException("No Argentum option pages");
            boolean nativeVbo=false, nativeTips=false, nativeHeldTips=false;
            Minecraft mc=Minecraft.m_20213497();
            vbo=mc.f_58088711.m_61092634(C_76792751.C_92207510.f_11114870);
            tooltips=mc.f_58088711.f_48790454;
            heldTooltips=mc.f_58088711.f_04525784;
            clearWeather=WeatherSetting.clear();
            for(Object item:all) {
                OptionPage page=(OptionPage)item;
                for(Option<?> o:page.getOptions()) {
                    options.add(o);
                    String name=string(o.getName());
                    String id=o.getId()==null?"":o.getId().getPath();
                    var place=MenuLayout.locate(name,id,page.getId().getModId()+" "+page.getId().getPath());
                    Entry entry=adapt(o,name);
                    if(entry==null){unsupported=true;continue;}
                    if(place.page()==Page.VIDEO && place.slot()==7) nativeVbo=true;
                    if(place.page()==Page.OTHER && place.slot()==3) nativeTips=true;
                    if(place.page()==Page.DETAILS && place.slot()==11) nativeHeldTips=true;
                    add(place.page(),place.slot(),entry);
                    // Both classic screens expose the same underlying option.
                    if(place.page()==Page.VIDEO && place.slot()==9)add(Page.DETAILS,15,entry);

                }
            }
            if(!nativeVbo) add(Page.VIDEO,7,new Entry("Use VBOs","Changes Minecraft’s VBO setting. Argentum’s own chunk renderer is not switched by this option.",()->vbo?ON:OFF,()->true,()->{vbo=!vbo;vanillaDirty[0]=true;},null,null,null));
            if(!nativeTips) add(Page.OTHER,3,new Entry("Advanced Tooltips","Show extra item information (the Minecraft F3+H setting).",()->tooltips?ON:OFF,()->true,()->{tooltips=!tooltips;vanillaDirty[1]=true;},null,null,null));
            if(!nativeHeldTips) add(Page.DETAILS,11,new Entry("Held Item Tooltips","Show the selected item name above the hotbar.",()->heldTooltips?ON:OFF,()->true,()->{heldTooltips=!heldTooltips;vanillaDirty[3]=true;},null,null,null));
            add(Page.OTHER,4,new Entry("Weather","Off keeps private single-player worlds clear. Remote servers and worlds open to LAN are unaffected.",()->clearWeather?OFF:ON,()->true,()->{clearWeather=!clearWeather;vanillaDirty[2]=true;},null,null,null));
        }
        String string(TextComponent t) {
            try { return (String)extract.invoke(text,t); }
            catch (ReflectiveOperationException e){throw new IllegalStateException("Cannot render option text",e);}
        }
        void add(Page p,int slot,Entry entry) {
            var rows=pages.get(p);
            int pos=slot;
            if(pos>=0 && rows.stream().anyMatch(e->e.slot==pos)) slot=-1;
            rows.add(new Assigned(entry,slot));
        }
        @SuppressWarnings({"unchecked","rawtypes"})
        Entry adapt(Option option,String label) {
            var control=option.getControl();
            String tip=option.getTooltip()==null?"":string(option.getTooltip());
            if(control instanceof TickBoxControl) {
                return new Entry(label,tip,()->Boolean.TRUE.equals(option.getValue())?ON:OFF,option::isAvailable,
                        ()->option.setValue(!Boolean.TRUE.equals(option.getValue())),null,null,
                        b->{if(option.isAvailable())option.setValue(b);});
            }
            if(control instanceof SliderControl) {
                try {
                    int min=MenuBridge.field(SliderControl.class,"min").getInt(control);
                    int max=MenuBridge.field(SliderControl.class,"max").getInt(control);
                    int step=MenuBridge.field(SliderControl.class,"interval").getInt(control);
                    var fmt=(ControlValueFormatter)MenuBridge.field(SliderControl.class,"mode").get(control);
                    if(max<=min||step<1)return null;
                    return new Entry(label,tip,()->string(fmt.format((Integer)option.getValue())),option::isAvailable,null,
                            percent->option.setValue(Math.min(max,min+Math.round((max-min)*percent/(1000f*step))*step)),
                            ()->Math.round(((Integer)option.getValue()-min)*1000f/(max-min)),null);
                } catch(ReflectiveOperationException e){return null;}
            }
            if(control instanceof CyclingControl cycle) {
                try {
                    Object[] values=(Object[])MenuBridge.field(CyclingControl.class,"allowedValues").get(cycle);
                    var names=cycle.getNames();
                    if(values.length==0||values.length!=names.length)return null;
                    IntSupplier index=()->Arrays.asList(values).indexOf(option.getValue());
                    return new Entry(label,tip,()->{int i=index.getAsInt();return i<0?String.valueOf(option.getValue()):string(names[i]);},
                            option::isAvailable,()->option.setValue(values[(index.getAsInt()+1)%values.length]),null,null,null);
                } catch(ReflectiveOperationException e){return null;}
            }
            return null;
        }
        void save(Minecraft mc) throws ReflectiveOperationException,java.io.IOException {
            if(options.stream().anyMatch(Option::hasChanged)) apply.invoke(controller);
            var cfg=mc.f_58088711;
            if(vanillaDirty[0] && cfg.m_61092634(C_76792751.C_92207510.f_11114870)!=vbo)
                cfg.m_71501666(C_76792751.C_92207510.f_11114870,1);
            if(vanillaDirty[1])cfg.f_48790454=tooltips;
            if(vanillaDirty[3])cfg.f_04525784=heldTooltips;
            if(vanillaDirty[0]||vanillaDirty[1]||vanillaDirty[3])cfg.m_18664673();
            if(vanillaDirty[2])WeatherSetting.set(clearWeather);
            Arrays.fill(vanillaDirty,false);
        }
    }
    private int column(int col,int w) {return f_05230747/2-w-5+(w+10)*col;}
    private int startY(){return Math.max(32,Math.min(66,f_07021018/6-12));}
    @Override public void m_41805697() { layout(); }
    private void layout(){
        f_78519977.clear();
        int w=Math.min(150,Math.max(52,(f_05230747-22)/2));
        var ordered=new ArrayList<Entry>();
        var entries=session.pages.get(page);
        entries.stream().filter(a->a.slot>=0).sorted(Comparator.comparingInt(Assigned::slot))
                .forEach(a->ordered.add(a.entry));
        if(!MenuLayout.classicOnly(page)) for(Assigned a:entries)if(a.slot<0)ordered.add(a.entry);
        var cells=page==Page.VIDEO||MenuLayout.classicOnly(page) ? MenuLayout.classicVideoGrid(ordered)
                : MenuLayout.grid(ordered,e->e.slide!=null,List.of());
        int rows=cells.isEmpty()?0:cells.get(cells.size()-1).row()+1;
        int submenu=page==Page.VIDEO?ordered.size():rows*2;
        int pairedRowPad=(submenu+5)&1;
        int n=submenu+(page==Page.VIDEO?8+pairedRowPad:0);
        int display=Math.max(1,(f_07021018-startY()-47)/21);
        maxScroll=Math.max(0,(n+1)/2-display);
        scroll=Math.max(0,Math.min(scroll,maxScroll));
        for(var cell:cells){
            if(!inside(cell.row()*2,display))continue;
            int y=startY()+21*(cell.row()-scroll);
            int col=page==Page.VIDEO ? MenuLayout.mirroredVideoColumn(cell.row(),cell.col()) : cell.col();
            int x=col<0?(f_05230747-w)/2:column(col,w);
            f_78519977.add(new SettingButton(1000+cell.row()*2+Math.max(0,cell.col()),x,y,w,cell.value()));
        }
        if(page==Page.VIDEO){
            final Page[] order={null,Page.QUALITY,Page.DETAILS,Page.PERFORMANCE,Page.ANIMATIONS,Page.MISC,Page.OTHER,null};
            String[] labels={"Shaders...","Quality...","Details...","Performance...","Animations...","Miscellaneous...","Other...","Original Menu..."};
            for (int i=0;i<order.length;i++){
                int p=submenu+i+(i>=5?pairedRowPad:0);
                if(!inside(p,display))continue;
                final int ix=i;
                var b=button(column(i==0?MenuLayout.mirroredVideoColumn(p/2,p%2):p%2,w),startY()+21*(p/2-scroll),w,labels[i],()->{
                    if(ix==0) { if(!MenuBridge.openShaders(f_78495264,this))error="SigmaShaders is not available."; }
                    else if(ix==7) saveAndGo(session.original);
                    else f_78495264.m_52715402(new ClassicScreen(session,order[ix],root));
                });
                if(i==0)b.f_89460239=MenuBridge.shaderAvailable();
            }
        }
        int bottom=Math.min(f_07021018-28,startY()+Math.min(display,(n+1)/2)*21+4);
        int doneW=Math.min(200,w*2+10);
        button((f_05230747-doneW)/2,bottom,doneW,"§aDone",this::done);
    }
    private boolean inside(int n,int rows){return n/2>=scroll && n/2<scroll+rows;}
    private ActionButton button(int x,int y,int w,String label,Runnable action){
        var b=new ActionButton(x,y,w,label,action);
        f_78519977.add(b); return b;
    }
    private void done() {if(this==root)saveAndGo(session.back);else f_78495264.m_52715402(root);}
    private void saveAndGo(C_85740840 next) {
        try { session.save(f_78495264); if(f_78495264.f_70816363==this)f_78495264.m_52715402(next); }
        catch (ReflectiveOperationException | RuntimeException | java.io.IOException e){
            MenuBridge.LOG.log(System.Logger.Level.ERROR,"Could not apply video settings",e);
            error="Could not apply settings. See latest.log.";
        }
    }
    @Override protected void m_30778170(C_85125467 b) {
        if(!b.f_89460239)return;
        if(b instanceof ActionButton a)a.action.run();
        else if(b instanceof SettingButton s && s.entry.step!=null){s.entry.step.run();rebuild=true;}
    }
    @Override protected void m_29116903(char c,int key){
        if(key==1){done();return;}
        if(key==200 || key==208 || key==201 || key==209){
            moveScroll(key==200?-1:key==208?1:key==201?-5:5);return;
        }
        super.m_29116903(c,key);
    }
    @Override public void m_29921564(){
        super.m_29921564();
        int delta=org.lwjgl.input.Mouse.getEventDWheel();
        if(delta!=0)moveScroll(delta>0?-1:1);
    }
    private void moveScroll(int delta){
        int newScroll=Math.max(0,Math.min(maxScroll,scroll+delta));
        if(newScroll!=scroll){scroll=newScroll;rebuild=true;}
    }
    @Override public void m_93956703(int x,int y,float ticks) {
        if(rebuild){rebuild=false;layout();}
        m_28963996(0);
        m_50067982(f_11884601,page==Page.VIDEO?"§a"+page.title:page.title,f_05230747/2,15,0xffffff);
        if(maxScroll>0)m_50067982(f_11884601,"Scroll for more  ("+(scroll+1)+"/"+(maxScroll+1)+")",f_05230747/2,f_07021018-13,0xaaaaaa);
        if(error!=null)m_50067982(f_11884601,error,f_05230747/2,27,0xff6666);
        super.m_93956703(x,y,ticks);
        if(x!=hoverX || y!=hoverY){hoverX=x;hoverY=y;hoverSince=System.nanoTime();}
        if(System.nanoTime()-hoverSince<650_000_000)return;
        for(var b:f_78519977)if(b instanceof SettingButton s && !s.drag &&
                x>=b.f_99054304 && x<b.f_99054304+b.m_28570376() && y>=b.f_24716782 && y<b.f_24716782+20){
            List<String> list=f_11884601.m_99776868(s.entry.label+": "+s.entry.value.get()+(s.entry.tip.isBlank()?"":" — "+s.entry.tip),Math.min(215,f_05230747-30));
            if(!list.isEmpty())m_27390762(list,x,y);
            break;
        }
    }
    private static final class ActionButton extends C_85125467{
        final Runnable action;
        ActionButton(int x,int y,int w,String label,Runnable a){super(-1,x,y,w,20,label);action=a;}
    }
    private final class SettingButton extends C_85125467{
        final Entry entry;
        boolean drag;
        SettingButton(int id,int x,int y,int w,Entry e){super(id,x,y,w,20,""); entry=e;refresh();}
        private void refresh() {
            f_89460239=entry.available.getAsBoolean();
            String value=entry.value.get(), label=entry.label+": "+value;
            if(f_11884601.m_09235706(label)>m_28570376()-10) {
                String tail="…: "+value, base=entry.label;
                while(!base.isEmpty()&&f_11884601.m_09235706(base+tail)>m_28570376()-10)base=base.substring(0,base.length()-1);
                label=base+tail;
            }
            f_35112386=label;
        }
        private void set(int x){
            float fraction=(x-f_99054304-4)/(float)Math.max(1,m_28570376()-8);
            entry.slide.accept(Math.round(Math.max(0f,Math.min(1f,fraction))*1000)); refresh();
        }
        @Override public void m_43811351(Minecraft m,int x,int y){refresh();super.m_43811351(m,x,y);}
        @Override public boolean m_07260289(Minecraft m,int x,int y){
            if(!super.m_07260289(m,x,y))return false;
            if(entry.slide!=null){drag=true;set(x);}
            return true;
        }
        @Override protected void m_77395853(Minecraft m,int x,int y) {
            if(entry.slide==null)return;
            if(drag)set(x);
            int k=f_99054304+Math.round((m_28570376()-8)*Math.max(0f,Math.min(1f,entry.position.getAsInt()/1000f)));
            m_66359748(k,f_24716782,0,66,4,20);m_66359748(k+4,f_24716782,196,66,4,20);
        }
        @Override public void m_77579459(int x,int y){drag=false;}
    }
}
