package rail380.app;

import java.nio.ByteBuffer;
import rail380.geometry.Route.Pose;

/** One snapshot for the actual shell, leave panels and cabin floor. Local
 * X/Y/Z use the same datum as Terminal. No passenger coordinates on the wire. */
public final class LiftMotion {
    private LiftMotion(){}
    public static final int BOTTOM=1110, TOP=8610, OPEN_STEPS=12, TRAVEL=58;
    public static final int HALL_CARS=6, CAR_COUNT=12, EGRESS=-4390;
    public static final double EXIT_CENTER_Z=-26.10;
    public static boolean platform(int id){return id>=HALL_CARS;}
    public static int station(int id){return (id%HALL_CARS)/2;}
    public static int car(int station,int bay){return 2*station+(bay&1)+(bay<2?0:HALL_CARS);}
    public static boolean atRoute(rail380.geometry.Route axis,int id){return axis.shuttle||station(id)==0;}
    public static int bottom(int car){return platform(car)?EGRESS:BOTTOM;}
    public static int top(int car){return platform(car)?BOTTOM:TOP;}
    public static int ticks(int car){return platform(car)?51:TRAVEL;}
    public static int levelNumber(int id,int floor){return floor+(platform(id)?1:2);}
    public static double storey(int car,int floor){return .001*(floor==0?bottom(car):top(car));}
    public static double platformX(int id){return (id&1)==0?12.5:-21;}
    /** Transform the proved canonical cabin (front +X) into a platform
     * shaft (front towards the underpass, station-local +Z). */
    public static Pose room(Pose station,int car){
        if(!platform(car))return station;
        double a=Math.toRadians(station.yaw()),c=Math.rint(Math.cos(a)),s=Math.rint(Math.sin(a));
        double x=platformX(car),z=EXIT_CENTER_Z-CENTER;
        return new Pose(station.x()+c*x-s*z,station.y(),station.z()+s*x+c*z,station.yaw()+90,0,0);
    }
    public static final double LOWER=BOTTOM*.001, UPPER=TOP*.001, FINISH=.017;
    public static final double CENTER=43, LOBBY=46, REACH=3.15,
            LANDING_BUTTON_X=44.892, LANDING_BUTTON_Z=-1.305, LANDING_BUTTON_Y=1.120,
            CABIN_BUTTON_X=41.711, CABIN_BUTTON_Z=.65, BUTTON_2_Y=1.184, BUTTON_3_Y=1.588;
    public static final int IDLE=0, OPENING=1, OPEN=2, CLOSING=3, UP=4, DOWN=5, STOP_UP=6, STOP_DOWN=7;
    public static final byte TAG=0x45;
    public static double side(int car){return platform(car)?0:(car&1)==0?-5.5:5.5;}
    public static double storey(int floor){return floor==0?LOWER:UPPER;}
    public static boolean inCabin(double x,double deltaZ){return x>=41.879&&x<=44.181&&Math.abs(deltaZ)<=1.179;}
    static double smooth(double t){return t*t*(3-2*t);}
    public static int heightAt(int from,int travelTick){return heightAt(0,from,travelTick);}
    public static int heightAt(int car,int from,int travelTick){
        int n=ticks(car),bottom=bottom(car),top=top(car);
        double f=smooth(Math.clamp(travelTick,0,n)/(double)n);
        return bottom+(int)Math.round((top-bottom)*(from==0?f:1-f));
    }
    public record Frame(int car,int mm,int stroke,int state,boolean rider) {
        public double z(){return side(car);}
        public double height(){return mm*.001;}
        public double floorTop(){return height()+FINISH;}
        public int landing(){return mm==bottom(car)?0:mm==top(car)?1:-1;}
        public double door(boolean upper){return landing()==(upper?1:0)?smooth(stroke/(double)OPEN_STEPS):0;}
        public boolean moving(){return state==UP||state==DOWN||state==STOP_UP||state==STOP_DOWN;}
        public boolean ascending(){return state==UP||state==STOP_UP;}
        public boolean blocked(){return state==STOP_UP||state==STOP_DOWN;}
        public boolean busy(){return state!=IDLE;}
        public Frame forRider(boolean on){return new Frame(car,mm,stroke,state,on);}
        public byte[] packet(){
            return ByteBuffer.allocate(7).put(TAG).put((byte)car).putShort((short)mm)
                    .put((byte)stroke).put((byte)state).put((byte)(rider?1:0)).array();
        }
    }
    public static Frame idle(int id){return new Frame(id,bottom(id),0,IDLE,false);}
    private static final Frame[] view=new Frame[CAR_COUNT];
    static{clear();}
    public static void clear(){for(int i=0;i<CAR_COUNT;i++)view[i]=idle(i);}
    public static Frame view(int car){return view[car];}
    public static boolean receive(byte[] payload){
        if(payload.length==0||payload[0]!=TAG)return false;
        if(payload.length!=7)return true;
        var b=ByteBuffer.wrap(payload);
        b.get();int id=b.get(),mm=b.getShort(),open=b.get(),state=b.get(),on=b.get();
        if(id<0||id>=CAR_COUNT)return true;
        int low=bottom(id),hi=top(id);
        if(mm<low||mm>hi||open<0||open>OPEN_STEPS||state<IDLE||state>STOP_DOWN||on<0||on>1
                || open!=0&&(mm!=low&&mm!=hi||state==IDLE||state>=UP)
                || mm>low&&mm<hi&&state<UP)return true;
        view[id]=new Frame(id,mm,open,state,on==1);
        return true;
    }

    public record Button(int car,int floor,boolean inside,double distance){}
    public static Button button(rail380.app.Passenger.Place body,double eye,Frame f,double dx,double dy,double dz){
        double z=f.z();
        if(inCabin(body.x(),body.z()-z)&&Math.abs(body.y()-f.floorTop())<.40&&!f.moving()){
            double a=ray(body,eye,dx,dy,dz,CABIN_BUTTON_X,f.height()+BUTTON_2_Y,z+CABIN_BUTTON_Z,.132,.142);
            double b=ray(body,eye,dx,dy,dz,CABIN_BUTTON_X,f.height()+BUTTON_3_Y,z+CABIN_BUTTON_Z,.132,.142);
            if(Double.isFinite(a)||Double.isFinite(b))return a<b?new Button(f.car(),0,true,a):new Button(f.car(),1,true,b);
        }
        if(body.x()<45.00||body.x()>48.15||Math.abs(body.z()-z)>2.78)return null;
        for(int k=0;k<2;k++){
            if(Math.abs(body.y()-storey(f.car(),k))>.46)continue;
            double d=ray(body,eye,dx,dy,dz,LANDING_BUTTON_X,storey(f.car(),k)+LANDING_BUTTON_Y,z+LANDING_BUTTON_Z,.135,.135);
            if(Double.isFinite(d))return new Button(f.car(),k,false,d);
        }
        return null;
    }
    private static double ray(Passenger.Place p,double ey,double dx,double dy,double dz,double x,double y,double z,double yy,double zz){
        double t=(x-p.x())/dx;
        if(dx>=-.025||t<=0||t>REACH||!Double.isFinite(t))return Double.POSITIVE_INFINITY;
        return Math.abs(ey+t*dy-y)<=yy&&Math.abs(p.z()+t*dz-z)<=zz?t:Double.POSITIVE_INFINITY;
    }
}
