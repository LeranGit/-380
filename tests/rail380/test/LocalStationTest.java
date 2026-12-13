package rail380.test;

import rail380.app.LocalStation;
import rail380.app.LocalStation.*;
import java.util.*;

public final class LocalStationTest {
    private static final double HALF=.30, HEIGHT=1.80, STEP=.50, EPS=.0001;
    private static int samples;
    private static void need(boolean condition,String message){
        if(!condition)throw new AssertionError(message);
    }
    private static boolean overlaps(double ax,double az,Box b){
        return ax-HALF < b.x1()-EPS && ax+HALF > b.x0()+EPS
            && az-HALF < b.z1()-EPS && az+HALF > b.z0()+EPS;
    }
    private static double move(List<Box> boxes,double x,double prev,double z,String key){
        double top=-99;
        // AABB stepping: only a surface within one normal step can become the new foot plane.
        for(Box b:boxes)
            if(b.y1()<=prev+STEP+EPS && overlaps(x,z,b))top=Math.max(top,b.y1());
        need(top>-90 && top>=prev-STEP-EPS,key+" drop/no footing at "+x+","+prev+","+z+" -> "+top);
        for(Box b:boxes)
            if(b.y1()>top+EPS && b.y0()<top+HEIGHT-EPS && overlaps(x,z,b))
                throw new AssertionError(key+" intersect at "+x+","+top+","+z+" with "+b);
        samples++;
        return top;
    }
    private static void walk(List<Box> solid,List<Point> ps,String key){
        Point prev=ps.getFirst(); double top=move(solid,prev.x(),prev.y(),prev.z(),key);
        need(Math.abs(top-prev.y())<EPS,key+" start level mismatch");
        for(Point next:ps.subList(1,ps.size())){
            int n=(int)Math.ceil(Math.hypot(next.x()-prev.x(),next.z()-prev.z())/.075);
            for(int i=1;i<=n;i++){
                double s=(double)i/n;
                top=move(solid,prev.x()+(next.x()-prev.x())*s,top,prev.z()+(next.z()-prev.z())*s,key);
            }
            need(Math.abs(top-next.y())<.004,key+" waypoint level "+next+" actually "+top);
            prev=next;
        }
    }
    private static void validate(Layout layout) {
        String key=layout.index()+"/"+layout.terrain();
        var boxes=layout.boxes();
        var solid=boxes.stream().filter(Box::solid).toList();
        need(boxes.size()>350 && boxes.size()<1650,key+" parts "+boxes.size());
        for(Box b:boxes){
            need(b.x0()<b.x1() && b.y0()<b.y1() && b.z0()<b.z1(),key+" degenerate "+b);
            need(b.x0()>=-30 && b.x1()<=70 && b.y0()>=-80 && b.y1()<=22 &&
                 b.z0()>=-105 && b.z1()<=105,key+" bounds "+b);
            // Swept train/track/catenary volume below 8.18.
            for(double x:new double[]{0,-15})
                need(!b.intersects(x-1.83,-3,-102,x+1.83,7.99,102),key+" train clearance "+b);
        }
        // A normal player's full width must be able to leave and enter on
        // foot from local ground level, not only via a teleport.
        for(double z:new double[]{0,-5.9,5.9}){
            var low=new Point(69.26,-7,z);var high=new Point(54,1.11,z);
            walk(solid,List.of(low,high,low),key+" forecourt stairs");
        }
        for(var route:Walk.values())walk(solid,layout.walk(route),key+" "+route);
        for(Spot s:new Spot[]{Spot.ENTRY,Spot.SECURITY,Spot.TICKET,Spot.WAITING,Spot.VALIDATE,
                Spot.EXIT,Spot.SERVICE_DESK,Spot.TOILET,Spot.PLATFORM_0,Spot.PLATFORM_1}){
            Point p=layout.anchor(s);
            need(Math.abs(move(solid,p.x(),p.y(),p.z(),key+" "+s)-p.y())<EPS,key+" obstruction at "+s);
        }
        for(int platform=0;platform<2;platform++){
            final int which=platform;
            var row=layout.screenGaps().stream().filter(g->g.platform()==which).toList();
            need(row.size()==14,key+" screen row count");
            double last=-102;
            var identities=new HashSet<String>();
            for(Gap g:row){
                need(g.z()>last && g.z()>-102 && g.z()<102,key+" gate order");
                need(identities.add(g.car()+"/"+g.side()),key+" duplicate door id");
                need((g.car()!=0||g.side()==1)&&(g.car()!=7||g.side()==-1),key+" end gate");
                need(Math.abs(g.z()-((g.car()-3.5)*LocalStation.PITCH+g.side()*LocalStation.GAP))<EPS,key+" axial gate alignment");
                double x1=platform==0?g.x()-.08:g.x()+.08,x2=platform==0?g.x()+.08:g.x()-.08;
                double z=g.z(),w=g.width()*.5;
                boolean frame=false;
                for(Box b:solid){
                    need(!b.intersects(Math.min(x1,x2),1.11+EPS,z-w+EPS,Math.max(x1,x2),3.49,z+w-EPS),
                         key+" obstructed screen gap "+g+" "+b);
                    if(b.part()==Part.SCREEN && b.intersects(Math.min(x1,x2),3.51,z-w+.1,Math.max(x1,x2),3.6,z+w-.1))
                        frame=true;
                }
                need(frame,key+" gate has no lintel");
                last=z;
            }
        }
        for(Spot s:new Spot[]{Spot.NAME_SIGN,Spot.DEPARTURES}){
            Sign p=layout.signs().stream().filter(q->q.spot()==s).findFirst().orElseThrow();
            need(p.normalX()==1 && p.normalZ()==0 && p.height()>=1 && p.width()>=8,key+" front facing sign "+p);
            Point c=p.center();
            for(Box b:solid) need(!b.intersects(c.x()+.058,c.y()-p.height()/2+.001,c.z()-p.width()/2+.001,
                c.x()+.10,c.y()+p.height()/2-.001,c.z()+p.width()/2-.001),key+" blocked sign face "+b);
        }
    }
    public static void main(String[] args){
        var unique=new HashSet<List<Box>>();
        int min=Integer.MAX_VALUE,max=0;
        for(int i=1;i<22;i++)if(i!=11)for(Terrain t:Terrain.values()){
            Layout l=LocalStation.build(i,t);
            validate(l); need(l.equals(LocalStation.build(i,t)),"unstable generated layout");
            // Strip paint from the signature; styles must not be the same shape with recolored tiles.
            need(unique.add(l.boxes().stream().map(b->new Box(b.x0(),b.y0(),b.z0(),b.x1(),b.y1(),b.z1(),0,b.solid(),b.part())).toList()),
                 "geometry repeats "+i+"/"+t);
            min=Math.min(min,l.boxes().size());max=Math.max(max,l.boxes().size());
        }
        System.out.printf("LocalStation: %d distinct original layouts, %d–%d parts, %d collision samples; train clearance and 28 gates checked in each.%n",unique.size(),min,max,samples);
    }
}
