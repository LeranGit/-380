package rail380.app;

import java.util.Arrays;
import static rail380.app.Circuit.*;

/** Shared server frame for renderer, HUD, doors, tickets and audio. */
public final class FleetView {
    public final Circuit route;
    public final int focus,visible,blocked;
    private final boolean moving;
    private final Motion[] motions=new Motion[TRAINS];
    private final int[] calling=new int[CALLS];
    private final int[] phase=new int[TRAINS],tables=new int[TRAINS];
    private final double[][] beams=new double[TRAINS][Gangway.COUNT];
    public final Service.Sample sample;
    static final int HEADER=11+TRAINS*(6+Gangway.COUNT);
    FleetView(Circuit route,byte[] packet){
        this.route=route;
        if(packet.length<HEADER+25)throw new IllegalArgumentException("ring update size");
        var b=Protocol.open(packet,Fleet.UPDATE);
        focus=b.get();visible=b.getInt();blocked=b.getInt();moving=b.get()!=0;
        if(focus<0||focus>=TRAINS)throw new IllegalArgumentException("ring focus");
        Arrays.fill(calling,-1);
        for(int i=0;i<TRAINS;i++){
            int tick=b.getInt();
            if(tick!=Circuit.phase(tick))throw new IllegalArgumentException("ring phase");
            Motion m=motions[i]=at(tick);
            if(active(i)&&m.waiting()>0)calling[call(m.station(),m.lane())]=i;
            phase[i]=tick;tables[i]=b.getShort()&65535;
            int car=(tables[i]>>>4)&15;
            if(tables[i]!=0&&(car==0||!Seating.valid(car,tables[i]>>>8)||(tables[i]&15)>Service.TABLE_STROKE))
                throw new IllegalArgumentException("ring table");
            for(int j=0;j<Gangway.COUNT;j++){
                int stroke=b.get();
                if(stroke<0||stroke>Gangway.FULL)throw new IllegalArgumentException("ring beam");
                beams[i][j]=Gangway.opening(stroke);
            }
        }
        sample=Protocol.readState(Arrays.copyOfRange(packet,HEADER,packet.length));
        var m=motion(focus);
        if(!sample.reverse()||sample.lane()!=0||sample.tick()!=m.tick()||sample.dwell()!=m.door())
            throw new IllegalArgumentException("ring focus state");
    }
    public int clock(int i){return phase[i];}
    public Motion motion(int i){return motions[i];}
    public int table(int i){return tables[i];}
    public double[] passage(int i){return beams[i];}
    public boolean active(int i){return (visible&(1<<i))!=0;}
    public boolean running(int i){return moving&&(blocked&(1<<i))==0;}
    public int calling(int station,int lane){
        return calling[call(station,lane)];
    }
    public int next(int station,int lane){
        int t=departure(call(station,lane)),best=-1,min=PERIOD;
        for(int i=0;i<TRAINS;i++){
            int n=Circuit.phase(t-phase[i]);
            if(n<min){min=n;best=i;}
        }
        return best;
    }
    public int eta(int station,int lane){
        int t=departure(call(station,lane)),min=PERIOD;
        for(int x:phase)min=Math.min(min,Circuit.phase(t-x));
        return min;
    }
    public double nose(int i,double offset){
        Motion m=motion(i);
        return Circuit.nose(m.from(),m.tick()+(running(i)&&m.waiting()==0?offset:0));
    }
}
