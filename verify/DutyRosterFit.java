import java.util.*;
import net.minecraft.class_238;
import rail380.app.*;
import rail380.app.LocalStation.Point;
import rail380.server.Platform;

/** Production collision geometry; not a live-world or travel test. */
public class DutyRosterFit {
 static double co,si;
 static rail380.geometry.Route.Pose site;
 static class_238 box(double x,double y,double z,double X,double Y,double Z){
   return new class_238(site.x()+co*x-si*z,site.y()+y,site.z()+si*x+co*z,
                        site.x()+co*X-si*Z,site.y()+Y,site.z()+si*X+co*Z);
 }
 static boolean stand(Point q){
   double x=q.x(),y=q.y()+.002,z=q.z();
   return Platform.shapes(false,box(x-.3,y,z-.3,x+.3,y+1.95,z+.3),List.of()).isEmpty()
       &&!Platform.shapes(false,box(x-.29,y-.024,z-.29,x+.29,y,z+.29),List.of()).isEmpty();
 }
 static boolean pointNearby(Point p,List<FareGates.Lane> lanes,DutyRoster.Post post){
   var same=lanes.stream().filter(g->DutyRoster.post(g)==post).toList();
   for(var g:same){
     if(Math.abs(g.y()-p.y())>=.005)continue;
     if(Math.abs(g.z()-p.z())<=g.radius()+.70&&Math.abs(g.x()-p.x())<1.7)return false;
   }
   return true;
 }
 static boolean flat(Point p,Point q){
   int n=(int)(Math.hypot(p.x()-q.x(),p.z()-q.z())/.16)+1;
   for(int i=0;i<=n;i++){
     double f=i/(double)n;
     if(!stand(new Point(p.x()+f*(q.x()-p.x()),p.y(),p.z()+f*(q.z()-p.z()))))return false;
   }
   return true;
 }
 static boolean exitRoute(Point p,List<FareGates.Lane> all){
   var lanes=all.stream().filter(g->g.kind()==FareGates.Kind.EXIT).toList();
   double middle=lanes.get(lanes.size()/2).z(),reader=lanes.getFirst().x();
   for(var g:lanes)if(Math.abs(g.z()-middle)<.01){
     Point bend=new Point(p.x(),p.y(),middle),hall=new Point(reader-1.82,p.y(),middle);
     if(flat(p,bend)&&flat(bend,hall))return true;
   }
   return false;
 }
 public static void main(String[] args){
   int count=0,noPose=0,k=0,exits=0;
   Map<DutyRoster.Post,Integer> totals=new EnumMap<>(DutyRoster.Post.class);
   for(int a=0;a<360;a+=90)for(byte land=0;land<4;land++){
     byte[] profile=new byte[Circuit.STOPS];Arrays.fill(profile,land);
     var c=new Circuit(Line.shuttle("A",16.117,80.25,-31.685,a),38,profile);
     Platform.syncFleet(false,c,(st,p)->0);
     co=Math.rint(Math.cos(Math.toRadians(a)));si=Math.rint(Math.sin(Math.toRadians(a)));
     for(int s=0;s<Circuit.STOPS;s++){
       site=c.site(s);
       var lanes=DutyRoster.lanes(c,s);
       for(var role:DutyRoster.Post.values()){
         var poss=DutyRoster.candidates(lanes,role);
         var first=poss.stream().filter(DutyRosterFit::stand).findFirst().orElse(null);
         if(poss.isEmpty()){
           if(role!=DutyRoster.Post.CHECK_2||Circuit.main(s))throw new AssertionError("empty designed post");
           continue;
         }
         if(first==null||!pointNearby(first,lanes,role)){
           noPose++;
           System.out.printf(Locale.ROOT,"NO POST st=%d terrain=%d heading=%d %s gates=%s%n",s+1,land,a,role,lanes.stream().filter(g->DutyRoster.post(g)==role).toList());
           continue;
         }
         if(role==DutyRoster.Post.EXIT){
             if(!exitRoute(first,lanes)){
                 noPose++;
                 System.out.println("NOT CONNECTED to exit row "+(s+1)+"/"+land+"/"+a+" "+first);
             }else exits++;
         }
         totals.merge(role,1,Integer::sum);
         if(stand(new Point(first.x(),first.y(),first.z()+.36))
             ||stand(new Point(first.x(),first.y(),first.z()-.36)))k++;
         if(land==0&&a==0) System.out.printf(Locale.ROOT,"POST #%02d %s %.3f %.3f %.3f%n",s+1,role,first.x(),first.y(),first.z());
         count++;
       }
     }
   }
   System.out.println("DUTY_GEOMETRY available="+count+" unavailable="+noPose+" full-step="+k+" connected_exit_paths="+exits+" roles="+totals);
   if(noPose!=0||count!=(23*3+3)*4*4)throw new AssertionError("missing prepared station post");
 }
}
