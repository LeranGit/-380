package rail380.client;

import java.util.List;
import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;

public final class RailSceneTest {
    private static final class Count implements RailScene.Output {
        int vertices, visibleCalls;
        boolean show = true;
        public boolean visible(double x,double y,double z,double radius,double below) {
            visibleCalls++;
            return show;
        }
        public boolean sector(double x,double y,double z,double r) {return show;}
        public void vertex(float x,float y,float z,int c) {
            if ((c >>> 24) == 0 || !Float.isFinite(x+y+z)
                    || Math.max(Math.abs(x),Math.abs(z))>350 || Math.abs(y)>400)
                throw new AssertionError("Invalid vertex");
            vertices++;
        }
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        RailScene scene = new RailScene();
        Route test = new Route(List.of(new Point(0, 93, 0), new Point(300,100,700),
                new Point(880,112,1170), new Point(1530,120,1450)));
        double maxError = 0;
        int tests = 0;
        for (String variant : List.of("A","B","C","D")) {
            for (boolean reverse : List.of(false,true)) {
                for (boolean rear : List.of(false,true)) {
                    for (int s=300; s<test.length()-300; s+=71) {
                        int sign = reverse ? -1 : 1;
                        var p=test.car(s-sign*(rear?191.25:12.75),17.5);
                        double yaw=Math.toRadians(p.yaw()), pitch=Math.toRadians(p.pitch());
                        double depth=4.4*sign*(rear?-1:1);
                        double ground=depth*Math.cos(pitch)+2.55*Math.sin(pitch);
                        double x=p.x()-Math.sin(yaw)*ground;
                        double y=p.y()+2.55*Math.cos(pitch)-depth*Math.sin(pitch);
                        double z=p.z()+Math.cos(yaw)*ground;
                        Frame lag=new Frame(test,s+17.5,reverse,variant,true,rear);
                        maxError=Math.max(maxError, Math.abs(RailScene.alignNose(lag,x,y,z)-s));
                        Count out=new Count();
                        scene.draw(lag,x,y,z,true,out);
                        check(out.vertices > 5000 && out.vertices % 4 == 0 && out.visibleCalls < 36);
                        tests++;
                    }
                }
            }
        }
        check(maxError < .001);

        Route line = new Route(List.of(new Point(23000000,100,0),new Point(23000000,100,80000)));
        for(boolean inbound : new boolean[]{false,true}) {
            for(int dwell=0;dwell<=300;dwell++) {
                String key=RailScene.boardingKey(new Frame(line,0,inbound,"A",false,false,dwell,0));
                check(key.equals("tcReady")==(inbound&&rail380.app.Stations.boarding(dwell)));
                if(!inbound)check(key.equals("tcWait"));
                else if(dwell>260)check(key.equals("tcOpen"));
                else if(dwell==0)check(key.equals("tcNear"));
                else if(dwell<60)check(key.equals("tcShut"));
            }
        }
        check(RailScene.boardingKey(new Frame(line,510,true,"A")).equals("tcWait"));
        System.out.println("Departure board vs. door state PASS");
        Count hidden=new Count();
        hidden.show=false;
        scene.draw(new Frame(line,4678,false,"B"),23000000,100,4678,false,hidden);
        check(hidden.vertices==0 && hidden.visibleCalls<=27);
        Count remote=new Count();
        scene.draw(new Frame(line,4678,false,"C"),23000400,100,4678,false,remote);
        check(remote.visibleCalls == 0 && remote.vertices == 0);
        int maxVertices=0, minVertices=Integer.MAX_VALUE;
        long start=0;
        for (int i=-200; i<800; i++) {
            if (i==0) start=System.nanoTime();
            double s=9454+i*380/3.6/60;
            Count visible=new Count();
            scene.draw(new Frame(line,s,false,"A"),23000000,102.55,s-8.35,true,visible);
            maxVertices=Math.max(maxVertices,visible.vertices);
            minVertices=Math.min(minVertices,visible.vertices);
        }
        check(minVertices>10000 && maxVertices<75000);
        System.out.printf(java.util.Locale.ROOT,
                "RailScene: %d curve views, max cab projection residual %.7f m, straight 80 km, " +
                "%d..%d vertices, CPU count only %.3f ms/frame (no GL)%n",
                tests,maxError,minVertices,maxVertices,(System.nanoTime()-start)/8e8);
        scene.clear();
    }
}
