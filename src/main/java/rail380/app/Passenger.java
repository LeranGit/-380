package rail380.app;

import rail380.geometry.Route;
import java.nio.ByteBuffer;

/** Shared station coordinates and the compact, server-to-client passenger UI. */
public final class Passenger {
    private Passenger(){}
    public static final byte PANEL=0x46, FLASH=0x47, CIRCUIT_PANEL=0x48;
    public static final byte IDLE=0,ALARM=1,PASS=2,ISSUED=3,CLOSING=4,NO_TICKET=5;
    public static final double FRONT=70.58, HOLD=71.62;
    public static final int INTERVAL=8;
    public static final String[] sounds={"","gate_alarm","gate_pass","issued","closing",""};
    public record Place(double x,double y,double z) {
        public boolean kiosk(){
            return Math.abs(y-1.11)<1.15 && ((x>73.2 && x<76.6 && Math.abs(Math.abs(z)-3.3)<1.58)
                ||(x>50.48 && x<53.8 && z>55.15 && z<61.1) || (x>44 && x<47.4 && z>56 && z<72));
        }
        public boolean lift(){
            return (Math.abs(y-1.11)<.59||Math.abs(y-8.61)<.59) && Math.hypot(x-46,Math.abs(z)-5.5)<=1.95;
        }
        public int lane(){
            if(Math.abs(z)>102.5||Math.abs(y-1.11)>=1.5)return -1;
            return x>=1.4&&x<=8.2?0:x>=-26.5&&x<=-16.4?1:-1;
        }
        public boolean platform(){return lane()==0;}
        public boolean portal(){return Math.abs(z)<8.5 && y>=.98 && y<3.3 && x>=67 && x<=72.6;}
        public boolean secureSide(){
            return y>=.8 && y<15.6 && (x>=-26.5 && x<FRONT && Math.abs(z)<(x>18?79.4:102.1)
                || x>=FRONT && x<82.8 && Math.abs(z)<79.4 && y>=7.9);
        }
    }
    public static Place local(Route.Pose pose,double x,double y,double z){
        double a=Math.toRadians(pose.yaw()),c=Math.cos(a),s=Math.sin(a);
        double u=x-pose.x(),v=z-pose.z();
        return new Place(c*u+s*v,y-pose.y(),-s*u+c*v);
    }
    public static byte decision(boolean paid,boolean blocked){
        return blocked?ALARM:paid?PASS:NO_TICKET;
    }
    public static byte[] panel(int balance,int state,boolean fromB,String variant,boolean refresh) {
        return ByteBuffer.allocate(9).put(PANEL).putInt(balance).put((byte)state)
            .put((byte)(fromB?1:0)).put((byte)variant.charAt(0)).put((byte)(refresh?1:0)).array();
    }
}
