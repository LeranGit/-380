package rail380.server;

import java.util.*;
import net.minecraft.*;
import rail380.app.Stations;
import rail380.app.Terminal;
import rail380.geometry.Route;
import rail380.geometry.Route.Pose;

/** A temporary collision layer. Stored blocks and neighbouring chunks stay untouched. */
public final class Platform {
    private static final Platform client=new Platform(),server=new Platform();
    private Route route;
    private Bay[] bays;
    private Deck deck;
    private int open=-1,other=-1;
    private static int key(int station,int lane){return station+lane*3;}
    public static void sync(boolean local,Route r,boolean rev,int dwell){
        sync(local,r,null,rev,dwell,false);
    }
    public static void sync(boolean local,Route r,Route mate,boolean reverse,int dwell,boolean leg2){
        Platform p=local?client:server;
        if(r!=p.route){
            p.route=r;p.bays=null;p.deck=null;
            if(r!=null && Stations.valid(r)){
                if(r.shuttle){
                    p.deck=new Deck(r);
                    p.bays=new Bay[51];
                    for(int st=0;st<3;st++){
                        p.bays[48+st]=new Bay(Stations.site(r,st),-1,-2);
                        for(int i=0;i<8;i++){
                            p.bays[8*st+i]=new Bay(Stations.bay(r,st,i),i,st,true);
                            p.bays[8*(3+st)+i]=new Bay(Stations.bay(mate,2-st,i),i,st+3,true);
                        }
                    }
                }else{
                    p.bays=new Bay[17];
                    p.bays[16]=new Bay(r.at(102),-1,-2);
                    for(int i=0;i<16;i++)p.bays[i]=new Bay(Stations.bay(r,i>=8,i%8),i%8,i>=8?1:0);
                }
            }
        }
        boolean board=Stations.boarding(dwell),dual=r!=null&&r.shuttle;
        p.open=!board?-1:dual?Stations.stop(leg2,reverse,0):reverse?0:1;
        p.other=board&&dual?3+Stations.stop(leg2,reverse,1):-1;
    }
    private boolean opened(Bay bay){return bay.index>=0&&(bay.end==open||bay.end==other);}
    public static List<class_265> shapes(boolean local,class_238 swept,List<class_265> base){
        var layer=local?client:server;
        List<class_265> found=base;
        if(layer.deck!=null)found=layer.deck.collect(swept,base,found,false);
        if(layer.bays!=null)for(var bay:layer.bays)if(swept.method_994(bay.bounds))
            found=bay.collect(swept,base,found,layer.opened(bay));
        return found;
    }
    record Block(class_238 box,class_265 shape,boolean shutter){}
    private static class Pieces{
        final Pose p;
        final double c,s;
        final List<Block> blocks=new ArrayList<>();
        Pieces(Pose p){
            this.p=p;
            c=Math.cos(Math.toRadians(p.yaw()));s=Math.sin(Math.toRadians(p.yaw()));
        }
        List<class_265> collect(class_238 swept,List<class_265> base,List<class_265> found,boolean open){
            for(Block b:blocks){
                if(b.shutter && open || !swept.method_994(b.box))continue;
                if(found==base)found=new ArrayList<>(base);
                found.add(b.shape);
            }
            return found;
        }
        class_238 box(double x,double y,double z,double X,double Y,double Z){
            double cx=p.x()+c*(x+X)*.5-s*(z+Z)*.5,cz=p.z()+s*(x+X)*.5+c*(z+Z)*.5;
            double dx=(Math.abs(c*(X-x))+Math.abs(s*(Z-z)))*.5;
            double dz=(Math.abs(s*(X-x))+Math.abs(c*(Z-z)))*.5;
            return new class_238(cx-dx,p.y()+y,cz-dz,cx+dx,p.y()+Y,cz+dz);
        }
        void add(double x,double y,double z,double X,double Y,double Z,boolean door){
            var b=box(x,y,z,X,Y,Z);
            blocks.add(new Block(b,class_259.method_1078(b),door));
        }
    }
    /** Line.shuttle guarantees a level, axis-aligned pair. Each strip spans
     * an entire interval, so collision is independent of chunk and train range.
     * Dimensions match RailScene.Section, art/track.py and Terminal.tracks. */
    private static final class Deck extends Pieces{
        Deck(Route r){
            super(r.at(0));
            double end=r.length(),mid=end*.5;
            for(int station=0;station<3;station++){
                double center=Stations.center(r,station);
                // Only at stations is there a shared deck between the two lines.
                add(-18.46,-.91,center-102,1.83,-.70,center+102,false);
            }
            for(double lane:new double[]{0,-15}){
                add(lane-2.70,-1.35,0,lane+2.70,-.725,end,false);
                add(lane-1.54,-.725,0,lane+1.54,-.55,end,false);
                add(lane-1.25,-.55,0,lane+1.25,-.315,end,false);
                for(int side:new int[]{-1,1}){
                    double rail=lane+side*.754;
                    add(rail-.0365,-.315,0,rail+.0365,0,end,false);
                }
                span(lane,204,mid-102);
                span(lane,mid+102,end-204);
            }
        }
        private void span(double lane,double from,double to){
            add(lane-2.70,-.725,from,lane+2.70,-.70,to,false);
            for(int side:new int[]{-1,1}){
                double path=lane+side*2.07,wall=lane+side*2.564;
                add(path-.356,-.70,from,path+.356,-.524,to,false);
                add(wall-.095,-.70,from,wall+.095,.53,to,false);
            }
        }
        boolean supports(class_238 feet){
            for(Block block:blocks)if(feet.method_994(block.box))return true;
            return false;
        }
    }
    private static final class Bay extends Pieces{
        final int index,end;
        final class_238 bounds;
        Bay(Pose p,int index,int end){this(p,index,end,false);}
        Bay(Pose p,int index,int end,boolean dual){
            super(p);this.index=index;this.end=end;
            if(index<0){
                bounds=box(-27,-5.2,-113,178,28,113);
                for(var part:Terminal.EAST.pieces)if(part.solid())
                    add(part.x(),part.y(),part.z(),part.X(),part.Y(),part.Z(),false);
                // Each landing opens for a reserved ride only. The rider
                // travels on a carrier. Unmounted players always see a
                // collision barrier behind the sliding landing leaves.
                for(double z:new double[]{-5.5,5.5})for(double y:new double[]{1.11,8.61})
                    add(44.65,y,z-.94,44.78,y+2.55,z+.94,false);
                return;
            }
            bounds=box(1,-1,-13,8.4,5.8,13);
            if(dual&&end>=3){
                // Platform 2 already has a slab, stairs and canopy in Terminal.
                // Only the facing, thresholds and movable leaves belong here.
                add(1.70,.8,-12.77,1.86,1.11,12.77,false);
                add(1.91,1.11,-10.45,2.04,3.34,10.45,false);
                for(int d:new int[]{-1,1}){
                    double pos=d*Stations.GAP;
                    if(!Stations.gate(index,d)){
                        add(1.91,1.11,d*10.40,2.04,3.34,d*12.76,false);
                    }else{
                        add(1.91,1.11,d*11.90,2.04,3.34,d*12.76,false);
                        add(1.84,1.11,pos-.753,1.97,3.34,pos+.753,true);
                        add(1.37,1.11,pos-.81,1.48,3.34,pos+.81,false);
                    }
                }
                return;
            }
            add(1.68,.34,-12.77,7.95,1.11,12.77,false);
            add(7.78,1.11,(dual||end==0)&&index==4?-8.75:-12.77,7.95,2.30,(dual||end==0)&&index==3?8.75:12.77,false);
            add(1.83,5.31,-12.77,8.24,5.61,12.77,false);
            add(1.91,1.11,-10.45,2.04,3.34,10.45,false);
            for(int dir:new int[]{-1,1}){
                double a=dir*11.18;
                add(5.82,1.11,dir*6.375-.27,6.36,5.3,dir*6.375+.27,false);
                add(6.28,1.11,dir*3.512-1,6.91,2.13,dir*3.512+1,false);
                add(6.29,1.11,dir*8.41-.43,6.89,2.04,dir*8.41+.43,false);
                if(!Stations.gate(index,dir)){
                    add(1.91,1.11,dir*10.40,2.04,3.34,dir*12.76,false);
                    add(1.98,1.11,dir*12.62,7.9,2.33,dir*12.75,false);
                }else{
                    add(1.91,1.11,dir*11.90,2.04,3.34,dir*12.76,false);
                    add(1.84,1.11,a-.753,1.97,3.34,a+.753,true);
                    // Stop the player at the boarding trigger even if the only seat is occupied.
                    add(1.37,1.11,a-.81,1.48,3.34,a+.81,false);
                }
            }
        }
    }
    static int entrance(class_3222 rider){
        if(server.bays==null || server.open<0 || rider.method_5854()!=null || rider.method_7325())return 0;
        for(Bay bay:server.bays)if(server.opened(bay)){
            double x=rider.method_23317()-bay.p.x(),z=rider.method_23321()-bay.p.z();
            double offset=bay.c*x+bay.s*z, pos=-bay.s*x+bay.c*z;
            if(offset>1.70 && offset<1.938 && Math.abs(rider.method_23318()-bay.p.y()-1.11)<.18
                    && Math.abs(Math.abs(pos)-11.18)<.52 && Stations.gate(bay.index,pos>0?1:-1))return 8-bay.index;
        }
        return 0;
    }
    static boolean standing(class_3222 player){
        if(server.bays==null)return false;
        var feet=player.method_5829();
        var touch=new class_238(feet.field_1323,feet.field_1322-.10,feet.field_1321,
                feet.field_1320,feet.field_1322+.10,feet.field_1324);
        if(server.deck!=null&&server.deck.supports(touch))return true;
        for(Bay b:server.bays)if(b.bounds.method_994(feet)){
            if(b.index>=0)return true;
            for(Block block:b.blocks)if(touch.method_994(block.box)||feet.method_994(block.box))return true;
        }
        return false;
    }
    static boolean exit(class_3222 player,class_3218 world){
        if(!standing(player) || player.method_5854()!=null)return false;
        int px=(int)Math.floor(player.method_23317()),pz=(int)Math.floor(player.method_23321());
        for(int r=0;r<=24;r++)for(int i=-r;i<=r;i++)for(int j=0;j<(r==0?1:4);j++){
            if(r>0 && i==r)continue;
            int X=px+(j==0?i:j==1?r:j==2?-i:-r), Z=pz+(j==0?-r:j==1?i:j==2?r:-i);
            if(!world.method_37116(class_1923.method_8331(X>>4,Z>>4)))continue;
            int y=world.method_8624(class_2902.class_2903.field_13202,X,Z);
            if(y<-63 || y>player.method_23318()-3)continue;
            var floor=new class_2338(X,y-1,Z);
            if(!world.method_8320(floor).method_26216(world,floor))continue;
            if(!world.method_8320(new class_2338(X,y,Z)).method_26215()
                ||!world.method_8320(new class_2338(X,y+1,Z)).method_26215())continue;
            player.field_6017=0;player.method_14251(world,X+.5,y,Z+.5,player.method_36454(),0);return true;
        }
        return false;
    }
    static boolean terminal(class_3222 player,class_3218 world,boolean outside,int back){
        if(server.bays==null || player.method_5854()!=null)return false;
        Route r=server.route;
        boolean restore=r.shuttle&&back>=0&&back<=2;
        Bay center=server.bays[r.shuttle?48+(restore?back:Stations.nearest(r,player.method_23317(),player.method_23321())):16];
        double dx=outside?167:76,z0=outside?6:0;
        double x=center.p.x()+center.c*dx-center.s*z0,z=center.p.z()+center.s*dx+center.c*z0;
        double y=center.p.y()+(outside?-4.388:1.112);
        int X=(int)Math.floor(x),Z=(int)Math.floor(z);
        if(!restore&&Math.hypot(player.method_23317()-x,player.method_23321()-z)>264)return false;
        if(!restore&&!world.method_37116(class_1923.method_8331(X>>4,Z>>4))&&!player.method_7337())return false;
        for(int j=0;j<3;j++)if(!world.method_8320(new class_2338(X,(int)Math.floor(y)+j,Z)).method_26215())return false;
        player.field_6017=0;
        player.method_14251(world,x,y,z,(float)center.p.yaw()+90,0);
        return true;
    }
    static boolean visit(class_3222 player,class_3218 world,boolean end,int index){
        return visit(player,world,end?1:0,0,index);
    }
    static boolean visit(class_3222 player,class_3218 world,int station,int lane,int index){
        if(server.bays==null)return false;
        Bay bay=server.bays[index+key(station,lane)*8];
        Pose p=bay.p;
        double lateral=lane==1?2.79:4.55;
        double x=p.x()+bay.c*lateral-bay.s*(index==7?-5:5),y=p.y()+1.112;
        double z=p.z()+bay.s*lateral+bay.c*(index==7?-5:5);
        if(Math.hypot(Math.hypot(player.method_23317()-x,player.method_23321()-z),player.method_23318()-y)>58)return false;
        int X=(int)Math.floor(x),Y=(int)Math.floor(y),Z=(int)Math.floor(z);
        if(!world.method_37116(class_1923.method_8331(X>>4,Z>>4)))return false;
        for(int dy=0;dy<3;dy++)if(!world.method_8320(new class_2338(X,Y+dy,Z)).method_26215())return false;
        player.field_6017=0;
        player.method_14251(world,x,y,z,(float)p.yaw()+(index==7?157:23),1);
        return true;
    }
}
