package rail380.client;

import rail380.app.LocalStation;
import rail380.app.LocalStation.*;
import java.util.*;

public final class StationLightTest {
    static class Samples implements StationLight.Ink{
        long hash=1;int count;final BitSet atlas=new BitSet();
        public void point(double x,double y,double z,int c,float u,float v){
            if(!Double.isFinite(x+y+z)||!Float.isFinite(u+v)||u<=0||u>=1||v<=0||v>=1||c>>>24!=255)throw new AssertionError("bad vertex");
            atlas.set((int)(4*u)+4*(int)(4*v));
            hash=hash*31+c;count++;
        }
    }
    private static Samples draw(StationLight light,double sun,int d){
        light.time(sun);
        Samples out=new Samples();
        var boxes=light.layout.boxes();
        for(int i=0;i<boxes.size();i++){
            var p=boxes.get(i);
            if(p.part()!=Part.GLASS)light.draw(out,i,p,d*1000,d*1000,d*1000);
        }
        if(out.count%4!=0||out.count<3000)throw new AssertionError("broken faces");
        return out;
    }
    public static void main(String[] args){
        double day=StationLight.daylight(6000), night=StationLight.daylight(-6000);
        if(day!=1||night!=0||StationLight.daylight(0)!=StationLight.daylight(24000))throw new AssertionError("bad solar cycle");
        long vertices=0;BitSet atlas=new BitSet();
        for(int i=1;i<22;i++)if(i!=11){
            var l=LocalStation.build(i,Terrain.FOREST);
            StationLight light=new StationLight(l);
            for(int d:new int[]{-1,1}){
                var a=draw(light,day,d);var b=draw(light,night,d);var c=draw(light,day,d);
                if(a.hash==b.hash||a.hash!=c.hash||a.count!=b.count||!a.atlas.equals(b.atlas))throw new AssertionError("unstable face cache on "+i);
                vertices+=a.count;atlas.or(a.atlas);
            }
        }
        if(atlas.cardinality()<10)throw new AssertionError("material assignment lost "+atlas);
        System.out.println("StationLight PASS: "+vertices+" surface vertices, "+atlas.cardinality()+" tile motifs, day / night / day identical geometry");
    }
}
