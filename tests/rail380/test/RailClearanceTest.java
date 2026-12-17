
package rail380.test;

import java.util.*;
import rail380.app.*;
import rail380.client.StockGeometry;

/** Geometry regression for the ordinary path's swept-body guard; no Minecraft
 * world or packet spoofing. Separate Fabric fixtures use real BlockStates. */
public final class RailClearanceTest {
    private record Part(String variant,double x,double y,double z,double X,double Y,double Z,boolean gangway){}
    private static final List<Part> raw=new ArrayList<>();
    private static StockGeometry.Boxes parts(String v,boolean joint){
        return (x,y,z,X,Y,Z)->{if(x<X&&y<Y&&z<Z)raw.add(new Part(v,x,y,z,X,Y,Z,joint));};
    }
    private static void require(boolean pass,String detail){if(!pass)throw new AssertionError(detail);}
    private static final double PROBE=.000004, ROW=.5005;
    private static final double PT=.000002;
    private static boolean covered(Circuit r,double nominal,double x,double y,double z){
        int row=(int)Math.floor(nominal);
        var profile=RailClearance.of("A",true);
        for(int d=-2;d<=2;d++){
            int g=Math.floorMod(row+d,Circuit.LENGTH);
            var p=r.path.at(g+.5);
            double a=Math.toRadians(p.yaw()),c=Math.cos(a),s=Math.sin(a);
            double dx=x-p.x(),dz=z-p.z(),b=y-p.y();
            int lane=Circuit.axisLane(g);
            if(lane<0){
                if(profile.curve(p.x(),p.z(),c,s,ROW,x-PROBE,b-PROBE,z-PROBE,x+PROBE,b+PROBE,z+PROBE))return true;
            }else{
                double along=-s*dx+c*dz,side=c*dx+s*dz;
                int chain=(int)Circuit.chain(g);
                // path yaw already mirrors lane 1; the server instead uses
                // the original axis yaw and reverses the local envelope.
                if(Math.abs(along)<ROW&&profile.straight(side-PROBE,b-PROBE,side+PROBE,b+PROBE,
                       false,chain<=23||chain>=Earthworks.LENGTH-23))return true;
            }
        }
        return false;
    }
    public static void main(String[] args){
        for(boolean reverse:new boolean[]{false,true})StockGeometry.read((v,c)->parts(v,false),reverse);
        for(var v:List.of("A","B","C","D")){
            StockGeometry.gangway(parts(v,true));
            for(int car=0;car<8;car++){
                StockGeometry.doors(parts(v,false),car,0,new double[Gangway.COUNT]);
                for(var reverse:new boolean[]{false,true})StockGeometry.tables(parts(v,false),car,0,0,-13,13,reverse);
            }
        }
        int checked=0,arcChecked=0;
        var envelope=RailClearance.of("D",true);
        for(var p:raw){
            var stock=RailClearance.of(p.variant,false);
            for(double x:new double[]{p.x+PT,p.X-PT})for(var t:List.of(stock,envelope)){
                require(t.straight(x-PROBE,p.y,x+PROBE,p.Y,false),"source shell missed "+p);
                require(t.straight(-x-PROBE,p.y,-x+PROBE,p.Y,true),"opposite shell missed "+p);
                checked+=2;
            }
        }
        // Same owner grid section 1.50–2.50m off centre, but spatially
        // opposite upright 3/16-thickness wood collision boxes.
        require(envelope.straight(1.5,2,1.6875,3,false),"genuine side leaf");
        require(!envelope.straight(2.3125,2,2.5,3,false),"whole voxel reintroduced");
        require(envelope.straight(-.8,-1,.8,.5,false),"fence protrudes from below");
        require(!envelope.straight(-.8,6.01,.8,6.2,false),"unrelated high block");
        // Project actual rigid poses against the public row envelope. Include
        // both mouths of both arcs, three curved crosswind headings, and
        // fractional along/height/origin. These samples supplement the
        // curvature bound; they are not a continuous proof by enumeration.
        var sample=new SplittableRandom(373716L);
        double[] rows={0,Circuit.L,Circuit.HALF,Circuit.HALF+Circuit.L,
            Circuit.L+1800,Circuit.L+6700,Circuit.L+12200,
            Circuit.HALF+Circuit.L+8500,Circuit.HALF+Circuit.L+15100};
        for(int angle:new int[]{0,90,180,270}){
            var circuit=new Circuit(Line.shuttle("A",-.752,81.873,12.034,angle),42,new byte[Circuit.STOPS]);
            for(double center:rows)for(double delta:new double[]{-22.8,-12.63,-8.75,-2.21,-.003,.0,.07,2.22,8.75,12.63,22.78}){
                double at=center+delta;
                var a=circuit.path.car(at,17.5);var l=circuit.path.at(at);
                for(int test=0;test<230;test++){
                    var p=raw.get(sample.nextInt(raw.size()));
                    var pose=p.gangway?l:a;
                    double yaw=Math.toRadians(pose.yaw()),c=Math.cos(yaw),s=Math.sin(yaw);
                    double x=sample.nextBoolean()?p.x+PT:p.X-PT;
                    double y=sample.nextBoolean()?p.y+PT:p.Y-PT;
                    double z=sample.nextBoolean()?p.z+PT:p.Z-PT;
                    double X=pose.x()+c*x-s*z,Y=pose.y()+y,Z=pose.z()+s*x+c*z;
                    require(covered(circuit,at+z,X,Y,Z),"unprotected corner "+p+" along="+(at+z)+" angle="+angle);
                    arcChecked++;
                }
            }
        }
        System.out.println("RAIL CLEARANCE "+checked+" cross-section boundary checks; "+arcChecked+" real rigid corner/curve-seam samples; door side and below-foot controls PASS");
    }
}

