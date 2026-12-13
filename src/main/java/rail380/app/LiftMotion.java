package rail380.app;

import java.nio.ByteBuffer;

/** Local coordinates in the same station frame as art/lift07.py. Each
 * terminal lift has its own clock. Negative ticks mean an empty approach. */
public final class LiftMotion {
    private LiftMotion(){}
    public static final double LOWER=1.11, UPPER=8.61, CENTER=43, LOBBY=46;
    public static final int CALL=56, LAST=132;
    public static final byte TAG=0x45;
    private static final double STROKE=UPPER-LOWER;
    public static double side(int car){return (car&1)==0?-5.5:5.5;}
    private static double ramp(double t) {
        t=Math.clamp(t,0,1);
        return t*t*(3-2*t);
    }
    public record Frame(int car,boolean fromUpper,int tick,int mount,double offset) {
        public double z(){return side(car);}
        public double height(){
            double t=tick<0?ramp(-tick/(double)CALL):ramp((tick-38)/56.);
            return fromUpper?UPPER-t*STROKE:LOWER+t*STROKE;
        }
        public double riderY(){return tick<0?(fromUpper?UPPER:LOWER):height();}
        public double riderX(){return LOBBY+(CENTER-LOBBY)*(ramp((tick-12)/14.)-ramp((tick-106)/14.));}
        public double door(boolean upper){
            int t=upper==fromUpper?tick:tick-94;
            return ramp(t/12.)-ramp((t-26)/12.);
        }
        public boolean ascending(){return (tick<0)==fromUpper;}
        public boolean moving(){return tick<0 || tick>38 && tick<94;}
        public byte[] packet(){
            return ByteBuffer.allocate(10).put(TAG).put((byte)((car&1)|((car>>1)<<2)|(fromUpper?2:0)))
                    .putShort((short)tick).putInt(mount).putShort((short)Math.round(offset*1000)).array();
        }
    }
    // These are render-thread snapshots only, separate from the server's
    // trip state even in single-player. No payload can move another mount.
    private static final Frame[] view=new Frame[6];
    static {clear();}
    public static void clear(){for(int i=0;i<6;i++)view[i]=new Frame(i,false,0,0,0);}
    public static Frame view(int car){return view[car];}
    public static boolean receive(byte[] payload){
        if(payload.length==0 || payload[0]!=TAG)return false;
        if(payload.length!=10)return true;
        var b=ByteBuffer.wrap(payload);
        b.get();int flags=b.get(),t=b.getShort(),mount=b.getInt(),offset=b.getShort();
        if(flags<0||flags>11||t< -CALL||t>LAST||mount<0||Math.abs(offset)>3000)return true;
        int i=(flags&1)+2*(flags>>2);
        view[i]=new Frame(i,(flags&2)!=0,t,mount,offset*.001);
        return true;
    }
}
