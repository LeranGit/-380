package rail380.client;

import rail380.client.RailRenderer.Frame;
import rail380.geometry.Route;
import rail380.app.Stations;
import rail380.app.Terminal;
import rail380.geometry.Route.Pose;

/** Pure CPU side of the world renderer. No block lookup, entity creation or chunk tickets. */
final class RailScene {
    interface Output {
        boolean visible(double x, double y, double z, double radius, double below);
        default void beginTrack() {}
        default void endTrack() {}
        default void tex(float x,float y,float z,int c,float u,float v){vertex(x,y,z,c);}
        default boolean sector(double x,double y,double z,double r){return visible(x,y,z,r,r);}
        void vertex(float x, float y, float z, int argb);
    }

    private static final int SPAN = 32;
    private static final double RANGE = 288;
    private final PermanentWay track = new PermanentWay();
    private final RollingStock stock = new RollingStock();
    private Route active;
    private Section[] sections;
    private double eyeX, eyeY, eyeZ;
    private Output out;

    void clear() {
        active = null;
        sections = null;
    }

    void draw(Frame frame, double eyeX, double eyeY, double eyeZ, boolean firstPerson, Output output) {
        if (active != frame.route()) {
            active = frame.route();
            setupPlatforms();
            sections = new Section[(int)Math.ceil(active.length()/SPAN)];
            for (int i=0; i<sections.length; i++) {
                double s = i * SPAN;
                double end = Math.min(active.length(), s + SPAN);
                sections[i] = new Section(i, s, end, active.at((s+end)*.5));
            }
        }
        this.eyeX = eyeX;
        this.eyeY = eyeY;
        this.eyeZ = eyeZ;
        out = output;
        try {
            out.beginTrack();
            // Detect an eye inside the consist even before the first rider flag arrives.
            // Underfloor fasteners are hidden by the bogies and the opaque cab console.
            boolean inside=firstPerson && frame.inCab();
            if(firstPerson && !inside){
                double from=frame.nose()-(frame.reverse()?0:204);
                for(int j=0;j<8;j++){
                    Basis b=carFrameAt(from+(j+.5)*25.5);
                    if(containsEye(b)){inside=true;break;}
                }
            }
            for (Section section : sections) section.surface(inside);
            out.endTrack();
            for (Section section : sections) section.draw();
            stations(frame);
            train(frame, firstPerson);
            glazing(frame);
        } finally {
            out = null; // Do not retain a frame's render context.
        }
    }

    /** Invert the actual camera's seat pose, rather than moving a train independently under the rider. */
    static double alignNose(Frame frame, double x, double y, double z) {
        int travel = frame.reverse() ? -1 : 1;
        int heading = frame.rearSeat() ? -travel : travel;
        double offset = travel * (frame.rearSeat() ? 191.25 : 12.75);
        double s = frame.nose();
        for (int j=0; j<3; j++) {
            Basis b = new Basis(frame.route().car(s-offset, 17.5), false);
            // The passenger eye at local (0, 2.55, 4.4) has zero displacement along the
            // car's axis from its height. This remains so on a grade or when crouching.
            double correction = b.forward(x-b.x, y-b.y, z-b.z) - heading * 4.4;
            if (Math.abs(correction) > 128) return frame.nose(); // stale ride flag / detached camera
            double next = Math.clamp(s + correction, travel > 0 ? 204 : 0,
                    frame.route().length() - (travel > 0 ? 0 : 204));
            if (Math.abs(next-s) < .0001) break;
            s = next;
        }
        return s;
    }

    private final Labels labels=new Labels();
    private final Basis[][] bays=new Basis[2][8];
    private boolean platforms;
    private final Pose[] windowCars=new Pose[8];
    private final boolean[][] windowBays=new boolean[2][8];
    private Basis terminal;
    private void setupPlatforms(){
        platforms=Stations.valid(active);
        terminal=platforms?new Basis(active.at(102),false):null;
        if(platforms)for(int end=0;end<2;end++)for(int i=0;i<8;i++)
            bays[end][i]=new Basis(Stations.bay(active,end==1,i),false);
    }
    // A sign facing either along track (z) or across it (x). Choose the visible face and correct the reading order.
    private void sign(String key,boolean across,double x,double y,double z,double half,double width,double height,int rgb){
        var mask=labels.signs.get(key);
        double side=(across?cameraX-x:cameraZ-z)>0?1:-1;
        double dx=width/mask.w()*(across?-side:side),dy=height/mask.h();
        int color=0xff000000|rgb;
        int[] lines=mask.spans();
        double face=(across?x:z)+side*half;
        for(int j=0;j<lines.length;j+=3){
            double u=(across?z:x)+dx*(lines[j]-mask.w()*.5);
            double v=(across?z:x)+dx*(lines[j+2]-mask.w()*.5);
            double top=y+height*.5-dy*lines[j+1];
            if(across){
                point(face,top-dy,u,color);point(face,top-dy,v,color);point(face,top,v,color);point(face,top,u,color);
            }else{
                point(u,top-dy,face,color);point(v,top-dy,face,color);point(v,top,face,color);point(u,top,face,color);
            }
        }
    }
    private void piece(String name,double x,double z,boolean far){
        var mesh=stock.kit.get(name);
        for(var p:far?mesh.far():mesh.near())
            box(p.x0()+x,p.y0(),p.z0()+z,p.x1()+x,p.y1(),p.z1()+z,p.color());
    }
    // A fixed, upward-facing mask. Read from the waiting side of the track.
    private void floorText(Terminal.Sign p) {
        var mask=labels.signs.get(p.key());
        int[] spans=mask.spans();
        int rgb=0xff000000|p.rgb();
        double k=p.side()*.5,dx=k*p.h()/mask.h(),dz=k*p.w()/mask.w();
        for(int i=0;i<spans.length;i+=3){
            double x=p.x()+dx*(spans[i+1]-mask.h()*.5);
            double z=p.z()-dz*(spans[i]-mask.w()*.5);
            double Z=p.z()-dz*(spans[i+2]-mask.w()*.5);
            point(x,p.y(),z,rgb);point(x+dx,p.y(),z,rgb);
            point(x+dx,p.y(),Z,rgb);point(x,p.y(),Z,rgb);
        }
    }
    // The only service at Tongcheng East terminates its inbound leg in
    // reverse. Never show boarding when the train is at the other terminus.
    static String boardingKey(Frame f){
        if(!f.reverse())return "tcWait";
        if(f.dwell()<=0)return f.nose()<=300?"tcNear":"tcWait";
        if(f.dwell()>260)return "tcOpen";
        return f.dwell()>=60?"tcReady":"tcShut";
    }
    private void concourse(Frame f){
        if(terminal==null)return;
        local(terminal);
        if(cameraX < -275 || cameraX > 435 || Math.abs(cameraZ)>370 || Math.abs(cameraY)>275)return;
        // Range is measured to the box rather than its centre, so a long floor never vanishes underfoot.
        Basis b=terminal;
        for(var sector:Terminal.EAST.sectors){
            double X=sector.x(),Y=sector.y(),Z=sector.z();
            if(!out.sector(b.x+b.rx*X+b.ux*Y+b.fx*Z,b.y+b.uy*Y+b.fy*Z,
                    b.z+b.rz*X+b.uz*Y+b.fz*Z,sector.radius()))continue;
            for(var p:sector.pieces()){
                double x=cameraX-Math.clamp(cameraX,p.x(),p.X()),y=cameraY-Math.clamp(cameraY,p.y(),p.Y());
                double z=cameraZ-Math.clamp(cameraZ,p.z(),p.Z());
                if(x*x+y*y+z*z>p.range()*p.range())continue;
                box(p.x(),p.y(),p.z(),p.X(),p.Y(),p.Z(),p.rgb());
            }
        }
        for(var p:Terminal.EAST.signs){
            double x=cameraX-p.x(),y=cameraY-p.y(),z=cameraZ-p.z();
            if(x*x+y*y+z*z>p.range()*p.range())continue;
            if(Math.abs(p.side())==2){
                if(y>0)floorText(p);
                continue;
            }
            if(x*p.side()<0)continue;
            String key=p.key();
            int rgb=p.rgb();
            if(key.equals("tcBoard")){
                key=boardingKey(f);
                rgb=switch(key){
                    case "tcReady" -> 0x57e79a;
                    case "tcShut" -> 0xff8664;
                    default -> 0xffd276;
                };
            }
            sign(key,p.side()!=0,p.x(),p.y(),p.z(),p.side()==0?.124:0,p.w(),p.h(),rgb);
        }
    }
    private void stations(Frame f){
        if(!platforms)return;
        concourse(f);
        for(int end=0;end<2;end++)for(int i=0;i<8;i++){
            Basis b=bays[end][i];
            double x=b.x-eyeX,y=b.y-eyeY,z=b.z-eyeZ;
            double d=x*x+y*y+z*z;
            windowBays[end][i]=false;
            if(d>RANGE*RANGE || !out.visible(b.x,b.y,b.z,17,18))continue;
            windowBays[end][i]=d<106*106;
            local(b);
            boolean here=(end==0)==f.reverse() && f.dwell()>0;
            double open=here?Stations.opening(f.dwell()):0;
            int light=here?(open>=.999 && f.dwell()>=60?0x26f6a1:open>0?0xffb22c:0xf46151):0xef5140;
            if(end==0 && (i==3||i==4)){
                var kit=stock.kit.get("bay");
                for(var p:d>91*91?kit.far():kit.near()){
                    if(i==3 && p.y1()<0 && p.z0()<0)continue; // No support column inside the lower exit.
                    if(p.x0()>7.72 && p.y0()<2.32){
                        double a=i==4?Math.max(-8.75,p.z0()):p.z0();
                        double u=i==3?Math.min(8.75,p.z1()):p.z1();
                        if(a<u)box(p.x0(),p.y0(),a,p.x1(),p.y1(),u,p.color());
                    }else box(p.x0(),p.y0(),p.z0(),p.x1(),p.y1(),p.z1(),p.color());
                }
            }else piece(i==0?"low":i==7?"high":"bay",0,0,d>91*91);
            if(end==1)for(int j=-1;j<=1;j+=2){
                double t=j*6.375;
                box(5.858,1.46,t-.245,6.328,5.168,t+.245,0x315a7d);
                box(5.822,4.137,t-.26,6.359,4.223,t+.26,0x758fa6);
            }
            for(int dir=-1;dir<=1;dir+=2)if(Stations.gate(i,dir)){
                double pos=dir*Stations.GAP;
                piece("gateL",0,pos-.749*open,false);
                piece("gateR",0,pos+.749*open,false);
                box(1.905,3.528,pos-.73,2.081,3.607,pos-.482,light);
                box(1.905,3.528,pos+.482,2.081,3.607,pos+.73,light);
                if(d<38*38){
                    sign("car"+(8-i),true,1.988,3.538,pos,.085,.892,.215,0xffffff);
                    if(end==0)continue; // Origin labels are already in Terminal.EAST.
                    var glyph=labels.signs.get("n"+(8-i));
                    int[] runs=glyph.spans();
                    for(int k=0;k<runs.length;k+=3){
                        double a=pos+.133-.022*runs[k],c=pos+.133-.022*runs[k+2],u=3.37+.021*runs[k+1];
                        point(u,1.14,a,-1);point(u+.021,1.14,a,-1);point(u+.021,1.14,c,-1);point(u,1.14,c,-1);
                    }
                }
            }
            if(d<53*53){
                String name=end==0?"A":"B";
                if(end==1){
                    sign(name,false,4.78,3.914,0,.122,2.99,.794,0xf5ffff);
                    sign("one",false,2.848,3.924,0,.126,.451,.634,0xffffff);
                }
                sign(name,true,7.573,2.865,0,.084,3.216,.785,0xffffff);
                sign("exit",false,4.28,3.838,8.62,.076,2.514,.431,0xffffff);
            }
        }
    }
    private final Nose noses=new Nose();
    private void shell(Frame f,double d2,boolean trailing){
        double foot=switch(f.variant()){case "B"->8.5;case "C"->6.99;case "D"->8.82;default->6.7;};
        if(cameraZ>3 && cameraZ<foot-.45 && Math.abs(cameraX)<1.24 && cameraY>1.1 && cameraY<3.03){
            // Inside the cab: a real sight opening and inner pillars instead of a dark exterior decal.
            double top=foot-2.23;
            for(int i=0;i<10;i++){
                double z=3+(foot-3)*i/10,z1=3+(foot-3)*(i+1)/10;
                double height=3.395-.28*Math.max(0,(z-top)/2.23);
                box(-1.215,height,z,1.215,height+.15,z1,0x445867);
                for(int j=-1;j<=1;j+=2){
                    double x=j*(1.13-.23*Math.max(0,(z-top)/2.23));
                    box(x-.111,1.17,z,x+.111,height,z1,0x1e3445);
                }
            }
            box(-1.18,1.10,foot-.40,1.18,2.355,foot+.09,0x283949);
            return;
        }
        var skin=noses.get(f.variant(),d2<39*39);
        var p=skin.xyz();var c=trailing?skin.tail():skin.day();var n=skin.planes();
        for(int j=0;j<c.length;j+=4){
            if(n[j]*cameraX+n[j+1]*cameraY+n[j+2]*cameraZ<n[j+3])continue;
            for(int t=j;t<j+4;t++)point(p[t*3],p[t*3+1],p[t*3+2],c[t]);
        }
    }
    private void train(Frame frame, boolean firstPerson) {
        double nose = frame.inCab() && firstPerson ? alignNose(frame, eyeX, eyeY, eyeZ) : frame.nose();
        var train = stock.get(frame.variant());
        // Use the same physical indexing for platforms, carriages and the two mirrored cabs.
        double left=nose-(frame.reverse()?0:204);
        for (int i=0; i<8; i++) {
            double s=left+12.75+i*25.5;
            Pose p=active.car(s,17.5);
            double d2=distanceSquared(p);
            windowCars[i]=null;
            if (d2>RANGE*RANGE || !out.visible(p.x(),p.y(),p.z(),15,15))continue;
            if(d2<115*115)windowCars[i]=p;
            boolean head=i==0||i==7;
            local(new Basis(p,i<4));
            if(head)shell(frame,d2,i==(frame.reverse()?7:0));
            var mesh=train.car(i);
            for(var part:d2<24*24?mesh.near():d2<76*76?mesh.middle():mesh.far()){
                int color=part.color();
                if(i==(frame.reverse()?7:0) && (color==0xfff6b8||color==0xfffadc))
                    color=part.y0()>2.5?0x93aabb:part.z0()>8.4?0xce463c:0x829bac;
                box(part.x0(),part.y0(),part.z0(),part.x1(),part.y1(),part.z1(),color);
            }
            if(d2<28*28){
                if(head){
                    double foot=switch(frame.variant()){case "B"->8.5;case "C"->6.99;case "D"->8.82;default->6.70;};
                    int speed=(int)Math.clamp(Math.round(frame.kmh()),0,380);
                    if(cameraZ<foot-1.285) for(int j=0;j<3;j++){
                        sign("n"+speed%10,false,(j-1)*.083,2.302,foot-1.291,.001,.08,.11,0x79ffe4);
                        speed/=10;
                    }
                    if(Math.abs(cameraX)>1.68){
                        sign("brand",true,0,3.187,-1.76,1.677,1.94,.243,0x182636);
                        sign("type"+frame.variant(),true,0,1.376,-2.81,1.68,1.36,.215,0x182636);
                    }
                }
                if(cameraZ>-9.82)sign(frame.reverse()?"nextA":"nextB",false,0,3.053,-9.841,.002,1.245,.207,0xffbc58);
                if(!head&&cameraZ<9.82)sign(frame.reverse()?"nextA":"nextB",false,0,3.053,9.841,.002,1.245,.207,0xffbc58);
            }
            // Each flank has its own local outward normal. Only the platform side unlocks.
            for(int side=-1;side<=1;side+=2){
                local(new Basis(p,side<0));
                double open=side==1&&platforms?Stations.opening(frame.dwell()):0;
                for(int dir=-1;dir<=1;dir+=2)if(Stations.gate(i,dir)){
                    double pos=dir*side*Stations.GAP;
                    double slide=dir*side*1.272*Math.max(0,(open-.16)/.84);
                    double plug=Math.min(open/.16,1)*.109;
                    piece("doorL",plug,pos-slide,false);
                    piece("doorR",plug,pos-slide,false);
                }
            }
            if(i<7){
                local(new Basis(active.at(s+12.75),false));
                box(-1.21,.88,-.39,-.48,3.22,.39,0x303945);
                box(.48,.88,-.39,1.21,3.22,.39,0x303945);
                box(-.48,.88,-.39,.48,1.11,.39,0x465966);
                box(-.48,3.10,-.39,.48,3.22,.39,0x303945);
            }
        }
    }

    // Separate, thin glass surfaces. Small spans keep sorting local at oblique camera angles.
    private void pane(double x,double y,double z,double Y,double Z,int c) {
        if(cameraX<x){double t=z;z=Z;Z=t;}
        point(x,y,Z,c);point(x,y,z,c);point(x,Y,z,c);point(x,Y,Z,c);
    }
    private double distanceToTerminal(){
        double x=eyeX-terminal.x,z=eyeZ-terminal.z;
        return x*x+z*z;
    }
    private void glazing(Frame frame){
        if(terminal!=null && distanceToTerminal()<330*330){
            local(terminal);
            for(var p:Terminal.EAST.glazing){
                double x=cameraX-Math.clamp(cameraX,p.x(),p.X()),y=cameraY-Math.clamp(cameraY,p.y(),p.Y());
                double z=cameraZ-Math.clamp(cameraZ,p.z(),p.Z());
                if(x*x+y*y+z*z>p.range()*p.range())continue;
                int color=0x66000000 | (p.rgb()&0xffffff);
                if(p.X()-p.x()<p.Z()-p.z()){
                    pane((p.x()+p.X())*.5,p.y(),p.z(),p.Y(),p.Z(),color);
                }else{
                    double mid=(p.z()+p.Z())*.5;
                    double a=cameraZ>mid?p.x():p.X(),b=cameraZ>mid?p.X():p.x();
                    point(a,p.y(),mid,color);point(b,p.y(),mid,color);
                    point(b,p.Y(),mid,color);point(a,p.Y(),mid,color);
                }
            }
        }
        if(platforms)for(int e=0;e<2;e++)for(int i=0;i<8;i++){
            var b=bays[e][i];
            if(!windowBays[e][i])continue;
            local(b);
            double open=(e==0)==frame.reverse()?Stations.opening(frame.dwell()):0;
            for(int j=0;j<10;j++){
                double z=-10.42+2.084*j;
                pane(1.969,1.65,z+.04,3.20,z+2.045,0x3067abbe);
            }
            for(int dir:new int[]{-1,1})if(Stations.gate(i,dir)){
                double z=dir*Stations.GAP;
                for(int half:new int[]{-1,1}){
                    double a=z+half*open*.749;
                    pane(1.867,1.63,a+half*.056,3.13,a+half*.69,0x3b69a9be);
                }
            }
        }
        for(int i=0;i<8;i++){
            var p=windowCars[i];
            if(p==null)continue;
            local(new Basis(p,i<4));
            boolean head=i==0 || i==7;
            int n=head?9:16;
            double pitch=(head?13.04:20.48)/n;
            for(int side:new int[]{-1,1}){
                for(int j=0;j<n;j++){
                    double z=-10.24+j*pitch;
                    pane(1.637*side,1.961,z+.10,2.867,z+pitch-.10,
                          Math.abs(cameraX)<1.6 && Math.abs(cameraZ)<12.55?0x17225870:0x89122e44);
                }
                double a=platforms && (i>=4)==(side>0)?Stations.opening(frame.dwell()):0;
                for(int k=-1;k<=(head?-1:1);k+=2){
                    double z=k*(11.18-1.272*Math.max(0,(a-.16)/.84));
                    pane((1.645+.109*Math.min(a/.16,1))*side,1.91,z-.272,2.852,z+.272,0x841b4058);
                }
            }
            if(head && Math.abs(cameraX)<1.24 && cameraZ>3 && cameraZ<6.24){
                double top=switch(frame.variant()){case "B"->6.22;case "C"->4.74;case "D"->6.59;default->4.45;};
                double foot=switch(frame.variant()){case "B"->8.5;case "C"->6.99;case "D"->8.82;default->6.7;};
                int col=cameraZ<top&&Math.abs(cameraX)<1.46?0x132f5575:0xb8153349;
                point(-.91,2.31,foot-.09,col);point(.91,2.31,foot-.09,col);
                point(1.09,3.054,top,col);point(-1.09,3.054,top,col);
            }
        }
    }

    private Basis carFrameAt(double at){
        return new Basis(active.at(Math.clamp(at,0,active.length())),false);
    }

    private boolean containsEye(Basis b){
        double x=eyeX-b.x,y=eyeY-b.y,z=eyeZ-b.z;
        double h=b.ux*x+b.uy*y+b.uz*z;
        return h>1.09 && h<3.35 && Math.abs(b.rx*x+b.rz*z)<1.55 && Math.abs(b.forward(x,y,z))<=12.75;
    }

    private double distanceSquared(Pose p) {
        double x=p.x()-eyeX, y=p.y()-eyeY, z=p.z()-eyeZ;
        return x*x + y*y + z*z;
    }

    /** Cache only sections near the camera. Far sections keep a single midpoint. */
    private final class Section {
        final int index;
        final double start, end;
        final Pose mid;
        Basis[] samples,slabs;
        boolean inView;
        Section(int index, double start, double end, Pose mid) {
            this.index=index; this.start=start; this.end=end; this.mid=mid;
        }

        void surface(boolean riding) {
            double d2 = distanceSquared(mid);
            inView=d2<=RANGE*RANGE && out.visible(mid.x(), mid.y(), mid.z(), 25, 100);
            if(!inView){
                if(d2>384*384){samples=null;slabs=null;}
                return;
            }
            if(slabs==null){
                // The last fraction is clipped at the route end. Three adjacent station tracks
                // also stop at chainage 204. This is a half-module, outside the rolling route.
                int n=(int)Math.ceil((end-start)/PermanentWay.LENGTH-1e-8);
                slabs=new Basis[n+1];
                for(int j=0;j<=n;j++)slabs[j]=new Basis(active.at(j==n?end:start+j*PermanentWay.LENGTH),false);
            }
            for(int j=0;j<slabs.length-1;j++){
                Basis a=slabs[j], b=slabs[j+1];
                tile(a,b,j&1,0,riding);
                if(platforms && index<7 && start+j*PermanentWay.LENGTH<204){
                    double fraction=Math.min(1,(204-start)/PermanentWay.LENGTH-j);
                    for(int k=1;k<=3;k++)tile(a,b,fraction<.99?2:(j&1),-5*k,riding);
                }
            }
        }

        void draw() {
            if(!inView)return;
            double d2=distanceSquared(mid);
            int count=(int)Math.ceil(end-start);
            if (samples == null) {
                samples = new Basis[count+1];
                for (int k=0; k<=count; k+=4) samples[k]=new Basis(active.at(start+k), false);
                if(samples[count]==null)samples[count]=new Basis(active.at(end), false);
            }
            boolean near = d2 < 112*112;
            // Continuous sections share exact endpoints. Avoid gaps even on a compound curve.
            for (int j=0; j<count; j+=4) {
                Basis a=samples[j], b=samples[Math.min(j+4, count)];
                double s=start+j;
                boolean yard=platforms && s<204;
                // Platform faces on the right and parallel tracks on the left.
                if(!yard)beam(a,b,-2.70,-1.35,2.70,-.70,0x979591);
                else beam(a,b,-2.49,-1.35,2.70,-.725,0x898a88);
                if(!yard)beam(a,b,-2.66,-.70,-2.47,.48,0xc1c4c0);
                if(!platforms || s>=204&&s<active.length()-204)
                    beam(a,b,2.47,-.70,2.66,.48,0xc1c4c0);
                beam(a,b,-.018,5.582,.018,5.621,0x494843);
                if(near && !yard){
                    local(a);
                    double extent=Math.min(4,end-s);
                    if(extent>.06){
                        for(int side=-1;side<=1;side+=2){
                            double x=side*2.07;
                            box(x-.356,-.706,.016,x+.356,-.545,extent-.016,0x96938d);
                            box(x-.29,-.544,.08,x+.29,-.524,extent-.039,0xa8a69e);
                            if(side<0 || !platforms || s<active.length()-204){
                                double panel=side*2.564;
                                box(panel-.119,.47,.019,panel+.119,.53,extent-.019,0xd4d5cd);
                                box(panel-.112,-.16,-.04,panel+.112,.46,.04,0x8f9593);
                            }
                        }
                    }
                }
            }
            if (start==0 || end==active.length()) {
                local(samples[start==0?0:count]);
                box(-2.7,-1.35,-.06,2.7,-.70,.06,0xa5adb0);
            }
            // Pier, catenary mast, insulator and cantilever. Fixed to the world, not the train.
            local(new Basis(mid, false, true));
            // The first station has its own spans over the pedestrian passage (s = 78..86).
            if(!platforms || (start+end)*.5<76 || (start+end)*.5>88){
                box(-1.88,-2.08,-1.43, 1.88,-1.22,1.43,0x8996a0);
                box(-1.19,-80,-1.1,1.19,-2.08,1.1,0xa4aeb6);
            }
            box(-2.43,-.70,-.13,-2.17,6.82,.13,0x657786);
            box(-2.31,6.18,-.09,.39,6.34,.09,0x53636c);
            box(-.07,5.61,-.08,.07,6.19,.08,0x475868);
            if (near) {
                box(-2.16,6.16,-.091,-1.79,6.36,.091,0x573a34);
                for(int rib=0;rib<5;rib++){
                    double x=-2.132+rib*.071;
                    box(x,6.105,-.138,x+.032,6.41,.138,0x884d36);
                }
                box(-2.449,.35,-.156,-2.158,6.82,-.113,0x9ea6a7);
                box(-2.449,.35,.113,-2.158,6.82,.156,0x9ea6a7);
                box(-2.53,-.70,-.33,-2.06,.37,.33,0x818a95);
                if (index % 4 == 0) {
                    box(-2.15,1.8,-.19,-2.08,2.55,.19,0xeaecca);
                    box(-2.08,2.10,-.19,-2.06,2.28,.19,0x316295);
                }
            }
        }

    }

    private void tile(Basis a,Basis b,int j,double lane,boolean riding){
        // Interpolate the endpoints of each longitudinal edge so every shared seam meets
        // even on a compound curve, and subtract the camera before casting to float.
        double x0=a.x-eyeX+a.rx*lane, y0=a.y-eyeY, z0=a.z-eyeZ+a.rz*lane;
        double x1=b.x-eyeX+b.rx*lane, y1=b.y-eyeY, z1=b.z-eyeZ+b.rz*lane;
        double mx=x0+x1,my=y0+y1,mz=z0+z1;
        double d2=(mx*mx+my*my+mz*mz)*.25;
        if(d2>RANGE*RANGE)return;
        PermanentWay.Part part=track.select(j,d2,riding);
        float[] data=part.p;
        for(int k=0,i=0;k<part.argb.length;k++,i+=5){
            double x=data[i], h=data[i+1], u=data[i+2], v=1-u;
            out.tex((float)(v*(x0+a.rx*x+a.ux*h)+u*(x1+b.rx*x+b.ux*h)),
                    (float)(v*(y0+a.uy*h)+u*(y1+b.uy*h)),
                    (float)(v*(z0+a.rz*x+a.uz*h)+u*(z1+b.rz*x+b.uz*h)),
                    part.argb[k],data[i+3],data[i+4]);
        }
    }

    /** Orthonormal car basis. Reversing flips side and front together, keeping up unchanged. */
    private static final class Basis {
        final double x,y,z, rx,rz, ux,uy,uz, fx,fy,fz;
        Basis(Pose p, boolean reverse) { this(p, reverse, false); }
        Basis(Pose p, boolean reverse, boolean upright) {
            x=p.x(); y=p.y(); z=p.z();
            double a=Math.toRadians(p.yaw()), b=upright ? 0 : Math.toRadians(p.pitch());
            double c=Math.cos(a), s=Math.sin(a), t=Math.sin(b), h=Math.cos(b);
            int sign=reverse ? -1 : 1;
            rx=c*sign; rz=s*sign;
            ux=-s*t; uy=h; uz=c*t;
            fx=-s*h*sign; fy=-t*sign; fz=c*h*sign;
        }
        double forward(double x, double y, double z) { return fx*x + fy*y + fz*z; }
    }

    private Basis basis;
    private double cameraX, cameraY, cameraZ;

    private void local(Basis b) {
        basis = b;
        double x=eyeX-b.x, y=eyeY-b.y, z=eyeZ-b.z;
        cameraX=b.rx*x + b.rz*z;
        cameraY=b.ux*x + b.uy*y + b.uz*z;
        cameraZ=b.forward(x,y,z);
    }

    /** Emit only sides facing the eye. Use doubles until the camera translation has cancelled. */
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb) {
        if (cameraX < x) {
            int c=shade(rgb, .81);
            point(x,y,z,c); point(x,y,Z,c); point(x,Y,Z,c); point(x,Y,z,c);
        } else if (cameraX > X) {
            int c=shade(rgb, .89);
            point(X,y,Z,c); point(X,y,z,c); point(X,Y,z,c); point(X,Y,Z,c);
        }
        if (cameraY < y) {
            int c=shade(rgb, .55);
            point(x,y,z,c); point(X,y,z,c); point(X,y,Z,c); point(x,y,Z,c);
        } else if (cameraY > Y) {
            int c=0xff000000 | rgb;
            point(x,Y,Z,c); point(X,Y,Z,c); point(X,Y,z,c); point(x,Y,z,c);
        }
        if (cameraZ < z) {
            int c=shade(rgb, .71);
            point(X,y,z,c); point(x,y,z,c); point(x,Y,z,c); point(X,Y,z,c);
        } else if (cameraZ > Z) {
            int c=shade(rgb, .91);
            point(x,y,Z,c); point(X,y,Z,c); point(X,Y,Z,c); point(x,Y,Z,c);
        }
    }

    private static int shade(int color, double multiplier) {
        return 0xff000000 | ((int)((color>>16 & 255)*multiplier)<<16)
                | ((int)((color>>8 & 255)*multiplier)<<8) | (int)((color & 255)*multiplier);
    }

    private void point(double x,double y,double z,int c) {
        Basis b=basis;
        out.vertex((float)((b.x-eyeX) + b.rx*x + b.ux*y + b.fx*z),
                   (float)((b.y-eyeY) + b.uy*y + b.fy*z),
                   (float)((b.z-eyeZ) + b.rz*x + b.uz*y + b.fz*z), c);
    }

    /** Four longitudinal faces of a variable-orientation beam between two cross sections. */
    private void beam(Basis a,Basis b,double x,double y,double X,double Y,int rgb) {
        int c=0xff000000 | rgb;
        edge(a,x,Y,c); edge(b,x,Y,c); edge(b,X,Y,c); edge(a,X,Y,c);
        c=shade(rgb,.54);
        edge(a,X,y,c); edge(b,X,y,c); edge(b,x,y,c); edge(a,x,y,c);
        c=shade(rgb,.80);
        edge(a,x,y,c); edge(b,x,y,c); edge(b,x,Y,c); edge(a,x,Y,c);
        c=shade(rgb,.87);
        edge(a,X,Y,c); edge(b,X,Y,c); edge(b,X,y,c); edge(a,X,y,c);
    }
    private void edge(Basis b,double x,double y,int c) {
        out.vertex((float)((b.x-eyeX)+b.rx*x+b.ux*y),
                   (float)((b.y-eyeY)+b.uy*y),
                   (float)((b.z-eyeZ)+b.rz*x+b.uz*y), c);
    }
}
