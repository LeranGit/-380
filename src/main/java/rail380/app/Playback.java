package rail380.app;

import rail380.app.Service.Sample;
import rail380.app.Service.State;
import rail380.geometry.Route;
import rail380.sim.Pilot;

/** Local time model, driven by monotonic nanoseconds. Never blends independent car coordinates. */
public final class Playback {
    private int revision;
    private Route route,mate;
    public Route track(int lane){return lane==1?mate:route;}
    private Line line;
    private Pilot out,back;
    private Sample last;
    private final int[] tables=new int[2];
    public int tableCode(int lane){return tables[lane];}
    public int tableCoach(int lane){return tables[lane]>>>4;}
    public int tableStep(int lane){return tables[lane]&15;}
    private final double[][] passages={new double[Gangway.COUNT],new double[Gangway.COUNT]};
    public double[] passage(int lane){return passages[lane];}
    private double cursor, speed=20, correction;
    private long lastDraw,lastPacket,windowTime,windowTick;
    public static final double MAX_AHEAD=6;

    public void clear(){
        for(int i=0;i<2;i++)passages[i]=new double[Gangway.COUNT];
        tables[0]=tables[1]=0;
        route=mate=null;line=null;out=back=null;last=null;speed=20;correction=0;}
    public void accept(byte[] packet,long now){
        if(packet.length==0)return;
        if(packet[0]==Protocol.CLEAR){clear();return;}
        if(packet[0]==Protocol.MAP){
            var b=Protocol.open(packet,Protocol.MAP);
            int r=b.getInt();
            Line l=Protocol.readLine(b);
            if(line!=null&&revision==r&&line.equals(l))return;
            Route track=l.route();
            Pilot p=l.plan(track,false),q=l.plan(track,true);
            clear();line=l;route=track;mate=l.shuttle()?l.opposite().route():null;revision=r;out=p;back=q;
            return;
        }
        if(route==null)return;
        Sample next=Protocol.readState(packet);
        if(!line.shuttle()&&(next.second()||next.lane()!=0))return;
        if(next.revision()!=revision || (last!=null && next.sequence()<=last.sequence())
          || next.tick()>(next.reverse()?back:out).durationTicks())return;
        if(last!=null)advance(now);
        if(last==null || next.reverse()!=last.reverse() || next.second()!=last.second() || next.state()!=State.RUNNING
            || last.state()!=State.RUNNING || now-lastPacket>1_000_000_000L || Math.abs(next.tick()-cursor)>10){
            cursor=next.tick();correction=0;speed=20;
            windowTime=now;windowTick=next.tick();
        } else {
            // Use a long observation window so arrival jitter is not taken for a change in TPS.
            if(now-windowTime>=1_500_000_000L){
                double rate=1e9*(next.tick()-windowTick)/(now-windowTime);
                speed=.7*speed+.3*Math.clamp(rate,4,20);
                windowTime=now;windowTick=next.tick();
            }
            correction=Math.clamp((next.tick()-cursor)*1.35,-.35*speed,.35*speed);
        }
        for(int i=0;i<2;i++)passages[i]=Protocol.readPassage(packet,i);
        for(int i=0;i<2;i++)tables[i]=Protocol.readTable(packet,i);
        last=next;
        lastDraw=lastPacket=now;
    }
    private void advance(long now){
        if(last.state()==State.RUNNING){
            double dt=Math.max(0,(now-lastDraw)*1e-9);
            cursor=Math.min(last.tick()+MAX_AHEAD,cursor+(speed+correction)*dt);
        }
        lastDraw=now;
    }
    public long travelTicks(boolean reverse){var p=reverse?back:out;return p==null?0:p.durationTicks();}
    public double legTick(){return cursor;}
    public double kmh(){
        if(last==null || last.state()!=State.RUNNING)return 0;
        Pilot p=last.reverse()?back:out;
        return (p.positionAt(cursor+.5)-p.positionAt(cursor-.5))*72;
    }
    public double dwell(long now,boolean paused){
        if(last==null)return 0;
        int d=Stations.doors(last.dwell(),route.shuttle);
        if(paused || last.state()!=State.DWELLING) return d;
        double elapsed=Math.clamp((now-lastPacket)*2e-8,0,1);
        return Math.max(0,d-elapsed);
    }
    public Sample sample(){return last;}
    public Line line(){return line;}
    public Route route(){return route;}
    public double nose(long now, boolean paused){
        if(last==null)throw new IllegalStateException();
        if(paused)lastDraw=now;
        else advance(now);
        double offset=last.second()?(last.reverse()?-Line.SPACING:Line.SPACING):0;
        return offset+(last.reverse()?route.length()-Line.LENGTH-back.positionAt(cursor):Line.LENGTH+out.positionAt(cursor));
    }
}
