package rail380.client;

import java.util.*;
import rail380.app.Entrance;
import rail380.app.Passenger.Place;
import rail380.app.LocalStation;
import rail380.app.LocalStation.*;

/** Standalone Java 21 inspection of actual lit quads, not just the source boxes. */
public final class SurfaceAudit093 implements StationLight.Ink {
    record Sheet(int side,long coordinate){}
    record Tile(double l,double b,double r,double t){
        double area(){return (r-l)*(t-b);}
    }
    record Edge(double u,double b,double t,int d){}
    final Map<Sheet,List<Tile>> geometry=new HashMap<>();
    final Map<Sheet,List<Tile>> emitted=new HashMap<>();
    long surfaces,quads,steps;
    int n;
    double[] vx=new double[4],vy=new double[4],vz=new double[4];
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    void add(Map<Sheet,List<Tile>> map,int d,double a,Tile r){
        ok(r.area()>1e-14,"degenerate "+r);
        map.computeIfAbsent(new Sheet(d,Math.round(a*1e7)),k->new ArrayList<>()).add(r);
    }
    static double lo(double[] a){return Math.min(Math.min(a[0],a[1]),Math.min(a[2],a[3]));}
    static double hi(double[] a){return Math.max(Math.max(a[0],a[1]),Math.max(a[2],a[3]));}
    @Override public void point(double x,double y,double z,int c,float u,float v){
        ok(u>=0&&u<=1&&v>=0&&v<=1&&(c>>>24)==255,"bad uv/color");
        vx[n]=x;vy[n]=y;vz[n]=z;
        if(++n!=4)return;
        n=0;quads++;
        if(lo(vx)==hi(vx))add(emitted,vz[1]>vz[0]?0:1,x,new Tile(lo(vz),lo(vy),hi(vz),hi(vy)));
        else if(lo(vy)==hi(vy))add(emitted,vz[3]>vz[0]?2:3,y,new Tile(lo(vx),lo(vz),hi(vx),hi(vz)));
        else if(lo(vz)==hi(vz))add(emitted,vx[1]<vx[0]?4:5,z,new Tile(lo(vx),lo(vy),hi(vx),hi(vy)));
        else throw new AssertionError("non-planar output");
    }
    static double union(List<Tile> src){
        if(src.size()==1)return src.getFirst().area();
        List<Edge> events=new ArrayList<>(2*src.size());
        TreeSet<Double> levels=new TreeSet<>();
        for(Tile r:src){
            events.add(new Edge(r.l,r.b,r.t,1)); events.add(new Edge(r.r,r.b,r.t,-1));
            levels.add(r.b);levels.add(r.t);
        }
        events.sort(Comparator.comparingDouble(Edge::u));
        int[] counts=new int[levels.size()];
        double[] y=levels.stream().mapToDouble(Double::doubleValue).toArray();
        double prior=events.getFirst().u,total=0,span=0;
        for(Edge e:events){
            total+=(e.u-prior)*span;prior=e.u;
            int a=Arrays.binarySearch(y,e.b),b=Arrays.binarySearch(y,e.t);
            for(int i=a;i<b;i++){
                int old=counts[i];counts[i]+=e.d;
                if(old==0)span+=y[i+1]-y[i];else if(counts[i]==0)span-=y[i+1]-y[i];
            }
        }
        return total;
    }
    void station(Layout l){
        geometry.clear();emitted.clear();
        StationLight lamp=new StationLight(l);lamp.time(.53);
        for(int i=0;i<l.boxes().size();i++){
            Box b=l.boxes().get(i);if(b.part()==Part.GLASS)continue;
            add(geometry,0,b.x0(),new Tile(b.z0(),b.y0(),b.z1(),b.y1()));
            add(geometry,1,b.x1(),new Tile(b.z0(),b.y0(),b.z1(),b.y1()));
            add(geometry,2,b.y0(),new Tile(b.x0(),b.z0(),b.x1(),b.z1()));
            add(geometry,3,b.y1(),new Tile(b.x0(),b.z0(),b.x1(),b.z1()));
            add(geometry,4,b.z0(),new Tile(b.x0(),b.y0(),b.x1(),b.y1()));
            add(geometry,5,b.z1(),new Tile(b.x0(),b.y0(),b.x1(),b.y1()));
            surfaces+=6;lamp.draw(this,i,b,-999,-999,-999);lamp.draw(this,i,b,999,999,999);
        }
        ok(n==0&&geometry.keySet().equals(emitted.keySet()),"missing face sheet "+l.index());
        for(var item:geometry.entrySet()){
            var out=emitted.get(item.getKey());
            double expected=union(item.getValue()),got=union(out),sum=out.stream().mapToDouble(Tile::area).sum();
            if(Math.abs(got-expected)>1e-5||Math.abs(got-sum)>1e-5)
                throw new AssertionError("station "+(l.index()+1)+" "+item.getKey()+": reference="+expected+" union="+got+" drawn="+sum);
        }
        ok(l.rooms().size()>=2,"rooms");
        for(var r:l.rooms()){
            Point a=r.threshold(),b=r.inside();
            int N=(int)Math.ceil(Math.hypot(b.x()-a.x(),b.z()-a.z())*12);
            for(int i=0;i<=N;i++){
                double x=a.x()+(b.x()-a.x())*i/N,y=a.y(),z=a.z()+(b.z()-a.z())*i/N;
                boolean floor=false;
                for(var p:l.boxes())if(p.solid()){
                    if(p.intersects(x-.31,y+.001,z-.31,x+.31,y+1.98,z+.31))
                        throw new AssertionError((l.index()+1)+" "+r.use()+" "+i+" "+p);
                    if(p.intersects(x-.1,y-.012,z-.1,x+.1,y,z+.1))floor=true;
                }
                ok(floor,"no floor: "+(l.index()+1)+" "+r.use());steps++;
            }
        }
    }
    public static void main(String[] args){
        var q=new SurfaceAudit093();
        for(Terrain k:Terrain.values())for(int s=1;s<22;s++)if(s!=11)q.station(LocalStation.build(s,k));
        for(double y:new double[]{-11.69,1.11,4.1}){
            Place a=new Place(10.22,y,-.39),b=new Place(9.91,y,.23);
            ok(Entrance.crosses(a,b,10,y,0,1),"in");
            ok(!Entrance.crosses(b,a,10,y,0,1),"out");
            ok(!Entrance.crosses(a,b,10,y+3,0,1),"another floor");
            ok(!Entrance.crosses(null,b,10,y,0,1),"first report");
            ok(!Entrance.crosses(a,new Place(5,y,0),10,y,0,1),"warp");
            ok(!Entrance.crosses(a,b,10,y,3,1),"outside");
        }
        System.out.println("80 layouts: planes "+q.surfaces+" quads "+q.quads+" room samples "+q.steps);
    }
}
