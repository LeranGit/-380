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
 * move exceeding 0.25 m vertically (0.6 m across a rail), then settle on the highest floor.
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
    static boolean move(double dx,double dz){return move(dx,dz,MAX);}
    static boolean move(double dx,double dz,double limit){
        ++count;
        var swept=new class_238(Math.min(x,x+dx)-R-EPS,y-limit-.01,Math.min(z,z+dz)-R-EPS,
                          Math.max(x,x+dx)+R+EPS,y+H+limit+.01,Math.max(z,z+dz)+R+EPS);
        var shapes=Platform.shapes(local,swept,List.of());
        double rise=0;
        if(!clear(dx,dz,rise,shapes)){
            rise=Double.POSITIVE_INFINITY;
            for (var shape:shapes){
                double step=shape.method_1107().field_1325-y;
                if(step>EPS && step<=limit+EPS && step<rise && clear(dx,dz,step,shapes))rise=step;
            }
            if(!Double.isFinite(rise))return false;
        }
        double drop=cap(Y,body(x+dx,y+rise,z+dz),shapes,-limit-rise-.01);
        double delta=rise+drop;
        if(Math.abs(delta)>limit+EPS)throw new AssertionError("floor lost at "+x+" "+y+" "+z);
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
        escalators();shuttle();railway();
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
    /** Drop an unmounted player onto the highest surface near rail level.
     * A drop with no support must travel the whole test distance. */
    private static void drop(double px,double py,double pz,double expected){
        var swept=new class_238(px-R,py-2,pz-R,px+R,py+1+H,pz+R);
        var shapes=Platform.shapes(local,swept,List.of());
        double level=1+cap(Y,body(px,py+1,pz),shapes,-3);
        if(Math.abs(level-expected)>EPS)
            throw new AssertionError("rail drop "+px+" "+py+" "+pz+" expected "+expected+" got "+level);
    }
    private static void hit(rail380.geometry.Route.Pose p,double u,double h,double v,boolean expected){
        double angle=Math.toRadians(p.yaw()),c=Math.cos(angle),s=Math.sin(angle);
        double x=p.x()+c*u-s*v,y=p.y()+h,z=p.z()+s*u+c*v,r=.002;
        var query=new class_238(x-r,y-r,z-r,x+r,y+r,z+r);
        if(Platform.shapes(local,query,List.of()).isEmpty()==expected)
            throw new AssertionError("expected solid="+expected+" at local "+u+" "+h+" "+v+" on "+p);
    }
    private static void serverLift(rail380.app.LiftMotion.Frame f){
        try{
            var update=Platform.class.getDeclaredMethod("lift",rail380.app.LiftMotion.Frame.class);
            update.setAccessible(true);update.invoke(null,f);
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static void railway(){
        int edges=0,steps=count,sideSteps=0;
        for(int yaw=0;yaw<360;yaw+=90){
            var line=Line.shuttle("A",15.75,80.125,-16.25,yaw);
            var r=line.route();var mate=line.opposite().route();
            double angle=Math.toRadians(yaw),s=Math.rint(Math.sin(angle)),c=Math.rint(Math.cos(angle));
            for(boolean client:new boolean[]{false,true}){
                local=client;
                Platform.sync(local,r,mate,false,0,false);
                for(var track:List.of(r,mate)){
                    var a=track.at(0);
                    double side=track==r?1:-1;
                    double dx=-s*side,dz=c*side;
                    // Check every real world chunk boundary, regardless of train position.
                    double base=a.x()*dx+a.z()*dz;
                    for(double t=Math.ceil(base/16)*16-base;t<track.length();t+=16){
                        double u=a.x()+t*dx,v=a.z()+t*dz;
                        drop(u,a.y(),v,-.315);
                        for(int sign:new int[]{-1,1})drop(u+c*.754*sign,a.y(),v+s*.754*sign,0);
                        edges++;
                    }
                    for(double boundary:new double[]{204,35000,70000,70204,105000,140000}){
                        for(double offset:new double[]{-.754,0,.754}){
                            double floor=a.y()+(offset==0?-.315:0);
                            x=a.x()+dx*(boundary-2)+c*offset;
                            z=a.z()+dz*(boundary-2)+s*offset;
                            y=floor+.001;
                            for(int k=0;k<32;k++)if(!move(dx*.125,dz*.125)||Math.abs(y-floor)>EPS)
                                throw new AssertionError("rail walk failed at "+boundary+" yaw="+yaw);
                        }
                    }
                    // Mid-span 18,000 carries a mast. Test the walkway four metres beyond.
                    double u=a.x()+dx*18004,v=a.z()+dz*18004;
                    for(int sign:new int[]{-1,1}){
                        drop(u+c*2.07*sign,a.y(),v+s*2.07*sign,-.524);
                        drop(u+c*2.564*sign,a.y(),v+s*2.564*sign,.53);
                        drop(u+c*3.2*sign,a.y(),v+s*3.2*sign,-2);
                        // Step over the rail onto the maintenance path, stop at the parapet.
                        x=u;y=a.y()-.315;z=v;
                        for(int k=1;k<=18;k++){
                            if(move(c*.125*sign,s*.125*sign,.6)!=(k<18))
                                throw new AssertionError("unexpected bridge edge at step "+k);
                            if(k==6 && Math.abs(y-a.y())>EPS || k==16 && Math.abs(y-a.y()+.524)>EPS)
                                throw new AssertionError("bad rail or maintenance path height "+y);
                            sideSteps++;
                        }
                    }
                    drop(a.x()-dx,a.y(),a.z()-dz,-2);
                    // Contact wire, catenary mast and pier share the renderer's 32 m pitch.
                    var column=track.at(18000);
                    hit(column,-2.30,6.78,0,true);
                    hit(column,0,-14,0,true);
                    hit(column,0,-14,3,false);
                    hit(column,0,5.60,3,true);
                    hit(column,0,6.27,0,true);
                    hit(column,0,6.27,3,false);
                }
                for(double t:new double[]{102,70102,140102,18000}){
                    var a=r.at(t);
                    drop(a.x()-c*7.5,a.y(),a.z()-s*7.5,t==18000?-2:-.622);
                }
                for(int station=0;station<3;station++){
                    var site=rail380.app.Stations.site(r,station);
                    hit(site,51.3,2.21,9,true);      // marble counter top
                    hit(site,51.75,2.77,9,true);     // monitor
                    hit(site,28.25,1.805,10.9,true); // seat armrest
                    hit(site,28.25,1.805,11.2,false);
                    hit(site,28.25,1.20,10.9,true); // seat support
                    hit(site,4.4,5.44,6,true);       // platform canopy
                    hit(site,43.5,1.12,5.5,true);   // elevator car
                    hit(site,44.68,2.0,5.5,true);   // lower landing
                    hit(site,44.68,9.2,5.5,true);   // upper landing
                    hit(site,51,-2.6,-23.277,true);  // exit lightbox
                    for(int t:new int[]{19,66,111,0}){
                        var f=new rail380.app.LiftMotion.Frame(2*station+1,t==19||t==0?1110:t==66?4860:8610, t==19||t==111?12:0, t==19||t==111?2:t==66?4:0,false);
                        if(local)rail380.app.LiftMotion.receive(f.packet());
                        else serverLift(f);
                        hit(site,44.68,2.0,5.5,t!=19);
                        hit(site,44.68,9.2,5.5,t!=111);
                        hit(site,43.5,f.height()+.01,5.5,true);
                        hit(site,44.50,f.height()+1,5.5,t==0||t==66);
                        hit(site,44.300,f.height()+1,5.5,false);
                        hit(site,44.59,f.height()-.004,5.5,t!=66);
                    }
                }
                // Centre and shoulder of the same sliding leaf at four stages.
                var bay=rail380.app.Stations.bay(r,1,3);
                for(int dwell:new int[]{300,275,100,0}){
                    Platform.sync(local,r,mate,false,dwell,false);
                    hit(bay,1.89,2.06,11.18,dwell==300||dwell==0);
                    hit(bay,1.89,2.06,11.68,dwell!=100);
                }
                var a=r.at(17000);
                Platform.sync(local,null,false,0);
                drop(a.x(),a.y(),a.z(),-2);
            }
        }
        System.out.println("Station fixtures PASS: chair supports and armrests, counters, screens, exit lightboxes, canopies, masts, piers, contact wires, platform doors, both lift landings and moving cars");
        System.out.printf("Railway PASS: %,d chunk boundaries, %,d steps on rails and slabs, %,d lateral checks, 3 stations, 2 lanes, 4 orientations, both layers and route removal%n",edges,count-steps-sideSteps,sideSteps);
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
