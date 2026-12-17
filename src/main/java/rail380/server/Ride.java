package rail380.server;

import net.minecraft.*;
import rail380.app.Dispenser;
import rail380.app.Service;
import rail380.app.SeatSteps;
import rail380.app.Seating;
import rail380.geometry.Route;

/** A trip is a server-side relationship, not a vehicle. Only a sitting
 * passenger, driver or a legacy client actually needs a vanilla chair. */
final class Ride {
    final class_3222 rider;
    final boolean highEnd;
    final Dispenser water;
    private final boolean publicFloor;
    private Seat chair;
    private int lease;
    private static int nextLease;
    private long updated=Long.MIN_VALUE;
    private int forward,side;
    private double x,y,z;
    private boolean stalled;
    private boolean externallyMoved;
    private static int newLease(){
        if(nextLease==Integer.MIN_VALUE)nextLease=0;
        return --nextLease;
    }
    Ride(Seat chair){this(chair,false);}
    Ride(Seat chair,boolean advanced){
        this.rider=chair.rider;highEnd=chair.highEnd;this.chair=chair;water=chair.water;
        publicFloor=advanced;save();
    }
    Ride(class_3222 player,boolean high){
        rider=player;highEnd=high;water=new Dispenser();lease=newLease();publicFloor=true;save();
    }
    private void save(){x=rider.method_23317();y=rider.method_23318();z=rider.method_23321();}
    boolean floor(){return chair==null;}
    boolean advanced(){return publicFloor;}
    boolean stalled(){return stalled;}
    int id(){return floor()?lease:chair.method_5628();}
    boolean nearOrigin(){return !externallyMoved&&Math.hypot(rider.method_23317()-x,rider.method_23321()-z)<6&&Math.abs(rider.method_23318()-y)<6;}
    void movedExternally(){if(floor())externallyMoved=true;}
    boolean valid(class_3218 world){
        if(!floor())return chair.valid(world);
        return !externallyMoved&&rider.method_5854()==null&&rider.method_51469()==world&&rider.method_5805()
            &&!rider.method_7325()&&Math.hypot(rider.method_23317()-x,rider.method_23321()-z)<1.35
            &&Math.abs(rider.method_23318()-y)<1.5;
    }
    void input(DeckLink.Keys k,long now){
        if(!floor()||k.lease()!=lease||!k.valid())return;
        // One state, never an action queue: at most one bounded walk per game tick.
        forward=k.forward();side=k.side();updated=now;
    }
    double forward(long now){return floor()?updated>=now-3?forward:0:rider.field_6250;}
    double side(long now){return floor()?updated>=now-3?side:0:rider.field_6212;}
    void fill(Service t,long tick){Seat.fill(rider,water,t,tick);}
    private int take,exit,pause,intent,coachOfIntent;
    private boolean standing;
    String request(Service t,int code){
        if(!publicFloor)throw new IllegalStateException();
        if(!floor())return "请先按空格从原座位起身，再到所选排入座";
        if(exit>0||stalled)return "请先回到过道再入座";
        String label=Seating.label(t.coach(),code);
        if(!SeatSteps.allowed(t.coach(),code,t.reverse(),t.along())){
            take=0;intent=code;coachOfIntent=t.coach();
            return destination(t);
        }
        take=code;intent=0;pause=0;
        return "正在入座 · "+t.coach()+" 车 "+label+" · 移动可取消";
    }
    String destination(Service t){
        if(intent==0)return null;
        if(t.coach()!=coachOfIntent||!floor()){intent=0;return null;}
        double d=SeatSteps.gap(t.coach(),intent,t.reverse())-t.along();
        String label=Seating.label(t.coach(),intent);
        return "已选 "+t.coach()+" 车 "+label+" · "+(SeatSteps.allowed(t.coach(),intent,t.reverse(),t.along())?
            "已到该排，右键座椅或 V 确认":((d>0)^t.reverse()?"往车头 ":"往车尾 ")+String.format(java.util.Locale.ROOT,"%.1f m",Math.abs(d)));
    }
    void rise(Service t){
        if(!floor()&&publicFloor){t.foldTable();standing=true;pause=0;}
    }
    boolean acting(){return standing||exit!=0||take!=0;}
    Service.Footpath path(class_3218 world){
        return (pos,foot)->world.method_37116(class_1923.method_8331(
            ((int)Math.floor(pos.x()))>>4,((int)Math.floor(pos.z()))>>4))
            &&(!publicFloor||DeckMotion.clear(rider,pos.x(),pos.y()+foot,pos.z()));
    }
    boolean act(class_3218 world,Service t,long now){
        if(!acting()||!publicFloor||stalled)return false;
        var player=rider;
        var loaded=path(world);
        if(standing){
            t.foldTable();
            if(t.tableStep()>0)return true;
            int from=t.seat();
            if(!t.rise(loaded)){
                standing=false;
                player.method_7353(class_2561.method_43470("脚下没有足够空间，稍后再起身"),true);
                return true;
            }
            stand(t);standing=false;exit=from;pause=0;
            return true;
        }
        if(take!=0&&(forward(now)!=0||side(now)!=0)){
            take=0;pause=0;return false;
        }
        if(exit!=0&&Math.abs(t.side()-SeatSteps.aisle(t.coach(),t.along()))<.001){
            exit=0;player.method_7353(class_2561.method_43470("已起身 · WASD 自由走动"),true);return false;
        }
        if(take!=0&&SeatSteps.inPlace(t.coach(),take,t.reverse(),t.along(),t.side())){
            String label=Seating.label(t.coach(),take);
            boolean done=sit(world,t,take);
            player.method_7353(class_2561.method_43470(done?"已就座 · "+t.coach()+" 车 "+label:"座椅正忙，请稍后再试"),false);
            take=0;pause=0;return true;
        }
        if(++pause>46){
            exit=take=pause=0;
            player.method_7353(class_2561.method_43470("该排暂时无法通过，已停在原处"),true);return false;
        }
        var next=SeatSteps.next(t.passage(),t.coach(),exit!=0?exit:take,t.reverse(),t.along(),t.side(),exit!=0);
        t.footstep(next,loaded);
        return true;
    }
    boolean sit(class_3218 world,Service t,int code){
        if(!floor()){t.sit(code);return true;}
        var next=new Seat(world,rider,highEnd,t.selectedPose(code));
        if(!world.method_8649(next))return false;
        // startRiding synchronously sends the vanilla position sync. It
        // belongs to the seat, not to a detached passenger on the deck.
        chair=next;
        if(!rider.method_5873(next,true)){chair=null;next.method_31472();return false;}
        t.sit(code);forward=side=0;updated=Long.MIN_VALUE;
        stalled=false;chair.moveTo(t);save();return true;
    }
    void stand(Service t){
        if(!publicFloor||floor())return;
        var p=t.seatPose(highEnd,t.seatS(highEnd));
        chair.releaseAt(p.x(),p.y()+Service.sole(t.side()),p.z());
        chair=null;lease=newLease();updated=Long.MIN_VALUE;save();
    }
    void moveTo(Service t){
        if(!floor()){chair.moveTo(t);save();return;}
        var p=t.seatPose(highEnd,t.seatS(highEnd));
        stalled=!DeckMotion.move(rider,p.x(),p.y()+Service.sole(t.side()),p.z());
        save();
    }
    boolean releaseAt(double x,double y,double z){
        if(!floor()){chair.releaseAt(x,y,z);return true;}
        return DeckMotion.clear(rider,x,y,z)&&DeckMotion.move(rider,x,y,z);
    }
    void discard(){if(chair!=null)chair.method_31472();}
    void close(class_3218 world,boolean stopped,Service t,int lane){
        if(!floor()){chair.close(world,stopped,t,lane);return;}
        if(!nearOrigin()||!rider.method_5805()||rider.method_51469()!=world||rider.method_5854()!=null
               ||rider.method_7325()||!rider.method_5682().method_3760().method_14571().contains(rider))return;
        // Explicit /leave and server shutdown only. Public doors use stepOff.
        if(stopped&&t.dwell()>0)Platform.visit(rider,world,t.motion()!=null?t.motion().station():
            t.route.shuttle?t.station(lane):t.reverse()?0:1,t.motion()!=null?t.motion().lane():lane,8-t.coach());
    }
}

