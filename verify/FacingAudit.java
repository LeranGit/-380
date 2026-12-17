package rail380.client;

import rail380.app.*;
import rail380.geometry.Route;
import java.util.*;

/** Exercises actual model assets, selection routine and server state/packet
 * paths, not a substitute renderer or a second copy of the facing logic. */
public final class FacingAudit {
    private static long chairs,rays,trays,levels,paths,footwells;
    private static void check(boolean b,String detail){if(!b)throw new AssertionError(detail);}
    private static void approx(double a,double b,double tol,String tag){check(Math.abs(a-b)<tol,tag+" "+a+" ≠ "+b);}
    private static double delta(double a,double b){return Math.IEEEremainder(a-b,360);}
    private static final int[] LOOK_AZIMUTH={-120,-90,0,90,177};
    private static Map<String,List<double[]>> cache(boolean reverse){
        Map<String,List<double[]>> result=new HashMap<>();
        StockGeometry.read((variant,i)->{
            int sign=i<4?-1:1;
            List<double[]> list=new ArrayList<>();
            result.put(variant+i,list);
            return (x,y,z,X,Y,Z)->{
                if(y==1.554&&Y==2.076)list.add(new double[]{(x+X)*.5*sign,(z+Z)*.5*sign});
            };
        },reverse);
        return result;
    }
    private static final Map<String,List<double[]>> OUT=cache(false),BACK=cache(true);
    private static void auditCar(Service t,RollingStock stock,int coach,String tag,boolean exhaustive){
        t.coach(coach);
        boolean reverse=t.reverse();
        boolean head=coach==1||coach==8;
        var mesh=stock.get(t.line.variant()).car(8-coach);
        int shell=coach<=4?1:-1;
        int forward=reverse?-1:1;
        int facing=Seating.facing(coach,reverse);
        double s=t.seatS(false);
        var before=t.route.car(s+forward*2,17.5);
        var basis=t.route.car(s,17.5);
        double tx=before.x()-basis.x(),tz=before.z()-basis.z();
        check(Math.hypot(tx,tz)>.5,tag+" test fixture poses are not metres apart");
        List<double[]> halves=(reverse?BACK:OUT).get(t.line.variant()+(8-coach));
        check(halves.size()==mesh.seats(facing).length,tag+" collision backrests missing/extra");
        for(int code=1;code<=5*Seating.rows(coach);code++)if(Seating.valid(coach,code)){
            if(!exhaustive&&code!=1&&code!=Seating.number(coach,0)&&code!=5*Seating.rows(coach))continue;
            String label=Seating.label(coach,code),seatTag=tag+"/"+label;
            t.sit(Seating.code(coach,label));
            var pose=t.selectedPose(code);
            check(t.seat()==code&&!t.walking(),seatTag+" real sit state");
            check(tx*(-Math.sin(Math.toRadians(pose.yaw())))+tz*Math.cos(Math.toRadians(pose.yaw()))>1.85,
                    seatTag+" pose faces against path motion");
            var packet=Protocol.state(t.sample(1,1,123,true));
            var sample=Protocol.readState(packet);
            approx(sample.along(),t.along(),.000001,seatTag+" protocol along");
            approx(sample.side(),t.side(),.000002,seatTag+" protocol side");
            var restored=t.placePose(coach,-1,0,code);
            approx(restored.yaw(),pose.yaw(),.000001,seatTag+" reconnect yaw");
            double x=Seating.x(coach,code),z=Seating.z(coach,code,facing);
            var chair=Arrays.stream(mesh.seats(facing)).filter(k->Math.abs(k.x()-x)<.001&&Math.abs(k.z()-z)<.001)
                    .findFirst().orElseThrow(()->new AssertionError("Missing seat "+seatTag));
            // Assert both rendered geometric LODs and the dedicated-server
            // collision locate the tall upholstered back behind the person.
            for(var group:List.of(chair.near(),chair.far())){
                double sum=0;int n=0;
                for(var face:group)for(int j=0;j<20;j+=5)if(face.v()[j+1]>2.28){
                    sum+=face.v()[j+2];n++;
                }
                check(n>0&&(sum/n-z)*facing<-.18,seatTag+" upholstered back in front of cushion");
                levels++;
            }
            check(Arrays.stream(mesh.middle(facing)).anyMatch(p->p.y0()==1.554&&p.y1()==2.076
                    && Math.abs((p.x0()+p.x1())*.5-x)<.001
                    && ((p.z0()+p.z1())*.5-z)*facing<-.17
                    && ((p.z0()+p.z1())*.5-z)*facing>-.29),seatTag+" intermediate seat wrong way");
            check(halves.stream().anyMatch(p->Math.abs(p[0]-x)<.001&&(p[1]-z)*facing<-.17
                    &&(p[1]-z)*facing>-.29),seatTag+" collision backrest wrong way");
            levels+=2;
            check(t.toggleTable(),seatTag+" couldn't open tray");
            for(int j=0;j<Tray.STROKE;j++)t.tickTable();
            double hinge=Tray.hinge(coach,code,facing),front=(hinge-z)*facing;
            check(front>.40&&front<1.05,seatTag+" table not attached ahead of passenger: "+front);
            boolean[] hit={false,false,false};
            double[] closest={99};
            double tip=hinge-facing*Tray.DEPTH,line=hinge-facing*.19;
            Tray.draw((a,b,c,color)->{
                if(Math.abs(a-x)<.174&&Math.abs(b-Tray.HEIGHT)<.014){
                    closest[0]=Math.min(closest[0],Math.abs(c-tip));
                    double reach=(hinge-c)*facing;
                    if(reach>.16&&reach<.26)hit[0]=true;
                }
            },mesh.seats(facing),head,Tray.STROKE,code,facing,x,Seating.EYE,z);
            StockGeometry.tables((a,b,c,A,B,C)->{
                if(a<x*shell&&A>x*shell&&b<=Tray.HEIGHT&&B>=Tray.HEIGHT&&c<line*shell&&C>line*shell)hit[1]=true;
            },8-coach,code,Tray.STROKE,line*shell-.003,line*shell+.003,reverse);
            StockGeometry.tables((a,b,c,A,B,C)->{
                if(a<x*shell&&A>x*shell&&b<=Tray.HEIGHT&&B>=Tray.HEIGHT&&c<line*shell&&C>line*shell)hit[2]=true;
            },8-coach,code,0,line*shell-.003,line*shell+.003,reverse);
            check(hit[0]&&hit[1]&&!hit[2],seatTag+" tray render/collision state "+Arrays.toString(hit)+" hinge "+hinge+" tip "+tip+" delta "+closest[0]);trays++;
            check(t.stand(p->true),seatTag+" stand unavailable");
            var stand=Protocol.readState(Protocol.state(t.sample(1,2,123,true)));
            double side=sample.side()-stand.side();
            for(double yaw:LOOK_AZIMUTH)for(double pitch:new double[]{-2.25,0,2.25}){
                double fwd=(sample.along()-stand.along())*Math.cos(Math.toRadians(pitch))
                        +(1.606-Seating.EYE)*Math.sin(Math.toRadians(pitch));
                double up=(1.606-Seating.EYE)*Math.cos(Math.toRadians(pitch))
                        -(sample.along()-stand.along())*Math.sin(Math.toRadians(pitch));
                double lookYaw=yaw-Math.toDegrees(Math.atan2(side,fwd));
                double lookPitch=-Math.toDegrees(Math.atan2(up,Math.hypot(side,fwd)));
                check(SeatTarget.pick(stand,yaw,pitch,lookYaw,lookPitch)==code,seatTag+" crosshair wrong");
                check(SeatTarget.pick(stand,yaw,pitch,lookYaw,-lookPitch)==0,seatTag+" aiming up selected seat");
                check(SeatTarget.pick(sample,yaw,pitch,lookYaw,lookPitch)==0,seatTag+" seated crosshair reselected");
                rays+=3;
            }
            chairs++;
        }
        double width=head?10.99/9:16.50/16;
        for(int row=1;row<Seating.rows(coach)-1;row++){
            double z=Seating.rowZ(coach,row)+(facing<0?Seating.swivelShift(coach):0);
            double gap=z+facing*(width/2-.024);
            double aisle=Gangway.lateral(coach,(gap)*shell);
            double along=Service.coachOffset(coach)+gap*shell;
            var step=t.passage().step(along,aisle,0,.01,reverse);
            check(Seating.label(coach,Seating.nearest(coach,step.along(),-.72*shell,reverse)).equals(
                    Seating.label(coach,row*5+4)),tag+" wrong suggested seat across row gap");
            check(Math.abs(t.passage().step(along,aisle,0,.95*shell,reverse).side()-aisle)>.85,
                    tag+" front footwell blocked");
            double centre=Service.coachOffset(coach)+z*shell;
            double mid=Gangway.lateral(coach,z*shell);
            check(Math.abs(t.passage().step(centre,mid,0,1.2*shell,reverse).side()-mid)<.37,
                    tag+" walked through cushion");
            footwells+=3;
        }
    }
    private static void auditRoute(Service t,RollingStock s,String tag,boolean exhaustive){
        for(int car=1;car<=8;car++)auditCar(t,s,car,tag+" car "+car+" variant "+t.line.variant(),exhaustive);
        paths++;
    }
    public static void main(String[] args){
        var all=new RollingStock();
        for(String type:List.of("A","B","C","D")){
            var shuttle=Line.shuttle(type,100,70,100,90);
            for(Line l:List.of(shuttle,shuttle.opposite()))for(boolean reverse:new boolean[]{false,true}){
                var t=new Service(l);
                t.restore(reverse,180,0,true);
                auditRoute(t,all,"legacy rev="+reverse,true);
            }
        }
        var slope=new Line("A",350,1,List.of(new Route.Point(30,72,-1500),
                new Route.Point(200,88,-150),new Route.Point(600,102,1350)));
        var grade=new Service(slope);
        grade.restore(true,180,0,true);
        auditRoute(grade,all,"sloped reverse",false);
        var l=Line.shuttle("A",100,70,100,0);
        var ring=new Circuit(l,904L,new byte[Circuit.STOPS]);
        for(int call:new int[]{Circuit.call(12,0),Circuit.call(12,1)}){
            var ringTrain=new Service(ring,0);
            ringTrain.sync(Circuit.at(Circuit.departure(call)+100),true,false);
            auditRoute(ringTrain,all,"loop flank "+Circuit.lane(call),true);
        }
        var t=new Service(l);
        t.restore(false,t.pilot().durationTicks(),1,true,true);
        t.coach(4);t.sit(13);check(t.toggleTable(),"terminal fixture");t.tickTable();
        t.tick(true);
        check(t.reverse()&&t.tableCode()==0&&t.seat()==13&&!t.walking(),"terminal reversed without keeping occupied seat/stowing table");
        System.out.printf("FRONT-FACING PASS: %d routes, %d occupied seats, %d rendered/collision backrests, %d crosshair checks, %d deployed trays, %d footwell checks%n",
                paths,chairs,levels,rays,trays,footwells);
    }
}
