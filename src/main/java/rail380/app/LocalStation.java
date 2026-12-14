package rail380.app;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Original branch-station architecture in the route tangent frame; +x faces the forecourt. */
public final class LocalStation {
    private LocalStation() {}

    public static final double PLATFORM_Y = 1.11, BRIDGE_Y = 8.50;
    public static final double PLATFORM_EDGE = 1.84, OTHER_EDGE = -16.84;
    public static final double PLATFORM_END = 102, GATE_WIDTH = 1.50;
    public static final double PITCH=25.5, GAP=11.18;
    private static final double EAST_STAIR=14.75, WEST_STAIR=-21.25;
    private static final double STAIR_HALF_WIDTH=1.85, LIM=-2.65, STAIR_START=-20.65;
    private static final int RISERS=18;
    private static final int STONE=0x6E6860, IVORY=0xE4DFCF, WHITE=0xF3EEE1, BEAM=0x553730,
            WOOD=0x89584A, BRONZE=0xA58151, CREAM=0xF9E9BB, GRANITE=0x969087,
            FLOOR=0xA9AAA4, BOARD=0x182630, GLAZING=0x66848A, SAFETY=0xEABB47,
            STRIP=0xE9DFCA, PANEL=0xDFD5C2, WATER=0x487786;
    public enum Terrain { PLAIN, HILLS, WATER, FOREST }
    public enum Form { LONG_HIP, SPLIT_WINGS, GABLE_HALL, THREE_PAVILIONS }
    public enum Part { WALKABLE, STAIR, WALL, COLUMN, ROOF, EAVE, GLASS,
        SCREEN, RAILING, MARKING, LIGHT, FURNITURE, LANDSCAPE, SIGN, CHECKPOINT }
    public enum Spot { FORECOURT, ENTRY, SECURITY, TICKET, WAITING, VALIDATE, EXIT, NETWORK_MAP,
        NAME_SIGN, DEPARTURES, SERVICE_DESK, TOILET, PLATFORM_0, PLATFORM_1, GALLERY }
    public enum Walk { ACCESS, ENTRY_TO_HALL, HALL_TO_EAST, EAST_TO_WEST, WEST_TO_EXIT, PUBLIC_GALLERY }
    public record Point(double x,double y,double z) {}
    /** Exact union of static station boxes, including piles, in local track coordinates. */
    public record Bounds(double x0,double y0,double z0,double x1,double y1,double z1) {}
    /** Site-specific natural terrain clearance, not a foundation or rail-shaped collider.
     * Heights are relative to the rail datum; floor is inclusive like the shape bottom. */
    public record Clearance(double x0,double z0,double x1,double z1,double floor,double top) {}
    public record Design(String title,String description,double approachX) {}
    public record Room(String use,Point threshold,Point inside) {}

    public record Box(double x0,double y0,double z0,double x1,double y1,double z1,
                      int rgb,boolean solid,Part part) {
        public boolean intersects(double x,double y,double z,double X,double Y,double Z) {
            return x < x1 && X > x0 && y < y1 && Y > y0 && z < z1 && Z > z0;
        }
    }
    /** platform=0 is the forecourt side. car=0..7 uses increasing local z on both sides. */
    public record Gap(int platform,int car,int side,double z,double x,double width) {}
    /** Text plane: horizontal normal, dimensions, and a key; the station name is supplied by routing. */
    public record Sign(Spot spot,Point center,int normalX,int normalZ,double width,double height,String text) {}
    public record Layout(int index,Terrain terrain,Form form,List<Box> boxes,List<Gap> screenGaps,
                         Map<Spot,Point> anchors,List<Sign> signs,Map<Walk,List<Point>> walks,
                         Bounds bounds,List<Clearance> clearances,Design design,List<Room> rooms) {
        public Point anchor(Spot spot) { return anchors.get(spot); }
        public List<Point> walk(Walk route) { return walks.get(route); }
    }

    public static Layout build(int stationIndex,Terrain terrain) {
        return new Builder(stationIndex,Objects.requireNonNull(terrain)).build();
    }

    static final class Builder {
        final int index;
        final Terrain terrain;
        final Form form;
        final int tile, trim, stone;
        final double front, half, shoulder, roofY,edge;
        final Design design;
        final List<Clearance> clearances=new ArrayList<>();
        final List<Room> rooms=new ArrayList<>();
        final List<Box> boxes=new ArrayList<>();
        final List<Gap> gaps=new ArrayList<>(28);
        final List<Sign> signs=new ArrayList<>();
        final Map<Spot,Point> anchors=new EnumMap<>(Spot.class);
        final Map<Walk,List<Point>> walks=new EnumMap<>(Walk.class);

        Builder(int index,Terrain terrain) {
            this.index=index; this.terrain=terrain;
            design=StationDistrict.design(index); edge=design.approachX();
            int flavor=Math.floorMod(index,5);
            form=Form.values()[Math.floorMod(index,4)];
            front=39+flavor*.85;
            half=23+Math.floorMod(index*3,5)*1.1;
            shoulder=half-8;
            roofY=10.8+(form==Form.GABLE_HALL?.9:0);
            tile=switch(terrain) {
                case PLAIN -> 0x43474A; case HILLS -> 0x474241;
                case WATER -> 0x3B4B52; case FOREST -> 0x3E4943;
            };
            trim=switch(terrain) {
                case PLAIN -> 0x844638; case HILLS -> 0x72483A;
                case WATER -> 0x5A534B; case FOREST -> 0x765449;
            };
            stone=switch(terrain) {
                case PLAIN -> GRANITE; case HILLS -> 0x93877D;
                case WATER -> 0x929D9F; case FOREST -> 0x999083;
            };
        }

        Layout build() {
            platform(0,PLATFORM_EDGE,9.05,1);
            platform(1,OTHER_EDGE,-24.05,-1);
            halls();
            crossing();
            foundations();
            frontage();
            landscape();
            StationDistrict.build(this);
            access();
            installSigns();
            technicalClearance();
            double f=front;
            anchor(Spot.FORECOURT,edge-2.4,0); anchor(Spot.ENTRY,f-1,0);
            anchor(Spot.SECURITY,f-7,0); anchor(Spot.TICKET,f-5.4,-7.6);
            anchor(Spot.WAITING,22,10); anchor(Spot.VALIDATE,11.1,12.3);
            anchor(Spot.EXIT,11.2,-12.3); anchor(Spot.SERVICE_DESK,f-5.4,7.5);
            anchor(Spot.TOILET,20.1,half-3); anchor(Spot.PLATFORM_0,5.9,12.3);
            anchor(Spot.PLATFORM_1,-18.4,1.0);
            anchors.put(Spot.GALLERY,walks.get(Walk.PUBLIC_GALLERY).getLast());
            walks.put(Walk.ENTRY_TO_HALL,List.of(
                anchor(Spot.FORECOURT),anchor(Spot.ENTRY),anchor(Spot.SECURITY),
                ground(27,0),ground(26,10),anchor(Spot.WAITING)));
            walks.put(Walk.HALL_TO_EAST,List.of(
                anchor(Spot.WAITING),ground(21,12.3),anchor(Spot.VALIDATE),anchor(Spot.PLATFORM_0)));
            var cross=new ArrayList<Point>(); cross.add(anchor(Spot.PLATFORM_0));
            cross.add(ground(8,12.3)); cross.add(ground(8,-12.3)); cross.add(anchor(Spot.EXIT));
            cross.add(ground(19.0,-12.3)); cross.add(ground(19,-21.15));
            cross.add(ground(EAST_STAIR,-21.15));
            addAscent(cross,EAST_STAIR);
            cross.add(new Point(EAST_STAIR,BRIDGE_Y,0));
            cross.add(new Point(WEST_STAIR,BRIDGE_Y,0));
            addDescent(cross,WEST_STAIR);
            cross.add(ground(WEST_STAIR,-21.15)); cross.add(ground(-18.4,-21.15));
            cross.add(anchor(Spot.PLATFORM_1)); walks.put(Walk.EAST_TO_WEST,List.copyOf(cross));
            var exit=new ArrayList<Point>(); exit.add(anchor(Spot.PLATFORM_1)); exit.add(ground(-18.4,-21.15));
            exit.add(ground(WEST_STAIR,-21.15)); addAscent(exit,WEST_STAIR);
            exit.add(new Point(WEST_STAIR,BRIDGE_Y,0)); exit.add(new Point(EAST_STAIR,BRIDGE_Y,0));
            addDescent(exit,EAST_STAIR); exit.add(ground(EAST_STAIR,-21.15)); exit.add(ground(19,-21.15));
            exit.add(ground(19,-12.3)); exit.add(anchor(Spot.EXIT));
            exit.add(ground(19,-12.3)); exit.add(ground(21,-11.1)); exit.add(ground(f-1,-11.1));
            exit.add(ground(f+1,-11.1)); exit.add(ground(53,-11.1));
            exit.add(ground(53,0)); exit.addAll(walks.get(Walk.ACCESS).reversed());
            walks.put(Walk.WEST_TO_EXIT,List.copyOf(exit));
            return new Layout(index,terrain,form,List.copyOf(boxes),List.copyOf(gaps),
                      Map.copyOf(anchors),List.copyOf(signs),Map.copyOf(walks),bounds(),List.copyOf(clearances),design,List.copyOf(rooms));
        }
        private Bounds bounds(){
            double x=Double.POSITIVE_INFINITY,y=x,z=x,X=-x,Y=-x,Z=-x;
            for(Box b:boxes){
                x=Math.min(x,b.x0); y=Math.min(y,b.y0); z=Math.min(z,b.z0);
                X=Math.max(X,b.x1); Y=Math.max(Y,b.y1); Z=Math.max(Z,b.z1);
            }
            return new Bounds(x,y,z,X,Y,Z);
        }
        void clear(double x,double z,double X,double Z,double floor,double top){
            clearances.add(new Clearance(x,z,X,Z,floor,top));
        }
        void technicalClearance(){
            clear(1.84,-102,9.3,102,.18,6.6);
            clear(-24.12,-102,-16.84,102,.18,6.6);
            clear(-23.9,-3.6,17.4,3.6,8.13,12.97);
            clear(-23.93,-22.0,-18.78,-3,.73,11.76);
            clear(8.85,-half-.20,front+.2,half+.2,-.37,roofY+1.3);
            for(Box b:List.copyOf(boxes))if(b.part()==Part.ROOF&&b.x0()<=front+5.2&&b.x1()>7.0&&b.y0()>6.7)
                clear(b.x0(),b.z0(),b.x1(),b.z1(),Math.max(.65,b.y0()-.1),b.y1()+.22);
            clear(front,-half+1.9,56,half-1.9,.72,5.1);
        }
        void access(){
            var route=new ArrayList<Point>();
            route.add(new Point(edge+18,-7,0));
            final int treads=21;
            box(edge+12.6,-7.77,-7.45,edge+19.5,-7,7.45,stone,true,Part.STAIR);
            // This landing is on piers, not a requirement that the biome itself be filled.
            for(double zz:new double[]{-6.65,6.65})
                box(edge+17.48,-80,zz-.45,edge+18.38,-7.73,zz+.45,stone,true,Part.COLUMN);
            clear(edge+12.6,-7.65,edge+19.6,7.65,-7.75,-4.91);
            for(int i=0;i<treads;i++){
                double x=edge+i*.6,y=PLATFORM_Y-(PLATFORM_Y+7)*(i+1)/treads;
                box(x,y-.61,-7.12,x+.6001,y,7.12,i%4==0?GRANITE:stone,true,Part.STAIR);
                box(x+.49,y,-7,x+.56,y+.012,7,STRIP,false,Part.MARKING);
                clear(x,-7.65,x+.601,7.65,y-.60,y+2.18);
                for(int side:new int[]{-1,1}){
                    double z=side*7.21;
                    box(x,y-.75,z-.18,x+.601,y+.85,z+.18,PANEL,true,Part.RAILING);
                    box(x,y+.85,z-.21,x+.601,y+.99,z+.21,tile,true,Part.RAILING);
                }
            }
            for(double z:new double[]{-7.25,7.25})for(int i=0;i<3;i++){
                double x=edge+.4+5.65*i,y=PLATFORM_Y-(PLATFORM_Y+7)*(i*9+1)/treads;
                box(x-.34,-80,z-.33,x+.34,y+1.22,z+.33,stone,true,Part.COLUMN);
                box(x-.4,y+1.22,z-.40,x+.4,y+1.39,z+.40,tile,true,Part.LIGHT);
                box(x-.26,y+1.39,z-.26,x+.26,y+1.83,z+.26,CREAM,true,Part.LIGHT);
                box(x-.45,y+1.83,z-.45,x+.45,y+1.96,z+.45,tile,true,Part.LIGHT);
            }
            for(int i=treads-1;i>=0;i--){
                double y=PLATFORM_Y-(PLATFORM_Y+7)*(i+1)/treads;
                route.add(new Point(edge+i*.6+.31,y,0));
            }
            route.add(ground(edge-2.4,0));
            walks.put(Walk.ACCESS,List.copyOf(route));
        }
        Point anchor(Spot s){return anchors.get(s);}
        void anchor(Spot s,double x,double z){anchors.put(s,ground(x,z));}
        Point ground(double x,double z){return new Point(x,PLATFORM_Y,z);}
        double height(int step){return PLATFORM_Y+(BRIDGE_Y-PLATFORM_Y)*(step+1)/RISERS;}
        void addAscent(List<Point> p,double x) {
            for(int i=0;i<RISERS;i++)p.add(new Point(x,height(i),STAIR_START+i+.58));
        }
        void addDescent(List<Point> p,double x) {
            for(int i=RISERS-1;i>=0;i--)p.add(new Point(x,height(i),STAIR_START+i+.58));
        }
        void box(double x,double y,double z,double X,double Y,double Z,int rgb,boolean solid,Part part) {
            boxes.add(new Box(x,y,z,X,Y,Z,rgb,solid,part));
        }
        void crossBox(double a,double y,double z,double b,double Y,double Z,int rgb,boolean solid,Part p) {
            box(Math.min(a,b),y,z,Math.max(a,b),Y,Z,rgb,solid,p);
        }
        void path(double x,double z,double X,double Z) { box(x,.76,z,X,PLATFORM_Y,Z,stone,true,Part.WALKABLE); }

        void platform(int p,double edge,double outer,int direction) {
            crossBox(edge,.20,-102,outer,PLATFORM_Y,102,FLOOR,true,Part.WALKABLE);
            crossBox(edge+direction*.12,PLATFORM_Y,-101,edge+direction*.36,PLATFORM_Y+.012,101,SAFETY,false,Part.MARKING);
            crossBox(edge+direction*.39,PLATFORM_Y,-101,edge+direction*.49,PLATFORM_Y+.010,101,STRIP,false,Part.MARKING);
            var row=new ArrayList<Gap>(14);
            double gateX=edge+direction*.16;
            for(int i=0;i<8;i++) for(int side:new int[]{-1,1}) {
                if(side<0 ? i==0 : i==7)continue;
                row.add(new Gap(p,i,side,(i-3.5)*PITCH+side*GAP,gateX,GATE_WIDTH));
            }
            row.sort(Comparator.comparingDouble(Gap::z)); gaps.addAll(row);
            double prev=-102;
            for(Gap gap:row) {
                double lo=gap.z()-GATE_WIDTH*.5, hi=gap.z()+GATE_WIDTH*.5;
                screen(gateX,prev,lo);
                crossBox(gateX-.05,3.50,lo,gateX+.05,3.70,hi,BOARD,true,Part.SCREEN);
                crossBox(gateX-direction*.015,3.53,gap.z()-.12,gateX+direction*.18,3.59,gap.z()+.12,SAFETY,false,Part.LIGHT);
                prev=hi;
            }
            screen(gateX,prev,102);
            if(p==1){
                box(-24.05,PLATFORM_Y,-102,-23.88,2.28,102,WOOD,true,Part.RAILING);
            }else{
                box(8.88,PLATFORM_Y,-102,9.05,2.28,-half,WOOD,true,Part.RAILING);
                box(8.88,PLATFORM_Y,half,9.05,2.28,102,WOOD,true,Part.RAILING);
            }
            for(int k:new int[]{-1,1}) {
                double canopyA=p==0?2.56:-23.9,canopyB=p==0?9.35:-17.58;
                double center=k*(59+Math.floorMod(index,3)*3);
                box(canopyA,5.25,center-24,canopyB,5.51,center+24,tile,true,Part.ROOF);
                box(canopyA+.27,5.52,center-24.2,canopyB-.26,5.65,center+24.2,trim,true,Part.EAVE);
                double column=p==0?8.26:-23.14;
                for(int j=-2;j<=2;j++) {
                    double z=center+j*10;
                    box(column-.16,PLATFORM_Y,z-.16,column+.16,5.25,z+.16,trim,true,Part.COLUMN);
                    box(canopyA+.45,5.05,z-.18,canopyB-.45,5.24,z+.18,WOOD,true,Part.EAVE);
                    crossBox(column-direction*1.2,4.97,z-.26,column-direction*.54,5.03,z+.26,CREAM,false,Part.LIGHT);
                }
                bench(p==0?8.12:-22.79,center+2.9,direction);
            }
            // Solid end guards prevent a user stepping off a raised platform at either axial end.
            crossBox(edge,PLATFORM_Y,-102,outer,2.23,-101.84,WOOD,true,Part.RAILING);
            crossBox(edge,PLATFORM_Y,101.84,outer,2.23,102,WOOD,true,Part.RAILING);
        }
        void screen(double x,double start,double end) {
            box(x-.052,PLATFORM_Y,start,x+.052,1.26,end,BOARD,true,Part.SCREEN);
            box(x-.042,1.26,start,x+.042,3.49,end,GLAZING,true,Part.GLASS);
            box(x-.056,3.49,start,x+.056,3.70,end,BOARD,true,Part.SCREEN);
            for(double z=start+.09;z<end-.09;z+=3.9)
                box(x-.068,1.25,z-.032,x+.068,3.5,z+.032,STONE,true,Part.SCREEN);
        }
        /** The square sits 8.11 m above the demo anchor. The public flight
         * and its retaining ribs stay inside the branch 70 m broad phase.
         * Piers never excavate; only the exposed walking headroom is cleared. */
        void foundations(){
            for(int dir:new int[]{-1,1}){
                double u=dir==1?5.4:-20.4;
                box(u-2.04,-.72,-101.95,u+2.04,.20,101.95,0x928e84,true,Part.WALL);
                for(double z=-96;z<102;z+=24){
                    box(u-2.7,-1.36,z-1.7,u+2.7,-.715,z+1.7,stone,true,Part.COLUMN);
                    box(u-1.12,-80,z-1.19,u+1.12,-1.32,z+1.19,0xada9a0,true,Part.COLUMN);
                }
                double v=dir*(half-2.4);
                box(front-.05,1.11,v-.11,56,1.84,v+.11,IVORY,true,Part.RAILING);
                box(front-.08,1.84,v-.15,56.04,1.99,v+.15,tile,true,Part.RAILING);
            }
            box(9,-.37,-half,front,.76,half,0x928e84,true,Part.WALL);
            box(front,-.37,-half+2,56,.76,half-2,0x928e84,true,Part.WALL);
            for(double z:new double[]{-half+4,-7.8,7.8,half-4}){
                box(9.35,-1.13,z-.58,55.88,-.36,z+.58,0x918a7f,true,Part.WALL);
                for(double x:new double[]{11.2,25,38,53.7}){
                    box(x-1.37,-1.94,z-1.13,x+1.37,-1.12,z+1.13,stone,true,Part.COLUMN);
                    box(x-.86,-80,z-.95,x+.86,-1.92,z+.95,0xbdb4a3,true,Part.COLUMN);
                }
            }
            // At the branch spine the older courtyard balustrades stop at the
            // building-side threshold. The outer approach is built by the site plan.
            for(int side:new int[]{-1,1}){
                double a=side>0?8.4:half-2.24,b=side>0?half-2.24:8.4;
                crossBox(55.4,PLATFORM_Y,side*a,55.7,1.90,side*b,IVORY,true,Part.RAILING);
                crossBox(55.31,1.90,side*a,55.79,2.05,side*b,tile,true,Part.RAILING);
            }
        }
        /** Local craft details have their own geometry, not just palette swaps.
         * The continuous upper frieze closes the transoms over both portals. */
        void frontage(){
            double x=front+.24;
            box(x-.24,7.10,-half,x,roofY,half,IVORY,true,Part.WALL);
            box(x,7.04,-half,x+.21,7.24,half,trim,true,Part.EAVE);
            box(x,roofY-.55,-half,x+.28,roofY-.23,half,trim,true,Part.EAVE);
            box(x+.03,roofY-.24,-half,x+.29,roofY-.16,half,BRONZE,true,Part.EAVE);
            for(int side:new int[]{-1,1}){
                double mid=side*(half+5.6)/2;
                double hw=(half-8.8)/2,lo=7.46,hi=roofY-.81;
                double a=mid-hw,b=mid+hw;
                box(x,lo,a,x+.047,hi,b,0x46616a,true,Part.WALL);
                for(double y:new double[]{lo,hi})
                    box(x+.04,y-.092,a-.17,x+.23,y+.092,b+.17,tile,true,Part.EAVE);
                int bays=switch(form){case LONG_HIP->7;case SPLIT_WINGS->6;case GABLE_HALL->5;case THREE_PAVILIONS->9;};
                double unit=2*hw/bays;
                for(int i=0;i<=bays;i++){
                    double z=a+unit*i;
                    box(x+.048,lo,z-.075,x+.19,hi,z+.075,trim,true,Part.WALL);
                    if(i==bays)break;
                    double neck=switch(form){case LONG_HIP->.18;case SPLIT_WINGS->i%2==0?.39:.21;
                        case GABLE_HALL->Math.abs(i-2)*.12+.14;case THREE_PAVILIONS->i%3==1?.36:.17;};
                    double rise=(hi-lo)*neck;
                    for(double y:new double[]{lo+rise,hi-rise})
                        box(x+.04,y-.049,z+.035,x+.165,y+.049,z+unit-.035,BRONZE,true,Part.EAVE);
                    if(form!=Form.THREE_PAVILIONS||i%3!=1)
                        box(x+.04,lo+rise,z+unit*.5-.033,x+.13,hi-rise,z+unit*.5+.033,BRONZE,true,Part.EAVE);
                }
                for(int i=0;i<5;i++){
                    double z=side*(5.9+i*(half-7.9)/4);
                    box(x-.18,roofY-.75,z-.16,x+.41,roofY-.06,z+.16,trim,true,Part.EAVE);
                    box(x+.15,roofY-.43,z-.48,x+.55,roofY-.26,z+.48,BRONZE,true,Part.EAVE);
                }
                for(int k=0;k<4;k++){
                    double z=side*(5.3+.47*k);
                    box(front+3.11,7.25,z-.105,front+3.30,8.29,z+.105,BRONZE,true,Part.EAVE);
                }
            }
            // Traditional hanging station plaque, unobstructed from the stairs.
            box(front+2.65,6.82,-4.88,front+2.90,8.75,4.88,trim,true,Part.SIGN);
            for(double y:new double[]{6.83,8.73})
                box(front+2.87,y-.051,-4.91,front+3.07,y+.051,4.91,BRONZE,true,Part.EAVE);
            for(int side:new int[]{-1,1}){
                double z=side*4.78;
                box(front+.06,7.22,z-.13,front+2.93,7.50,z+.13,trim,true,Part.EAVE);
                box(front+.06,8.18,z-.13,front+2.93,8.41,z+.13,trim,true,Part.EAVE);
                box(front+2.72,7.18,Math.min(z,side*6.89),front+3.18,7.31,Math.max(z,side*6.89),trim,true,Part.EAVE);
                box(front+2.72,8.25,Math.min(z,side*6.89),front+3.18,8.37,Math.max(z,side*6.89),trim,true,Part.EAVE);
            }
            // Lit check-in pylons to either side of the arch; the two-line
            // departure clock above is visible BEFORE reaching security.
            for(double z:new double[]{-2.3,2.3}){
                box(front-6.88,2.27,z-.175,front-6.62,3.83,z+.175,0x314351,true,Part.CHECKPOINT);
                box(front-6.62,2.39,z-.109,front-6.59,3.55,z+.109,0x90d6cc,false,Part.LIGHT);
                box(front-6.74,3.78,z-.23,front-6.39,3.91,z+.23,IVORY,true,Part.CHECKPOINT);
            }
        }
        void halls() {
            path(8.86,-half,front+.2,half);
            path(front,-half+2,56,half-2);
            for(double z=-10;z<=10;z+=2)
                box(front,PLATFORM_Y,z,55.45,PLATFORM_Y+.015,z+.065,STRIP,false,Part.MARKING);
            // The +x façade has independent centred entry and off-centre exit openings.
            facade(-half,-12.8); facade(-9.4,-4.1); facade(4.1,half);
            box(front-.27,4.4,-half,front+.28,5.18,half,trim,true,Part.EAVE);
            box(front-.30,8.54,-half,front+.16,8.86,half,trim,true,Part.EAVE);
            for(double z:new double[]{-half+.6,-12.95,-9.25,-4.25,4.25,half-.6}) {
                pillar(front-.09,z,8.7);
            }
            for(double z:new double[]{-half,half}) {
                box(9,PLATFORM_Y,z-.17,front+.18,2.09,z+.17,IVORY,true,Part.WALL);
                box(9,2.09,z-.12,front+.18,6.72,z+.12,GLAZING,true,Part.GLASS);
                box(9,6.72,z-.17,front+.18,roofY,z+.17,WHITE,true,Part.WALL);
                for(double x=10;x<front;x+=4.3)pillar(x,z,roofY);
            }
            westWall(-half,-14.15);
            westWall(-10.45,10.45);
            westWall(14.15,half);
            box(8.91,4.31,-half,9.21,roofY,-3.04,WHITE,true,Part.WALL);
            box(8.91,4.31,3.04,9.21,roofY,half,WHITE,true,Part.WALL);
            box(8.91,4.31,-3.04,9.21,7.99,3.04,WHITE,true,Part.WALL);
            box(8.91,10.78,-3.04,9.21,roofY,3.04,WHITE,true,Part.WALL);
            // Narrow side portal trims, around the exits, not inside the player route.
            for(double z:new double[]{-14.15,-10.45,10.45,14.15})
                box(8.74,PLATFORM_Y,z-.10,9.38,4.31,z+.10,trim,true,Part.COLUMN);
            buildRoof();
            // Concourse fixtures and off-axis queues.
            counter(front-4.2,-9.7,-6.25); counter(front-4.2,6.1,9.6);
            for(double z:new double[]{-2.3,2.3}) {
                box(front-8.6,PLATFORM_Y,z-.34,front-6.6,2.18,z+.34,BOARD,true,Part.CHECKPOINT);
                box(front-8.6,2.18,z-.34,front-6.6,2.27,z+.34,BRONZE,true,Part.CHECKPOINT);
            }
            for(double z:new double[]{11.1,13.7}) {
                box(10.5,PLATFORM_Y,z-.13,11.5,2.12,z+.13,BOARD,true,Part.CHECKPOINT);
                box(11.03,2.12,z-.13,11.42,2.22,z+.13,BRONZE,false,Part.LIGHT);
            }
            for(double z:new double[]{6,16.1,19.4}) { bench(24,z,1); bench(28.5,z,-1); }
            for(double z:new double[]{-8.2,-5.2})bench(24,z,1);
            // Small two-room public facility. Two staggered returns block direct views from the hall.
            double t=half;
            box(16.65,PLATFORM_Y,t-6,16.88,4.18,t,PANEL,true,Part.WALL);
            box(23.65,PLATFORM_Y,t-6,23.88,4.18,t,PANEL,true,Part.WALL);
            box(16.65,PLATFORM_Y,t-6,18.65,4.18,t-5.8,PANEL,true,Part.WALL);
            box(21.4,PLATFORM_Y,t-6,23.88,4.18,t-5.8,PANEL,true,Part.WALL);
            box(19.05,PLATFORM_Y,t-1.75,19.22,4.18,t,IVORY,true,Part.WALL);
            box(21.25,PLATFORM_Y,t-1.75,21.42,4.18,t,IVORY,true,Part.WALL);
            box(16.65,4.18,t-6,23.87,4.39,t,STONE,true,Part.ROOF);
            for(double z=-15;z<=15;z+=5){
                box(25,roofY-.62,z-.12,front-3.2,roofY-.39,z+.12,BEAM,true,Part.EAVE);
                box(28,roofY-.73,z-.19,front-6.5,roofY-.61,z+.19,CREAM,false,Part.LIGHT);
            }
        }
        void pillar(double x,double z,double y) {
            box(x-.38,PLATFORM_Y,z-.38,x+.38,1.52,z+.38,STONE,true,Part.COLUMN);
            box(x-.25,1.52,z-.25,x+.25,y,z+.25,trim,true,Part.COLUMN);
            box(x-.46,y-.28,z-.44,x+.46,y+.13,z+.44,BEAM,true,Part.EAVE);
        }
        void westWall(double a,double b) {
            box(8.94,PLATFORM_Y,a,9.24,1.79,b,IVORY,true,Part.WALL);
            box(8.97,1.79,a,9.21,4.31,b,GLAZING,true,Part.GLASS);
        }
        void facade(double a,double b) {
            box(front-.20,PLATFORM_Y,a,front+.20,2.01,b,WHITE,true,Part.WALL);
            box(front-.15,2.01,a,front+.19,4.39,b,GLAZING,true,Part.GLASS);
            box(front-.17,5.18,a,front+.17,7.13,b,GLAZING,true,Part.GLASS);
            box(front-.18,7.13,a,front+.18,roofY,b,WHITE,true,Part.WALL);
            for(double z=a+1.2;z<b-.5;z+=2.05) {
                box(front-.22,2.01,z-.042,front+.23,4.4,z+.042,BEAM,true,Part.WALL);
            }
        }
        void counter(double x,double a,double b) {
            box(x-.43,PLATFORM_Y,a,x+.44,2.14,b,STONE,true,Part.FURNITURE);
            box(x-.66,2.14,a-.1,x+.64,2.25,b+.1,WOOD,true,Part.FURNITURE);
            box(x+.11,2.26,a+.61,x+.26,3.23,b-.61,GLAZING,true,Part.GLASS);
        }
        void bench(double x,double z,int face) {
            box(x-.42,PLATFORM_Y,z-1.03,x+.42,1.38,z+1.03,STONE,true,Part.FURNITURE);
            box(x-.49,1.38,z-1.30,x+.49,1.63,z+1.30,WOOD,true,Part.FURNITURE);
            crossBox(x+face*.32,1.63,z-1.28,x+face*.50,2.16,z+1.28,WOOD,true,Part.FURNITURE);
        }
        void buildRoof() {
            // Continuous dark decking backs the terraced tile geometry and closes the hip ends.
            box(8.73,roofY-.12,-half-.20,front+.48,roofY+.025,half+.20,tile,true,Part.ROOF);
            switch(form) {
                case LONG_HIP -> {
                    roof(7.55,front+2,-half-1.3,half+1.3,roofY,3.65,true);
                    roof(13.5,front-3,-shoulder,shoulder,roofY+2.59,3.2,true);
                }
                case SPLIT_WINGS -> {
                    roof(7.66,front+.9,-half-1.55,half+1.55,roofY,2.30,false);
                    roof(10.4,front+1.8,-half-1.72,-8.1,roofY+.52,3.2,true);
                    roof(10.4,front+1.8,8.1,half+1.72,roofY+.52,3.2,true);
                    roof(8.22,front+2.2,-9.5,9.5,roofY+1.90,3.55,true);
                }
                case GABLE_HALL -> {
                    roof(7.65,front+1.55,-half-1.7,half+1.7,roofY,4.15,false);
                    roof(front-6,front+3.2,-10,10,roofY+1.1,3.95,true);
                    for(double z:new double[]{-half-.7,half+.7})gable(9,front,z,roofY,3.85);
                }
                case THREE_PAVILIONS -> {
                    roof(7.42,front+.98,-half-1.1,half+1.1,roofY,1.8,false);
                    roof(16,front+1.9,-half-.65,-6.3,roofY+1.04,3.25,true);
                    roof(16,front+1.9,6.3,half+.65,roofY+1.04,3.25,true);
                    roof(9.2,front+2.65,-8.2,8.2,roofY+2.25,3.75,true);
                }
            }
            // Human-scale outward eaves; prominent brackets are set on columns rather than floating.
            double low=5.26+Math.floorMod(index,3)*.18;
            roof(front-.34,front+5.1,-half+1,half-1,low,1.51,true);
            for(double z:new double[]{-half+2,-13.4,-8.85,-4.75,4.75,11.6,half-2}){
                pillar(front+3.98,z,low+.16);
                for(int k=0;k<3;k++)
                    box(front+3.47-k*.14,low-.60+k*.19,z-.25-k*.075,front+4.49+k*.14,low-.39+k*.19,z+.25+k*.075,BRONZE,true,Part.EAVE);
            }
            for(double z:new double[]{-7.8,7.8}){
                box(front+3.05,low-.65,z-.21,front+3.44,low-.15,z+.21,trim,true,Part.LIGHT);
                box(front+3.09,low-.91,z-.16,front+3.40,low-.62,z+.16,CREAM,true,Part.LIGHT);
            }
        }
        void gable(double x,double X,double z,double y,double rise){
            for(int i=0;i<8;i++){
                double r=i/16.0;
                box(x+(X-x)*r,y+i*rise/8,z-.18,X-(X-x)*r,y+(i+1)*rise/8,z+.18,
                        i%2==1?WHITE:IVORY,true,Part.WALL);
            }
        }
        /** Broad scalloped eave, shaped hip corners and a raised ridge with end caps. */
        void roof(double x,double X,double a,double b,double y,double rise,boolean hip) {
            double w=X-x, depth=b-a, halfW=w*.5;
            double inset=Math.min(depth*.21,w*.20);
            final int n=10;
            // A roof segment spans its own height change, so adjacent slopes have no daylight slits.
            for(int i=0;i<n;i++){
                double t=i/(double)n, u=(i+1)/(double)n;
                double step=y+rise*(.32*t+.68*t*t);
                double top=y+rise*(.32*u+.68*u*u)+.10;
                double s=hip?inset*t:0;
                int shade=(i%3==1)?tile+0x030303:tile;
                box(x+halfW*t,step,a+s,x+halfW*u+.04,top,b-s,shade,true,Part.ROOF);
                box(X-halfW*u-.04,step,a+s,X-halfW*t,top,b-s,shade,true,Part.ROOF);
                if(hip){
                    double q=step+.05, A=a+s, B=b-s;
                    box(x+halfW*u-.04,q,A,X-halfW*u+.04,top+.05,A+Math.max(.22,inset/n+.015),shade,true,Part.ROOF);
                    box(x+halfW*u-.04,q,B-Math.max(.22,inset/n+.015),X-halfW*u+.04,top+.05,B,shade,true,Part.ROOF);
                }
            }
            box(x-.04,y-.11,a-.07,x+.24,y+.09,b+.07,BRONZE,true,Part.EAVE);
            box(X-.24,y-.11,a-.07,X+.04,y+.09,b+.07,BRONZE,true,Part.EAVE);
            double c=(x+X)/2, s=hip?inset*.93:0;
            box(c-.18,y+rise-.05,a+s,c+.18,y+rise+.34,b-s,BEAM,true,Part.EAVE);
            for(double z:new double[]{a+s,b-s}) {
                box(c-.23,y+rise+.34,z-.2,c+.23,y+rise+.61,z+.2,BRONZE,true,Part.EAVE);
            }
            if(hip){
                for(int j=0;j<3;j++)for(double e:new double[]{x,X})for(double z:new double[]{a,b}){
                    double cx=e+(e==x?1:-1)*j*.28, cz=z+(z==a?1:-1)*j*.31;
                    double q=y+(.28-.088*j);
                    box(cx-.15,q,cz-.19,cx+.15,q+.22,cz+.19,trim,true,Part.EAVE);
                }
            }
        }
        void crossing() {
            // Bridge floor is the lowest object over the running rails (y=8.18).
            box(-23.64,8.18,-2.78,17.12,BRIDGE_Y,2.8,STONE,true,Part.WALKABLE);
            box(-23.64,10.82,-2.99,17.18,11.07,2.99,WOOD,true,Part.EAVE);
            roof(-23.76,17.3,-3.25,3.25,11.07,.83,true);
            rail(-23.64,17.12,2.55);
            rail(-23.64,WEST_STAIR-STAIR_HALF_WIDTH,-2.73);
            rail(WEST_STAIR+STAIR_HALF_WIDTH,EAST_STAIR-STAIR_HALF_WIDTH,-2.73);
            rail(EAST_STAIR+STAIR_HALF_WIDTH,17.12,-2.73);
            box(-23.66,BRIDGE_Y,-2.78,-23.46,9.73,2.8,WOOD,true,Part.RAILING);
            box(16.99,BRIDGE_Y,-2.78,17.17,9.73,2.8,WOOD,true,Part.RAILING);
            for(double x=-23.35;x<17;x+=3.3){
                box(x-.10,9.71,2.53,x+.10,10.83,2.73,BEAM,true,Part.COLUMN);
                if(Math.abs(x-EAST_STAIR)>1.95&&Math.abs(x-WEST_STAIR)>1.95)
                    box(x-.10,9.71,-2.76,x+.10,10.83,-2.56,BEAM,true,Part.COLUMN);
            }
            for(double x:new double[]{EAST_STAIR,WEST_STAIR}) {
                for(int i=0;i<RISERS;i++){
                    double start=STAIR_START+i;
                    // Open underside gives the exit its independent grade-separated route beneath the flight.
                    box(x-STAIR_HALF_WIDTH,Math.max(.76,height(i)-.46),start,x+STAIR_HALF_WIDTH,height(i),start+1.000001,stone,true,Part.STAIR);
                    box(x-STAIR_HALF_WIDTH+.14,height(i),start+.04,x+STAIR_HALF_WIDTH-.14,height(i)+.015,start+.11,STRIP,false,Part.MARKING);
                    for(double side:new double[]{-1,1}){
                        double edge=x+side*STAIR_HALF_WIDTH;
                        box(edge-.10,Math.max(.85,height(i)-.66),start,edge+.10,height(i)+.98,start+1.0,WOOD,true,Part.RAILING);
                    }
                }
                for(double end:new double[]{-19.7,-4.2}) for(double side:new double[]{-1,1}) {
                    double edge=x+side*STAIR_HALF_WIDTH;
                    int riser=Math.max(0,Math.min(RISERS-1,(int)(end-STAIR_START)));
                    box(edge-.17,PLATFORM_Y,end-.18,edge+.17,height(riser),end+.18,trim,true,Part.COLUMN);
                }
                for(double z:new double[]{-21,-13,-5}){
                    if(x==WEST_STAIR)
                        box(x-2.34,PLATFORM_Y,z-.15,x-2.05,10.88,z+.15,trim,true,Part.COLUMN);
                }
                if(x==WEST_STAIR) {
                    box(x-2.44,10.88,-21.75,x+2.23,11.13,-2.7,tile,true,Part.ROOF);
                    box(x-2.58,11.13,-21.9,x+2.35,11.29,-2.7,trim,true,Part.EAVE);
                }
            }
        }
        void rail(double x,double X,double z){
            box(x,BRIDGE_Y,z,X,BRIDGE_Y+.19,z+.17,STONE,true,Part.RAILING);
            box(x,BRIDGE_Y+.19,z+.018,X,9.61,z+.14,GLAZING,true,Part.GLASS);
            box(x,9.61,z-.024,X,9.73,z+.195,WOOD,true,Part.RAILING);
        }
        void landscape() {
            // Each landscape changes its actual focal geometry, not just its paint.
            for(int k:new int[]{-1,1}){
                double z=k*(half-6);
                double a=z-2.5,b=z+2.5;
                switch(terrain){
                    case PLAIN -> {
                        bench(51,z,1);
                        box(49,PLATFORM_Y,a,49.25,2.01,b,WHITE,true,Part.LANDSCAPE);
                        for(int i=0;i<4;i++){
                            double q=a+.35+i*1.15;
                            box(48.1,2.01,q,49.55,2.24,q+.72,BRONZE,true,Part.LANDSCAPE);
                        }
                    }
                    case HILLS -> {
                        for(int i=0;i<5;i++){
                            double dz=a+.32+i*.82,x=50.8+Math.floorMod(i*3+index,4)*.6;
                            box(x-.66,PLATFORM_Y,dz-.42,x+.65,1.53+Math.floorMod(i+index,4)*.37,dz+.68,stone,true,Part.LANDSCAPE);
                        }
                        box(49.95,2.18,z-.12,53.9,2.36,z+.13,BRONZE,true,Part.LANDSCAPE);
                    }
                    case WATER -> {
                        box(50,PLATFORM_Y,a,55.35,1.34,b,STONE,true,Part.LANDSCAPE);
                        box(50.23,1.34,a+.19,55.13,1.36,b-.19,WATER,false,Part.LANDSCAPE);
                        box(52.25,1.36,a-.14,53.10,1.65,b+.25,WOOD,true,Part.LANDSCAPE);
                        for(double x:new double[]{52.24,53.08})
                            box(x,1.65,a+.1,x+.10,2.18,b-.1,trim,true,Part.RAILING);
                    }
                    case FOREST -> {
                        box(50.3,PLATFORM_Y,a,54.8,1.51,b,STONE,true,Part.LANDSCAPE);
                        for(int i=0;i<6;i++){
                            double x=50.75+i*.64,q=z+(Math.floorMod(i*3+index,5)-2)*.41,t=3.5+(i%3)*.59;
                            box(x-.052,1.51,q-.055,x+.052,t,q+.055,0x63764D,true,Part.LANDSCAPE);
                            box(x-.29,t-.41,q-.28,x+.50,t+.04,q+.23,0x526942,true,Part.LANDSCAPE);
                        }
                    }
                }
            }
        }
        void installSigns() {
            for(double z:new double[]{-3.65,3.65}){
                box(front+2.72,6.0,z-.10,front+2.92,8.68,z+.10,BEAM,true,Part.EAVE);
                box(front-9.18,5.58,z-.05,front-9.10,roofY,z+.05,BEAM,true,Part.EAVE);
            }
            sign(Spot.NAME_SIGN,front+2.93,7.78,0,1,0,9.1,1.75,"");
            sign(Spot.DEPARTURES,front-9.12,5.05,0,1,0,8.4,1.22,"列车信息");
            sign(Spot.NETWORK_MAP,front-5.25,3.45,-9.8,0,1,4.05,1.85,"环线导览");
            sign(Spot.TICKET,front-3.27,3.80,-7.82,-1,0,3.5,.82,"售票");
            sign(Spot.SERVICE_DESK,front-3.27,3.80,7.79,-1,0,3.5,.82,"服务台");
            sign(Spot.SECURITY,front-6.51,3.64,0,1,0,4.64,.49,"安全检查");
            sign(Spot.WAITING,25,4.05,10.8,1,0,3.0,.71,"候车区");
            sign(Spot.VALIDATE,11.2,3.43,12.3,1,0,2.75,.64,"检票口");
            sign(Spot.EXIT,10.14,3.53,-12.3,-1,0,2.75,.64,"出站");
            sign(Spot.TOILET,20,3.79,half-6.08,0,-1,2.4,.65,"卫生间");
            sign(Spot.PLATFORM_0,6.9,4.99,50,0,1,2.0,.74,"1站台");
            sign(Spot.PLATFORM_1,-21,4.99,50,0,1,2.0,.74,"2站台");
        }
        void sign(Spot s,double x,double y,double z,int nx,int nz,double w,double h,String text){
            Point p=new Point(x,y,z);
            signs.add(new Sign(s,p,nx,nz,w,h,text));
            anchors.putIfAbsent(s,p);
            double a=nx==0?w*.5:.05,b=nz==0?w*.5:.05;
            box(x-a,y-h*.5,z-b,x+a,y+h*.5,z+b,BOARD,true,Part.SIGN);
        }
    }
}
