package rail380.client;

import java.util.ArrayList;
import java.util.List;
import rail380.app.Stations;
import rail380.app.Seating;

/**
 * Read-only vehicle geometry, also used on a dedicated server. The model readers
 * in this package are pure Java. This class never loads the world renderer.
 * Output coordinates follow increasing track distance, even in the rear cab.
 */
public final class StockGeometry {
    private StockGeometry() {}
    private static final List<RollingStock.Part> DOOR;
    static {
        var leaves=new ArrayList<RollingStock.Part>();
        RollingStock.read("fittings",(group,kit)->{
            if(group.equals("kit")){
                leaves.addAll(kit.get("doorL"));leaves.addAll(kit.get("doorR"));
            }
        });
        DOOR=List.copyOf(leaves);
    }
    @FunctionalInterface
    public interface Boxes {
        void add(double x,double y,double z,double X,double Y,double Z);
        default Boxes facing(int sign){
            return sign>0?this:(x,y,z,X,Y,Z)->add(-X,y,-Z,-x,Y,-z);
        }
    }
    public interface Factory {
        Boxes begin(String family,int car);
    }
    public static void read(Factory factory){
        read(factory,false);
    }
    public static void read(Factory factory,boolean reverse){
        Nose nose=new Nose();
        RollingStock.read("models",(family,cars)->{
            for(int i=0;i<8;i++){
                boolean head=i==0||i==7;
                String kind=head?"head":i==2||i==5?"pantograph":"coach";
                Boxes track=factory.begin(family,i);
                Boxes b=track.facing(i<4?-1:1);
                shell(b,cars.get(kind),8-i,Seating.facing(8-i,reverse));
                if(head)cap(b,nose.get(family,true).xyz());
                for(int end=-1;end<=1;end+=2)if(Stations.gate(i,end)){
                    Boxes exit=track.facing(end);
                    fittings(exit,Cabin.END);
                    fittings(exit,end>0?Cabin.WATER:Cabin.WASH);
                    exit.add(-.462,2.843,8.324,.462,2.928,8.441);
                    exit.add(-.088,2.851,8.292,.088,2.921,8.464);
                    exit.add(-.46,1.109,8.286,.46,1.121,8.482);
                    exit.add(-.385,3.119,12.169,.385,3.295,12.222);
                }
            }
        });
    }
    private static void fittings(Boxes b,Cabin.Section[] parts){
        for(var section:parts)for(var p:section.pieces())
            b.add(p.x(),p.y(),p.z(),p.X(),p.Y(),p.Z());
    }
    private static void shell(Boxes b,List<RollingStock.Part> parts,int coach,int facing){
        boolean head=coach==1||coach==8;
        fittings(b,head?Cabin.HEAD:Cabin.COACH);
        for(var raw:parts){
            var p=raw.orientSeat(coach,facing);
            b.add(p.x0(),p.y0(),p.z0(),p.x1(),p.y1(),p.z1());
            // The last row relative to travel has no rider behind it.
            if(p.y0()==1.453&&p.y1()==1.606){
                double centre=(p.z0()+p.z1())*.5;
                int row=facing>0?0:Seating.rows(coach)-1;
                double end=Seating.rowZ(coach,row)+(facing<0?Seating.swivelShift(coach):0);
                if(Math.abs(centre-end)<.002)
                    table(b,(p.x0()+p.x1())*.5,Tray.rear(centre,facing),0,facing);
            }
        }
        // The glazing is a translucent plane in the renderer, not a kit box.
        for(int side=-1;side<=1;side+=2){
            double x=1.637*side;
            b.add(x-.006,1.961,-8.45,x+.006,2.867,head?2.8:8.45);
        }
    }
    /** One thin, closed collision box per face of the four distinct fairings.
     * Preserve the driver's space instead of filling the entire cab. */
    private static void cap(Boxes b,float[] xyz){
        for(int i=0;i<xyz.length;i+=12){
            double x=xyz[i],y=xyz[i+1],z=xyz[i+2],X=x,Y=y,Z=z;
            for(int j=i+3;j<i+12;j+=3){
                x=Math.min(x,xyz[j]);X=Math.max(X,xyz[j]);
                y=Math.min(y,xyz[j+1]);Y=Math.max(Y,xyz[j+1]);
                z=Math.min(z,xyz[j+2]);Z=Math.max(Z,xyz[j+2]);
            }
            b.add(x-.002,y-.002,z-.002,X+.002,Y+.002,Z+.002);
        }
    }
    /** Query only the relevant rows. Moving the selected panel must also
     * remove its closed collision, without rebuilding all car templates. */
    public static void tables(Boxes boxes,int car,int selected,int step,double low,double high){
        tables(boxes,car,selected,step,low,high,false);
    }
    public static void tables(Boxes boxes,int car,int selected,int step,double low,double high,boolean reverse){
        int coach=8-car,sign=Seating.face(coach),facing=Seating.facing(coach,reverse);
        if(sign<0){double t=low;low=-high;high=-t;}
        if(high< -8.1 || low>8.4)return;
        Boxes b=boxes.facing(sign);
        int active=Seating.number(coach,selected);
        for(int row=0;row<Seating.rows(coach);row++){
            double z=Tray.hinge(coach,row*5+1,facing);
            if((facing>0?z+.1:z+.27)<low||(facing>0?z-.27:z-.1)>high)continue;
            for(int code=row*5+1;code<=row*5+5;code++)if(Seating.valid(coach,code))
                table(b,Seating.x(coach,code),z,code==active?step:0,facing);
        }
    }
    private static void table(Boxes box,double x,double z,int step,int facing){
        Boxes b=facing>0?box:(a,y,c,A,Y,C)->box.add(2*x-A,y,2*z-C,2*x-a,Y,2*z-c);
        double y=Tray.HEIGHT;
        double t=Math.clamp((step-3)/9.,0,1);
        double angle=Math.toRadians(6+84*t*t*(3-2*t));
        double dz=Tray.DEPTH*Math.sin(angle),dy=Tray.DEPTH*Math.cos(angle);
        // Short strips approximate the inclined panel during the hinge stroke.
        for(int i=0;i<4;i++)b.add(x-.171,y+dy*i/4-.011,z-dz*(i+1)/4-.011,
                x+.171,y+dy*(i+1)/4+.011,z-dz*i/4+.011);
        b.add(x-.024,y+.226,z-.053,x+.052,y+.286,z-.012);
        for(int sign=-1;sign<=1;sign+=2){
            double u=x+sign*.176;
            b.add(u-.009,y-.223,z-.014,u+.009,y+.011,z+.096);
        }
    }
    /** As in RailScene, the platform is on the positive track side and the
     * single saloon leaf moves towards +X in its own end's outward basis. */
    public static void doors(Boxes b,int car,double outer,double[] passage){
        for(int end=-1;end<=1;end+=2)if(Stations.gate(car,end)){
            double edge=-.46+.94*passage[2*car-(end<0?1:0)];
            if(edge<.46)b.facing(end).add(edge,1.12,8.346,.46,2.843,8.394);
            for(int side=-1;side<=1;side+=2){
                double open=side>0?outer:0;
                double z=end*side*(Stations.GAP-1.272*Math.max(0,(open-.16)/.84));
                double plug=.109*Math.min(open/.16,1);
                Boxes leaf=b.facing(side);
                for(var p:DOOR)leaf.add(p.x0()+plug,p.y0(),p.z0()+z,p.x1()+plug,p.y1(),p.z1()+z);
                leaf.add(1.639+plug,1.91,z-.272,1.651+plug,2.852,z+.272);
            }
        }
    }
    public static void gangway(Boxes b){
        b.add(-1.21,.88,-.286,-.506,3.22,.286);
        b.add(.506,.88,-.286,1.21,3.22,.286);
        b.add(-.51,.88,-.40,.51,1.11,.40);
        b.add(-.468,1.108,-.37,.468,1.119,.37);
        b.add(-.51,3.13,-.286,.51,3.22,.286);
        for(int j=-3;j<=3;j++){
            double z=j*.071;
            b.add(-1.224,.926,z-.017,-.555,3.224,z+.017);
            b.add(.555,.926,z-.017,1.224,3.224,z+.017);
            b.add(-.55,3.145,z-.017,.55,3.224,z+.017);
        }
    }
}
