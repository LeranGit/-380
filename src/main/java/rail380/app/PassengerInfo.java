package rail380.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** Rendering and PA resolve the same destination and the same service clock.
 * No HTTP, TTS engines, language models or system voices run on a player's PC. */
public final class PassengerInfo {
    private PassengerInfo(){}
    public static final int NEXT=80, SMOKE=400, APPROACH=480, LENGTH=170;
    public static final int HERE=-2, SPEED=-1, STOPS=403;
    private static final String NO_SMOKING="本次列车全列禁烟";
    private static final String NO_SMOKING_EN="Smoking is prohibited throughout the train";
    public record Stop(int index,String zh,String en){}
    public record Cue(int start,Stop stop,String key,String zh,String en){}
    private static final class Legend {
        static final List<Stop> ALL=read();
        private static List<Stop> read(){
            try(var in=PassengerInfo.class.getResourceAsStream("/assets/harmony380/pa.tsv")){
                if(in==null)throw new IOException("missing PA index");
                String[] rows=new String(in.readAllBytes(),StandardCharsets.UTF_8).strip().split("\\R");
                if(rows.length!=STOPS)throw new IOException("bad PA index");
                var table=new Stop[STOPS];
                for(int i=0;i<rows.length;i++){
                    String[] parts=rows[i].split("\\t",-1);
                    if(parts.length!=2||parts[0].isBlank()||parts[1].isBlank())
                        throw new IOException("invalid PA row: "+i);
                    table[i]=new Stop(i,parts[0],parts[1]);
                }
                return List.of(table);
            }catch(IOException e){throw new UncheckedIOException(e);}
        }
    }
    public static Stop station(int id){return Legend.ALL.get(id);}
    public static Stop station(Circuit route,int st){return station(route.nameIndex(st));}
    public static int start(double tick,long duration){
        // Classic short, custom legs cannot overlap narration with a new stop.
        if(tick>=NEXT&&tick<NEXT+LENGTH&&duration>=NEXT+LENGTH)return NEXT;
        if(tick>=SMOKE&&tick<SMOKE+LENGTH&&duration>=SMOKE+LENGTH)return SMOKE;
        long end=duration-APPROACH;
        if(end>SMOKE+LENGTH&&tick>=end&&tick<end+LENGTH)return (int)end;
        return SPEED;
    }
    public static int destination(boolean shuttle,boolean second,boolean reverse,int lane){
        return shuttle?Stations.stop(second,reverse,lane):reverse?1:2;
    }
    public static String zh(int start,Stop s){
        return switch(start){
            case HERE->"本站 "+s.zh;
            case NEXT->"下一站 "+s.zh;
            case SMOKE->NO_SMOKING;
            case SPEED->"";
            default->"即将到达 "+s.zh;
        };
    }
    public static String en(int start,Stop s){
        return switch(start){
            case HERE->"Now at "+s.en;
            case NEXT->"Next station "+s.en;
            case SMOKE->NO_SMOKING_EN;
            case SPEED->"";
            default->"Arriving at "+s.en;
        };
    }
    public static String key(int start,int station){
        if(start<0)return null;
        if(station<0||station>=STOPS)throw new IllegalArgumentException("station");
        return start==SMOKE?"pa.safety":String.format(Locale.ROOT,start==NEXT?"pa.next_%03d":"pa.near_%03d",station);
    }
    /** Read only the speed rows of the legacy 1024x2048 atlas. */
    public static int speedTile(double kmh){
        int k=(int)Math.clamp(Math.round(kmh),0,380);
        return (k/6)*1024+(k%6)*168+4;
    }

    /** Ignore duplicate updates and holds, including the two same-name turns.
     * A switch of seat or carriage is not a new leg. */
    public static final class Speaker {
        private int revision,lane,focus,from,played=-1;
        private boolean second,reverse;
        public void clear(){played=-1;}
        public Cue take(Service.Sample s,boolean shuttle,long duration,FleetView fleet){
            if(s==null||!s.onboard()){clear();return null;}
            int unit=fleet==null?-1:fleet.focus;
            int leg=fleet==null?-1:fleet.motion(unit).from();
            if(s.revision()!=revision||s.second()!=second||s.reverse()!=reverse||s.lane()!=lane
                ||unit!=focus||leg!=from||s.dwell()>0){
                clear();revision=s.revision();lane=s.lane();second=s.second();reverse=s.reverse();
                focus=unit;from=leg;
            }
            if(s.state()!=Service.State.RUNNING||s.dwell()>0)return null;
            int slot=start(s.tick(),duration);
            if(slot<0||s.tick()-slot>20||played>=slot)return null;
            Stop stop=fleet==null?station(destination(shuttle,second,reverse,lane)):
                station(fleet.route,fleet.motion(unit).station());
            played=slot;
            return new Cue(slot,stop,key(slot,stop.index),zh(slot,stop),en(slot,stop));
        }
    }
}