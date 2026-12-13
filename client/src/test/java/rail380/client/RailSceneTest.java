package rail380.client;

import java.util.List;
import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;

public final class RailSceneTest {
    private static class Count implements RailScene.Output {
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

    /** Probe vertices in the local door basis, independently of the train's
     * direction. The panel, decal and sightline must move to one side together. */
    private static final class DoorProbe extends Count {
        final double distance,shift;
        double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
        double arrow=Double.POSITIVE_INFINITY;
        int glassVertices,bandVertices,lamps;
        final int signal,end;
        DoorProbe(double distance,int end,double open){
            this.distance=distance;
            this.end=end;
            shift=.94*open;
            signal=open==0?0xff69a0be:open==1?0xff4debb5:0xffffb13f;
        }
        @Override public void vertex(float x,float y,float z,int c){
            super.vertex(x,y,z,c);
            if(Math.abs(z-distance)>.10)return;
            double local=end*x;
            if(c==0x6731576a){
                // Front face winding switches when viewed from the other side.
                if(glassVertices==0)check(Math.abs(local-(distance*end>0?Math.min(shift+.418,.46):shift-.418))<.0001);
                glassVertices++;
                lo=Math.min(lo,local);
                hi=Math.max(hi,local);
            }
            if(c==0xffdeeaed)bandVertices++;
            if(c==0xff245876)arrow=Math.min(arrow,local);
            if(c==signal)lamps++;
            if(Math.abs(z-distance)<.026 && y+2.55>1.4 && y+2.55<2.85 && Math.abs(x)<.4599){
                // No centre post or other opaque geometry in the pane, no
                // residual frame on the clear side as the single leaf opens.
                check(local>=shift-.4601);
                if((c>>>24)==255 && (y+2.55>2.2 || y+2.55<2.04)){
                    check(local<=shift-.4179 || local>=shift+.4179 || y+2.55<=1.5091 || y+2.55>=2.7719);
                }
            }
        }
        void verify(){
            check(lamps==8);
            if(shift<.92){
                check(glassVertices==4 && bandVertices==4);
                check(Math.abs(lo-(shift-.418))<.0001);
                check(Math.abs(hi-Math.min(shift+.418,.46))<.0001);
            }else check(glassVertices==0 && bandVertices==0);
            if(shift-.092<.46)check(Math.abs(arrow-(shift-.092))<.0001);
            else check(Double.isInfinite(arrow));
        }
    }
    private static void passages(Route line){
        int cases=0;
        for(int lane=0;lane<2;lane++){
            RailScene scene=new RailScene(lane);
            for(boolean reverse:new boolean[]{false,true})for(int k=0;k<14;k++){
                int coach=(k+1)/2,end=(k%2==0?1:-1);
                double door=(k/2+1)*25.5-4.38*end;
                double distance=reverse?-1.8:1.8;
                double ride=door-distance;
                double nose=8500+(reverse?0:204);
                for(double open:new double[]{0,.25,.5,.75,1}){
                    double[][] panel={new double[14],new double[14]};
                    panel[lane][k]=open;
                    Frame both=new Frame(line,nose+4.86,reverse,"A",false,false,0,350,line,
                            false,lane,panel[0],panel[1],ride);
                    Frame f=both.forTrack(lane);
                    check(both.forTrack(1-lane).rideAlong()<0);
                    check(f.opening(1-lane,coach,end)==0 && f.opening(lane,coach,end)==open);
                    check(f.opening(lane,0,-1)==0 && f.opening(lane,7,1)==0);
                    double z=8500+ride;
                    check(Math.abs(RailScene.alignNose(f,23000000,102.55,z)-nose)<.001);
                    DoorProbe probe=new DoorProbe(distance,end,open);
                    scene.draw(f,23000000,102.55,z,true,probe);
                    probe.verify();
                    cases++;
                }
            }
        }
        System.out.println("Passenger camera, one-piece sliding door, arrow and LEDs: "+cases+" door views PASS");
    }

    // The same bilingual water sign appears on the front and side of the
    // machine. Follow its actual UV rectangle to detect duplicate units,
    // reversed lettering or a machine that changes ends on the return trip.
    private static final class CabinProbe extends Count {
        static final Cabin.Piece sign=java.util.Arrays.stream(Cabin.WATER)
                .flatMap(s->java.util.Arrays.stream(s.pieces()))
                .filter(p->p.side()==Cabin.Side.WEST && p.v()==406/512f).findFirst().orElseThrow();
        boolean cabin;
        int index,front,side;
        float left,bottom,depth;
        boolean water;
        @Override public void beginCabin(){check(!cabin);cabin=true;}
        @Override public void endTrack(){check(index==0);cabin=false;}
        @Override public void tex(float x,float y,float z,int c,float u,float v){
            super.vertex(x,y,z,c);
            if(!cabin)return;
            check(u>=0 && u<=1 && v>=0 && v<=1);
            if(index==0){
                left=x;bottom=y;depth=z;
                water=u==sign.u() && v==sign.V();
            }
            if(water){
                check(u==(index==0||index==3?sign.u():sign.U()) && v==(index<2?sign.V():sign.v()));
                check(x>.47 && x<1.55 && Math.abs(z)<6 && (index<2?y==bottom:y>bottom));
                if(index==1){
                    if(x==left){check(z>depth);side++;}
                    else {check(x>left && z==depth);front++;}
                }
            }
            index=(index+1)%4;
        }
    }
    private static void cabin(Route line){
        int cases=0;
        for(int lane=0;lane<2;lane++){
            RailScene scene=new RailScene(lane);
            for(boolean reverse:new boolean[]{false,true}){
                Frame f=new Frame(line,8500+(reverse?0:204),reverse,"A");
                for(int joint=1;joint<=7;joint++)for(double offset:new double[]{-4.1,-2.1}){
                    CabinProbe probe=new CabinProbe();
                    scene.draw(f,23000000,102.55,8500+25.5*joint+offset,true,probe);
                    check(!probe.cabin && probe.side==1 && probe.front==(offset>-2.3?1:0));
                    cases++;
                }
            }
        }
        System.out.println("One water unit per connection, face culling and bilingual sign orientation: "+cases+" views PASS");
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
        passages(line);
        cabin(line);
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
