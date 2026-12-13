package rail380.server;

import net.minecraft.*;
import rail380.app.LiftMotion;
import rail380.app.LiftMotion.Frame;
import rail380.app.Stations;
import rail380.geometry.Route;
import rail380.wire.Link;

/** Two independent lobby lifts. The server owns the door sequence, motion
 * and boarding. Only the temporary mount enters the shaft. */
final class Lifts {
    private final Car[] cars={new Car(0),new Car(1),new Car(2),new Car(3),new Car(4),new Car(5)};
    private long clock;
    private static final class Carrier extends class_1531 {
        final class_3222 rider;
        double offset=-1.4;
        Carrier(class_3218 w,class_3222 p,double x,double y,double z){
            super(w,x,y-1.4,z);
            rider=p;
            method_5875(true);method_5684(true);method_5803(true);method_5648(true);
        }
        @Override public boolean method_5662(class_2487 nbt){return false;}
        @Override public boolean method_5786(class_2487 nbt){return false;}
        void position(double x,double y,double z){
            method_5814(x,y+offset,z);
            method_24201(rider);
            double correction=y-rider.method_23318();
            if(Math.abs(correction)>.001 && Math.abs(correction)<2){
                offset=Math.clamp(offset+correction,-2.5,0);
                method_5814(x,y+offset,z);
                method_24201(rider);
            }
            rider.field_6017=0;
        }
    }
    private record Site(Route.Pose p,double c,double s){
        Site(Route.Pose p){this(p,Math.cos(Math.toRadians(p.yaw())),Math.sin(Math.toRadians(p.yaw())));}
        double x(double u,double v){return p.x()+c*u-s*v;}
        double z(double u,double v){return p.z()+s*u+c*v;}
        double y(double h){return p.y()+h+.002;}
        double distance(class_3222 a,double u,double v){return Math.hypot(a.method_23317()-x(u,v),a.method_23321()-z(u,v));}
        boolean clear(class_3218 w,double u,double v,double y0,double y1){
            int x0=(int)Math.floor(x(u,v)-.31),x1=(int)Math.floor(x(u,v)+.31);
            int z0=(int)Math.floor(z(u,v)-.31),z1=(int)Math.floor(z(u,v)+.31);
            for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
                if(!w.method_37116(class_1923.method_8331(x>>4,z>>4)))return false;
                for(int y=(int)Math.floor(y(y0));y<=Math.floor(y(y1)+1.8);y++)
                    if(!w.method_8320(new class_2338(x,y,z)).method_26215())return false;
            }
            return true;
        }
    }
    private static final class Car {
        final int id;
        boolean high;
        int t;
        Carrier seat;
        Site site;
        Car(int i){id=i;}
        Frame snapshot(){return new Frame(id,high,t,seat==null?0:seat.method_5628(),seat==null?0:seat.offset);}
        void move(){
            Frame f=snapshot();
            double x=f.riderX(),z=f.z();
            seat.position(site.x(x,z),site.y(f.riderY()),site.z(x,z));
            if(t%10==0){
                String state=t<0?"呼梯中":t<12?"开门":t<26?"进入轿厢":t<38?"关门":
                    t<94?(high?"下行":"上行"):t<106?"开门":"到达";
                seat.rider.method_7353(class_2561.method_43470("无障碍电梯  ·  "+state+"  ·  "+(high?"二层候车厅":"上层候车廊")),true);
            }
        }
        void finish(class_3218 w,boolean complete){
            var rider=seat.rider;
            if(rider.method_5854()==seat)rider.method_5848();
            double y=(complete?!high:high)?LiftMotion.UPPER:LiftMotion.LOWER;
            double z=LiftMotion.side(id);
            if(rider.method_5805() && rider.method_51469()==w && rider.method_5854()==null
                    && !rider.method_7325() && w.method_18456().contains(rider)
                    && site.distance(rider,LiftMotion.CENTER,z)<6){
                rider.field_6017=0;
                rider.method_14251(w,site.x(LiftMotion.LOBBY,z),site.y(y),site.z(LiftMotion.LOBBY,z),
                        (float)site.p.yaw()-90,0);
                rider.method_7353(class_2561.method_43470(complete?(high?"已到二层候车厅":"已到上层候车廊"):"电梯已停止，返回候梯区"),true);
            }
            seat.method_31472();
            seat=null;site=null;
            if(complete)high=!high;
            t=0;
        }
    }
    boolean riding(class_3222 p){
        for(var car:cars)if(car.seat!=null&&car.seat.rider==p)return true;
        return false;
    }
    String ride(class_3222 p,class_3218 w,Route route){
        if(p.method_5854()!=null||riding(p))throw new IllegalArgumentException("请先结束当前乘坐");
        if(!Stations.valid(route))throw new IllegalArgumentException("当前线路没有桐城东站房");
        int st=Stations.nearest(route,p.method_23317(),p.method_23321());
        Site site=new Site(Stations.site(route,st));
        int i=site.distance(p,46,-5.5)<site.distance(p,46,5.5)?0:1;
        double z=LiftMotion.side(i);
        boolean high=p.method_23318()>site.y(4.86);
        double y=high?LiftMotion.UPPER:LiftMotion.LOWER;
        if(site.distance(p,46,z)>1.95||Math.abs(p.method_23318()-site.y(y))>.59)
            throw new IllegalArgumentException("请到候车厅或上层中轴两侧，站在无障碍电梯门前再输入 /h380 lift");
        Car car=cars[2*st+i];
        if(car.seat!=null)throw new IllegalArgumentException("本梯运行中，请稍候或使用中轴另一侧电梯");
        for(int k=0;k<=6;k++){
            double u=43+.5*k;
            if(k==0?!site.clear(w,u,z,1.11,8.61):(!site.clear(w,u,z,1.11,1.11)||!site.clear(w,u,z,8.61,8.61)))
                throw new IllegalArgumentException("电梯区域未加载或有方块阻挡");
        }
        if(!Link.send(p,car.snapshot().packet()))throw new IllegalArgumentException("乘梯需要同版本客户端模组");
        var seat=new Carrier(w,p,site.x(46,z),site.y(y),site.z(46,z));
        if(!w.method_8649(seat))throw new IllegalArgumentException("无法创建电梯座位");
        if(!p.method_5873(seat,true)){seat.method_31472();throw new IllegalArgumentException("无法进入电梯");}
        car.t=car.high==high?0:-LiftMotion.CALL;
        car.high=high;car.seat=seat;car.site=site;
        car.move();
        return (i==0?"右梯":"左梯")+" · "+(high?"下行至二层候车厅":"上行至上层候车廊")+"，请等电梯自动开门离梯";
    }
    void tick(class_3218 w,Route route){
        clock++;
        for(Car car:cars){
            if(!route.shuttle&&car.id>1)continue;
            boolean active=car.seat!=null;
            if(active){
                Carrier a=car.seat;
                var p=a.rider;
                if(!a.method_5805()||!p.method_5805()||p.method_51469()!=w||
                        p.method_5854()!=a||p.method_7325()||!w.method_18456().contains(p))car.finish(w,false);
                else if(++car.t>=LiftMotion.LAST)car.finish(w,true);
                else car.move();
            }
            if(!active && clock%40!=0)continue;
            var frame=car.snapshot();
            Platform.lift(frame);
            var msg=frame.packet();
            var center=Stations.site(route,car.id/2);
            for(var q:w.method_18456())
                if(Math.abs(q.method_23317()-center.x())<200 && Math.abs(q.method_23321()-center.z())<200)
                    Link.send(q,msg);
        }
        if(clock%40==0&&Stations.valid(route)){
            for(var p:w.method_18456()){
                Site site=new Site(Stations.site(route,Stations.nearest(route,p.method_23317(),p.method_23321())));
                if(p.method_5854()!=null || p.method_7325())continue;
                for(double z:new double[]{-5.5,5.5})if(site.distance(p,46,z)<1.95){
                    for(double y:new double[]{1.11,8.61})if(Math.abs(p.method_23318()-site.y(y))<.59)
                        p.method_7353(class_2561.method_43470("无障碍电梯  ·  /h380 lift  "+(y<2?"↑ 上层候车廊":"↓ 二层候车厅")),true);
                }
            }
        }
    }
    void reset(class_3218 w){
        for(Car car:cars){
            if(car.seat!=null)car.finish(w,false);
            car.high=false;car.t=0;
            Platform.lift(car.snapshot());
        }
        clock=0;
    }
}
