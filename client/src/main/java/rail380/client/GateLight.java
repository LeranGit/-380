package rail380.client;

import static rail380.app.Passenger.*;

/** Render-thread state, also usable by the offline geometry renderer. */
final class GateLight {
    static long until;
    static int lamp;
    static int light(){
        long now=System.nanoTime();
        if(now>until)return 0x148fca;
        if(lamp==ALARM)return ((until-now)/120000000L)%2==0?0xff2525:0x831818;
        return lamp==PASS?0x19ec8c:0xfbbc3b;
    }
}
