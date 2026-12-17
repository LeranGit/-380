package rail380.server;

import com.google.gson.JsonParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.class_238;
import net.minecraft.class_265;
import rail380.app.LiftMotion;
import rail380.app.Stations;
import rail380.app.Terminal;
import rail380.geometry.Route;
import rail380.server.Platform.Pieces;

/** World collision geometry for the station, independent of client LOD.
 * The shared assets describe structural parts and the extra furnishings. */
final class StationCollision {
    private StationCollision(){}
    private record Part(double x,double y,double z,double X,double Y,double Z){}
    private static final Map<String,List<Part>> fittings=readFittings();
    private static Map<String,List<Part>> readFittings(){
        var map=new HashMap<String,List<Part>>();
        try(var file=new InputStreamReader(Objects.requireNonNull(StationCollision.class
                .getResourceAsStream("/assets/harmony380/fittings.json")),StandardCharsets.UTF_8)){
            var kit=JsonParser.parseReader(file).getAsJsonObject().getAsJsonObject("kit");
            for(String name:List.of("low","high","bay")){
                var parts=new ArrayList<Part>();
                for(var item:kit.getAsJsonArray(name)){
                    var v=item.getAsJsonArray();
                    parts.add(new Part(v.get(0).getAsDouble(),v.get(1).getAsDouble(),v.get(2).getAsDouble(),
                            v.get(3).getAsDouble(),v.get(4).getAsDouble(),v.get(5).getAsDouble()));
                }
                map.put(name,List.copyOf(parts));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return Map.copyOf(map);
    }

    static void terminal(Pieces out,boolean shuttle,int index){
        for(var p:Terminal.at(index,shuttle).pieces){
            // The two-line terminal omits the old display tracks' wiring and columns.
            if(shuttle && (p.x()<0 && p.y()>5.56 && p.y()<5.58 && p.Z()-p.z()>200
                || p.x()==-12.65f && p.y()<0 || p.x()==-15.4f && p.y()>6))continue;
            // Floor joints, tread markings and flush light strips share their backing.
            if(!p.solid() && p.Y()-p.y()<.03)continue;
            out.add(p.x(),p.y(),p.z(),p.X(),p.Y(),p.Z());
        }
    }
    static void platform(Pieces out,int i,int end,boolean dual){
        boolean entry=(end==0||dual) && (i==3||i==4);
        for(Part p:fittings.get(i==0?"low":i==7?"high":"bay")){
            if(dual&&end>=3&&(p.x<1.68||p.X>2.09||p.y<1||p.Y>3.70))continue;
            if(p.Y-p.y<.03)continue;
            double z=p.z,Z=p.Z;
            if(entry){
                if(i==3&&p.Y<0&&z<0)continue;
                if(p.x>7.72&&p.y<2.32){
                    if(i==4)z=Math.max(-8.75,z);
                    if(i==3)Z=Math.min(8.75,Z);
                }
            }
            if(z<Z)out.add(p.x,p.y,z,p.X,p.Y,Z);
        }
    }

    /** The landing and cabin leaves share the renderer geometry. No hidden
     * boarding stop: a level metal sill bridges the aligned threshold. */
    static void lift(Pieces out,LiftMotion.Frame frame){
        double z=frame.z(),y=frame.height(),top=y+2.67;
        out.add(41.49,y-.136,z-1.52,44.47,y+.017,z+1.52);
        out.add(41.49,top,z-1.52,44.47,top+.15,z+1.52);
        out.add(41.49,y,z-1.52,41.58,top,z+1.52);
        for(int sign:new int[]{-1,1}){
            double edge=z+sign*1.475;
            out.add(41.58,y,edge-.045,44.47,top,edge+.045);
            double jamb=z+sign*1.23;
            out.add(44.37,y,jamb-.29,44.47,top,jamb+.29);
        }
        out.add(44.37,y+2.55,z-.95,44.47,top,z+.95);
        if(frame.landing()>=0)out.add(44.445,y-.032,z-.942,44.721,y+.009,z+.942);
        leaves(out,44.475,y,z,frame.door(false)+frame.door(true));
        leaves(out,44.67,LiftMotion.storey(frame.car(),0),z,frame.door(false));
        leaves(out,44.67,LiftMotion.storey(frame.car(),1),z,frame.door(true));
    }
    private static void leaves(Pieces out,double x,double y,double z,double slide){
        for(int sign:new int[]{-1,1}){
            double a=z+sign*.94*slide,b=z+sign*Math.min(1.50,.94+.94*slide);
            out.add(x-.005,y+.018,Math.min(a,b)-.012,x+.061,y+2.55,Math.max(a,b)+.012);
        }
    }
    static void gates(Pieces out,int i,double slide){
        for(int d:new int[]{-1,1})if(Stations.gate(i,d)){
            double z=d*Stations.GAP;
            for(int side:new int[]{-1,1}){
                double center=z+side*(.3765+.749*slide);
                out.add(1.84,1.11,center-.3765,1.97,3.34,center+.3765);
            }
        }
    }

    /** Each track is segmented from its own origin. The last span may be short.
     * Cache only nearby uprights, including in shafts under the viaduct. */
    static final class Spans extends Pieces{
        private static final int STEP=32;
        private final Route route;
        private final int count;
        private final boolean loop;
        private final Pieces[] cache=new Pieces[32];
        private final int[] tags=new int[32];
        private final class_238 bounds;
        Spans(Route route){this(route,false);}
        Spans(Route route,boolean loop){
            super(route.at(0));this.route=route;this.loop=loop;
            count=(int)Math.ceil(route.length()/STEP);
            bounds=box(-2.54,-80,-2,1.89,6.83,route.length()+2);
            add(-.018,5.582,0,.018,5.621,route.length());
            Arrays.fill(tags,-1);
        }
        private Pieces at(int index){
            int slot=index%tags.length;
            if(tags[slot]==index)return cache[slot];
            double begin=STEP*index,mid=(begin+Math.min(route.length(),begin+STEP))*.5;
            Pieces p=new Pieces(route.at(mid));
            if(loop?!rail380.app.Circuit.yard(mid):mid>204 && mid<route.length()-204 && Math.abs(mid-route.length()*.5)>102){
                p.add(-1.88,-2.08,-1.43,1.88,-1.22,1.43);
                p.add(-1.19,-80,-1.1,1.19,-2.08,1.1);
            }
            p.add(-2.53,-.70,-.33,-2.06,.37,.33);
            p.add(-2.449,-.70,-.156,-2.158,6.82,.156);
            p.add(-2.31,6.18,-.09,.39,6.34,.09);
            p.add(-.07,5.61,-.08,.07,6.19,.08);
            p.add(-2.16,6.10,-.138,-1.79,6.41,.138);
            if(index%4==0)p.add(-2.15,1.8,-.19,-2.06,2.55,.19);
            tags[slot]=index;
            return cache[slot]=p;
        }
        @Override List<class_265> collect(class_238 swept,List<class_265> base,List<class_265> found){
            if(!bounds.method_994(swept))return found;
            found=super.collect(swept,base,found);
            double a=-s*(swept.field_1323-p.x())+c*(swept.field_1321-p.z());
            double b=-s*(swept.field_1320-p.x())+c*(swept.field_1324-p.z());
            int first=Math.max(0,(int)Math.floor((Math.min(a,b)-1.44)/STEP));
            int last=Math.min(count-1,(int)Math.floor((Math.max(a,b)+1.44)/STEP));
            for(int n=first;n<=last;n++)found=at(n).collect(swept,base,found);
            return found;
        }
    }
}
