import rail380.app.*;
import rail380.server.Platform;

/** Walk the two railheads continuously end-to-end, including both straight/curve joints.
 * The ride probe checks timetable movement separately and cannot prove physical support. */
public final class VoxelArc094 extends VoxelWalk {
    public static void main(String[] args){
        int n=0;
        for(int angle=0;angle<360;angle+=90){
            Circuit route=new Circuit(Line.shuttle("A",.8125,80.0625,-.667,angle),743851,new byte[Circuit.STOPS]);
            for(boolean client:new boolean[]{false,true}){
                local=client; Platform.syncFleet(local,route,(station,lane)->0);
                for(int start:new int[]{Circuit.L,Circuit.HALF+Circuit.L})for(int side:new int[]{-1,1}){
                    for(int i=-20;i<=Circuit.TURN*4+20;i++){
                        double g=start+i*.25;
                        var pos=route.path.at(g);
                        double a=Math.toRadians(pos.yaw());
                        double X=pos.x()+side*.754*Math.cos(a),Z=pos.z()+side*.754*Math.sin(a);
                        if(i==-20){x=X;z=Z;y=pos.y()+.001;}
                        if(!move(X-x,Z-z)||Math.abs(y-pos.y())>EPS)
                            throw new AssertionError("missing support a="+angle+" client="+client+" side="+side+" g="+g+" y="+y+" exp="+pos.y());
                    }
                    System.out.printf("PASS %d %s %d rail %d%n",angle,client?"client":"server",start,side);
                    n++;
                }
            }
        }
        System.out.printf("VOXEL ARC PASS: %d full traversals, %d railhead movements, max change %.6fm%n",n,count,maxRise);
    }
}