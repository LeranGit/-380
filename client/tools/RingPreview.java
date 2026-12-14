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
    private boolean gallery;
    public FleetView fleet(){return view;}
    public boolean visible(double x,double y,double z,double r,double below){ return buffer.visible(x,y,z,r,below); }
    public void beginTrack(){buffer.beginTrack();}
    public void beginSeats(){buffer.beginSeats();}
    public void beginMarquee(){buffer.beginMarquee();}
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
        if(gallery){
            int st=view.route.nearest(x,z);
            var site=view.route.site(st);
            var layout=Circuit.main(st)?null:view.route.layout(st);
            double floor=site.y()-7.009;
            int color=layout==null?0x9eb483:switch(layout.terrain()){
                case WATER->0x80aca6;
                case PLAIN->0xafbd8a;
                case HILLS->0xaab988;
                case FOREST->0x91ad82;
            };
            buffer.modelBase(floor,color);
            if(layout!=null){
                for(var b:layout.boxes())if(b.part()==LocalStation.Part.WALKABLE||b.part()==LocalStation.Part.ROOF){
                    double offset=(b.y1()+7)*.35;
                    buffer.shadow(site.x()+b.x0()-offset,site.z()+b.z0()+.7*offset,site.x()+b.x1()-offset,site.z()+b.z1()+.7*offset,floor);
                }
            }
        }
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
    // These are photographs of the actual meshes in the software renderer,
    // not postcard art. There is no synthetic roof, post, plant or sign layer.
    private void district(int st)throws Exception{
        frame(departure(call(st,0))-166,false);
        var layout=view.route.layout(st);
        var p=view.route.site(st);
        var sign=layout.anchor(LocalStation.Spot.NAME_SIGN);
        var entry=layout.anchor(LocalStation.Spot.ENTRY);
        double x=p.x(),y=p.y(),z=p.z(),edge=layout.design().approachX();
        String id=String.format(java.util.Locale.ROOT,"s%02d",st+1);
        System.out.println(String.join("\t","SITE",id,view.route.name(st),PassengerInfo.station(view.route,st).en(),
            layout.design().title(),layout.design().description(),layout.terrain().name(),
            Integer.toString(layout.rooms().size()),Double.toString(edge)));
        // Frame the tour around each scheme's public approach, tower or garden.
        double[] camera=switch(st+1){
            // x from track, y from rail, z from site centre. Last four: aim and focal length.
            case 2  -> new double[]{182,32,59,91,8,-4,1090};
            case 3  -> new double[]{158,51,-59,82,5,2,1000};
            case 4  -> new double[]{155,16,33,104,7,0,860};
            case 5  -> new double[]{151,49,-29,82,4,3,980};
            case 6  -> new double[]{191,66,18,102,3,-8,910};
            case 7  -> new double[]{211,41,67,110,11,2,1060};
            case 8  -> new double[]{140,31,66,76,6,-2,980};
            case 9  -> new double[]{184,50,-75,93,6,-4,920};
            case 10 -> new double[]{156,25,53,94,6,0,920};
            case 11 -> new double[]{125,19,-54,76,6,0,1000};
            case 13 -> new double[]{204,46,77,109,8,2,1060};
            case 14 -> new double[]{162,16,-13,115,5,-3,850};
            case 15 -> new double[]{157,34,-31,88,6,6,950};
            case 16 -> new double[]{246,98,65,112,7,0,1010};
            case 17 -> new double[]{152,35,47,75,5,-2,1070};
            case 18 -> new double[]{194,38,-74,102,9,2,1030};
            case 19 -> new double[]{252,83,32,107,2,-4,938};
            case 20 -> new double[]{179,27,-68,113,7,-5,1070};
            case 21 -> new double[]{193,95,-13,98,4,-6,989};
            case 22 -> new double[]{255,93,-90,111,5,3,1090};
            default -> throw new AssertionError(st);
        };
        render(id,x+camera[0],y+camera[1],z+camera[2],x+camera[3],y+camera[4],z+camera[5],camera[6]);
        if(st==10){
            render("hall",x+entry.x()-2.8,y+2.7,z+.45,x+17,y+3.4,z-1,900);
            render("platform",x+5.35,y+2.74,z+8.7,x+.08,y+2.44,z+16.42,1000);
            render("coach",x+.08,y+2.65,z+12.1,x-.04,y+2.25,z+22.14,860);
            render("entry",x+sign.x()+29,y+5,z-8,x+sign.x()-4,y+4.75,z,1175);
        }
        if(st==5||st==15||st==18||st==21){
            render(id+"-gate",x+edge+36,y+3.7,z-5,x+edge-5,y+8.5,z,1020);
            render(id+"-walk",x+edge-15,y+2.73,z+.5,x+39,y+8.0,z+2,945);
            render(id+"-aerial",x+179,y+169,z+131,x+83,y+4,z-5,1220);
        }
    }
    private void display(String label,int elapsed)throws Exception{
        frame(departure(call(11,0))+elapsed,true);
        double mid=current.nose()+12.75+4*25.5;
        var from=view.route.path.at(mid+5.74);
        var to=view.route.path.at(mid+8.24);
        render(label,from.x(),from.y()+2.845,from.z(),to.x(),to.y()+2.985,to.z(),1590);
    }
    private void showcase()throws Exception{
        gallery=true;
        for(int i=0;i<STOPS;i++)if(!Circuit.main(i))district(i);
        display("next",PassengerInfo.NEXT+12);
        display("english",PassengerInfo.NEXT+85);
        display("pinyin",PassengerInfo.NEXT+150);
        display("smoke",PassengerInfo.SMOKE+15);
        display("speed",840);
        display("near",duration(call(11,0))-PassengerInfo.APPROACH+17);
        turn();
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
        if(args.length>1&&args[1].equals("showcase")){job.showcase();return;}
        for(int i:new int[]{7,8,9,10})job.station(i);
        job.turn();
    }
}
