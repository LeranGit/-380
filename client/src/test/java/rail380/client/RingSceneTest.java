package rail380.client;

import rail380.app.*;
import rail380.client.RailRenderer.Frame;
import static rail380.app.Circuit.*;

/** Exercise the production geometry and event windows without OpenGL or a save. */
public final class RingSceneTest implements RailScene.Output {
    private final RailScene straight=new RailScene(),parallel=new RailScene(1),loop=new RailScene();
    private final Labels labels=new Labels();
    private final Playback player=new Playback();
    private final Circuit c;
    private final Fleet f;
    private final int ALL=(1<<TRAINS)-1;
    private int time,layer,trains,vertices,frames,mask;
    private long total;
    private double cx,cy,cz;
    public boolean visible(double x,double y,double z,double r,double below){return true;}
    private static void need(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private void begin(int type){need(layer==0&&vertices%4==0,"unfinished material");layer=type;}
    public void beginTrack(){begin(1);}
    public void beginStation(){begin(6);}
    public void beginSeats(){begin(2);}
    public void beginInfo(){begin(3);trains++;}
    public void beginCabin(){begin(4);trains++;}
    public void beginPosters(){begin(5);}
    public void endTrack(){need(layer!=0&&vertices%4==0,"incomplete quad");layer=0;}
    public void tex(float x,float y,float z,int c,float u,float v){
        need(layer!=0&&Float.isFinite(u)&&Float.isFinite(v),"invalid texture mapping");
        count(x,y,z);
    }
    public void vertex(float x,float y,float z,int c){
        // Flat-color gate fins must not write into StationLight's UV+normal stream.
        // This used to be a client crash ~75 m before a local station.
        need(layer!=6 || (c>>>24)!=255,"missing UV0/UV1/UV2/Normal on station geometry");
        count(x,y,z);
    }
    private void count(float x,float y,float z){
        need(Float.isFinite(x)&&Float.isFinite(y)&&Float.isFinite(z),"invalid coordinate");
        vertices++;
    }
    private void words(String s){
        for(char ch:s.toCharArray())if(ch!=' ')need(labels.signs.containsKey("glyph"+ch),"missing glyph "+ch);
    }
    private RingSceneTest(){
        byte[] ground=new byte[STOPS];for(int i=0;i<STOPS;i++)ground[i]=(byte)(i%4);
        c=new Circuit(Line.shuttle("C",.5,80,.5,0),427821L,ground);
        f=new Fleet(c);player.accept(Fleet.map(c,4),0);
        words("两分钟一班 逆时针环线 C1234567890 站台 分秒 暂停");
        for(int j=0;j<4;j++)for(int k=0;k<5;k++){
            java.util.Arrays.fill(ground,(byte)j);
            var names=new Circuit(c.line,k*1024L,ground);
            for(int s=0;s<STOPS;s++)words(names.name(s));
        }
        for(int s=0;s<STOPS;s++)if(!Circuit.main(s))
            for(var b:c.layout(s).signs())if(b.text()!=null)words(b.text());
    }
    public FleetView fleet(){return player.fleet();}
    private void draw(int tick,boolean show,boolean onboard){
        int dt=phase(tick-f.clock(0));
        int focus=dt/PER_PLATFORM;
        for(int i=dt%PER_PLATFORM;i>0;i--)f.tick(0);
        player.accept(f.packet(4,++time,focus,0,false,show?ALL:0),time*50000000L);
        var v=fleet();var m=v.motion(focus);var r=v.route;
        need(m.phase()==phase(tick),"clock alias");
        need(player.line().variant().equals(c.variant(focus)),"stale sound variant");
        var p=r.path.at(m.nose()+102);
        cx=p.x()+.13;cy=p.y()+2.65;cz=p.z()+.1;
        var current=new Frame(r.path,m.nose(),true,r.variant(focus),false,false,m.door(),m.kmh(),
            null,false,0,v.passage(focus),null,onboard?102:-1,m.tick(),duration(m.from()),0,0);
        trains=vertices=0;
        straight.draw(new Frame(r.axis,0,true,current.variant()),cx,cy,cz,onboard,this);
        parallel.draw(new Frame(r.parallel,0,true,current.variant()),cx,cy,cz,onboard,this);
        loop.drawLoop(current,cx,cy,cz,onboard,this);
        need(layer==0&&vertices%4==0&&vertices>2000,"incomplete track");
        need((trains>0)==show,"visibility mask ignored "+tick+" show="+show+" count="+trains);
        frames++;total+=vertices;
    }
    private void marquee(){
        int cases=0;
        for(int j=0;j<PassengerInfo.STOPS;j++){
            var stop=PassengerInfo.station(j);
            for(int slot:new int[]{PassengerInfo.HERE,PassengerInfo.NEXT,PassengerInfo.SMOKE,1999}){
                String a=PassengerInfo.zh(slot,stop),b=PassengerInfo.en(slot,stop);
                int wa=Marquee.width(a);
                need(wa<=160,"Chinese clipped: "+a);
                int n=slot==PassengerInfo.SMOKE?4:3;
                String[] whole=new String[n];
                whole[0]=a;
                if(n==3){
                    whole[1]=b.substring(0,b.length()-stop.en().length()-1);
                    whole[2]=stop.en();
                }else{
                    whole[1]="Smoking is";whole[2]="prohibited";whole[3]="throughout the train";
                }
                need(String.join(" ",java.util.Arrays.copyOfRange(whole,1,n)).equals(b),"different PA/LED");
                double offset=-1;
                int[] rests=new int[n];
                for(int t=0;t<PassengerInfo.LENGTH;t++){
                    double x=Marquee.offset(n,t);
                    need(x>=offset,"reverse scrolling");
                    offset=x;
                    int[] drawn={0};
                    Marquee.draw(slot,stop,t,(l,r,u,v,U,V)->{
                        need(l>=0&&r<=160&&r>l,"outside screen");
                        need(u>=0&&U<=1&&u<=U&&v>=0&&V<=1&&v<V,"outside atlas");
                        drawn[0]++;
                    });
                    if(x%160==0){
                        int page=(int)(x/160);
                        need(drawn[0]==whole[page].length(),"clipped at rest "+whole[page]);
                        need(Marquee.width(whole[page])<=215,"unreadable compression");
                        rests[page]++;
                    }
                }
                for(int hold:rests)need(hold>=17,"unreadable hold");
                cases++;
            }
        }
        System.out.println("Marquee PASS: "+cases+" label windows × "+PassengerInfo.LENGTH+" ticks with complete phrase rests");
    }
    void run(){
        marquee();
        for(int j=0;j<CALLS;j++){
            draw(departure(j)-167,true,false);
            need(fleet().calling(station(j),lane(j))==fleet().focus,"train not in its assigned platform");
            draw(departure(j)-167,false,false);
            need(fleet().calling(station(j),lane(j))<0,"invisible train in station");
            if(balloon(j))for(int t:new int[]{3,220,duration(j)/2,duration(j)-218,duration(j)-1}){
                draw(departure(j)+t,true,true);
                draw(departure(j)+t,true,false);
            }
        }
        System.out.printf("RingScene: %d frames, %d vertices, both platforms at 23 stations, 2 turns, masks and glyphs PASS%n",frames,total);
    }
    public static void main(String[] args){new RingSceneTest().run();}
}
