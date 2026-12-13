package rail380.server;
import java.util.*;
import rail380.app.*;
import rail380.geometry.Route;
import net.minecraft.class_238;

public final class Contact {
 static class_238 body(Route.Pose p,double offset,double height){
    var a=Math.toRadians(p.yaw());double x=p.x()+offset*Math.cos(a),z=p.z()+offset*Math.sin(a),y=p.y()+height;
    return new class_238(x-.3,y,z-.3,x+.3,y+1.8,z+.3);
 }
 static boolean hit(class_238 b){return !TrainCollision.shapes(false,b,List.of()).isEmpty();}
 static int closest(int from,double target){
    int q=0;double best=Double.POSITIVE_INFINITY;
    for(int i=0;i<Circuit.duration(from);i++){
      double d=Math.abs(Math.IEEEremainder(Circuit.nose(from,i)-target,Circuit.LENGTH));
      if(d<best){best=d;q=i;}
    }
    return Circuit.departure(from)+q;
 }
 static int tested=0,sweepCases=0,miss=0,safeFalse=0,claimPass=0;
 static void probe(Circuit c,int q){
  Fleet f=new Fleet(c);Service t=f.train(0);
  var now=Circuit.at(q);var next=Circuit.at(q+1);
  if(now.waiting()!=0||now.from()!=next.from()||now.step()<0.05)return;
  t.sync(now,true,false);TrainCollision.fleet(f,1);
  record Test(class_238 b,boolean shape,boolean predicts,boolean flank,double l,double d){}
  var a=new ArrayList<Test>();
  for(double d=-2;d<=8;d+=.39){
    var pose=c.path.at(now.nose()-d);
    for(double l:new double[]{-2.55,-2.35,-1.85,-1.44,-.85,0,.85,1.44,1.85,2.35,2.55}){
      for(double h:new double[]{-.24,.2,1.112}){
        var b=body(pose,l,h);
        a.add(new Test(b,hit(b),TrainCollision.blocks(0,b,t),Math.abs(l)>=2.35,l,d));
      }
    }
  }
  t.sync(next,true,false);TrainCollision.fleet(f,1);
  tested+=a.size();
  for(var e:a){
    boolean later=hit(e.b);
    if(!e.shape && later){
      sweepCases++;
      if(!e.predicts){
        miss++;
        if(miss<=20)System.out.printf("MISSED q=%d speed=%.1f g=%.3f lateral=%.2f ahead=%.2f %s%n",
                               q,now.kmh(),now.nose(),e.l,e.d,e.b);
      }
    }
    if(e.flank){
      claimPass++;
      if(e.predicts){safeFalse++;if(safeFalse<=20)System.out.println("FLANK "+q+" "+e);}
    }
  }
 }
 public static void main(String[] args){
   for(int yaw:new int[]{0,90,180,270}){
     var c=new Circuit(Line.shuttle("B",208.62,77,913.16,yaw),970,new byte[Circuit.STOPS]);
     int[] qs={
       closest(Circuit.STOPS-1, Circuit.LENGTH-40),
       closest(Circuit.STOPS-1, Circuit.HALF+Circuit.L+40),
       closest(Circuit.CALLS-1, Circuit.HALF-40),
       closest(Circuit.CALLS-1, Circuit.L+40),
       Circuit.departure(0)+850, Circuit.departure(Circuit.STOPS)+850
     };
     for(int q:qs)for(int j=-8;j<=8;j+=2)probe(c,q+j);
   }
   if(tested==0||sweepCases==0||claimPass==0||miss!=0||safeFalse!=0)throw new AssertionError("train/player contact mismatch");
   System.out.printf("ENTITY tested=%d newly entered swept cases=%d missed=%d flank tests=%d false=%d%n",tested,sweepCases,miss,claimPass,safeFalse);
 }
}
