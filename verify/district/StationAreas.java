import java.util.*;
import rail380.app.LocalStation;
import rail380.app.Terminal;

/** Audit footprint, not the full building volume or total indoor floor area.
 * Usage: java -cp build/verified/harmony380-0.9.2-alpha.21.jar verify/district/StationAreas.java */
class StationAreas {
    record Rect(double x,double z,double X,double Z){}
    static double union(List<Rect> rs){
        var xs=new TreeSet<Double>();
        for(Rect r:rs){xs.add(r.x());xs.add(r.X());}
        double area=0,lo=xs.first();
        for(double hi:xs.tailSet(lo,false)){
            final double a=lo,b=hi;
            var zs=rs.stream().filter(r->r.x()<=a&&r.X()>=b)
                     .sorted(Comparator.comparingDouble(Rect::z)).toList();
            if(!zs.isEmpty()){
                double z=zs.getFirst().z(),Z=zs.getFirst().Z(),n=0;
                for(Rect r:zs){
                    if(r.z()>Z){n+=Z-z;z=r.z();Z=r.Z();}
                    else Z=Math.max(Z,r.Z());
                }
                area+=(hi-lo)*(n+Z-z);
            }
            lo=hi;
        }
        return area;
    }
    static boolean level(double lo,double hi){return Math.abs(hi-1.11)<.008&&hi-lo>.08;}
    public static void main(String[] args){
        var origin=new ArrayList<Rect>();
        for(var b:Terminal.EAST.pieces)
            if(b.solid()&&b.X()>9&&level(b.y(),b.Y()))origin.add(new Rect(Math.max(9,b.x()),b.z(),b.X(),b.Z()));
        double reference=union(origin);
        System.out.printf(Locale.ROOT,"+1.11 m public-side support union (x>=9), numbered by /h380 buy: original terminal %.1f m²%n",reference);
        for(int i=1;i<22;i++)if(i!=11){
            var l=LocalStation.build(i,LocalStation.Terrain.PLAIN);
            var rect=new ArrayList<Rect>();
            for(var b:l.boxes())if(b.part()==LocalStation.Part.WALKABLE&&b.x1()>9&&level(b.y0(),b.y1()))
                rect.add(new Rect(Math.max(9,b.x0()),b.z0(),b.x1(),b.z1()));
            double area=union(rect);
            System.out.printf(Locale.ROOT,"%2d %-8s %8.1f m² (%.2f×)   outer stairs x=%5.1f  peak=%.1fm%n",
                              i+1,l.design().title(),area,area/reference,l.design().approachX(),l.bounds().y1());
        }
    }
}
