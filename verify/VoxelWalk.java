import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_238;
import net.minecraft.class_259;
import net.minecraft.class_265;
import rail380.app.Line;
import rail380.server.Platform;

/** Exercise both sides of the mod's collision provider against the game's real
 * Box, VoxelShape and VoxelShapes.calculateMaxOffset, without opening a world.
 * Follows a path at <= 0.14 m per sample. Step up only as required, reject any
 * move exceeding 0.25 m vertically, then settle on the highest available floor.
 * Not a simulation of keyboard timing, jump controls or terrain collisions. */
public class VoxelWalk {
    static final double R=.30, H=1.8, MAX=.25, EPS=1e-5;
    static final class_2351 X=class_2351.valueOf("X"), Y=class_2351.valueOf("Y"), Z=class_2351.valueOf("Z");
    static int count, tested, closed, opened;
    static boolean local;
    static double x,y,z,maxRise;
    static class_238 body(double x,double y,double z){
        return new class_238(x-R, y, z-R, x+R, y+H, z+R);
    }
    static double cap(class_2351 axis,class_238 a,List<class_265> s,double d) {
        return class_259.method_1085(axis,a,s,d);
    }
    static boolean clear(double dx, double dz, double rise, List<class_265> shapes) {
        if (rise>EPS && cap(Y,body(x,y,z),shapes,rise)<rise-EPS) return false;
        if (Math.abs(dx)>EPS && Math.abs(cap(X,body(x,y+rise,z),shapes,dx)-dx)>EPS) return false;
        return Math.abs(dz)<EPS || Math.abs(cap(Z,body(x+dx,y+rise,z),shapes,dz)-dz)<EPS;
    }
    static boolean move(double dx,double dz){
        ++count;
        var swept=new class_238(Math.min(x,x+dx)-R-EPS,y-MAX-.01,Math.min(z,z+dz)-R-EPS,
                          Math.max(x,x+dx)+R+EPS,y+H+MAX+.01,Math.max(z,z+dz)+R+EPS);
        var shapes=Platform.shapes(local,swept,List.of());
        double rise=0;
        if(!clear(dx,dz,rise,shapes)){
            rise=Double.POSITIVE_INFINITY;
            for (var shape:shapes){
                double step=shape.method_1107().field_1325-y;
                if(step>EPS && step<=MAX+EPS && step<rise && clear(dx,dz,step,shapes))rise=step;
            }
            if(!Double.isFinite(rise))return false;
        }
        double drop=cap(Y,body(x+dx,y+rise,z+dz),shapes,-MAX-rise-.01);
        double delta=rise+drop;
        if(Math.abs(delta)>MAX+EPS)throw new AssertionError("floor lost at "+x+" "+y+" "+z);
        maxRise=Math.max(maxRise,Math.abs(delta));
        y+=delta; x+=dx; z+=dz;
        return true;
    }
    static void run(String row, int yaw){
        String[] cols=row.split("\\t");
        boolean blocked=cols[0].equals("block");
        double angle=Math.toRadians(yaw), s=Math.rint(Math.sin(angle)),c=Math.rint(Math.cos(angle));
        for(int i=2;i<cols.length;i++){
            String[] v=cols[i].split(",");
            double a=Double.parseDouble(v[0]), b=Double.parseDouble(v[1]), d=Double.parseDouble(v[2]);
            double X=c*(7+a)-s*(d-89.25), Z=s*(7+a)+c*(d-89.25), Y=87+b;
            if (i==2){
                x=X; y=Y+.001; z=Z;
                if(!move(0,0))throw new AssertionError("invalid origin");
            }else{
                int n=(int)Math.ceil(Math.hypot(X-x,Z-z)/.14);
                for(int j=n;j>0;j--){
                    if (!move((X-x)/j,(Z-z)/j)){
                        double u=x*c+z*s-7;
                        if(blocked&&i==cols.length-1&&Math.abs(u-2.27)<.16){++closed;return;}
                        throw new AssertionError(cols[1]+" blocked at "+x+" "+y+" "+z+"; yaw="+yaw);
                    }
                }
            }
            if(Math.abs(Y-y)>EPS)throw new AssertionError(cols[1]+" bad Y: "+y+" vs "+Y);
        }
        if(blocked)throw new AssertionError("Walked through closed door");
        if(cols[0].equals("open"))++opened;
        else ++tested;
    }
    public static void main(String[] args)throws Exception {
        List<String> routes=Files.readAllLines(Path.of(args[0]));
        for(int yaw=0;yaw<360;yaw+=90){
            var route=Line.demo("A",0,80,0,yaw,false,false).route();
            for(boolean client:new boolean[]{false,true}){
                local=client;
                for(boolean open:new boolean[]{false,true}){
                    Platform.sync(local,route,true,open?65:0);
                    for(String row:routes)if(open==row.startsWith("open"))run(row,yaw);
                }
            }
        }
        if(opened!=14*8||closed!=14*8)throw new AssertionError("door count");
        System.out.printf(Locale.ROOT,"PASS Minecraft VoxelShapes + Platform.shapes: 4 orientations × 2 layers, %d routes, %d accepted + %d blocked door approaches, %d steps, max rise/drop %.6f m%n",tested,opened,closed,count,maxRise);
            escalators();shuttle();
    }
    private static void shuttle(){
        var line=Line.shuttle("A",0,80,0,0);
        var r=line.route();var mate=line.opposite().route();int ok=0;
        for(boolean client:new boolean[]{false,true}){
            local=client;
            for(int st=0;st<3;st++)for(int lane=0;lane<2;lane++)for(boolean open:new boolean[]{false,true}){
                boolean rev=(st==0&&lane==0)||(st==2&&lane==1);
                Platform.sync(local,r,mate,rev,open?100:0,st!=1);
                for(int i=0;i<8;i++)for(int d:new int[]{-1,1}){
                    if(!rail380.app.Stations.gate(i,d))continue;
                    x=7+(lane==0?4.55:-17.79);y=88.111;
                    z=(st-1)*70000.+(lane==0?1:-1)*((i-3.5)*25.5+d*11.18);
                    if(!move(0,0))throw new AssertionError("invalid shuttle platform");
                    double target=7+(lane==0?1.84:-16.84);
                    boolean walk=true;
                    for(int j=30;j>0;j--)if(!move((target-x)/j,0)){walk=false;break;}
                    if(walk!=open)throw new AssertionError("station "+st+" lane "+lane+" bay "+i+" sign "+d+" open "+open+" blocked at "+x+" "+y+" "+z);
                    ok++;
                }
            }
        }
        if(ok!=336)throw new AssertionError(ok);
        System.out.println("PASS 84 gates x open/closed x server/client: "+ok);
    }
    private static void escalators()throws Exception {
        int checks=0;count=0;maxRise=0;
        for(int yaw=0;yaw<360;yaw+=90){
            var route=Line.demo("A",0,80,0,yaw,false,false).route();
            double angle=Math.toRadians(yaw), s=Math.rint(Math.sin(angle)),c=Math.rint(Math.cos(angle));
            for(boolean client:new boolean[]{false,true}){
                local=client;
                Platform.sync(local,route,true,65);
                for(boolean plaza:new boolean[]{true,false}){
                    var f=Class.forName("rail380.server.Escalators").getDeclaredField(plaza?"PLAZA":"HALL"); f.setAccessible(true);
                    var flight=f.get(null);
                    var supports=flight.getClass().getDeclaredMethod("supports",double.class,double.class,double.class);
                    supports.setAccessible(true);
                    double centre=plaza?89.4:54.3,lo=plaza?-4.39:1.11,hi=plaza?1.11:8.61;
                    double begin=plaza?28.8:16.72,end=plaza?41.95:34.2;
                    if((boolean)supports.invoke(flight,centre,lo,(begin+end)/2))throw new AssertionError("lower floor");
                    if((boolean)supports.invoke(flight,centre-3.3,lo,begin))throw new AssertionError("ordinary stairs");
                    for(double offset:new double[]{0,-.36,.36})for(int sign:new int[]{-1,1}){
                        x=c*(7+centre+offset)-s*(begin*sign-89.25);
                        z=s*(7+centre+offset)+c*(begin*sign-89.25);
                        y=87+lo+.001;
                        if(!move(0,0))throw new AssertionError("cannot initialise");
                        double at=begin;int tick=0;
                        while((boolean)supports.invoke(flight,centre+offset,y-87,at)){
                            if(!move(-s*sign*.07,c*sign*.07))throw new AssertionError("step blocked "+at);
                            at+=.07;if(++tick>300)throw new AssertionError("overshoot");
                        }
                        if(Math.abs(y-87-hi)>EPS || at<end-.001 || at>end+.071)throw new AssertionError("lost traction "+at+" at y="+y);
                        checks++;
                    }
                }
            }
        }
        System.out.printf(Locale.ROOT,"AutoCheck PASS: %d rides, %d movements; max %.6f m%n",checks,count,maxRise);
    }
}
