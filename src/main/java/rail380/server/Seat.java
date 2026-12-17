package rail380.server;

import net.minecraft.*;
import rail380.app.Service;
import rail380.app.Seating;
import rail380.app.Dispenser;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;

/** One temporary vanilla mount. Its own saved NBT is disabled to avoid orphaned seats. */
final class Seat extends class_1531 {
    final class_3222 rider;
    final boolean highEnd;
    private final Point origin;
    private double lift=-.1;
    private class_243 foot;
    // Vanilla asks the vehicle where to put its passenger on dismount.
    // Return the precise floor under their feet, not a search for a random
    // adjacent vanilla full block under our non-block station platform.
    @Override public class_243 method_24829(class_1309 who){
        return who==rider&&foot!=null?foot:super.method_24829(who);
    }
    void releaseAt(double x,double y,double z){
        foot=new class_243(x,y,z);
        try{rider.method_5848();}finally{foot=null;}
        method_31472();rider.field_6017=0;
    }
    private int sitting=-1;
    final Dispenser water=new Dispenser();
    static void exchange(Dispenser water,class_1661 bag,double walk,long tick){
        var hand=bag.method_7391();
        int bottles=hand.method_31574(class_1802.field_8469)?hand.method_7947():0;
        water.fill(tick,walk,bottles,bag.field_7545,bag.method_7376(),(slot,drink)->{
            var potion=class_1844.method_57400(class_1802.field_8574,switch(drink){
                case SWIFTNESS -> class_1847.field_9005;
                case NIGHT_VISION -> class_1847.field_8968;
                case WATER_BREATHING -> class_1847.field_8994;
                case HEALING -> class_1847.field_8963;
                case LEAPING -> class_1847.field_8979;
                case FIRE_RESISTANCE -> class_1847.field_8987;
            });
            bag.method_5447(slot,potion);
            if(bottles>1)hand.method_7934(1);
        });
        bag.method_5431();
    }
    void fill(Service train,long tick){fill(rider,water,train,tick);}
    static void fill(class_3222 rider,Dispenser water,Service train,long tick){
        exchange(water,rider.method_31548(),train.walking()?train.along():-1,tick);
        rider.field_7512.method_7623();
        rider.method_17356(class_3417.field_14779,class_3419.field_15248,.5f,1f);
        rider.method_7353(class_2561.method_43470(water.hint(tick,train.along())),true);
    }
    Seat(class_3218 world, class_3222 rider, boolean highEnd, Route.Pose p){
        super(world,p.x(),p.y()-.1,p.z());
        this.rider=rider;this.highEnd=highEnd;
        origin=new Point(rider.method_23317(),rider.method_23318(),rider.method_23321());
        method_5875(true); // no gravity
        method_5684(true); // invulnerable
        method_5803(true); // silent
        method_5648(true); // invisible
    }
    @Override public boolean method_5662(class_2487 nbt){return false;}
    @Override public boolean method_5786(class_2487 nbt){return false;}

    void moveTo(Service train){
        Route.Pose p=train.seatPose(highEnd,train.seatS(highEnd));
        int next=train.coach()>0&&!train.walking()?train.coach()*100+Seating.number(train.coach(),train.seat()):-1;
        if(next>=0&&sitting!=next){
            // The initial look is authoritative even before the client gets
            // its first sample; never replace the rider's input after that.
            float yaw=(float)p.yaw(),pitch=(float)p.pitch();
            rider.method_36456(yaw);
            rider.method_36457(pitch);
            rider.method_5847(yaw);
            rider.field_5982=yaw;
            rider.field_6004=pitch;
        }
        sitting=next;
        method_5814(p.x(),p.y()+lift,p.z());
        method_24201(rider);
        double correction=p.y()+Service.eyeAt(train.side())-rider.method_23320();
        if(Math.abs(correction)>.001 && Math.abs(correction)<2){
            lift+=correction;
            method_5814(p.x(),p.y()+lift,p.z());
            method_24201(rider);
        }
    }
    boolean valid(class_3218 w){
        return method_5805() && rider.method_5805() && rider.method_51469()==w
                && rider.method_5854()==this && !rider.method_7325();
    }
    // Only look in already loaded chunks. No blocks are placed under the rider.
    private Point landing(class_3218 w){
        int y0=(int)Math.floor(method_23318());
        for(int dx:new int[]{3,-3,4,-4,0,2,-2})for(int dz:new int[]{0,3,-3,4,-4}){
            int x=(int)Math.floor(method_23317())+dx,z=(int)Math.floor(method_23321())+dz;
            if(!w.method_37116(class_1923.method_8331(x>>4,z>>4)))continue;
            for(int y=y0+3;y>=Math.max(-63,y0-40);y--){
                var ground=new class_2338(x,y-1,z);
                if(w.method_8320(ground).method_26216(w,ground)
                    && w.method_8320(new class_2338(x,y,z)).method_26215()
                    && w.method_8320(new class_2338(x,y+1,z)).method_26215())
                    return new Point(x+.5,y,z+.5);
            }
        }
        return origin;
    }
    void close(class_3218 w,boolean stopped,Service train,int lane){
        if(rider.method_5854()==this)rider.method_5848();
        if(rider.method_5805() && rider.method_51469()==w && !rider.method_7325()
              && rider.method_5854()==null && rider.method_5682().method_3760().method_14571().contains(rider)){
            if(stopped && train.dwell()>0 && Platform.visit(rider,w,train.motion()!=null?train.motion().station():train.route.shuttle?train.station(lane):train.reverse()?0:1,train.motion()!=null?train.motion().lane():lane,
                    train.coach()==0?(highEnd?7:0):8-train.coach())){method_31472();return;}
            if(rider.method_7337()){method_31472();return;}
            Point dst=stopped?landing(w):origin;
            rider.field_6017=0;
            rider.method_14251(w,dst.x(),dst.y(),dst.z(),rider.method_36454(),rider.method_36455());
        }
        method_31472();
    }
}
