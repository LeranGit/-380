package rail380.server;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_238;
import net.minecraft.class_259;
import net.minecraft.class_265;
import rail380.app.Gangway;
import rail380.app.Circuit;
import rail380.app.Fleet;
import rail380.app.Line;
import rail380.app.Playback;
import rail380.app.Service;
import rail380.app.Stations;
import rail380.client.StockGeometry;
import rail380.geometry.Route;
import rail380.geometry.Route.Pose;

/** Vehicle solids in the same moving coordinate frames as RailScene. There are no
 * persistent entities or chunk tickets. The two logical sides have independent
 * poses, but share read-only, metre-indexed templates even in single player. */
public final class TrainCollision {
    private TrainCollision(){}
    private static Consist[] pool(){
        Consist[] result=new Consist[Circuit.TRAINS];
        java.util.Arrays.setAll(result,i->new Consist());
        return result;
    }
    private static final Consist[] SERVER=pool(),CLIENT=pool();
    static void fleet(Fleet fleet,int visible){
        for(int i=0;i<Circuit.TRAINS;i++){
            var c=SERVER[i];
            if((visible&(1<<i))==0){c.clear();continue;}
            var t=fleet.train(i);
            for(int j=0;j<Gangway.COUNT;j++)c.doors[j]=Gangway.opening(t.passage().progress(j));
            c.update(t.route,t.line.variant(),t.nose(),true,t.dwell(),t.tableCoach(),t.tableStep(),t.tableSeat());
        }
    }
    static boolean blocks(int train,class_238 body,Service t){
        var step=t.motion().step();
        return step>0&&SERVER[train].test(body.method_1011(.00001),new Result(null),-step);
    }

    static void server(Service train,Service mate){
        for(int i=2;i<SERVER.length;i++)SERVER[i].clear();
        for(int i=0;i<2;i++){
            Service t=i==0?train:mate;
            Consist c=SERVER[i];
            if(t==null){c.clear();continue;}
            for(int j=0;j<Gangway.COUNT;j++)c.doors[j]=Gangway.opening(t.passage().progress(j));
            c.update(t.route,t.line.variant(),t.nose(),t.reverse(),Stations.doors(t.dwell(),t.route.shuttle),
                    t.tableCoach(),t.tableStep(),t.tableSeat());
        }
    }
    public static void client(Playback playback,long now,boolean paused){
        var sample=playback.sample();
        double nose=sample==null?0:playback.nose(now,paused);
        var fleet=playback.fleet();
        if(fleet!=null){
            for(int i=0;i<CLIENT.length;i++){
                var c=CLIENT[i];
                if(!fleet.active(i)){c.clear();continue;}
                int code=fleet.table(i);
                System.arraycopy(fleet.passage(i),0,c.doors,0,Gangway.COUNT);
                c.update(playback.route(),fleet.route.variant(i),i==fleet.focus?nose:fleet.nose(i,playback.legTick()-sample.tick()),
                    true,fleet.motion(i).door(),(code>>>4)&15,code&15,code>>>8);
            }
            return;
        }
        for(int i=2;i<CLIENT.length;i++)CLIENT[i].clear();
        for(int i=0;i<2;i++){
            Consist c=CLIENT[i];
            Route r=playback.track(i);
            if(sample==null||r==null){c.clear();continue;}
            System.arraycopy(playback.passage(i),0,c.doors,0,Gangway.COUNT);
            c.update(r,playback.line().variant(),nose,sample.reverse(),playback.dwell(now,paused),
                    playback.tableCoach(i),playback.tableStep(i),playback.tableSeat(i));
        }
    }
    static List<class_265> shapes(boolean local,class_238 swept,List<class_265> base){
        Result result=new Result(base);
        for(Consist c:local?CLIENT:SERVER)c.test(swept,result,0);
        return result.list;
    }
    /** Free walkers inside either vestibule also interrupt its sensor. People
     * waiting beyond the glass and standing on the roof stay outside the beam. */
    static int sensors(int lane,double x,double y,double z){
        Consist c=SERVER[lane];
        if(c.route==null)return 0;
        for(int car=0;car<8;car++){
            var f=c.frames[car];
            double a=x-f.pose.x(),b=y-f.pose.y(),d=z-f.pose.z();
            if(Math.abs(a)>14 || Math.abs(b)>5 || Math.abs(d)>14)continue;
            int bits=Gangway.sensors(car,a*f.rx+d*f.rz,a*f.ux+b*f.uy+d*f.uz,a*f.fx+b*f.fy+d*f.fz);
            if(bits!=0)return bits;
        }
        return 0;
    }
    static boolean supports(boolean local,class_238 feet){
        for(Consist c:local?CLIENT:SERVER)if(c.test(feet,new Result(null),0))return true;
        return false;
    }
    /** A movement hook alone can't stop a stationary player being overtaken by
     * a 4.86 m/tick nose. Sweep in the moving frame before either train advances.
     * Exclude contacts that merely rest flush against the side or floor. */
    static boolean blocked(class_238 body,Service train,Service mate){
        return blockingLane(body,train,mate)>=0;
    }
    static int blockingLane(class_238 body,Service train,Service mate){
        for(int i=0;i<2;i++){
            Service t=i==0?train:mate;
            if(t==null||!t.enabled()||t.dwell()>0)continue;
            var p=t.pilot();
            double step=p.positionAt(p.ticks()+1)-p.s();
            if(step>0&&SERVER[i].test(body.method_1011(.00001),new Result(null),t.reverse()?-step:step))
                return i;
        }
        return -1;
    }

    /** Project the collision parts along the axis of the straight shuttle once.
     * A whole block is reserved if any part of any moving car intersects it.
     * Keep fractional track origins; the other line has the opposite local X. */
    static int[][] sweptProfile(Line line){
        var a=line.points().getFirst();var b=line.points().getLast();
        double dx=Math.signum(b.x()-a.x()),dz=Math.signum(b.z()-a.z());
        double offset=(a.x()-Math.floor(a.x())-.5)*dz-(a.z()-Math.floor(a.z())-.5)*dx;
        double rail=a.y()-Math.floor(a.y());
        int[][] mask=new int[2][9]; // lateral -4..4; vertical bit zero is rail minus one
        StockGeometry.Boxes project=(x,y,z,X,Y,Z)->{
            int bottom=Math.max(-1,(int)Math.floor(rail+y)),top=Math.min(9,(int)Math.ceil(rail+Y));
            if(top<=bottom)return;
            int bits=((1<<(top-bottom))-1)<<(bottom+1);
            for(int lane=0;lane<2;lane++){
                double lo=offset+(lane==0?x:-X),hi=offset+(lane==0?X:-x);
                for(int u=-4;u<=4;u++)if(u+.5>lo && u-.5<hi)mask[lane][u+4]|=bits;
            }
        };
        var cars=Models.CARS[0]["ABCD".indexOf(line.variant())];
        double[] doors=new double[Gangway.COUNT];
        for(int i=0;i<cars.length;i++){
            var cells=cars[i].cells;
            for(int j=0;j<cells.size();j++)for(var p:cells.get(j))
                if(Template.index(p.z)==j)project.add(p.x,p.y,p.z,p.X,p.Y,p.Z);
            StockGeometry.doors(project,i,0,doors);
            StockGeometry.tables(project,i,0,0,-13,13);
        }
        StockGeometry.gangway(project);
        return mask;
    }

    private static final class Consist {
        private final double[] doors=new double[Gangway.COUNT];
        private final Frame[] frames=new Frame[15]; // eight rigid cars, seven flexible connections
        private Route route;
        private double origin=Double.NaN,opening;
        private int tableCoach,tableStep,tableSeat;
        private boolean platforms,reverse;
        void clear(){route=null;origin=Double.NaN;}
        void update(Route track,String variant,double nose,boolean reverse,double dwell,int table,int step,int seat){
            double start=nose-(reverse?0:Line.LENGTH);
            if(route!=track)platforms=track instanceof Circuit.Path||Stations.valid(track);
            opening=platforms?Stations.opening(dwell):0;
            tableCoach=table;tableStep=step;tableSeat=seat;
            if(route==track&&start==origin&&this.reverse==reverse)return;
            route=track;origin=start;this.reverse=reverse;
            Template[] model=Models.CARS[reverse?1:0]["ABCD".indexOf(variant)];
            for(int i=0;i<8;i++){
                double at=start+(i+.5)*Stations.PITCH;
                frames[i]=new Frame(track.car(at,17.5),model[i],i);
                if(i<7)frames[8+i]=new Frame(track.at(at+Stations.PITCH*.5),Models.LINK,-1);
            }
        }
        boolean test(class_238 query,Result result,double step){
            if(route==null)return false;
            for(Frame f:frames){
                class_238 box=query;
                if(step!=0)box=query.method_1012(-f.fx*step,-f.fy*step,-f.fz*step);
                if(!box.method_994(f.bounds))continue;
                Query q=new Query(box,f,result);
                f.model.collect(q);
                if(f.car>=0){
                    StockGeometry.doors(q,f.car,opening,doors);
                    StockGeometry.tables(q,f.car,tableSeat,tableCoach==8-f.car?tableStep:0,q.zMin,q.zMax,reverse);
                }
                if(result.done)return true;
            }
            return false;
        }
    }
    private record Part(double x,double y,double z,double X,double Y,double Z){}
    private static final class Models {
        static final Template[][][] CARS=new Template[2][4][8];
        static final Template LINK=new Template();
        static {
            for(int direction=0;direction<2;direction++){
                final int d=direction;
                StockGeometry.read((family,i)->CARS[d]["ABCD".indexOf(family)][i]=new Template(),d!=0);
            }
            StockGeometry.gangway(LINK);
        }
    }
    /** Index geometry in local space once. Long floor sections and glazing
     * appear in several buckets, but are only returned once per query. */
    private static final class Template implements StockGeometry.Boxes {
        private final List<List<Part>> cells=new ArrayList<>(26);
        Template(){for(int i=0;i<26;i++)cells.add(new ArrayList<>());}
        static int index(double z){return Math.clamp((int)Math.floor(z)+13,0,25);}
        public void add(double x,double y,double z,double X,double Y,double Z){
            Part p=new Part(x,y,z,X,Y,Z);
            for(int i=index(z);i<=index(Z);i++)cells.get(i).add(p);
        }
        void collect(Query q){
            int first=index(q.zMin),last=index(q.zMax);
            for(int i=first;i<=last;i++)for(Part p:cells.get(i)){
                if(q.result.done)return;
                if(i!=first&&index(p.z)!=i)continue;
                q.add(p.x,p.y,p.z,p.X,p.Y,p.Z);
            }
        }
    }
    private static final class Frame {
        final Pose pose;
        final Template model;
        final int car;
        final double rx,rz,ux,uy,uz,fx,fy,fz;
        final boolean tilted;
        final class_238 bounds;
        Frame(Pose p,Template model,int car){
            this.pose=p;this.car=car;this.model=model;
            double a=Math.toRadians(p.yaw()),b=Math.toRadians(p.pitch());
            double c=Math.cos(a),s=Math.sin(a),t=Math.sin(b),h=Math.cos(b);
            rx=c;rz=s;ux=-s*t;uy=h;uz=c*t;fx=-s*h;fy=-t;fz=c*h;
            tilted=Math.abs(t)>1e-7||Math.abs(c*s)>1e-7;
            bounds=car<0?world(-1.24,.8,-.42,1.24,3.26,.42):world(-1.83,-.01,-12.6,1.83,5.59,12.6);
        }
        class_238 world(double x,double y,double z,double X,double Y,double Z){
            double a=(x+X)*.5,b=(y+Y)*.5,d=(z+Z)*.5;
            double px=pose.x()+rx*a+ux*b+fx*d,py=pose.y()+uy*b+fy*d,pz=pose.z()+rz*a+uz*b+fz*d;
            double dx=(Math.abs(rx)*(X-x)+Math.abs(ux)*(Y-y)+Math.abs(fx)*(Z-z))*.5;
            double dy=(Math.abs(uy)*(Y-y)+Math.abs(fy)*(Z-z))*.5;
            double dz=(Math.abs(rz)*(X-x)+Math.abs(uz)*(Y-y)+Math.abs(fz)*(Z-z))*.5;
            return new class_238(px-dx,py-dy,pz-dz,px+dx,py+dy,pz+dz);
        }
    }
    private static final class Result {
        final List<class_265> base;
        List<class_265> list;
        boolean done;
        Result(List<class_265> initial){base=list=initial;}
        void hit(class_238 box){
            if(base==null){done=true;return;}
            if(list==base)list=new ArrayList<>(base);
            list.add(class_259.method_1078(box));
        }
    }
    private static final class Query implements StockGeometry.Boxes {
        final class_238 swept;
        final Frame frame;
        final Result result;
        final double zMin,zMax;
        Query(class_238 box,Frame f,Result result){
            frame=f;swept=box;this.result=result;
            double a=(box.field_1323+box.field_1320)*.5-f.pose.x();
            double b=(box.field_1322+box.field_1325)*.5-f.pose.y();
            double c=(box.field_1321+box.field_1324)*.5-f.pose.z();
            double z=f.fx*a+f.fy*b+f.fz*c;
            double r=(Math.abs(f.fx)*(box.field_1320-box.field_1323)+
                    Math.abs(f.fy)*(box.field_1325-box.field_1322)+Math.abs(f.fz)*(box.field_1324-box.field_1321))*.5;
            zMin=z-r-.00001;zMax=z+r+.00001;
        }
        public void add(double x,double y,double z,double X,double Y,double Z){
            if(result.done||Z<zMin||z>zMax)return;
            // A long diagonal wall's world-aligned envelope would fill the aisle.
            // Only subdivide candidates on custom curves and grades.
            if(frame.tilted&&Z-z>.4){
                double mid=(z+Z)*.5;
                add(x,y,z,X,Y,mid);add(x,y,mid,X,Y,Z);return;
            }
            class_238 b=frame.world(x,y,z,X,Y,Z);
            if(swept.method_994(b))result.hit(b);
        }
    }
}
