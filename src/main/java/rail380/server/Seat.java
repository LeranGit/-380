package rail380.server;

import net.minecraft.*;
import rail380.app.Service;
import rail380.geometry.Route;
import rail380.geometry.Route.Point;

/** One temporary vanilla mount. Its own saved NBT is disabled to avoid orphaned seats. */
final class Seat extends class_1531 {
    final class_3222 rider;
    final boolean highEnd;
    private final Point origin;
    private double lift=-.1;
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
        method_5814(p.x(),p.y()+lift,p.z());
        method_24201(rider);
        double correction=p.y()+2.55-rider.method_23320();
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
    void close(class_3218 w,boolean stopped,Service train){
        if(rider.method_5854()==this)rider.method_5848();
        if(rider.method_5805() && rider.method_51469()==w && !rider.method_7325()
              && rider.method_5854()==null && rider.method_5682().method_3760().method_14571().contains(rider)){
            if(stopped && train.dwell()>0 && Platform.visit(rider,w,!train.reverse(),
                    train.coach()==0?(highEnd?7:0):8-train.coach())){method_31472();return;}
            if(rider.method_7337()){method_31472();return;}
            Point dst=stopped?landing(w):origin;
            rider.field_6017=0;
            rider.method_14251(w,dst.x(),dst.y(),dst.z(),rider.method_36454(),rider.method_36455());
        }
        method_31472();
    }
}
