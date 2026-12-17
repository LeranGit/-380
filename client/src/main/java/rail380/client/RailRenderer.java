package rail380.client;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.class_1921;
import net.minecraft.class_238;
import net.minecraft.class_2960;
import net.minecraft.class_4588;
import rail380.geometry.Route;
import rail380.app.TrackWindow;
import rail380.app.FleetView;

/** Fabric 1.21.1 production (intermediary) entry point. The CPU geometry has no Minecraft dependencies. */
public final class RailRenderer {
    private RailRenderer() {}
    private static final class GlazingQueue{
        private int count;
        private float[] xyz=new float[1024*3];
        private int[] colors=new int[1024];
        void clear(){count=0;}
        void add(float x,float y,float z,int argb){
            if(count==colors.length){
                xyz=java.util.Arrays.copyOf(xyz,xyz.length*2);
                colors=java.util.Arrays.copyOf(colors,colors.length*2);
            }
            int j=count*3;
            xyz[j]=x;xyz[j+1]=y;xyz[j+2]=z;colors[count++]=argb;
        }
    }

    /** nose is measured in the original route coordinates even during the return trip. */
    public record Frame(Route route, double nose, boolean reverse, String variant, boolean inCab, boolean rearSeat,
                        double dwell, double kmh, Route mate,boolean second,int riderLane,
                        double[] passage0,double[] passage1,double rideAlong,double legTick,long legDuration,
                        int table0,int table1) {
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat,
                     double dwell,double kmh,Route mate,boolean second,int riderLane,double[] passage0,double[] passage1,
                     double rideAlong,double legTick,long legDuration){
            this(route,nose,reverse,variant,inCab,rearSeat,dwell,kmh,mate,second,riderLane,passage0,passage1,
                 rideAlong,legTick,legDuration,0,0);
        }
        int table(int lane,int car){
            int code=lane==0?table0:table1;
            return ((code>>>4)&15)==car ? code&15 : 0;
        }
        int tableSeat(int lane,int car){
            int code=lane==0?table0:table1;
            return ((code>>>4)&15)==car ? code>>>8 : 0;
        }
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat,
                     double dwell,double kmh,Route mate,boolean second,int riderLane,double[] passage0,double[] passage1,double rideAlong){
            this(route,nose,reverse,variant,inCab,rearSeat,dwell,kmh,mate,second,riderLane,passage0,passage1,rideAlong,-1,0);
        }
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat,
                     double dwell,double kmh,Route mate,boolean second,int riderLane) {
            this(route,nose,reverse,variant,inCab,rearSeat,dwell,kmh,mate,second,riderLane,null,null,-1);
        }
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat,
                     double dwell,double kmh,Route mate,boolean second,int riderLane,double[] passage0,double[] passage1) {
            this(route,nose,reverse,variant,inCab,rearSeat,dwell,kmh,mate,second,riderLane,passage0,passage1,-1);
        }
        /** Ends are numbered in physical track order, independently of which cab leads. */
        double opening(int lane,int car,int end){
            if(end<0?car<=0:car>=7)return 0;
            int index=2*car-(end<0?1:0);
            double[] state=lane==0?passage0:passage1;
            return state==null||index>=state.length||!Double.isFinite(state[index])?
                    0:Math.clamp(state[index],0,1);
        }
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat,double dwell,double kmh){
            this(route,nose,reverse,variant,inCab,rearSeat,dwell,kmh,null,false,0);
        }
        Frame forTrack(int index){
            return new Frame(index==0?route:mate,nose,reverse,variant,inCab&&index==riderLane,rearSeat,dwell,kmh,null,
                    second,riderLane,passage0,passage1,index==riderLane?rideAlong:-1,legTick,legDuration,table0,table1);
        }
        public Frame(Route route,double nose,boolean reverse,String variant,boolean inCab,boolean rearSeat) {
            this(route,nose,reverse,variant,inCab,rearSeat,0,0);
        }
        public Frame(Route route, double nose, boolean reverse, String variant) {
            this(route, nose, reverse, variant, false, false);
        }
        public Frame(Route route, double nose, boolean reverse, String variant, boolean inCab) {
            this(route, nose, reverse, variant, inCab, false);
        }
    }

    public static void install(Supplier<Frame> supplier,Supplier<TrackWindow> window) {
        install(supplier,window,()->null);
    }
    public static void install(Supplier<Frame> supplier,Supplier<TrackWindow> window,Supplier<FleetView> fleet) {
        install(supplier,window,fleet,class_1921.method_49042());
    }
    public static void install(Supplier<Frame> supplier,Supplier<TrackWindow> window,Supplier<FleetView> fleet,class_1921 glass) {
        // One queue for *all* tracks, trains, bridges, lifts and station walls.
        // A texture switch must never flush part of a glass wall before a train.
        final GlazingQueue panes=new GlazingQueue();
        RailScene scene = new RailScene(),parallel=new RailScene(1),loop=new RailScene();
        var layer=class_1921.method_23578(class_2960.method_60655("harmony380","textures/track.png"));
        var seats=class_1921.method_23578(class_2960.method_60655("harmony380","textures/seats.png"));
        var led=class_1921.method_23578(class_2960.method_60655("harmony380","textures/pa_led.png"));
        var info=class_1921.method_23578(class_2960.method_60655("harmony380","textures/passenger_info.png"));
        var cabin=class_1921.method_23578(class_2960.method_60655("harmony380","textures/cabin.png"));
        var plates=class_1921.method_23578(class_2960.method_60655("harmony380","textures/station_plates.png"));
        var station=class_1921.method_23578(class_2960.method_60655("harmony380","textures/station_ink.png"));
        var posters=class_1921.method_23578(class_2960.method_60655("harmony380","textures/posters.png"));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Frame frame = supplier.get();
            if (frame == null) {
                scene.clear();parallel.clear();loop.clear();
                return;
            }
            var stack = context.matrixStack();
            var consumers = context.consumers();
            if (stack == null || consumers == null) return;
            var camera = context.camera();
            var pos = camera.method_19326(); // Camera.getPos
            var frustum = context.frustum();
            var entry = stack.method_23760(); // MatrixStack.peek: same view transform as block entities
            var timetable=fleet.get();
            panes.clear();
            var output=new RailScene.Output() {
                    class_4588 buffer;
                    @Override public FleetView fleet(){return timetable;}
                    @Override public TrackWindow window(){return window.get();}
                    @Override public void beginTrack(){buffer=consumers.getBuffer(layer);}
                    @Override public void beginPlates(){buffer=consumers.getBuffer(plates);}
                    @Override public void beginStation(){buffer=consumers.getBuffer(station);}
                    @Override public double daylight(){
                        var level=net.minecraft.class_310.method_1551().field_1687;
                        return level==null?1:StationLight.daylight(level.method_8532());
                    }
                    @Override public void beginSeats(){buffer=consumers.getBuffer(seats);}
                    @Override public void beginMarquee(){buffer=consumers.getBuffer(led);}
                    @Override public void beginInfo(){buffer=consumers.getBuffer(info);}
                    @Override public void beginCabin(){buffer=consumers.getBuffer(cabin);}
                    @Override public void beginPosters(){buffer=consumers.getBuffer(posters);}
                    @Override public void endTrack(){buffer=consumers.getBuffer(class_1921.method_49042());}
                    @Override public void tex(float x,float y,float z,int c,float u,float v){
                        buffer.method_56824(entry,x,y,z).method_39415(c).method_22913(u,v)
                                .method_60796(0,10).method_22921(240,240).method_22914(0,1,0);
                    }
                    @Override public boolean visible(double x, double y, double z, double r, double below) {
                        return frustum == null || frustum.method_23093(new class_238(x-r, y-below, z-r, x+r, y+r, z+r));
                    }
                    @Override public void vertex(float x, float y, float z, int argb) {
                        if((argb>>>24)!=255)panes.add(x,y,z,argb);
                        else buffer.method_56824(entry,x,y,z).method_39415(argb);
                    }
                    void finish(){
                        if(panes.count==0)return;
                        if((panes.count&3)!=0)throw new IllegalStateException("Non-quad pane");
                        // The layer is sorted back to front by the native QuadSorter.
                        // Depth testing stays enabled; only depth WRITES are masked.
                        var windowBuffer=consumers.getBuffer(glass);
                        for(int i=0;i<panes.count;i++){
                            int j=i*3;
                            windowBuffer.method_56824(entry,panes.xyz[j],panes.xyz[j+1],panes.xyz[j+2])
                                    .method_39415(panes.colors[i]);
                        }
                    }
                };
            if(timetable!=null){
                double x=pos.field_1352,y=pos.field_1351,z=pos.field_1350;
                boolean first=!camera.method_19333();
                scene.draw(new Frame(timetable.route.axis,0,true,frame.variant()),x,y,z,first,output);
                parallel.draw(new Frame(timetable.route.parallel,0,true,frame.variant()),x,y,z,first,output);
                loop.drawLoop(frame,x,y,z,first,output);
                output.finish();
                return;
            }
            loop.clear();
            scene.draw(frame.forTrack(0),pos.field_1352,pos.field_1351,pos.field_1350,!camera.method_19333(),output);
            if(frame.mate()!=null)parallel.draw(frame.forTrack(1),pos.field_1352,pos.field_1351,pos.field_1350,!camera.method_19333(),output);
            else parallel.clear();
            output.finish();
        });
    }
}
