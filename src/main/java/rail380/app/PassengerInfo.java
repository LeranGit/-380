package rail380.app;

/** End-wall LED and public address share the clock of the current leg. */
public final class PassengerInfo {
    private PassengerInfo(){}
    public static final int NEXT=80, SMOKE=400, APPROACH=1200, LENGTH=170;
    public static int start(double tick,long duration){
        if(tick>=NEXT && tick<NEXT+LENGTH)return NEXT;
        if(tick>=SMOKE && tick<SMOKE+LENGTH)return SMOKE;
        long end=duration-APPROACH;
        if(end>SMOKE+LENGTH&&tick>=end&&tick<end+LENGTH)return (int)end;
        return -1;
    }
    public static int destination(boolean shuttle,boolean second,boolean reverse,int lane){
        return shuttle?Stations.stop(second,reverse,lane):reverse?1:2;
    }
    public static String key(int start,int station){
        if(start<0)return null;
        return start==SMOKE?"pa_smoke":switch(station){
            case 0->"pa_sc";case 1->"pa_tc";case 2->"pa_aq";
            default->throw new IllegalArgumentException("station");
        };
    }
    /** Each row is 30 pixels tall. The x offset is kept fractional for rendering. */
    public static double tile(double tick,long duration,int station,double kmh){
        int start=start(tick,duration);
        if(start<0){
            int k=(int)Math.clamp(Math.round(kmh),0,380);
            return (k/6)*1024+(k%6)*168+4;
        }
        double t=tick-start;
        boolean smoke=start==SMOKE;
        double u=t<70?t*224/70:224+(t-70)*(smoke?546:412)/100.;
        return (64+(smoke?3:station))*1024+u;
    }
    /** Suppress duplicate cues on repeated packets or a temporary chunk hold. */
    public static final class Speaker {
        private int revision,lane,played=-1;
        private boolean second,reverse;
        public void clear(){played=-1;}
        public String take(Service.Sample s,boolean shuttle,long duration){
            if(s==null||!s.onboard()){clear();return null;}
            if(s.revision()!=revision||s.second()!=second||s.reverse()!=reverse||s.lane()!=lane||s.dwell()>0){
                clear();revision=s.revision();lane=s.lane();second=s.second();reverse=s.reverse();
            }
            if(s.state()!=Service.State.RUNNING||s.dwell()>0)return null;
            int slot=start(s.tick(),duration);
            if(slot<0||s.tick()-slot>20||played==slot)return null;
            played=slot;
            return key(slot,destination(shuttle,second,reverse,lane));
        }
    }
}
