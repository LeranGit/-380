package rail380.server;

import java.lang.reflect.*;
import java.util.*;
import rail380.app.*;
import rail380.geometry.Route;
import net.minecraft.class_238;

public final class Quality {
 static void must(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 static Object get(Object o,String n)throws Exception {
   boolean stat=o instanceof Class;Class<?> type=stat?(Class<?>)o:o.getClass();
   Field f=type.getDeclaredField(n);f.setAccessible(true);return f.get(stat?null:o);
 }
 static Circuit make(int yaw){return new Circuit(Line.shuttle("A",-125.13,71.25,-251.44,yaw),7123,new byte[Circuit.STOPS]);}
 static void phase(Fleet f,int q)throws Exception{
   int[] ps=(int[])get(f,"phases");int d=q-ps[0];
   for(int i=0;i<ps.length;i++)ps[i]=Circuit.phase(ps[i]+d);
   Method m=Fleet.class.getDeclaredMethod("sync");m.setAccessible(true);m.invoke(f);
 }
 static class_238 feet(Route.Pose p,double side,double h,double half){
   double a=Math.toRadians(p.yaw()),x=p.x()+Math.cos(a)*side,z=p.z()+Math.sin(a)*side,y=p.y()+h;
   return new class_238(x-half,y-.020,z-half,x+half,y+.003,z+half);
 }
 static boolean supports(Route.Pose p,double side,double h){
   return !Platform.shapes(false,feet(p,side,h,.265),List.of()).isEmpty();
 }
 static int surveyed=0;
 static void shapes(Circuit c){
   Platform.syncFleet(false,c,(a,b)->200);
   for(double end:new double[]{0,Circuit.L,Circuit.HALF,Circuit.HALF+Circuit.L})
     for(double d=-3;d<=3;d+=.125){
       for(double s:new double[]{-.754,.754})must(supports(c.path.at(end+d),s,0),"rail seam gap g="+(end+d)+" side="+s);
       must(supports(c.path.at(end+d),0,-.315),"track centre gap g="+(end+d));surveyed+=3;
     }
   for(int st:new int[]{0,4,Circuit.MID,13,Circuit.STOPS-1})
     for(double l:new double[]{4,-17.92})
       for(int dz=-92;dz<94;dz+=5) {
         var p=c.axis.at(Circuit.center(st)+dz);
         must(supports(p,l,1.11),"station floor hole station="+st+" pos="+dz+" side="+l);surveyed++;
       }
   for(int origin:new int[]{Circuit.L,Circuit.HALF+Circuit.L})
    for(double d=36;d<Circuit.TURN-36;d+=177){
      for(double l:new double[]{-2.07,2.07})must(supports(c.path.at(origin+d),l,-.524),"curve service sidewalk gap "+d+" side="+l);surveyed+=2;
    }
 }
 static void outerDoor(Circuit c)throws Exception{
   int before=0;
   Fleet f=new Fleet(c);
   for(int stop=0;stop<2;stop++)
     for(int dt=0;dt<1300;dt++){
       int q=Circuit.departure(Circuit.call(stop==0?Circuit.MID:4,0))-dt;
       var m=Circuit.at(q);
       if(m.waiting()==0||m.station()!=(stop==0?Circuit.MID:4)||m.lane()!=0||m.door()!=200)continue;
       phase(f,q);
       TrainCollision.fleet(f,1);
       Object actual=((Object[])get(TrainCollision.class,"SERVER"))[0];
       double opening=(double)get(actual,"opening");
       System.out.printf("DOOR actual station=%d time=%d legitimate requested=%.2f collision opening=%.2f Stations.valid(path)=%s%n",
          m.station(),m.door(),Stations.opening(m.door()),opening,Stations.valid(c.path));
       must(opening>.99&&Stations.opening(m.door())>.99&& !Stations.valid(c.path),"door collision regressed");
       before++;break;
     }
   must(before==2,"no station case selected");
 }
 record Cell(int x,int z){}
 static final class Delayed implements Corridor.Chunks,Earthworks.World {
   final Map<Cell,Integer> held=new HashMap<>();
   int tick,peak,total; final int latency;
   Delayed(int delay){latency=delay;}
   public void acquire(int x,int z){must(held.put(new Cell(x,z),tick)==null,"duplicate ticket");total++;peak=Math.max(peak,held.size());}
   public void release(int x,int z){must(held.remove(new Cell(x,z))!=null,"orphan ticket");}
   public boolean ready(int x,int z){for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
     Integer issued=held.get(new Cell(x+i,z+j));if(issued!=null&&tick-issued>=latency)return true;
   }return false;}
   public boolean loaded(int x,int z){return ready(x>>4,z>>4);}
   public Earthworks.Kind get(int x,int y,int z){must(loaded(x,z),"read unready chunk");return Earthworks.Kind.AIR;}
   public boolean set(int x,int y,int z,Earthworks.Kind k){throw new AssertionError("write in all-air test");}
 }
 static void live(Circuit c,int q,int duration,int latency){
   Service t=new Service(c,0);
   var w=new Delayed(latency);
   var route=new LoopWorks(c,new Earthworks(c.line,w),w);
   var lead=new LeadChunks(w);
   int initial=-1,holds=0,run=0;double v=0;
   for(w.tick=0;w.tick<duration;w.tick++){
     t.sync(Circuit.at(q),true,false);
     lead.update(t);route.beginTick();
     if(!route.front(t,0,false)){
       String why=route.reason();must(!why.contains("保护方块"),"phantom protected: "+why);
       if(initial>=0)holds++;
     }else{
       q=Circuit.phase(q+1);run++;
       if(initial<0)initial=w.tick;
       v=Math.max(v,t.motion().kmh());
     }
     route.advance(t,0);
   }
   System.out.printf("AIR latency=%2d cold=%3d speed peak=%.2f ongoing holds=%3d moving=%d ticketsPeak=%d total=%d%n",
                     latency,initial,v,holds,run,w.peak,w.total);
   must(run>0&&w.peak<=32,"cold deadlock or excess tickets");
   must(holds==0,"air train stalled after warm-up: "+holds);
   lead.clear();must(w.held.isEmpty(),"tickets leaked");
 }
 public static void main(String[] x)throws Exception{
    Circuit c=make(0);
    outerDoor(c);
    for(int yaw=0;yaw<360;yaw+=90)shapes(make(yaw));
    System.out.println("SURFACES station platforms, both track rails and sleepers at all four seams, curve footways: "+surveyed);
    int leg=Circuit.call(14,0);
    for(int late:new int[]{4,16,42,96}){
      live(c,Circuit.departure(leg)+900,540,late);
      int in=Circuit.CALLS-1, best=0;double err=4000;
      for(int i=0;i<Circuit.duration(in);i++){
        double dist=Math.abs(Circuit.nose(in,i)-(Circuit.L+375));
        if(dist<err){err=dist;best=i;}
      }
      live(c,Circuit.departure(in)+best,530,late);
    }
 }
}
