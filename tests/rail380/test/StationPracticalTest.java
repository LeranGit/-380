package rail380.test;

import java.util.*;
import rail380.app.*;
import static rail380.app.LocalStation.*;

/** Pure fixture/layout regression. Minecraft collision and player input
 * have separate native/authority evidence; this test does not simulate them. */
public final class StationPracticalTest {
    private static void need(boolean b,String m){if(!b)throw new AssertionError(m);}
    private static boolean occupies(Box b,Point p){
        return b.solid()&&b.intersects(p.x()-.300,p.y()+.001,p.z()-.300,p.x()+.300,p.y()+1.801,p.z()+.300);
    }
    private static Passenger.Place make(Point p){return new Passenger.Place(p.x(),p.y(),p.z());}
    public static void main(String[] a){
        int ways=0,rooms=0,lower=0,check=0;
        for(int i=0;i<Circuit.STOPS;i++)if(!Circuit.main(i))
            for(var terrain:Terrain.values())for(boolean full:new boolean[]{false,true}){
                var l=LocalStation.build(i,terrain,full);
                String key="station="+(i+1)+" full="+full+" terrain="+terrain;
                boolean underground=StationAccess.below(l);
                var door=ExitGate.small(l);
                for(int side=0;side<2;side++){
                    var route=StationEgress.walk(l,side);
                    need(route.getFirst().equals(l.anchor(side==0?Spot.PLATFORM_0:Spot.PLATFORM_1)),key+" trace from platform");
                    int out=0;
                    for(int k=1;k<route.size();k++){
                        var p=route.get(k-1);var q=route.get(k);
                        need(!p.equals(q),key+" duplicated waypoint");
                        if(k>=2)need(!q.equals(route.get(k-2)),key+" immediately reversed waypoint");
                        int steps=Math.max(1,(int)Math.ceil(Math.hypot(p.x()-q.x(),p.z()-q.z())/.16));
                        Passenger.Place prior=make(p);
                        for(int t=1;t<=steps;t++){
                            double f=(double)t/steps;
                            var next=new Passenger.Place(p.x()+(q.x()-p.x())*f,p.y()+(q.y()-p.y())*f,p.z()+(q.z()-p.z())*f);
                            if(door.exit(prior,next))out++;
                            prior=next;
                        }
                    }
                    need(out==1,key+" unique physical exit reader: "+out);ways++;
                }
                var fixture=Washrooms.fixtures(l);
                need(fixture.size()==(underground?3:4),key+" WC fixture and basin count");
                need(fixture.stream().filter(f->f.kind()==Washrooms.Kind.BASIN).count()==2,key+" both wash points");
                for(var f:fixture){
                    var p=f.approach();var q=f.center();
                    need(l.boxes().stream().noneMatch(b->occupies(b,p)),key+" fixture stance not physically clear "+f);
                    need(l.boxes().stream().anyMatch(b->b.solid()&&Math.abs(b.y1()-p.y())<.005&&
                        b.x0()<=p.x()-.30&&b.x1()>=p.x()+.30&&b.z0()<=p.z()-.30&&b.z1()>=p.z()+.30),key+" fixture stance needs support "+f);
                    if(f.kind()!=Washrooms.Kind.BASIN)continue;
                    double u=q.x()-.042*f.nx()-p.x(),v=q.z()-.042*f.nz()-p.z(),e=p.y()+1.62,dy=q.y()+1.096-e;
                    var use=Washrooms.pick(l,make(p),e,u,dy,v);
                    need(use!=null&&use.fixture().equals(f)&&use.distance()>0,key+" visible tap");
                    need(Washrooms.pick(l,make(p),e,-u,dy,-v)==null,key+" looking away");
                    need(Washrooms.pick(l,make(p),e,u,-3,v)==null,key+" looking below sink");
                    need(Washrooms.pick(l,new Passenger.Place(p.x(),p.y()+.75,p.z()),e+.75,u,dy,v)==null,key+" different floor");
                    need(Washrooms.pick(l,new Passenger.Place(Double.NaN,p.y(),p.z()),e,u,dy,v)==null,key+" invalid player coordinate");
                    need(Washrooms.pick(l,make(p),e,Double.NaN,dy,v)==null,key+" invalid view");
                    check+=6;
                }
                if(underground){
                    var sign=l.signs().stream().filter(v->v.spot()==Spot.TOILET).findFirst().orElseThrow();
                    need(sign.center().y()-sign.height()*.5-l.anchor(Spot.TOILET).y()>=1.92,key+" restroom board clearance");
                    lower++;
                }
                rooms++;
            }
        need(rooms==160&&lower==4&&ways==320&&check==1920,"coverage");
        System.out.println("Small stations PASS "+ways+" new both-platform exit traces, "+rooms+" equipped restrooms, "+check+" tap checks including mistaken aim and posture, "+lower+" below-grade entrance signs.");
    }
}
