package rail380.client;

import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import rail380.app.*;
import rail380.client.RailRenderer.Frame;
import static rail380.app.Circuit.*;

/**
 * Offline regression views using actual production draw calls, textures,
 * passenger information and fleet packets. PreviewFilm supplies the software
 * rasterizer and procedural background only, not Minecraft terrain or FPS.
 */
public final class RingPreview implements RailScene.Output {
    private final PreviewFilm buffer=new PreviewFilm();
    private final RailScene east=new RailScene(),west=new RailScene(1),loop=new RailScene();
    private final File directory;
    private FleetView view;
    private Frame current;
    public FleetView fleet(){return view;}
    public boolean visible(double x,double y,double z,double r,double below){ return buffer.visible(x,y,z,r,below); }
    public void beginTrack(){buffer.beginTrack();}
    public void beginSeats(){buffer.beginSeats();}
    public void beginInfo(){buffer.beginInfo();}
    public void beginCabin(){buffer.beginCabin();}
    public void beginPosters(){buffer.beginPosters();}
    public void endTrack(){buffer.endTrack();}
    public void tex(float x,float y,float z,int c,float u,float v){buffer.tex(x,y,z,c,u,v);}
    public void vertex(float x,float y,float z,int c){buffer.vertex(x,y,z,c);}
    private RingPreview(String destination){
        directory=new File(destination);
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IllegalArgumentException(destination);
    }
    private void frame(int target,boolean aboard){
        byte[] ground=new byte[STOPS];
        for(int i=0;i<STOPS;i++)ground[i]=(byte)((3+i)%4);
        var route=new Circuit(Line.shuttle("A",.5,70,.5,0),8912026L,ground);
        var f=new Fleet(route);
        int delta=phase(target-START),focus=delta/PER_PLATFORM;
        for(int i=delta%PER_PLATFORM;i>0;i--)f.tick(0);
        var player=new Playback();
        player.accept(Fleet.map(route,8),0);
        if(aboard)f.train(focus).boardAtDoor(4);
        player.accept(f.packet(8,1,focus,aboard?1:0,false,(1<<TRAINS)-1),0);
        view=player.fleet();var m=view.motion(focus);
        if(m.phase()!=phase(target))throw new AssertionError("wrong view time");
        current=new Frame(view.route.path,m.nose(),true,view.route.variant(focus),
            false,false,m.door(),m.kmh(),null,false,0,view.passage(focus),null,
            aboard?f.train(focus).along():-1,m.tick(),duration(m.from()),0,0);
    }
    private void render(String label,double x,double y,double z,double tx,double ty,double tz,double focal)throws Exception{
        buffer.camera(x,y,z,tx,ty,tz,focal);
        east.draw(new Frame(view.route.axis,0,true,current.variant()),x,y,z,false,this);
        west.draw(new Frame(view.route.parallel,0,true,current.variant()),x,y,z,false,this);
        loop.drawLoop(current,x,y,z,false,this);
        if(buffer.count!=0)throw new AssertionError("incomplete quad");
        ImageIO.write(buffer.image,"png",new File(directory,label+".png"));
        System.out.println(label+" "+Circuit.number(view.focus)+" CRH380"+current.variant());
    }
    private void station(int st)throws Exception{
        frame(departure(call(st,0))-166,false);
        var layout=view.route.layout(st);
        var origin=view.route.site(st);
        var facade=layout.anchor(LocalStation.Spot.NAME_SIGN);
        double x=origin.x(),y=origin.y(),z=origin.z();
        String name="station-"+st+"-"+layout.form().name();
        render(name,x+facade.x()+42,y+8,z-18,x+facade.x()-5,y+4.7,z,1190);
        if(st==10){
            render("station-hall",x+facade.x()-3.8,y+2.65,z+.35,x+18,y+3.37,z-.7,900);
            render("station-platform",x+5.35,y+2.74,z+8.7,x+.08,y+2.44,z+16.42,1000);
            render("station-coach",x+.08,y+2.65,z+12.1,x-.04,y+2.25,z+22.14,860);
            render("station-overview",x+105,y+97,z-112,x+14,y+5,z,1175);
        }
    }
    private void turn()throws Exception{
        int call=STOPS-1;
        frame(departure(call)+duration(call)/2,false);
        var p=view.route.path.at(current.nose()+65);
        double a=Math.toRadians(p.yaw()),rx=Math.cos(a),rz=Math.sin(a);
        render("turn",p.x()+39*rx+117*rz,p.y()+25,p.z()+39*rz-117*rx,p.x(),p.y(),p.z(),1330);
    }
    public static void main(String[] args)throws Exception{
        var job=new RingPreview(args[0]);
        for(int i:new int[]{7,8,9,10})job.station(i);
        job.turn();
    }
}
