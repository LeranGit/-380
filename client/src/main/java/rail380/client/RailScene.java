package rail380.client;

import rail380.client.RailRenderer.Frame;
import rail380.client.Cabin.Side;
import rail380.geometry.Route;
import rail380.app.Stations;
import rail380.app.FareGates;
import rail380.app.LiftMotion;
import rail380.app.Passenger;
import rail380.app.Seating;
import rail380.app.Circuit;
import rail380.app.FleetView;
import rail380.app.LocalStation;
import rail380.app.PassengerInfo;
import rail380.app.Terminal;
import rail380.app.TrackWindow;
import rail380.geometry.Route.Pose;

/** Pure CPU side of the world renderer. No block lookup, entity creation or chunk tickets. */
final class RailScene {
    interface Output {
        boolean visible(double x, double y, double z, double radius, double below);
        default FleetView fleet(){return null;}
        default TrackWindow window(){return TrackWindow.OPEN;}
        default void beginTrack() {}
        default void beginStation(){beginTrack();}
        default void beginPlates(){beginTrack();}
        default double daylight(){return 1;}
        default void beginSeats() {}
        default void beginInfo() {}
        default void beginMarquee(){beginInfo();}
        default void beginCabin() {}
        default void beginPosters() {}
        default void endTrack() {}
        default void tex(float x,float y,float z,int c,float u,float v){vertex(x,y,z,c);}
        default boolean sector(double x,double y,double z,double r){return visible(x,y,z,r,r);}
        void vertex(float x, float y, float z, int argb);
    }

    private static final int SPAN = 32;
    private static final double RANGE = 288;
    private final int lane;
    private int currentSite;
    RailScene(){this(0);}
    RailScene(int lane){this.lane=lane;}
    private final PermanentWay track = new PermanentWay();
    private final RollingStock stock = new RollingStock();
    private final Tray.Sink tableVertices=this::point;
    private final Cabin.Piece[] panels=new Cabin.Piece[Cabin.CAPACITY];
    private Route active;
    private Section[] sections;
    private double eyeX, eyeY, eyeZ;
    private Output out;
    private java.util.Map<Integer,Section> turns=java.util.Map.of();
    private int currentTrain;
    private StationLight station;
    private TerminalSkin facade;
    private ViewGlass districtWindows;
    private final ViewGlass.Drawing paneCut=this::planeRect;
    private final StationLight.Ink paint=this::texturePoint;

    void clear() {
        active = null;
        station=null;facade=null;districtWindows=null;
        sections = null;
        turns=java.util.Map.of();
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
        if(platforms&&active.shuttle&&lane==0){
            currentSite=Stations.nearest(active,eyeX,eyeZ);
            terminal=new Basis(Stations.site(active,currentSite),false);
        }
        try {
            out.beginTrack();
            // Detect an eye inside the consist even before the first rider flag arrives.
            // Underfloor fasteners are hidden by the bogies and the opaque cab console.
            boolean inside=firstPerson && (frame.inCab()||frame.rideAlong()>=0);
            if(firstPerson && !inside){
                double from=frame.nose()-(frame.reverse()?0:204);
                for(int j=0;j<8;j++){
                    Basis b=carFrameAt(from+(j+.5)*25.5);
                    if(containsEye(b)){inside=true;break;}
                }
            }
            int begin=0,end=sections.length;
            if(out.fleet()!=null){
                double s=out.fleet().route.path.along(eyeX,eyeZ);
                if(lane==1)s=Circuit.L-s;
                int center=(int)Math.floor(s/SPAN);
                begin=Math.max(0,center-11);end=Math.min(end,center+12);
            }
            for(int i=begin;i<end;i++)sections[i].surface(inside);
            out.endTrack();
            for(int i=begin;i<end;i++)sections[i].draw();
            stations(frame);
            if(out.fleet()==null)train(frame, firstPerson);else java.util.Arrays.fill(windowCars,null);
            glazing(frame);
        } finally {
            out = null; // Do not retain a frame's render context.
        }
    }

    /** Render both balloon loops and the visible physical consists once. Nothing
     * in this layer instantiates an entity or advances a hidden train clock. */
    void drawLoop(Frame focus,double x,double y,double z,boolean first,Output output){
        var v=output.fleet();
        if(v==null||focus.route()!=v.route.path)return;
        if(active!=focus.route()){clear();active=focus.route();terminal=null;}
        eyeX=x;eyeY=y;eyeZ=z;out=output;
        try{
            boolean inside=first&&(focus.inCab()||focus.rideAlong()>=0);
            platforms=false;
            out.beginTrack();
            // A fork contains sections 1024 IDs apart. Modulo caches could evict
            // one half between drawing its deck and its bridge in the same frame.
            var visible=new java.util.LinkedHashMap<Integer,Section>();
            v.route.nearby(x,z,RANGE,span->{
                Section road=turns.get(span.index());
                if(road==null)road=new Section(span.index(),span.a(),span.b(),span.pos());
                visible.put(span.index(),road);
                road.surface(inside);
            });
            out.endTrack();
            turns=visible;
            for(Section road:visible.values())road.draw();
            platforms=true;
            int st=v.route.nearest(x,z);
            if(!Circuit.main(st)&&distanceSquared(v.route.site(st))<560*560)smallStation(focus,st);
            for(int i=0;i<Circuit.TRAINS;i++)if(v.active(i)){
                var m=v.motion(i);
                if(distanceSquared(active.at(m.nose()+102))>448*448)continue;
                currentTrain=i;
                double dt=Math.clamp(focus.legTick()-v.sample.tick(),-6,6);
                Frame f=i==v.focus?focus:new Frame(active,v.nose(i,dt),true,v.route.variant(i),false,false,
                    m.door(),v.running(i)?m.kmh():0,null,false,0,v.passage(i),null,-1,
                    m.tick(),Circuit.duration(m.from()),v.table(i),0);
                train(f,first);glazing(f);
            }
        }finally{out=null;}
    }
    private boolean coachReady(double start,double end){
        if(!(active instanceof Circuit.Path))return out.window().ready(lane,start,end);
        // Split a coach at both tangencies; never wrap its far end backwards
        // across the entire route when passing zero.
        double g=Circuit.wrap(start),length=end-start;
        for(int j=0;j<3&&length>1e-6;j++){
            int side=Circuit.axisLane(g);
            double a=g>=Circuit.HALF?Circuit.HALF:0;
            double n=Math.min(length,a+(side<0?Circuit.HALF:Circuit.L)-g);
            if(side<0?!out.window().turnReady(g,g+n):!out.window().ready(side,g-a,g-a+n))return false;
            length-=n;g=Circuit.wrap(g+n);
        }
        return true;
    }
    /** Character masks permit changing train IDs, terrain names and live ETAs
     * without a system font, external pack or a separate render callback. */
    private void inline(String words,boolean across,double x,double y,double z,double half,double width,double height,int rgb){
        int n=words.length();if(n==0)return;
        double pitch=Math.min(width/n,height*1.12);
        double sign=(across?cameraX-x:cameraZ-z)>0?1:-1;
        for(int j=0;j<n;j++){
            String key="glyph"+words.charAt(j);
            if(!labels.signs.containsKey(key))continue;
            double u=pitch*(j-(n-1)*.5)*sign;
            sign(key,across,across?x:x+u,y,across?z-u:z,half,pitch,height,rgb);
        }
    }
    // A station's own landscape, attached to the physical west wall of its
    // waiting hall. Its position changes with the below-track interchange;
    // a blind copy at platform height would float above the underground lobby.
    private void paintHall(LocalStation.Layout l){
        boolean low=rail380.app.StationAccess.below(l);
        double x=low?8.452:9.222,y=low?-10.87:4.72,h=low?2.42:3.39;
        if(cameraX<=x||cameraX>x+78||Math.abs(cameraY-y)>36||Math.abs(cameraZ)>62)return;
        double z=7.32,z0=z-h*.80,z1=z+h*.80;
        int t=rail380.app.StationPrint.number(l.index());
        // A thin trim seated in the wall; it creates no ledge or new collider.
        box(x-.012,y-.16,z0-.16,x,y+h+.16,z1+.16,0x654934);
        box(x,y-.08,z0-.08,x+.006,y+h+.08,z1+.08,0xd9b374);
        float u=((t&3)*256+.5f)/1024,v=((t>>2)*160+.5f)/1024;
        float U=u+255/1024f,V=v+159/1024f;
        int color=0xfffff9ec;
        x+=.012;
        out.beginPlates();
        texturePoint(x,y,z1,color,u,V);texturePoint(x,y,z0,color,U,V);
        texturePoint(x,y+h,z0,color,U,v);texturePoint(x,y+h,z1,color,u,v);
        out.endTrack();
    }
    private void smallStation(Frame focus,int st){
        var v=out.fleet();var c=v.route;var layout=c.layout(st);
        var b=new Basis(c.site(st),false);local(b);
        if(station==null||station.layout!=layout){
            station=new StationLight(layout);
            districtWindows=new ViewGlass(layout);
        }
        station.time(out.daylight());
        // Emit all opaque architecture before glass, in the original winding.
        out.beginStation();
        int id=-1;
        for(var p:layout.boxes()){
            id++;
            if(p.part()==LocalStation.Part.GLASS)continue;
            double x=cameraX-Math.clamp(cameraX,p.x0(),p.x1());
            double y=cameraY-Math.clamp(cameraY,p.y0(),p.y1());
            double z=cameraZ-Math.clamp(cameraZ,p.z0(),p.z1());
            double r=switch(p.part()){
                case FURNITURE,LIGHT,MARKING,LANDSCAPE->101;case SCREEN,GLASS,RAILING->167;default->288;
            };
            if(station.skin.keep(id))r=288;
            if(x*x+y*y+z*z>r*r)continue;
            station.draw(paint,id,p,cameraX,cameraY,cameraZ);
        }
        // StationLight emits textured vertices. Switch to the position/color
        // layer before the moving gate geometry, including on approach frames.
        out.endTrack();
        gateLeaves(st,FareGates.branch(layout));
        districtWindows.draw(paneCut,cameraX,cameraY,cameraZ);
        paintHall(layout);
        for(var s:layout.signs()){
            var p=s.center();
            double dx=cameraX-p.x(),dz=cameraZ-p.z();
            boolean across=s.normalX()!=0;
            if(dx*s.normalX()+dz*s.normalZ()<=0||dx*dx+dz*dz>Math.pow(s.spot()==LocalStation.Spot.NAME_SIGN?160:84,2))continue;
            if(s.spot()==LocalStation.Spot.DEPARTURES){
                for(int side=0;side<2;side++){
                    int i=v.next(st,side),sec=(v.eta(st,side)+19)/20;
                    String row=Circuit.number(i)+" "+(side+1)+"站台 "+(v.running(i)?sec/60+"分"+sec%60+"秒":"暂停");
                    inline(row,across,p.x(),p.y()+.275-.55*side,p.z(),.058,7.5,.50,side==0?0xffd795:0x8cebdd);
                }
            }else if(s.spot()==LocalStation.Spot.NETWORK_MAP){
                inline("逆时针环线",false,p.x(),p.y()+.48,p.z(),.06,3.8,.64,0xffd795);
                inline(c.name(st-1)+"  "+c.name(st)+"  "+c.name(st+1),false,p.x(),p.y()-.02,p.z(),.06,3.88,.32,0xd9f0ef);
                inline("两分钟一班",false,p.x(),p.y()-.54,p.z(),.06,3.62,.36,0x8cebdd);
            }else{
                String word=s.spot()==LocalStation.Spot.NAME_SIGN?c.name(st)+"站":s.text();
                inline(word,across,p.x(),p.y(),p.z(),.058,s.width()*.89,s.height()*.89,0xfff6de);
            }
        }
        double east=access(focus,st,0),west=access(focus,st,1);
        for(var gap:layout.screenGaps()){
            double x=gap.x(),z=gap.z(),w=gap.width()*.25;
            if(Math.abs(cameraX-x)>156||Math.abs(cameraZ-z)>156)continue;
            double d=gap.platform()==0?east:west,open=Stations.opening(d);
            for(int dir=-1;dir<=1;dir+=2){
                double a=z+dir*w*(1+2*open);
                box(x-.056,1.11,a-w,x+.056,1.28,a+w,0x204452);
                box(x-.056,3.16,a-w,x+.056,3.50,a+w,0x204452);
                box(x-.055,1.28,a-dir*w-.031,x+.055,3.16,a-dir*w+.031,0x284a57);
                pane(x,1.28,a-w,3.16,a+w,0x5271adb9);
            }
            int light=d>=60&&open>.999?0x26f6a1:open>0?0xffb22c:0xf46151;
            double u=gap.platform()==0?.19:-.19;
            box(x+u-.012,3.53,z-.106,x+u+.012,3.60,z+.106,light);
            int car=gap.platform()==0?8-gap.car():gap.car()+1;
            if(Math.abs(cameraX-x)<29&&Math.abs(cameraZ-z)<29)
                sign("car"+car,true,x,3.607,z+.38,.062,.608,.171,0xedf6e6);
        }
    }

    /** Invert the actual camera's seat pose, rather than moving a train independently under the rider. */
    static double alignNose(Frame frame, double x, double y, double z) {
        int travel = frame.reverse() ? -1 : 1;
        double offset = travel * (frame.rearSeat() ? 191.25 : 12.75);
        double depth = (frame.rearSeat() ? -travel : travel)*4.4;
        // A passenger can change coaches during a tick. Bind the car to the actual
        // interpolated eye, preventing a one-tick (4.86 m at 350 km/h) door offset.
        if(frame.rideAlong()>=0 && frame.rideAlong()<=204){
            double center=(Math.min(7,(int)(frame.rideAlong()/25.5))+.5)*25.5;
            offset=(frame.reverse()?0:204)-center;
            depth=frame.rideAlong()-center;
        }
        double s = frame.nose();
        for (int j=0; j<3; j++) {
            Basis b = new Basis(frame.route().car(s-offset, 17.5), false);
            double correction = b.forward(x-b.x, y-b.y, z-b.z) - depth;
            if (Math.abs(correction) > 128) return frame.nose(); // stale ride flag / detached camera
            double next = frame.route() instanceof Circuit.Path ? s+correction : Math.clamp(s + correction, travel > 0 ? 204 : 0,
                    frame.route().length() - (travel > 0 ? 0 : 204));
            if (Math.abs(next-s) < .0001) break;
            s = next;
        }
        return s;
    }

    private final Labels labels=new Labels();
    private final Basis[][] bays=new Basis[3][8];
    private boolean platforms;
    private final Pose[] windowCars=new Pose[8];
    private final boolean[][] windowBays=new boolean[3][8];
    private Basis terminal;
    private void setupPlatforms(){
        platforms=Stations.valid(active);
        terminal=platforms&&lane==0?new Basis(active.at(102),false):null;
        if(platforms)for(int end=0;end<(active.shuttle?3:2);end++)for(int i=0;i<8;i++)
            bays[end][i]=new Basis(active.shuttle?Stations.bay(active,end,i):Stations.bay(active,end==1,i),false);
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
    private double access(Frame frame,int station,int side){
        var v=out.fleet();
        if(v==null)return frame.dwell();
        int i=v.calling(station,side);
        if(i<0)return 0;
        return v.focus==i?frame.dwell()>0?frame.dwell():v.motion(i).door():v.motion(i).door();
    }
    private double bayDwell(Frame f,int end){
        return access(f,(lane==0?end:2-end)*Circuit.MID,lane);
    }
    private boolean here(Frame f,int end){
        if(out.fleet()!=null)return bayDwell(f,end)>0;
        return f.dwell()>0&&(active.shuttle?Stations.stop(f.second(),f.reverse(),0)==end:(end==0)==f.reverse());
    }
    private int localEnd(int side){return side==0?currentSite:2-currentSite;}
    private String signal(Frame f,int side){
        int end=localEnd(side);
        if(out.fleet()!=null){
            var v=out.fleet();
            double d=access(f,currentSite*Circuit.MID,side);
            if(d>0)return d>260?"tcOpen":d>=60?"tcReady":"tcShut";
            var n=v.motion(v.next(currentSite*Circuit.MID,side));
            return n.station()==currentSite*Circuit.MID&&n.lane()==side&&n.remaining()<500?"tcNear":"tcWait";
        }
        if(here(f,end)){
            if(f.dwell()>260)return "tcOpen";
            return f.dwell()>=60?"tcReady":"tcShut";
        }
        double nose=f.nose()+(f.reverse()?102:-102);
        return f.dwell()==0&&Stations.stop(f.second(),f.reverse(),0)==end&&
            Math.abs(nose-Stations.center(active,end))<500?"tcNear":"tcWait";
    }
    private int direction(Frame f,int side){
        if(currentSite!=1)return currentSite==0?2:0;
        if(out.fleet()!=null)return side==0?0:2;
        return Stations.platform(1,0,f.reverse(),f.second(),(int)Math.ceil(f.dwell()))==side?0:2;
    }
    private int hallLane(Frame f){
        var v=out.fleet();
        if(v!=null)return v.eta(currentSite*Circuit.MID,0)<=v.eta(currentSite*Circuit.MID,1)?0:1;
        if(currentSite==1)return 0;
        if(f.second()&&f.dwell()>0)return Stations.stop(true,f.reverse(),0)==currentSite?0:1;
        return Stations.platform(currentSite,1,f.reverse(),f.second(),(int)Math.ceil(f.dwell()));
    }
    private String label(Frame f,Terminal.Sign p){
        String k=p.key();
        if(!active.shuttle)return k;
        int st=currentSite;
        return switch(k){
            case "tcroof","tcName","tcwall","tcins","tcback","tcHallAqua","tcHallBlue","tchelp","tcverseL","tcverseR" ->
                st==1?k:"line"+st+k;
            case "tcTrain","tcTrain2" -> "toward"+direction(f,k.equals("tcTrain")?0:1);
            case "tcTrial" -> "C3801";
            case "tcPhoto" -> "C3802";
            case "tcTime" -> "tcCars";
            case "tcDemo" -> "tcBlue";
            case "tcOct" -> signal(f,1);
            case "tcBoard" -> signal(f,p.x()>30?hallLane(f):0);
            case "tcHallRoute","tcscreen" -> "hall"+direction(f,0)+direction(f,1);
            case "tcHallP1" -> st==1?"both":"check"+hallLane(f);
            default -> k;
        };
    }
    private int accent(int c){
        if(!active.shuttle||currentSite<2)return c;
        return switch(c){
            case 0x884731,0x682f25,0x995034,0x88472f -> 0x2b537b;
            case 0xa75c3c,0xa4643b,0xcb8541 -> 0x517697;
            case 0x155383,0x103a84 -> 0x304780;
            default -> c;
        };
    }
    /** Use the same seven physical slide positions as Platform.fareShapes.
     * The thin illuminated stripe travels with each leaf; the reader sweeps
     * once as the paired leaves retract. Idle furniture is never a red alarm. */
    private void gateLeaves(int stationId,java.util.List<FareGates.Lane> readers){
        var view=FareGates.view();
        for(int i=0;i<readers.size();i++){
            var g=readers.get(i);
            double x=g.x(),y=g.y(),z=g.z(),r=g.radius();
            if(Math.abs(x-cameraX)>65||Math.abs(z-cameraZ)>64||Math.abs(y-cameraY)>17)continue;
            boolean active=view.at(stationId,i);
            int phase=active?view.phase():0;
            boolean exit=g.kind()==FareGates.Kind.EXIT;
            double length=g.extension(phase);
            int lamp=active?(view.status()==Passenger.PASS?0x28edaf:0xff5236):exit?0x43cb89:0x63bddc;
            for(int sign:new int[]{-1,1}){
                double edge=z+sign*r,tip=edge-sign*length;
                if(g.newPosts()){
                    box(x-.53,y,edge-.10,x+.53,y+1.05,edge+.10,0x54616a);
                    box(x-.47,y+.07,edge-.11,x+.47,y+.22,edge+.11,0x273844);
                }
                double a=edge+sign*.019;
                box(x-.33,y+1.053,a-.077,x+.33,y+1.100,a+.077,0x17232b);
                box(x-.29,y+1.101,a-.041,x+.29,y+1.113,a+.041,lamp);
                if(length>.001){
                    double l=Math.min(edge,tip),h=Math.max(edge,tip);
                    double top=y+g.height();
                    // Raised, framed glass fins: a blocked passenger sees the
                    // red edge even at eye level, not just a hidden low box.
                    box(x-.054,y+.19,l,x+.054,y+.962,h,0x315165);
                    box(x-.069,y+.80,l,x+.069,y+.88,h,lamp);
                    box(x-.032,y+.963,l,x+.032,top-.081,h,0x91375769);
                    box(x-.061,top-.080,l,x+.061,top-.023,h,lamp);
                    box(x-.047,top-.022,l,x+.047,top,h,0xc6d2d8);
                    box(x-.065,y+.18,tip-.019,x+.065,top+.004,tip+.019,0xbacbd3);
                }
            }
            if(phase>0&&phase<FareGates.TRAVEL){
                double t=y+.21+1.50*phase/FareGates.TRAVEL;
                box(x+.084,t,z-r,x+.098,t+.018,z+r,lamp);
            }
        }
    }
    private void concourse(Frame f){
        if(terminal==null)return;
        local(terminal);
        if(cameraX < -275 || cameraX > 435 || Math.abs(cameraZ)>370 || Math.abs(cameraY)>275)return;
        // Range is measured to the box rather than its centre, so a long floor never vanishes underfoot.
        Basis b=terminal;
        var skin=facade();
        skin.clear();
        for(var sector:skin.terminal.sectors){
            double X=sector.x(),Y=sector.y(),Z=sector.z();
            if(!out.sector(b.x+b.rx*X+b.ux*Y+b.fx*Z,b.y+b.uy*Y+b.fy*Z,
                    b.z+b.rz*X+b.uz*Y+b.fz*Z,sector.radius()))continue;
            for(var p:sector.pieces()){
                double x=cameraX-Math.clamp(cameraX,p.x(),p.X());
                double y=cameraY-Math.clamp(cameraY,p.y(),p.Y());
                double z=cameraZ-Math.clamp(cameraZ,p.z(),p.Z());
                if(x*x+y*y+z*z>p.range()*p.range())continue;
                if(active.shuttle&&p.x()<0&&p.y()>5.56&&p.y()<5.58&&p.Z()-p.z()>200)continue;
                if(active.shuttle&&p.x()==-12.65f&&p.y()<0)continue;
                if(active.shuttle&&p.x()==-15.4f&&p.y()>6)continue;
                skin.accept(p);
            }
        }
        for(int j=0;j<skin.count;j++){
            int i=skin.visible[j];
            var p=skin.solids[i];
            int rgb=accent(p.rgb());
            if(cameraX<p.x())facadeFace(skin,i,0,p.x(),shade(rgb,.81));
            else if(cameraX>p.X())facadeFace(skin,i,1,p.X(),shade(rgb,.89));
            if(cameraY<p.y())facadeFace(skin,i,2,p.y(),shade(rgb,.55));
            else if(cameraY>p.Y())facadeFace(skin,i,3,p.Y(),0xff000000|rgb);
            if(cameraZ<p.z())facadeFace(skin,i,4,p.z(),shade(rgb,.71));
            else if(cameraZ>p.Z())facadeFace(skin,i,5,p.Z(),shade(rgb,.91));
        }
        if(active.shuttle)gateLeaves(currentSite*Circuit.MID,FareGates.main(currentSite));
        for(int bay=0;bay<4;bay++){
            int car=LiftMotion.car(currentSite,bay);
            local(bay<2?terminal:new Basis(LiftMotion.room(Stations.site(active,currentSite),car),false,true));
            liftFrame(LiftMotion.view(car));
        }
        local(terminal);
        for(var p:Terminal.at(currentSite,active.shuttle).signs){
            double x=cameraX-p.x(),y=cameraY-p.y(),z=cameraZ-p.z();
            if(x*x+y*y+z*z>p.range()*p.range())continue;
            if(Math.abs(p.side())==2){
                if(y>0)floorText(p);
                continue;
            }
            if(x*p.side()<0)continue;
            if(out.fleet()!=null&&(p.key().equals("tcTrial")||p.key().equals("tcPhoto"))){
                int i=out.fleet().next(currentSite*Circuit.MID,p.key().equals("tcTrial")?0:1);
                inline(Circuit.number(i),p.side()!=0,p.x(),p.y(),p.z(),p.side()==0?.124:0,p.w(),p.h(),p.rgb());
                continue;
            }
            if(p.key().startsWith("@")){
                inline(p.key().substring(1),p.side()!=0,p.x(),p.y(),p.z(),0,p.w(),p.h(),p.rgb());
                continue;
            }
            String key=label(f,p);
            int rgb=p.rgb();
            if(p.key().equals("tcBoard")||active.shuttle&&p.key().equals("tcOct")){
                if(!active.shuttle)key=boardingKey(f);
                rgb=switch(key){
                    case "tcReady" -> 0x57e79a;
                    case "tcShut" -> 0xff8664;
                    default -> 0xffd276;
                };
            }
            sign(key,p.side()!=0,p.x(),p.y(),p.z(),p.side()==0?.124:0,p.w(),p.h(),rgb);
        }
        // One atlas switch for the entire concourse. Posters are fully
        // illuminated, set clear of the metal housing and read from one side.
        if(cameraY<1 && cameraY> -8 && cameraX> -42 && cameraX<118 && Math.abs(cameraZ)<38){
            out.beginPosters();
            for(var p:ExitPosters.ALL){
                double x=cameraX-p.x(), z=cameraZ-p.z();
                if(z*p.dx()-x*p.dz()<=0 || x*x+z*z>96*96)continue;
                double l=p.x()-p.dx(), r=p.x()+p.dx(), a=p.z()-p.dz(), h=p.z()+p.dz();
                double y=p.y()-p.hh(), top=p.y()+p.hh();
                texturePoint(l,y,a,-1,p.u(),p.V());
                texturePoint(r,y,h,-1,p.U(),p.V());
                texturePoint(r,top,h,-1,p.U(),p.v());
                texturePoint(l,top,a,-1,p.u(),p.v());
            }
            out.endTrack();
        }
    }
    private void liftFrame(rail380.app.LiftMotion.Frame f) {
        double z=f.z();
        if(Math.abs(cameraX-43)>110||Math.abs(cameraZ-z)>110||Math.abs(cameraY)>105)return;
        double y=f.height(), top=y+2.67;
        int silver=0xc1cacc,ink=0x263846,light=0xfaf3d5;
        // Open central windows in the car frame let passengers see each
        // floor pass behind the fixed transparent shaft glazing.
        box(41.49,y-.136,z-1.52,44.47,y+.011,z+1.52,0x8b979b);
        box(41.59,y+.011,z-1.42,44.41,y+.017,z+1.42,0xd8d7ce);
        box(41.49,top,z-1.52,44.47,top+.15,z+1.52,silver);
        box(41.83,top-.043,z-1.19,44.14,top,z+1.19,light);
        box(41.49,y,z-1.52,41.58,y+.89,z+1.52,silver);
        box(41.49,y+2.15,z-1.52,41.58,top,z+1.52,silver);
        box(41.58,y+.94,z-1.39,41.69,y+1.01,z+1.39,ink);
        for(int d:new int[]{-1,1}){
            double a=z+d*1.475;
            box(41.58,y,a-.045,44.47,y+.89,a+.045,silver);
            box(41.58,y+2.15,a-.045,44.47,top,a+.045,silver);
            box(41.64,y+.94,a-.12,44.24,y+1.01,a+.12,ink);
            box(41.49,y,a-.045,41.66,top,a+.045,ink);
            box(44.34,y,a-.045,44.47,top,a+.045,ink);
            double s=z+d*1.23;
            box(44.37,y,s-.29,44.47,top,s+.29,silver);
        }
        box(44.37,y+2.55,z-.95,44.47,top,z+.95,silver);
        liftDoors(44.475,y,z,f.door(false)+f.door(true),true);
        // The landing doors stay closed at the other floor.
        for(int floor=0;floor<2;floor++){
            double landing=LiftMotion.storey(f.car(),floor);
            double slide=f.door(floor==1);
            liftDoors(44.67,landing,z,slide,false);
            int led=slide>.99?0x44ff97:f.blocked()?0xf67853:f.busy()?0xffc144:0x7dbddd;
            box(44.865,landing+1.285,z-1.37,44.884,landing+1.35,z-1.24,led);
            box(44.802,landing+1.218,z+1.10,44.864,landing+1.864,z+1.58,ink);
            if(cameraX>44.87)sign("n"+LiftMotion.levelNumber(f.car(),floor),true,44.876,landing+1.54,z+1.34,0,.31,.47,light);
        }
        if(f.landing()>=0)box(44.445,y-.032,z-.942,44.721,y+.009,z+.942,0x929d9d);
        // Raised panel, two independently selectable floor keys and the
        // matching labels. The ray hit uses these same local centres.
        double bz=z+LiftMotion.CABIN_BUTTON_Z;
        box(41.582,y+.99,bz-.234,41.683,y+1.81,bz+.234,ink);
        for(int k=0;k<2;k++){
            double by=y+(k==0?LiftMotion.BUTTON_2_Y:LiftMotion.BUTTON_3_Y);
            boolean here=f.landing()==k&&!f.moving();
            int tone=here?0x75dbb2:f.moving()&&(f.ascending()==(k==1))?0xffc774:0xdfe7df;
            box(41.683,by-.131,bz-.133,LiftMotion.CABIN_BUTTON_X,by+.131,bz+.133,tone);
            if(cameraX>LiftMotion.CABIN_BUTTON_X)sign("n"+LiftMotion.levelNumber(f.car(),k),true,
                    LiftMotion.CABIN_BUTTON_X+.003,by,bz,0,.153,.185,ink);
        }
        // Display on the rear wall, facing the boarding passenger.
        box(41.583,y+2.16,z-.62,41.65,y+2.64,z+.62,ink);
        if(cameraX>41.66){
            sign("n"+LiftMotion.levelNumber(f.car(),y<.5*(LiftMotion.storey(f.car(),0)+LiftMotion.storey(f.car(),1))?0:1),true,41.662,y+2.40,z+.21,0,.243,.35,0x7ef4dc);
            if(f.moving())for(int j=0;j<5;j++){
                double a=y+2.4+(j-2)*(f.ascending()?.044:-.044),w=.155-.031*j;
                box(41.65,a,z-.20-w,41.67,a+.044,z-.20+w,0x6ff4ba);
            }
        }
    }
    private void liftDoors(double x,double y,double z,double slide,boolean cabin) {
        for(int d:new int[]{-1,1}){
            // Slide into the door pockets, clipping the hidden outer ends.
            double a=z+d*.94*slide,b=z+d*Math.min(1.50,.94+.94*slide);
            double u=Math.min(a,b),v=Math.max(a,b);
            box(x,y+.018,u,x+.055,y+2.55,v,cabin?0xa0adb3:0xbac6c9);
            box(x-.005,y+.018,a-.012,x+.061,y+2.54,a+.012,0x394e5e);
            double q=a+.29*d;
            box(x-.006,y+1.47,q-.104,x+.063,y+1.93,q+.104,0x375565);
            box(x-.008,y+1.504,q-.079,x+.066,y+1.896,q+.079,0x7fa3b0);
        }
    }
    private void stations(Frame f){
        if(!platforms)return;
        concourse(f);
        // Keep the lane feedback local to the player. Neighbours can be in different states.
        if(lane==0&&Math.abs(cameraX-70.6)<46 && Math.abs(cameraZ)<45){
            int lamp=GateLight.light();
            for(int side:new int[]{-1,1}){
                double z=side*1.48;
                box(70.806,1.25,z-.055,70.842,3.59,z+.055,lamp);
            }
            box(70.885,3.811,-1.56,70.913,3.88,1.56,lamp);
        }
        for(int end=0;end<(active.shuttle?3:2);end++)for(int i=0;i<8;i++){
            Basis b=bays[end][i];
            double x=b.x-eyeX,y=b.y-eyeY,z=b.z-eyeZ;
            double d=x*x+y*y+z*z;
            windowBays[end][i]=false;
            if(d>RANGE*RANGE || !out.visible(b.x,b.y,b.z,17,18))continue;
            windowBays[end][i]=d<106*106;
            local(b);
            boolean here=here(f,end);
            double open=here?Stations.opening(bayDwell(f,end)):0;
            int light=here?(open>=.999 && bayDwell(f,end)>=60?0x26f6a1:open>0?0xffb22c:0xf46151):0xef5140;
            if(lane==1){
                // Reuse only the platform-edge components. The island already has a canopy and a stairwell.
                var kit=stock.kit.get(i==0?"low":i==7?"high":"bay");
                for(var p:d>91*91?kit.far():kit.near()){
                    if(p.x0()<1.68||p.x1()>2.09||p.y0()<1||p.y1()>3.70)continue;
                    box(p.x0(),p.y0(),p.z0(),p.x1(),p.y1(),p.z1(),p.color());
                }
                box(1.70,.8,-12.75,1.858,1.11,12.75,0x9cabb4);
            }else if((end==0||active.shuttle) && (i==3||i==4)){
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
            if(end==1&&!active.shuttle)for(int j=-1;j<=1;j+=2){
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
                    if(end==0||active.shuttle)continue; // Origin labels are already in Terminal.EAST.
                    var glyph=labels.signs.get("n"+(8-i));
                    int[] runs=glyph.spans();
                    for(int k=0;k<runs.length;k+=3){
                        double a=pos+.133-.022*runs[k],c=pos+.133-.022*runs[k+2],u=3.37+.021*runs[k+1];
                        point(u,1.14,a,-1);point(u+.021,1.14,a,-1);point(u+.021,1.14,c,-1);point(u,1.14,c,-1);
                    }
                }
            }
            if(d<53*53&&lane==0){
                String name=active.shuttle?"station"+end:end==0?"A":"B";
                if(end==1&&!active.shuttle){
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
    private void screen(int d,double l,double r,float u,float v,float U,float V){
        double a=d*.643*(1-l/80.),b=d*.643*(1-r/80.),z=d*8.237;
        texturePoint(a,2.947,z,-1,u,V);texturePoint(b,2.947,z,-1,U,V);
        texturePoint(b,3.161,z,-1,U,v);texturePoint(a,3.161,z,-1,u,v);
    }
    private void information(Frame f,boolean head){
        var fleet=out.fleet();
        int slot=PassengerInfo.start(f.legTick(),f.legDuration());
        if(f.dwell()>0)slot=fleet==null?PassengerInfo.SPEED:PassengerInfo.HERE;
        if(slot!=PassengerInfo.SPEED){
            PassengerInfo.Stop stop=fleet==null
                ?PassengerInfo.station(PassengerInfo.destination(f.route().shuttle,f.second(),f.reverse(),lane))
                :PassengerInfo.station(fleet.route,fleet.motion(currentTrain).station());
            double elapsed=slot==PassengerInfo.HERE?
                Math.floorMod(-fleet.motion(currentTrain).waiting(),PassengerInfo.LENGTH):f.legTick()-slot;
            // Paint the panel separately: both writing systems can be shorter
            // than its aperture, especially during a stop.
            for(int d=-1;d<=1;d+=2)if(!(d==1&&head)&&d*cameraZ<8.237)
                box(-.656,2.94,d*8.243-.002,.656,3.165,d*8.243+.002,0x0b1119);
            out.beginMarquee();
            for(int side=-1;side<=1;side+=2){
                if((side==1&&head)||side*cameraZ>=8.237)continue;
                int d=side;
                Marquee.draw(slot,stop,elapsed,(l,r,u,v,U,V)->screen(d,l,r,u,v,U,V));
            }
        }else{
            int tile=PassengerInfo.speedTile(f.dwell()>0?0:f.kmh());
            float u=(tile%1024)/1024f,v=(tile/1024*30+2)/2048f;
            out.beginInfo();
            for(int d=-1;d<=1;d+=2)if(!(d==1&&head)&&d*cameraZ<8.237)
                screen(d,0,160,u,v,u+160/1024f,v+26/2048f);
        }
        out.endTrack();
    }
    private void train(Frame frame, boolean firstPerson) {
        double nose = (frame.inCab()||frame.rideAlong()>=0) && firstPerson
                ? alignNose(frame, eyeX, eyeY, eyeZ) : frame.nose();
        var train = stock.get(frame.variant());
        // Use the same physical indexing for platforms, carriages and the two mirrored cabs.
        double left=nose-(frame.reverse()?0:204);
        for (int i=0; i<8; i++) {
            double s=left+12.75+i*25.5;
            Pose p=active.car(s,17.5);
            double d2=distanceSquared(p);
            windowCars[i]=null;
            if (d2>RANGE*RANGE || !out.visible(p.x(),p.y(),p.z(),15,15))continue;
            // An observer should never see an empty coach embedded in uncut terrain.
            // Keep the occupied train intact, including the view through a gangway.
            if(!frame.inCab() && frame.rideAlong()<0 && !coachReady(s-12.75,s+12.75)
                    && !containsEye(carFrameAt(s)))continue;
            if(d2<115*115)windowCars[i]=p;
            boolean head=i==0||i==7;
            local(new Basis(p,i<4));
            int seatDirection=Seating.facing(8-i,frame.reverse());
            if(head)shell(frame,d2,i==(frame.reverse()?7:0));
            var mesh=train.car(i);
            if(d2<24*24){
                out.beginSeats();
                for(var chair:mesh.seats(seatDirection))for(var seat:chair.level(cameraX,cameraZ)){
                    if(!seat.visible(cameraX,cameraY,cameraZ))continue;
                    float[] v=seat.v();
                    for(int j=0;j<20;j+=5)texturePoint(v[j],v[j+1],v[j+2],seat.rgb(),v[j+3],v[j+4]);
                }
                out.endTrack();
                int table=frame.table(lane,8-i);
                Tray.draw(tableVertices,mesh.seats(seatDirection),head,table,frame.tableSeat(lane,8-i),
                        seatDirection,cameraX,cameraY,cameraZ);
                fittings(head?Cabin.HEAD:Cabin.COACH,11);
            }
            for(var part:d2<24*24?mesh.near(seatDirection):d2<76*76?mesh.middle(seatDirection):mesh.far()){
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
                information(frame,head);
            }
            // End doors use the physical route axis. Coach 04 faces the opposite
            // way to coach 05, but each interior partition is 8.37 m from centre.
            if(d2<45*45)for(int end=-1;end<=1;end+=2)if(Stations.gate(i,end)){
                local(new Basis(p,end<0));
                vestibule(frame.opening(lane,i,end),8-i,8-i-end);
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
                gangway();
            }
        }
    }

    private static final int SEAL=0x1a3343, ALUMINIUM=0xb8c9cf;
    private double localRange2(double z){
        double dy=cameraY-2.2,dz=cameraZ-z;
        return cameraX*cameraX+dy*dy+dz*dz;
    }

    // Mirrored fixed trim on the vestibule and bridge.
    private void half(int side,double x,double y,double z,double X,double Y,double Z,int c){
        if(x>=X)return;
        if(side<0)box(-X,y,z,-x,Y,Z,c);
        else box(x,y,z,X,Y,Z,c);
    }
    // The entire panel translates into the +X pocket, to the passenger's
    // left when looking out of a saloon. The local basis flips at the other end.
    private static final double JAMB=.46, TRAVEL=.94, STILE=.042;
    private static final double PANE_BASE=1.509, PANE_TOP=2.772;
    private void leafPart(double shift,double x,double y,double z,double X,double Y,double Z,int c){
        x+=shift;
        X=Math.min(X+shift,JAMB);
        if(x<X)box(x,y,z,X,Y,Z,c);
    }
    // A vertical decal or pane viewed from either side. Clip the trailing edge
    // at the pocket without stretching the marking or moving its centre.
    private void leafFace(double shift,double x,double y,double X,double Y,double depth,int argb){
        x+=shift;
        X=Math.min(X+shift,JAMB);
        if(x>=X)return;
        boolean inside=cameraZ<8.37;
        double z=8.37+(inside?-depth:depth);
        double a=inside?X:x,b=inside?x:X;
        point(a,y,z,argb);point(b,y,z,argb);point(b,Y,z,argb);point(a,Y,z,argb);
    }
    private void saloonDoor(double open,boolean near){
        double shift=TRAVEL*open;
        if(shift>=2*JAMB)return;
        double edge=JAMB-STILE;
        // One continuous kick plate with a brushed sill, one window and two
        // perimeter stiles. No mullion at the centre of the clear opening.
        leafPart(shift,-JAMB,1.12,8.349,JAMB,1.485,8.391,0xe6e8e4);
        leafPart(shift,-JAMB,1.485,8.348,-edge,2.843,8.392,SEAL);
        leafPart(shift,edge,1.485,8.348,JAMB,2.843,8.392,SEAL);
        leafPart(shift,-edge,1.485,8.348,edge,PANE_BASE,8.392,SEAL);
        leafPart(shift,-edge,PANE_TOP,8.348,edge,2.843,8.392,SEAL);
        leafFace(shift,-edge,2.085,edge,2.17,.007,0xffdeeaed);
        if(!near)return;
        leafPart(shift,-JAMB,1.12,8.346,-.447,2.843,8.394,0x152431);
        leafPart(shift,-.447,1.485,8.347,-.432,2.843,8.393,ALUMINIUM);
        leafPart(shift,.432,1.485,8.347,.447,2.843,8.393,ALUMINIUM);
        leafPart(shift,-.447,1.12,8.347,JAMB,1.249,8.393,0xa6b7c0);
        leafFace(shift,-edge,2.062,edge,2.076,.007,0xff3676a9);
        leafFace(shift,-.092,2.118,.054,2.137,.011,0xff245876);
        for(int k=0;k<6;k++){
            double x=.041+.009*k,h=.034-.005*k;
            leafFace(shift,x,2.1275-h,x+.009,2.1275+h,.011,0xff245876);
        }
    }
    private void vestibule(double open,int coach,int next){
        double r=localRange2(8.37);
        if(r>33*33)return;
        int status=open<=0?0x69a0be:open<1?0xffb13f:0x4debb5;
        box(-.462,2.843,8.324,.462,2.928,8.441,SEAL);
        saloonDoor(open,r<=11*11);
        if(r<14*14){
            fittings(Cabin.END,11);
            fittings(coach>next?Cabin.WATER:Cabin.WASH,11);
        }
        if(r>11*11)return;
        for(int side=-1;side<=1;side+=2){
            if(cameraZ<8.324||cameraZ>8.441) {
                // Flush LED strips retain their own colour on both faces.
                int led=0xff000000|status;
                double z=cameraZ<8.324?8.32:8.445;
                double x=.126*side,X=.403*side;
                if((cameraZ<z)==(side>0)){double t=x;x=X;X=t;}
                point(x,2.865,z,led);point(X,2.865,z,led);
                point(X,2.905,z,led);point(x,2.905,z,led);
            }
            half(side,.511,1.114,8.331,.531,3.314,8.425,0xe6edf0);
        }
        box(-.088,2.851,8.292,.088,2.921,8.464,0x102332);
        box(-.036,2.865,8.286,.036,2.907,8.47,0x345265);
        box(-.009,2.875,8.281,.009,2.894,8.475,status);
        // The fixed floor guide and door label remain visible when the leaf retracts.
        box(-.46,1.109,8.286,.46,1.119,8.482,0xc9d7db);
        box(-.46,1.117,8.351,.46,1.121,8.389,0x475867);
        if(cameraZ<8.31||cameraZ>8.45){
            double x=cameraZ<8.31?-.746:.746;
            box(x-.196,2.404,8.318,x+.196,2.561,8.43,0x294e6a);
            sign("autoDoor",false,x,2.483,8.374,.059,.331,.104,0xf2f8fb);
        }
        if(cameraZ>8.45){
            box(-.461,2.934,8.431,.461,3.143,8.456,0x193956);
            sign("car"+coach,false,0,3.038,8.459,.001,.618,.155,0xe2fbff);
        }
        bridgeEntry(next);
    }

    private void bridgeEntry(int next){
        // Short silver trim and the illuminated number at the actual car end.
        box(-.385,3.119,12.169,.385,3.295,12.222,0x2b3136);
        if(cameraZ<12.16)sign("car"+next,false,0,3.209,12.165,.001,.537,.128,0xffe3aa);
    }

    private void gangway(){
        // The exterior bellows stay behind the smooth inner panels.
        box(-1.21,.88,-.286,-.506,3.22,.286,0x313133);
        box(.506,.88,-.286,1.21,3.22,.286,0x313133);
        box(-.51,.88,-.40,.51,1.11,.40,0x54575a);
        box(-.51,3.13,-.286,.51,3.22,.286,0x303439);
        if(localRange2(0)>12*12)return;
        box(-.468,1.108,-.37,.468,1.119,.37,0x838483);
        for(int j=-3;j<=3;j++){
            double z=j*.071;
            for(int side:new int[]{-1,1})half(side,.555,.926,z-.017,1.224,3.224,z+.017,0x4d5155);
            box(-.55,3.145,z-.017,.55,3.224,z+.017,0x4d5155);
        }
    }

    // Separate, thin glass surfaces. Small spans keep sorting local at oblique camera angles.
    private void pane(double x,double y,double z,double Y,double Z,int c) {
        if(cameraX<x){double t=z;z=Z;Z=t;}
        point(x,y,Z,c);point(x,y,z,c);point(x,Y,z,c);point(x,Y,Z,c);
    }
    private void passageGlass(double open){
        if(localRange2(8.37)>33*33)return;
        double edge=JAMB-STILE;
        leafFace(TRAVEL*open,-edge,PANE_BASE,edge,PANE_TOP,0,0x6731576a);
    }
    private double distanceToTerminal(){
        double x=eyeX-terminal.x,z=eyeZ-terminal.z;
        return x*x+z*z;
    }
    private TerminalSkin facade(){
        Terminal current=Terminal.at(currentSite,active.shuttle);
        if(facade==null||facade.terminal!=current)facade=new TerminalSkin(current);
        return facade;
    }
    private void facadeFace(TerminalSkin skin,int id,int side,double depth,int color){
        var face=skin.rect(id,side);
        var slices=skin.fragments(id,side,face);
        if(slices==null)planeRect(side,depth,face,color);
        else for(var r:slices)planeRect(side,depth,r,color);
    }
    private void planeRect(int side,double p,SurfaceUnion.Rect q,int c){
        double u=q.l(),v=q.b(),U=q.r(),V=q.t();
        switch(side){
            case 0 -> {point(p,v,u,c);point(p,v,U,c);point(p,V,U,c);point(p,V,u,c);}
            case 1 -> {point(p,v,U,c);point(p,v,u,c);point(p,V,u,c);point(p,V,U,c);}
            case 2 -> {point(u,p,v,c);point(U,p,v,c);point(U,p,V,c);point(u,p,V,c);}
            case 3 -> {point(u,p,V,c);point(U,p,V,c);point(U,p,v,c);point(u,p,v,c);}
            case 4 -> {point(U,v,p,c);point(u,v,p,c);point(u,V,p,c);point(U,V,p,c);}
            case 5 -> {point(u,v,p,c);point(U,v,p,c);point(U,V,p,c);point(u,V,p,c);}
            default -> throw new IllegalArgumentException("face direction");
        }
    }
    private void glazing(Frame frame){
        if(terminal!=null&&distanceToTerminal()<330*330){
            local(terminal);
            facade().glass.draw(paneCut,cameraX,cameraY,cameraZ);
        }
        if(platforms&&!(active instanceof Circuit.Path))for(int e=0;e<(active.shuttle?3:2);e++)for(int i=0;i<8;i++){
            var b=bays[e][i];
            if(!windowBays[e][i])continue;
            local(b);
            double open=here(frame,e)?Stations.opening(bayDwell(frame,e)):0;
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
            double pitch=(head?11.25:16.90)/n;
            for(int side:new int[]{-1,1}){
                for(int j=0;j<n;j++){
                    double z=-8.45+j*pitch;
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
            for(int end=-1;end<=1;end+=2)if(Stations.gate(i,end)){
                local(new Basis(p,end<0));
                passageGlass(frame.opening(lane,i,end));
            }
        }
    }

    private Basis carFrameAt(double at){
        return new Basis(active.at(active instanceof Circuit.Path?at:Math.clamp(at,0,active.length())),false);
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
    private boolean atStation(double s){
        if(out.fleet()!=null)return Circuit.yard(s);
        return s<=204||s>=active.length()-204||Math.abs(s-active.length()*.5)<=102;
    }
    private final class Section {
        final int index;
        final double start, end;
        final Pose mid;
        Basis[] samples,slabs;
        boolean inView;
        int finished;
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
            // Three 8/3 m slab meshes and two 4 m bridge spans share one clearance test.
            finished=0;
            for(int offset=0;start+offset<end;offset+=8)
                if(active instanceof Circuit.Path?
                    out.window().turnReady(start+offset,Math.min(end,start+offset+8)):
                    out.window().ready(lane,start+offset,Math.min(end,start+offset+8)))finished|=1<<(offset/8);
            if(finished==0){inView=false;return;}
            if(slabs==null){
                // The last fraction is clipped at the route end. Three adjacent station tracks
                // also stop at chainage 204. This is a half-module, outside the rolling route.
                int n=(int)Math.ceil((end-start)/PermanentWay.LENGTH-1e-8);
                slabs=new Basis[n+1];
                for(int j=0;j<=n;j++)slabs[j]=new Basis(active.at(j==n?end:start+j*PermanentWay.LENGTH),false);
            }
            for(int j=0;j<slabs.length-1;j++){
                if((finished&(1<<(j/3)))==0)continue;
                Basis a=slabs[j], b=slabs[j+1];
                tile(a,b,j&1,0,riding);
                if(platforms && !active.shuttle && index<7 && start+j*PermanentWay.LENGTH<204){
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
                if((finished&(1<<(j/8)))==0)continue;
                Basis a=samples[j], b=samples[Math.min(j+4, count)];
                double s=start+j;
                boolean yard=platforms && (active.shuttle?atStation(s+2):s<204);
                // Platform faces on the right and parallel tracks on the left.
                if(!yard)beam(a,b,-2.70,-1.35,2.70,-.70,0x979591);
                else beam(a,b,-2.49,-1.35,2.70,-.725,0x898a88);
                if(!yard)beam(a,b,-2.66,-.70,-2.47,.48,0xc1c4c0);
                if(!platforms || !yard&&s<active.length()-204)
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
            if (out.fleet()==null && (start==0 && (finished&1)!=0 || end==active.length() && (finished&(1<<((count-1)/8)))!=0)) {
                local(samples[start==0?0:count]);
                box(-2.7,-1.35,-.06,2.7,-.70,.06,0xa5adb0);
            }
            // Pier, catenary mast, insulator and cantilever. Fixed to the world, not the train.
            // The central mast straddles the middle two units of a full section.
            // The 12 m terminal remainder instead puts it in the first unit.
            if(active.shuttle && (count==SPAN?(finished&6)!=6:(finished&1)==0))return;
            local(new Basis(mid, false, true));
            // The first station has its own spans over the pedestrian passage (s = 78..86).
            double midS=(start+end)*.5;
            if(!platforms || (active.shuttle?!atStation(midS):midS<76||midS>88)){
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

    // Work in metres until after camera subtraction. Draw the solids first,
    // omitting their textured side, then submit all visible decals in one pass.
    private void fittings(Cabin.Section[] parts,double range){
        int count=0;
        Basis b=basis;
        for(var section:parts){
            double x=section.x(),y=section.y(),z=section.z(),r=section.radius();
            if(Math.abs(cameraZ-z)>range+r || !out.sector(
                    b.x+b.rx*x+b.ux*y+b.fx*z,b.y+b.uy*y+b.fy*z,b.z+b.rz*x+b.uz*y+b.fz*z,r))continue;
            for(var p:section.pieces()){
                double dx=cameraX-Math.clamp(cameraX,p.x(),p.X());
                double dy=cameraY-Math.clamp(cameraY,p.y(),p.Y());
                double dz=cameraZ-Math.clamp(cameraZ,p.z(),p.Z());
                if(dx*dx+dy*dy+dz*dz>range*range)continue;
                box(p.x(),p.y(),p.z(),p.X(),p.Y(),p.Z(),p.rgb(),p.side());
                if(p.facing(cameraX,cameraY,cameraZ))panels[count++]=p;
            }
        }
        if(count==0)return;
        out.beginCabin();
        for(int i=0;i<count;i++)cabinPanel(panels[i]);
        out.endTrack();
    }

    // Order corners bottom left, bottom right, top right, top left as seen
    // from outside each face. Text on opposite bulkheads must remain readable.
    private void cabinPanel(Cabin.Piece p){
        double x=p.x(),y=p.y(),z=p.z(),X=p.X(),Y=p.Y(),Z=p.Z();
        float u=p.u(),v=p.v(),U=p.U(),V=p.V();
        int c=0xffffffff;
        switch(p.side()){
            case NORTH -> {
                texturePoint(X,y,z,c,u,V);texturePoint(x,y,z,c,U,V);
                texturePoint(x,Y,z,c,U,v);texturePoint(X,Y,z,c,u,v);
            }
            case SOUTH -> {
                texturePoint(x,y,Z,c,u,V);texturePoint(X,y,Z,c,U,V);
                texturePoint(X,Y,Z,c,U,v);texturePoint(x,Y,Z,c,u,v);
            }
            case WEST -> {
                texturePoint(x,y,z,c,u,V);texturePoint(x,y,Z,c,U,V);
                texturePoint(x,Y,Z,c,U,v);texturePoint(x,Y,z,c,u,v);
            }
            case EAST -> {
                texturePoint(X,y,Z,c,u,V);texturePoint(X,y,z,c,U,V);
                texturePoint(X,Y,z,c,U,v);texturePoint(X,Y,Z,c,u,v);
            }
            case UP -> {
                texturePoint(x,Y,Z,c,u,V);texturePoint(X,Y,Z,c,U,V);
                texturePoint(X,Y,z,c,U,v);texturePoint(x,Y,z,c,u,v);
            }
            case DOWN -> {
                texturePoint(x,y,z,c,u,V);texturePoint(X,y,z,c,U,V);
                texturePoint(X,y,Z,c,U,v);texturePoint(x,y,Z,c,u,v);
            }
            case NONE -> throw new IllegalStateException("Untextured panel");
        }
    }

    /** Emit only sides facing the eye. Use doubles until the camera translation has cancelled. */
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb) {
        box(x,y,z,X,Y,Z,rgb,Side.NONE);
    }
    private void box(double x,double y,double z,double X,double Y,double Z,int rgb,Side textured) {
        if (cameraX < x && textured!=Side.WEST) {
            int c=shade(rgb, .81);
            point(x,y,z,c); point(x,y,Z,c); point(x,Y,Z,c); point(x,Y,z,c);
        } else if (cameraX > X && textured!=Side.EAST) {
            int c=shade(rgb, .89);
            point(X,y,Z,c); point(X,y,z,c); point(X,Y,z,c); point(X,Y,Z,c);
        }
        if (cameraY < y && textured!=Side.DOWN) {
            int c=shade(rgb, .55);
            point(x,y,z,c); point(X,y,z,c); point(X,y,Z,c); point(x,y,Z,c);
        } else if (cameraY > Y && textured!=Side.UP) {
            int c=0xff000000 | rgb;
            point(x,Y,Z,c); point(X,Y,Z,c); point(X,Y,z,c); point(x,Y,z,c);
        }
        if (cameraZ < z && textured!=Side.NORTH) {
            int c=shade(rgb, .71);
            point(X,y,z,c); point(x,y,z,c); point(x,Y,z,c); point(X,Y,z,c);
        } else if (cameraZ > Z && textured!=Side.SOUTH) {
            int c=shade(rgb, .91);
            point(x,y,Z,c); point(X,y,Z,c); point(X,Y,Z,c); point(x,Y,Z,c);
        }
    }

    private static int shade(int color, double multiplier) {
        return 0xff000000 | ((int)((color>>16 & 255)*multiplier)<<16)
                | ((int)((color>>8 & 255)*multiplier)<<8) | (int)((color & 255)*multiplier);
    }

    private void texturePoint(double x,double y,double z,int c,float u,float v){
        Basis b=basis;
        out.tex((float)((b.x-eyeX)+b.rx*x+b.ux*y+b.fx*z),
                (float)((b.y-eyeY)+b.uy*y+b.fy*z),
                (float)((b.z-eyeZ)+b.rz*x+b.uz*y+b.fz*z),c,u,v);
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
