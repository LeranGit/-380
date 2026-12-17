package rail380.app;

import java.util.ArrayList;
import java.util.List;
import rail380.app.LocalStation.*;

final class SpatialStation {
    private static final int INK=0x243B47, SLATE=0x527476, CELADON=0x729D93, RICE=0xE7D7BC, CLAY=0xAD6D52, PAPER=0xFFDCA2;
    private static final double U=-11.69;
    private final LocalStation.Builder b;
    private SpatialStation(LocalStation.Builder b){this.b=b;}
    static Design design(int index){
        return switch(index){
            case 5->new Design("清川水镜地宫","穿过水镜月门与水上长街下到折光穹顶下的地宫；两侧实阶分别上行到站台，街东石阶可登阙楼。",168);
            case 6->new Design("龙眠承云楼","双线穿过楼群下层；旅客可从东塔拾阶，经架空观车廊走到西侧退台俯瞰列车。",171);
            case 15->new Design("朱阙莲华台","由阶梯下水院，绕莲池拾级而上；朱阙上看一圈莲瓣环抱天光。",193);
            case 18->new Design("新城青花里","车站嵌进青花窑市的中层；下到拱窑看灯，上到跨街瓷廊远望瓶峰。",195);
            default->RealmStation.design(index,StationDistrict.design(index));
        };
    }
    static boolean underground(int index){return index==5;}
    static boolean upper(int index){return index==6||index==15||index==18;}
    static void under(LocalStation.Builder b){new SpatialStation(b).underground();WaterGate.build(b);}
    static void above(LocalStation.Builder b){new SpatialStation(b).above();}
    static boolean coreRoof(LocalStation.Builder b){
        if(!upper(b.index))return false;
        new SpatialStation(b).stackedExchange();
        return true;
    }
    private void box(double a,double y,double z,double c,double Y,double Z,int color,Part p){
        box(a,y,z,c,Y,Z,color,true,p);
    }
    private void box(double a,double y,double z,double c,double Y,double Z,int color,boolean solid,Part p){
        if(c>a+.0001&&Y>y+.0001&&Z>z+.0001)b.box(a,y,z,c,Y,Z,color,solid,p);
    }
    private void floor(double a,double z,double c,double Z,double y,int rgb){
        box(a,y-.38,z,c,y,Z,rgb,Part.WALKABLE);
        b.clear(a,z,c,Z,y-.39,y+2.2);
    }
    private Point at(double x,double y,double z){return new Point(x,y,z);}
    private static Point f(double x,double z){return new Point(x,U,z);}
    private static Point g(double x,double z){return new Point(x,1.11,z);}
    private void lamp(double x,double z,double y,int rgb){
        box(x-.23,y,z-.23,x+.23,y+.25,z+.23,rgb,Part.LIGHT);
        box(x-.34,y+.24,z-.34,x+.34,y+.36,z+.34,INK,Part.EAVE);
    }
    private void wall(double x,double z,double X,double Z,double bottom,double top,int rgb){
        box(x,bottom,z,X,top,Z,rgb,Part.WALL);
    }
    private void coping(double x,double z,double X,double Z,double y,int rgb){
        box(x,y-.026,z,X,y+.12,Z,rgb,Part.EAVE);
    }
    private void grove(double x,double y,double z,double scale){
        box(x-.10*scale,y,z-.10*scale,x+.10*scale,y+1.65*scale,z+.10*scale,0x6E523E,Part.LANDSCAPE);
        for(int k=0;k<3;k++){
            double d=(.88-.19*k)*scale,q=(k-1)*.13*scale;
            box(x-d,y+scale*(1.07+k*.31),z+q-d*.66,x+d,y+scale*(1.63+k*.31),z+q+d*.66,
                k==0?0x415A4E:k==1?0x59765D:0x789578,Part.LANDSCAPE);
        }
    }
    private void stoneBand(double x,double z,double X,double Z,double floor,double height,boolean front){
        // Recessed masonry courses are another mass in the solid assembly,
        // not a repeated transparently painted façade image.
        int colors[]={0xA9947B,0xC6A985,0x9A7A61,0xD1BA9A};
        for(int k=0;k<7;k++){
            double y=floor+height*k/7.0;
            double j=k%2==0?.10:.02;
            int c=colors[(k+(front?0:2))&3];
            box(x-j,y,z-j,X+j,y+height/7+.014,Z+j,c,Part.WALL);
        }
    }
    private void underground(){
        b.platform(0,LocalStation.PLATFORM_EDGE,9.05,1);
        b.platform(1,LocalStation.OTHER_EDGE,-24.05,-1);
        b.clear(1.84,-102,9.3,102,.18,6.6);b.clear(-24.12,-102,-16.84,102,.18,6.6);
        for(double x:new double[]{5.7,-20.0})for(double z:new double[]{-90,-65,-41,26,50,74,96}){
            wall(x-.86,z-.93,x+.86,z+.93,-80,.20,SLATE);
        }
        // Street terrace and 4.69 m descent. Roof over basement is a
        // continuous street-grade diaphragm except its actual stair wells.
        floor(90,-12,110,12,-7,RICE);
        floor(95,10,104,28,-7,CELADON);
        switch(b.terrain){
            case PLAIN -> {
                box(96.2,-7,24.1,100.3,-6.51,25.05,SLATE,Part.FURNITURE);
                coping(96.13,24.04,100.38,25.12,-6.52,CLAY);
            }
            case WATER -> {
                box(95.35,-7,22.9,101.2,-6.71,26.83,INK,Part.LANDSCAPE);
                box(95.58,-6.71,23.16,100.98,-6.65,26.61,0x4D8F9E,false,Part.LANDSCAPE);
            }
            case FOREST -> {
                box(96.25,-7,23.22,100.27,-6.57,26.66,SLATE,Part.LANDSCAPE);
                for(double q:new double[]{97.2,98.8,99.65}){
                    wall(q-.08,24.77,q+.08,24.96,-6.57,-4.68,CLAY);
                    box(q-.54,-5.34,24.14,q+.55,-4.66,25.34,0x586F53,Part.LANDSCAPE);
                }
            }
            case HILLS -> {
                for(int j=0;j<3;j++)wall(96.02+j*.38,22.68+j*.62,100.22-j*.42,26.93-j*.60,-7,-6.55+j*.47,SLATE);
            }
        }
        floor(108,2,116,7,-7,RICE);
        floor(90,-20,102,-10,-7,RICE);
        wall(89,-19.01,112,-18.78,-7,-6.22,SLATE);
        wall(89,17.79,101.60,18.02,-7,-6.22,SLATE);
        wall(103.0,17.79,112,18.02,-7,-6.22,SLATE);
        floor(8,-19.5,75,19.65,U,SLATE);
        floor(-30,-3.6,15,3.6,U,SLATE);
        floor(-30,-14.7,-24.4,20.0,U,SLATE);
        floor(11.14,-14.55,16.4,19.6,U,SLATE);
        for(double z:new double[]{-19.35,19.45})wall(8,z-.21,75,z+.21,U,-6.92,INK);
        // Wall at the rail-gallery throat leaves >6 m and the stair opening.
        for(double[] z:new double[][]{{-19.52,-3.62},{3.62,19.58}})
            wall(8.03,z[0],8.44,z[1],U,-6.96,INK);
        for(double z:new double[]{-3.59,3.59}){
            wall(-24.5,z-.14,8.40,z+.14,U,-7.57,INK);
            coping(-24.6,z-.18,8.58,z+.18,-8.18,CELADON);
        }
        // Close the remote line of sight with its own masonry end. A
        // shallow lining preserves the actual turning lane x=-29.45.
        wall(-30,-14.64,-29.905,20.25,U-.38,1.07,INK);
        for(int row=0;row<8;row++){
            double y=U+.37+row*.49;
            box(-29.908,y,-4.22,-29.824,y+.41,4.19,
                row%3==0?SLATE:row%3==1?0x335763:0x416774,Part.WALL);
        }
        for(double y:new double[]{U+.89,U+3.43})
            box(-29.86,y,-4.14,-29.814,y+.082,4.17,CLAY,Part.EAVE);
        for(double q:new double[]{-2.89,2.86})
            box(-29.86,U+1.39,q-.33,-29.801,U+2.24,q+.33,PAPER,Part.LIGHT);
        b.clear(-30.04,-14.67,-29.67,20.34,U-.43,1.23);
        b.clear(-30,-3.55,8.9,3.55,U-.43,-7.40);
        b.clear(-29.84,-14.68,-24.36,20.22,U-.42,2.57);
        b.clear(11.13,-14.68,16.31,20.12,U-.42,2.61);
        b.clear(8,-19.66,75.22,19.78,U-.43,-6.85);
        box(-25.08,-7.64,-3.7,8.89,-7.10,3.70,INK,Part.ROOF);
        // Keep true light wells - at the departure hall and near both
        // vertical connections - rather than representing skylights as signs.
        box(8,-7.52,-19.57,11.14,-7,19.64,INK,Part.ROOF);
        box(16.46,-7.52,-19.58,35.0,-7,19.61,INK,Part.ROOF);
        box(35,-7.52,-19.56,57.5,-7,-5.51,INK,Part.ROOF);
        box(35,-7.52,5.51,57.5,-7,19.54,INK,Part.ROOF);
        box(57.5,-7.52,-19.51,75.0,-7,19.54,INK,Part.ROOF);
        // A glass ridge physically springs from street level and lifts
        // the visible ceiling above the public square. Two opaque stone
        // end drums frame the daylight instead of leaving opening-as-sky.
        for(double x:new double[]{35.08,57.48}){
            wall(x-.43,-5.70,x+.44,-4.78,-7.08,-2.62,SLATE);
            wall(x-.43,4.78,x+.44,5.70,-7.08,-2.62,SLATE);
            for(int i=0;i<7;i++){
                double q=-5.38+i*1.54,y=-5.36+Math.sin((i+.5)/7*Math.PI)*2.83;
                wall(x-.16,q,x+.16,q+.15,-7.16,y,CLAY);
            }
        }
        for(int k=0;k<11;k++){
            double a=-5.63+k*1.025,c=a+1.045,t=(k+.5)/11.0;
            double y=-6.99+4.49*Math.sin(t*Math.PI);
            box(34.85,y,a,57.73,y+.16,c,k%2==0?CELADON:RICE,Part.GLASS);
            box(34.75,y-.18,a-.048,57.84,y+.055,a+.059,k%3==0?CLAY:INK,Part.EAVE);
            if(k<10){
                double next=-6.99+4.49*Math.sin((k+1.5)/11.0*Math.PI);
                box(34.875,Math.min(y,next)-.025,c-.041,57.704,Math.max(y,next)+.164,c+.032,CELADON,Part.GLASS);
            }
        }
        for(double q:new double[]{-5.75,5.75}){
            wall(34.98,q-.24,57.53,q+.24,-7.19,-6.22,SLATE);
            for(double x=36.1;x<57.5;x+=4.13)lamp(x,q,-7.29,PAPER);
            for(int i=0;i<3;i++)
                coping(34.86,q-.34-i*.12,57.65,q+.34+i*.12,-6.16+i*.17,i==2?CLAY:CELADON);
        }
        b.clear(34.61,-6.05,57.96,6.10,-7.50,-1.98);
        // 水云沉璧: layered celadon discs rise out of dark stone, under
        // a strong daylight axis. The hollow bronze ring and projecting
        // ripples are real shapes with a clear perimeter on all sides.
        box(40.68,U,-9.76,45.49,U+.45,-4.83,INK,Part.LANDSCAPE);
        box(40.83,U+.43,-9.60,45.25,U+.56,-4.99,CELADON,Part.EAVE);
        wall(42.34,-8.18,43.93,-6.38,U+.52,U+1.06,SLATE);
        double yc=U+2.28,zc=-7.37;
        for(int i=0;i<20;i++){
            double t=i*Math.PI/10.0,v=(i+1)*Math.PI/10.0;
            double y0=yc+1.54*Math.sin(t),y1=yc+1.54*Math.sin(v);
            double z0=zc+2.30*Math.cos(t),z1=zc+2.30*Math.cos(v);
            box(42.74,Math.min(y0,y1)-.127,Math.min(z0,z1)-.14,43.15,Math.max(y0,y1)+.12,Math.max(z0,z1)+.14,
                i%5==0?PAPER:i%2==0?CLAY:CELADON,Part.LANDSCAPE);
        }
        for(int j=0;j<6;j++){
            double r=1.92-j*.295, y=U+1.19+j*.29;
            box(41.8+j*.13,y,zc-r,44.22-j*.13,y+.13,zc+r,j%2==0?CELADON:SLATE,Part.LANDSCAPE);
        }
        for(double w:new double[]{-9.4,-5.29})lamp(42.86,w,U+.62,PAPER);
        for(double u:new double[]{22.71,27.15}){
            // Partial eaves above the west end: frame the stair doors without
            // cutting their gradient or replacing the daylight aperture.
            box(u-.12,U+3.52,-18.93,u+.24,U+3.75,18.93,CLAY,Part.EAVE);
            for(double v:new double[]{-11.5,11.5})lamp(u,v,U+3.15,PAPER);
        }
        for(double x=23;x<=61;x+=8.1){
            for(double q:new double[]{-15.25,14.65}){
                // Travertine end ribs repeat structural roof spans, not floor
                // supports; cyan lights receive separate colored edge caps.
                wall(x-.10,q-.23,x+.10,q+.23,U,-7.53,SLATE);
                coping(x-.18,q-.33,x+.19,q+.33,-7.75,CLAY);
            }
            for(double lateral:new double[]{-18.95,18.95}){
                coping(x-.82,lateral-.12,x+.83,lateral+.12,U+.47,CLAY);
                coping(x-.89,lateral-.19,x+.89,lateral+.19,U+3.40,CELADON);
            }
        }
        // The entry and wet-surface lip are separate levels. Enclosing
        // retaining walls continue below the tread; no slope enters the tracks.
        floor(72.2,-3.67,75,3.67,U,SLATE);
        var down=new ArrayList<Point>();
        down.add(at(96,-7,0));
        for(int i=0;i<12;i++){
            double x=90-i*1.25, y=-7+(U+7)*(i+1)/12;
            box(x-1.25,y-.43,-3.42,x+.003,y,3.42,RICE,Part.STAIR);
            b.clear(x-1.27,-3.63,x+.025,3.62,y-.47,y+2.28);
            for(double z:new double[]{-3.55,3.55}){
                wall(x-1.25,z-.13,x+.001,z+.13,U-.44,y+.80,SLATE);
                coping(x-1.25,z-.18,x+.009,z+.18,y+.81,CELADON);
            }
            down.add(at(x-.625,y,0));
        }
        down.add(f(72.5,0));
        // Three facade masses function as rain/surface access rather than a
        // literal imitation of a pavilion: folded blue tiles, a raised light
        // rim, a lateral stone seat set into the entry retaining walls.
        wall(88.6,-3.69,96.42,-3.25,-7,-3.76,SLATE);
        wall(88.6,3.25,96.42,3.69,-7,-3.76,SLATE);
        for(int j=0;j<7;j++){
            double z=-4.1+j*1.18, y=-3.76+(j<4?j:6-j)*.198;
            box(86.2,y,z,97.9,y+.22,z+1.19,j%2==0?INK:SLATE,Part.ROOF);
        }
        b.clear(86.08,-4.34,98.08,4.36,-7.16,-2.92);
        wall(97,13.2,101,14.1,-7,-6.52,SLATE);
        coping(96.96,13.17,101.06,14.15,-6.52,CLAY);
        lamp(100,17.7,-6.06,PAPER);
        // Ground-level skylight terrace stays accessible from street.
        floor(57.2,-23,88,-19.65,-7,SLATE);
        floor(87,-23,97,-17.9,-7,RICE);

        // Street perimeter of the crystal skylight remains open. Stone
        // supports and low copper lips mark the route without making a tower
        // on top of the actual underground station.
        for(double q:new double[]{-7.12,7.38}){
            floor(34.72,q-2.25,57.65,q+2.26,-7,SLATE);
            for(double x:new double[]{35.8,40.6,47.05,54.7}){
                box(x-1.37,-7,q-.86,x+1.36,-6.62,q+.86,CELADON,Part.LANDSCAPE);
                if(x<38||x>53)grove(x,-6.57,q,.85);
                else lamp(x,q,-6.28,PAPER);
            }
        }
        for(double q:new double[]{-4.98,4.98}){
            stoneBand(89.42,q-.82,96.23,q+.82,-7,1.06,q>0);
            wall(90.21,q-.24,96.3,q+.24,-5.95,-3.45,CLAY);
            for(int row=0;row<4;row++)coping(86.03+row*.4,q-.32-row*.25,98.16-row*.5,q+.32+row*.25,
                                             -3.64+row*.15,row%2==0?INK:CELADON);
        }
        // A manned gate has exactly one controlled opening at x65.5.
        wall(65.38,-19.3,65.68,-1.83,U,-7.55,INK);
        wall(65.38,1.83,65.68,19.3,U,-7.55,INK);
        wall(65.38,-1.86,65.68,1.86,U+2.71,-7.55,INK);
        for(double z:new double[]{-4.98,5.05}){
            box(67.89,U,z-.84,68.64,U+.66,z+.84,RICE,Part.FURNITURE);
            box(67.79,U+.64,z-.91,68.75,U+.79,z+.91,CLAY,Part.FURNITURE);
            lamp(69.32,z,U+2.94,PAPER);
        }
        for(double x:new double[]{18,25,32,40.4,47.8,55.7,61.7,69.8})for(double z:new double[]{-2.8,11.9}){
            lamp(x,z,U+3.42,PAPER);
        }
        for(double q:new double[]{-8.86,8.87}){
            box(18.12,U+3.62,q-.11,64.75,U+3.75,q+.11,CLAY,Part.EAVE);
            box(18.19,U+3.59,q-.055,64.70,U+3.63,q+.055,PAPER,false,Part.LIGHT);
        }
        for(double row:new double[]{10.85,16.1})for(double x:new double[]{43.6,54.2,58.4}){
            // Keep the entire bench, but no longer across the restroom entry.
            double q=x==43.6&&row>15?18.47:row;
            box(x-.91,U,q-.52,x+.91,U+.34,q+.52,INK,Part.FURNITURE);
            box(x-1.0,U+.34,q-.59,x+1.0,U+.51,q+.59,CLAY,Part.FURNITURE);
        }
        wall(37.6,14.2,42.2,14.47,U,U+2.4,SLATE);
        wall(37.6,18.1,42.2,18.35,U,U+2.4,SLATE);
        box(37.55,U+2.45,14.16,42.28,U+2.61,18.4,SLATE,Part.ROOF);
        for(double x:new double[]{10.1,27.2,39.4,51.3,61.1})for(double z:new double[]{-3.4,3.4}){
            box(x-.28,U+2.98,z-.33,x+.28,U+3.09,z+.33,CELADON,false,Part.LIGHT);
            box(x-.043,U+.001,z-.13,x+.043,U+.018,z+.13,PAPER,false,Part.MARKING);
        }
        for(double x:new double[]{29.1,40.4,54.8,59.8}){
            box(x-.21,U+3.59,-19.1,x+.21,U+3.80,-6.1,CLAY,Part.EAVE);
            box(x-.21,U+3.59,6.1,x+.21,U+3.80,19.1,CLAY,Part.EAVE);
            for(int i=0;i<7;i++){
                double z0=6.2+i*1.71,z1=z0+1.72;
                double h=U+3.56-(i/7.)*(i/7.)*.89;
                for(double sign:new double[]{-1,1}){
                    double j=Math.min(sign*z0,sign*z1),k=Math.max(sign*z0,sign*z1);
                    box(x-.16,h,j,x+.16,h+.19,k,0xC0A580,Part.EAVE);
                }
            }
        }
        for(double q:new double[]{-18.93,18.93}){
            box(20.32,U+.25,q-.29,64.9,U+.61,q+.29,0xC09F82,Part.WALL);
            box(20.43,U+.65,q-.24,64.82,U+1.47,q+.24,0x7A9E8B,Part.WALL);
            for(double x=22.06;x<63.0;x+=6.91){
                box(x-.77,U+.89,q-.30,x+.81,U+1.31,q+.30,0xD9B783,Part.WALL);
                box(x-.45,U+.82,q-.33,x+.45,U+1.37,q+.33,0xA86249,Part.WALL);
            }
        }
        var east=rise(13.72);
        var west=rise(-27.2);
        floor(11.29,17.98,16.06,22.55,1.11,RICE);
        floor(-29.64,17.98,-23.65,22.56,1.11,RICE);
        floor(8.88,17.98,16.05,22.55,1.11,RICE);

        b.anchors.put(Spot.FORECOURT,at(96,-7,0));
        b.anchors.put(Spot.ENTRY,f(72.5,0)); b.anchors.put(Spot.SECURITY,f(65.5,0));
        b.anchors.put(Spot.TICKET,f(69.3,-5)); b.anchors.put(Spot.WAITING,f(50.6,8.85));
        b.anchors.put(Spot.VALIDATE,f(42.5,2.70)); b.anchors.put(Spot.EXIT,f(49.2,-10));
        b.anchors.put(Spot.SERVICE_DESK,f(69.3,5));b.anchors.put(Spot.TOILET,f(39.2,16));
        b.anchors.put(Spot.PLATFORM_0,g(5.9,20.3)); b.anchors.put(Spot.PLATFORM_1,g(-18.4,20.3));
        b.anchors.put(Spot.GALLERY,at(102.3,-7,18.3));
        b.walks.put(Walk.ACCESS,List.copyOf(down));
        b.walks.put(Walk.ENTRY_TO_HALL,List.of(f(72.5,0),f(65.5,0),f(53.6,0),f(50.6,4),f(50.6,8.85)));
        var toward=new ArrayList<Point>(List.of(f(50.6,8.85),f(47,6),f(42.5,2.70),f(17.3,0),f(17.3,-14.4),f(13.72,-14.44)));
        toward.addAll(east);toward.addAll(List.of(g(13.72,20.3),g(5.9,20.3)));
        b.walks.put(Walk.HALL_TO_EAST,List.copyOf(toward));
        var cross=new ArrayList<Point>(List.of(g(5.9,20.3),g(13.72,20.3)));
        cross.addAll(east.reversed());cross.addAll(List.of(f(13.72,-14.44),f(17.3,-14.44),f(17.3,0),f(-29.45,0),f(-29.45,-14.44),f(-27.2,-14.44)));
        cross.addAll(west);cross.addAll(List.of(g(-27.2,20.3),g(-18.4,20.3)));
        b.walks.put(Walk.EAST_TO_WEST,List.copyOf(cross));
        var exit=new ArrayList<Point>(List.of(g(-18.4,20.3),g(-27.2,20.3)));
        exit.addAll(west.reversed());exit.addAll(List.of(f(-27.2,-14.44),f(-29.45,-14.44),f(-29.45,0),f(14,0),f(47.0,0),f(49.2,-10),f(55.4,-10),f(59.0,0),f(72.5,0)));
        exit.addAll(down.reversed());
        b.walks.put(Walk.WEST_TO_EXIT,List.copyOf(exit));
        b.walks.put(Walk.STREET_TERRACE,List.of(at(96,-7,0),at(102.3,-7,0),at(102.3,-7,18.3)));
        b.walks.put(Walk.PUBLIC_GALLERY,b.walks.get(Walk.STREET_TERRACE));

        b.sign(Spot.NAME_SIGN,97.96,-4.62,0,1,0,8.2,1.05,"");
        b.sign(Spot.NAME_SIGN,72.7,U+2.75,0,1,0,6.9,.70,"");
        b.sign(Spot.SECURITY,65.76,U+2.47,0,1,0,3.31,.39,"安全检查");
        b.sign(Spot.TICKET,69.93,U+1.65,-5,1,0,2.72,.49,"售票");
        b.sign(Spot.WAITING,52.6,U+2.87,8.85,1,0,3.21,.53,"候车区");
        b.sign(Spot.DEPARTURES,59.35,U+3.13,0,1,0,8.4,1.02,"列车信息");
        b.sign(Spot.VALIDATE,44.3,U+2.51,2.7,1,0,2.51,.49,"检票口");
        b.sign(Spot.EXIT,50.2,U+2.21,-10,-1,0,2.51,.48,"出站方向");
        b.sign(Spot.NETWORK_MAP,72.44,U+1.59,-4.11,0,1,4.40,1.80,"环线导览");
        b.sign(Spot.SERVICE_DESK,69.93,U+1.64,5,1,0,2.73,.53,"服务台");
        // Board underside 1.97 m above the floor, not at eye/shoulder height.
        b.sign(Spot.TOILET,42.46,U+2.17,16,1,0,2.65,.40,"卫生间");
        b.sign(Spot.PLATFORM_0,6.60,4.14,50,0,1,3.4,.71,"1站台");
        b.sign(Spot.PLATFORM_1,-21.10,4.14,50,0,1,3.4,.71,"2站台");
    }
    /** Two flights share an actual subterranean crossing, below all train
     * swept volumes. treads are exactly 0.40 m and have solid fall guards. */
    private List<Point> rise(double x){
        var r=new ArrayList<Point>();
        boolean east=x>0;
        for(int i=0;i<32;i++){
            double z=-14+i,y=U+.40*(i+1);
            box(x-1.82,y-.44,z,x+1.83,y,z+1.0002,(i%4==0?RICE:SLATE),Part.STAIR);
            b.clear(x-2.01,z-.02,x+2.04,z+1.02,y-.48,y+2.3);
            // Break rail only at a real landing where users at y=U can
            // turn toward the crossing. They never turn through the treads.
            for(double p:new double[]{x-1.86,x+1.87}){
                if(!east&&p>x&&Math.abs(z)<3.75)continue;
                box(p-.075,y-.46,z,p+.075,y+.93,z+1.001,INK,Part.RAILING);
            }
            r.add(at(x,y,z+.5));
        }
        return r;
    }

    private void shield(double a,double z,double c,double Z,double y,double h,boolean transparent){
        int mat=transparent?CELADON:RICE;
        box(a,y,z,c,y+h,Z,mat,transparent?Part.GLASS:Part.WALL);
        coping(a-.08,z-.08,c+.08,Z+.08,y+h,INK);
    }
    private void stackedExchange(){
        double x0=8.45,x1=b.front+.56,z0=-b.half,z1=b.half;
        double y=switch(b.index){case 6->13.91;case 15->10.85;default->12.0;};
        // User still operates the real platform-side ticket hall. Its roof
        // is now a floor in the tall mass or a planted outdoor terrace.
        floor(x0,z0,x1,z1,y,SLATE);
        if(b.index==6){
            for(int n=0;n<4;n++){
                double h=y+n*5.19;
                double a=13.2+n*1.74,c=x1-1.73-n*.61,f=z0+2.51+n*1.32,g=z1-3.09-n*.92;
                floor(a,f,c,g,h,CELADON);
                if(n<3){
                    shield(a,f,c,f+.23,h,4.84,false);shield(a,f,a+.23,g,h,4.84,true);
                    if(n==0){
                        shield(c-.24,f,c,8.9,h,4.84,true);
                        shield(c-.24,13.4,c,g,h,4.84,true);
                    }else shield(c-.24,f,c,g,h,4.84,true);
                    shield(a,g-.23,c,g,h,4.84,false);
                }
                coping(a-.51,f-.52,c+.51,g+.52,h-.24,CELADON);
            }
        }else if(b.index==15){
            // A bright open garden replaces ceremonial roof mass. Two
            // towerless wing masses stop short of the line of the court.
            for(double sign:new double[]{-1,1}){
                double a=Math.min(sign*12.1,sign*(b.half-.9)),c=Math.max(sign*12.1,sign*(b.half-.9));
                floor(x0+.55,a,x1-1.04,c,y+4.10,RICE);
                shield(x0+.54,a,x1-1.10,a+.21,y,3.92,true);
                shield(x0+.54,c-.21,x1-1.10,c,y,3.92,true);
            }
            shield(x0,-b.half,x0+.15,b.half,y,.98,true);
        }else{
            double length=x1-x0;
            for(int i=0;i<3;i++){
                double x=x0+length*i/3.0;
                double a=(i%2==0?z0+2.7:z0+5.65),c=(i%2==0?z1-4.8:z1-2.2);
                floor(x+.42,a,x+length/3-.51,c,y+4.8+i*1.8,RICE);
                shield(x+.54,a,x+length/3-.62,a+.17,y,4.56+i*1.8,false);
                shield(x+.54,c-.17,x+length/3-.62,c,y,4.56+i*1.8,true);
            }
        }
    }
    private void above(){
        double edge=b.edge;
        floor(55.87,-7.0,edge,7.0,1.11,RICE);
        // Continuous pedestrian datum connects to ticketing without needing a
        // command. Each district gets a different secondary spatial section.
        double y=-7.0;
        for(double z:new double[]{-7.15,7.14}){
            wall(56.12,z-.29,edge-.34,z+.29,y,.71,SLATE);
            coping(55.93,z-.34,edge-.26,z+.34,.62,CLAY);
        }
        List<Point> main=switch(b.index){
            case 6->tower(edge);
            case 15->court(edge);
            case 18->street(edge);
            default->throw new AssertionError();
        };
        b.walks.put(Walk.PUBLIC_GALLERY,List.copyOf(main));
        // Ground concrete signs are on structural walls of the ensemble.
        if(b.index==6)b.sign(Spot.NAME_SIGN,edge-4.28,5.45,0,1,0,8.24,1.05,"");
        else b.sign(Spot.NAME_SIGN,edge-5.18,3.65,0,1,0,8.23,1.16,"");
    }
    private List<Point> tower(double edge){
        double ax=69.9,cx=129.25,az=9.0,cz=47.0;
        double fx=84.0,run=16;
        floor(ax,az,cx,cz,-7,RICE);
        floor(ax,az,cx,cz,1.11,RICE);
        floor(79,6.25,91.3,18.9,1.11,RICE);
        floor(74.3,45.75,129.9,53.61,1.11,RICE);
        for(double x:new double[]{71.2,97.8,127.72}){
            wall(x-.72,45.60,x+.72,46.95,-7,53,SLATE);
            wall(x-.64,9.02,x+.64,10.61,-7,53,SLATE);
        }
        for(double x:new double[]{72,127.4}){
            shield(x-.20,10.65,x+.20,45.7,-7,7.83,true);
            if(x<80){
                shield(x-.20,13.44,x+.20,45.7,1.48,43.22,true);
                shield(x-.20,10.65,x+.20,13.45,1.48,12.20,true);
                shield(x-.20,10.65,x+.20,13.45,17.09,27.61,true);
            }else shield(x-.20,10.65,x+.20,45.7,1.48,43.22,true);
        }
        // Perimeter is a punched translucent skin with standing stone stairs
        // behind it: the tower is a set of usable rooms, not a decorative box.
        var path=new ArrayList<Point>(List.of(g(edge-2.4,0),g(84-.45,0),g(84-.45,16.02)));
        for(int k=0;k<8;k++){
            boolean up=(k%2)==0;
            double z=up?16.02:23.02, start=1.11+k*6.4,h=start+6.4;
            double x=up?fx+run+.39:fx-.47;
            for(int i=0;i<16;i++){
                double t=up?fx+i:fx+run-1-i,y=start+.4*(i+1);
                box(t,y-.44,z-1.91,t+1.0003,y,z+1.91,(k%2==0?RICE:SLATE),Part.STAIR);
                b.clear(t,z-2.04,t+1.001,z+2.04,y-.49,y+2.29);
                for(double v:new double[]{z-1.95,z+1.95})
                    box(t,y-.44,v-.065,t+1.003,y+.84,v+.065,CLAY,Part.RAILING);
                path.add(at(t+.50,y,z));
            }
            floor(up?fx+run-.01:fx-2.55,13.99,up?fx+run+3.45:fx+.02,28.15,h,SLATE);
            floor(up?fx+run-.01:fx-2.55,27.25,up?126.3:fx+.022,45.75,h,CELADON);
            floor(ax+.52,29.42,cx-.68,cz-.47,h,RICE);
            // Every story has a physical gallery; the open stairwell always
            // stays distinct from the slab and the next ascending flight.
            shield(ax+.56,cz-.55,cx-.67,cz-.40,h,.91,true);
            shield(ax+.56,10.28,cx-.67,10.47,h,1.37,true);
            shield(ax+.56,46.63,cx-.67,46.86,h,2.21,true);
            int fascia=k%2==0?INK:CELADON;
            coping(ax-.1,8.81,cx+.17,9.26,h+.11,fascia);
            coping(ax-.1,46.64,cx+.17,47.2,h+.11,fascia);
            coping(ax-.1,9.26,ax+.45,46.65,h+.11,fascia);
            coping(cx-.38,9.26,cx+.17,46.65,h+.11,fascia);
            path.add(at(x,h,z));
            if(k<7){
                if(k==1){
                    path.add(at(x,h,11.05));
                    path.add(at(b.front-5.2,h,11.05));
                    path.add(at(x,h,11.05));
                }
                path.add(at(x,h,up?23.02:16.02));
            }
            else{
                path.add(at(x,h,27.82));
                path.add(at(x,h,36.8));
                path.add(at(113,h,36.8));
            }
            // Depth of each fascia is real: occupied bays, warm inner bands,
            // alternating louvers, and retained visibility through others.
            double f=cz-.29;
            coping(ax-.42,f-.32,cx+.48,f+.38,h+.17,CLAY);
            coping(ax-.50,f-.47,cx+.57,f+.48,h+.38,CELADON);
            double a0=k%2==0?ax+2.1:ax+19.6,c0=k%2==0?cx-24.1:cx-2.5;
            wall(a0,f-.24,c0,f+.21,h+.32,h+2.78,SLATE);
            for(double q=a0+.78;q<c0-.85;q+=3.32){
                wall(q-.12,f-.34,q+.12,f-.22,h+.48,h+2.72,CLAY);
                coping(q-.57,f-.42,q+.57,f+.01,h+1.35,k%2==0?RICE:CELADON);
            }
            for(double t:new double[]{75.5,99.3,120.7})lamp(t,43.5,h+2.44,PAPER);
            lamp(113,36.3,h+2.81,PAPER);
            // Real occupation of the stacked galleries: lows turn toward
            // the station in a tea lounge; the highest levels open as terraces.
            if(k<5){
                double q=39.75+(k%2)*1.25;
                box(95.4,h,q-.47,117.3,h+.51,q+.46,SLATE,Part.FURNITURE);
                for(double t:new double[]{97.4,105.8,114.4}){
                    box(t-.54,h+.47,q-.54,t+.56,h+.61,q+.54,CLAY,Part.FURNITURE);
                    lamp(t,q,h+2.22,PAPER);
                }
                shield(118.47,32.05,118.64,44.25,h,2.40,true);
                for(int j=0;j<5;j++)box(118.49,h+.19+j*.27,33.02,118.71,h+.30+j*.27,41.91,
                                        j%2==0?CLAY:INK,Part.EAVE);
            }else{
                for(double t:new double[]{99.7,122.8}){
                    box(t-1.78,h,41.61,t+1.78,h+.38,45.25,CELADON,Part.LANDSCAPE);
                    grove(t,h+.37,43.64,1.15);
                }
                box(104.4,h,43.68,112.96,h+.55,44.54,CLAY,Part.FURNITURE);
            }
        }
        // A carved mineral plinth transitions into three inhabited masses.
        // Keep the actual circulation belt transparent, but make the
        // opaque/bright sequence of each successive room visible outside.
        stoneBand(69.77,8.91,79.44,16.17,-7.04,15.67,true);
        stoneBand(120.67,37.42,129.55,47.46,-7.04,15.67,false);
        stoneBand(73.03,13.57,79.97,16.90,8.65,12.57,false);
        stoneBand(73.03,9.83,79.97,13.57,8.65,4.82,false);
        stoneBand(73.03,9.83,79.97,13.57,16.52,4.70,false);
        stoneBand(121.25,37.96,128.73,46.78,8.63,14.59,true);
        stoneBand(71.92,11.41,78.72,17.19,21.33,12.11,true);
        stoneBand(123.12,38.72,129.27,46.76,23.25,15.43,false);
        for(double d:new double[]{8.64,14.91,23.24,29.91,35.87}){

            if(d==14.91){
                coping(69.1,8.48,82.03,9.91,d,CLAY);
                coping(69.1,13.43,82.03,18.09,d,CLAY);
            }else coping(69.1,8.48,82.03,18.09,d,CLAY);
            coping(117.71,36.67,130.05,47.97,d+.10,d>23?CELADON:CLAY);
        }
        for(int k=0;k<8;k++){
            double h=1.11+(k+1)*6.4;
            double sx=k<3?78.72:k<6?74.30:78.01,ex=k<4?128.91:k<6?124.21:121.30;
            if(k==1){sx=78.7;ex=126.7;} // open railway cross-band
            for(int j=0;j<3;j++){
                double a=sx+j*.88,c=ex-j*.69, out=(k==2||k==5?1.70:.59);
                coping(a,8.84-j*out,c,10.0,h+.07+j*.135,j==0?CLAY:j==1?CELADON:INK);
            }
            // Non-glazed warm terracotta display bays face the street.
            // Reading/tea rooms remain entered from the visible upper deck.
            if(k!=1){
                double a=k%2==0?102.08:106.21,c=k%2==0?116.21:121.0;
                wall(a,9.27,c,9.85,h+.41,h+3.74,k%2==0?0xAA876D:0x9A806B);
                wall(a,9.88,a+.61,12.38,h+.32,h+3.74,SLATE);
                wall(c-.62,9.89,c,12.38,h+.32,h+3.74,SLATE);
                for(double q=a+1.04;q<c-1.04;q+=1.42){
                    box(q-.42,h+1.31,9.19,q+.42,h+2.98,9.279,0x33535A,Part.WALL);
                    coping(q-.57,9.11,q+.57,9.33,h+3.02,PAPER);
                }
                for(int i=0;i<2;i++)coping(a-.34+i*.65,8.65-i*.44,c+.39-i*.68,10.25,h+4.01+i*.16, i==0?CLAY:CELADON);
            }
            if(k==0||k==3||k==6){
                floor(sx,6.0,ex,9.09,h+.43,CELADON);
                for(double x:new double[]{sx+2.45,ex-2.72}){
                    grove(x,h+.43,7.11,1.48);
                    box(x-1.71,h+.43,5.98,x+1.71,h+.84,8.43,SLATE,Part.LANDSCAPE);
                }
            }
            // Large metal lattice panels are deliberately dense only in
            // selected stored bays, leaving the public stair and skybridge open.
            for(double x=sx+3.38;x<sx+(k%3==1?9.2:14.9);x+=2.18){
                double loft=(k==1?1.63:k%2==0?3.27:2.66);
                for(int j=0;j<5;j++){
                    double r=.27*j,from=x+r*.75,to=x+2.07-r*.74;
                    if(to>from)box(from,h+.57+j*.47,9.02,to,h+.68+j*.47,9.13,j==2?CLAY:0xBA9A72,Part.EAVE);
                }
                box(x-.10,h+.47,9.00,x+.10,h+loft,9.21,CELADON,Part.WALL);
            }
        }
        // Enclose inhabited rooms in solid, quiet pieces rather than
        // exposing floors all the way across the tower. Two windows and
        // their shelves are cut per room; the central vertical atrium bay
        // continues to expose the occupied stairs and actual city view.
        towerSkin(70.4,80.44,-6.9,5.28,8.69,0);
        towerSkin(86.47,102.62,-6.9,5.28,8.69,1);
        towerSkin(70.4,102.62,5.28,10.41,8.69,0);
        towerSkin(110.44,128.84,-6.9,10.41,8.69,1);
        towerSkin(70.95,82.01,11.19,16.66,8.86,2);
        towerSkin(110.8,129.1,11.28,17.94,8.41,1);
        towerSkin(71.48,89.30,17.01,29.54,8.59,0);
        towerSkin(109.88,128.95,19.73,33.47,8.70,2);
        towerSkin(73.15,91.18,30.00,42.32,8.91,2);
        towerSkin(108.12,128.48,34.07,41.38,8.74,0);
        towerSkin(73.9,90.33,43.84,53.79,9.07,1);
        towerSkin(112.2,125.91,43.80,53.42,8.97,2);
        for(double x:new double[]{74.32,108.82,123.67}){
            for(double y0:new double[]{10.32,22.32,33.25,44.27,53.91}){
                coping(x-1.66,8.39,x+1.71,9.28,y0+.31,CLAY);
                lamp(x,8.58,y0-.98,PAPER);
            }
        }
        // Offset lantern-crown: folded fired-clay edges around an atrium
        // pavilion, rooted in two unlike masonry shoulders.
        double roof=54.65;
        floor(72,9.9,128.0,46.81,roof,INK);
        wall(80.11,17.43,91.40,38.56,roof,roof+4.35,SLATE);
        wall(109.54,19.11,118.59,36.33,roof,roof+4.37,RICE);
        shield(91.36,19.07,109.55,19.36,roof+.42,4.0,true);
        shield(91.36,34.05,109.55,34.34,roof+.42,4.0,true);
        for(int k=0;k<13;k++){
            double t=k/13.,v=(k+1)/13.;
            double y=roof+4.36+7.32*(.20*t+.8*t*t),h=roof+4.36+7.32*(.20*v+.8*v*v)+.14;
            double a=76.28+23.65*t,c=123.06-23.21*t,f=16.11+k*.42,g=39.51-k*.42;
            double A=76.28+23.65*v,C=123.06-23.21*v;
            box(a,y,f,A+.021,h,g,k%3==0?CELADON:INK,Part.ROOF);
            box(C-.02,y,f,c,h,g,k%3==0?CELADON:INK,Part.ROOF);
            if(k<3){coping(a-.35,f-.50,c+.34,f-.17,y,CLAY);coping(a-.35,g+.16,c+.34,g+.50,y,CLAY);}
        }
        for(int j=0;j<4;j++){
            coping(77.0+j*.61,15.63-j*.72,122.94-j*.52,16.21-j*.72,roof+4.45+j*.18,j%2==0?CLAY:CELADON);
            coping(77.0+j*.61,39.31+j*.72,122.94-j*.52,39.91+j*.72,roof+4.45+j*.18,j%2==0?CLAY:CELADON);
        }
        b.clear(76.0,12.48,123.61,43.17,roof-.08,roof+12.1);
        for(double z:new double[]{10.27,46.42})shield(72,z-.1,128,z+.1,roof,1.18,true);
        // Actual station is the middle band of this inhabited stack. A
        // glazed companion loft reaches toward the ticketing building.
        floor(b.front-3.5,8.94,84.02,13.44,13.91,SLATE);
        floor(81.45,8.92,84.02,16.74,13.91,SLATE);
        floor(42.30,8.94,83.91,13.44,17.12,INK);
        shield(42.31,8.96,83.91,9.08,13.91,2.81,true);
        shield(42.31,13.21,82.86,13.36,13.91,2.81,true);
        RailPavilion.extend(b,path);
        return path;
    }
    private void towerSkin(double a,double c,double y,double top,double front,int phase){
        double d=c-a,n=d*.28;
        for(double[] slice:new double[][]{{a,a+n},{c-n,c}}){
            wall(slice[0],front,slice[1],front+.47,y,top,phase==0?SLATE:phase==1?RICE:0xA38267);
            for(int i=0;i<3;i++){
                double q=y+(top-y)*(i+.55)/3.1;
                coping(slice[0]-.12,front-.125,slice[1]+.13,front+.53,q,phase==2?CELADON:CLAY);
            }
        }
        double a0=a+n,c0=c-n;
        wall(a0,front,c0,front+.47,y,y+.82,SLATE);
        wall(a0,front,c0,front+.47,top-.69,top,phase==2?CELADON:RICE);
        int panes=phase==2?4:phase==1?3:2;
        for(int j=0;j<panes;j++){
            double q=a0+(c0-a0)*j/panes, Q=a0+(c0-a0)*(j+1)/panes;
            if(j%3==1&&phase==1){
                wall(q,front,Q,front+.48,y+.82,top-.67,RICE);
            }else{
                shield(q+.15,front-.011,Q-.15,front+.09,y+.85,top-y-1.58,true);
                box(q-.04,y+.81,front-.21,q+.13,top-.65,front+.33,CLAY,Part.WALL);
            }
        }
        coping(a-.18,front-.28,c+.19,front+.52,top+.10,phase==0?INK:CELADON);
    }
    private void lotus(double x,double z,double y,double dx,double dz){
        // Basin steps are broad along one shore and not scaled copies of
        // the adjacent pond. No player's path goes through the water.
        for(int k=0;k<11;k++){
            double a=-1+2*k/11.,v=-1+2*(k+1)/11.;
            double span=dx*Math.sqrt(Math.max(0,1-Math.pow((a+v)*.5,2)));
            double lo=z+a*dz,hi=z+v*dz+.012;
            box(x-span,y,lo,x+span,y+.28,hi,SLATE,Part.LANDSCAPE);
            box(x-span+.29,y+.281,lo,x+span-.27,y+.306,hi,0x477C8F,false,Part.LANDSCAPE);
            for(double f:new double[]{x-span,x+span})
                box(f-.051,y+.285,lo,f+.054,y+.39,hi,CELADON,Part.EAVE);
        }
        for(int k=0;k<9;k++){
            double a=k*2.41,r=.27+((k*7)%11)*.053;
            double u=x+Math.cos(a)*dx*r*.86,v=z+Math.sin(a)*dz*r*.91;
            box(u-.52,y+.31,v-.42,u+.56,y+.352,v+.46,0x738C63,false,Part.LANDSCAPE);
            if(k%3==1)box(u-.14,y+.34,v-.16,u+.14,y+.59,v+.15,0xC88478,false,Part.LANDSCAPE);
        }
    }
    private Point courtFlight(ArrayList<Point> path,double x,double z,double y,int a,int b0,int n,double tread){
        double span=1.81;
        for(int i=0;i<n;i++){
            double X=x+a*i*tread,Z=z+b0*i*tread,h=y+.40*(i+1);
            double ax=a==0?X-span:Math.min(X,X+a*tread),cx=a==0?X+span:Math.max(X,X+a*tread);
            double az=b0==0?Z-span:Math.min(Z,Z+b0*tread),cz=b0==0?Z+span:Math.max(Z,Z+b0*tread);
            box(ax,h-.46,az,cx+.0008,h,cz+.0008,i%3==0?RICE:SLATE,Part.STAIR);
            b.clear(ax-.04,az-.04,cx+.04,cz+.04,h-.5,h+2.28);
            for(double q:new double[]{-1,1}){
                if(a==0){double u=X+q*(span+.08);box(u-.064,h-.43,az,u+.066,h+.85,cz+.001,CLAY,Part.RAILING);}
                else {double u=Z+q*(span+.08);box(ax,h-.43,u-.067,cx+.001,h+.85,u+.066,CLAY,Part.RAILING);}
            }
            path.add(at(X+a*tread*.49,h,Z+b0*tread*.49));
        }
        return at(x+a*n*tread,y+.40*n,z+b0*n*tread);
    }
    private void waved(double x,double z,double X,double Z,double y,double rise,boolean axisX,int tint){
        double a=axisX?z:x,c=axisX?Z:X,w=(c-a)*.5;
        for(int i=0;i<9;i++){
            double t=i/9.,v=(i+1)/9.,h=y+rise*(.24*t+.76*t*t),H=y+rise*(.24*v+.76*v*v)+.13;
            double g=i*.116;
            if(axisX){
                box(x+g,h,a+w*t,X-g,H,a+w*v+.022,i<2?tint:INK,Part.ROOF);
                box(x+g,h,c-w*v-.022,X-g,H,c-w*t,i<2?tint:INK,Part.ROOF);
            }else{
                box(a+w*t,h,z+g,a+w*v+.022,H,Z-g,i<2?tint:INK,Part.ROOF);
                box(c-w*v-.022,h,z+g,c-w*t,H,Z-g,i<2?tint:INK,Part.ROOF);
            }
        }
        if(axisX){
            coping(x-.31,z-.19,X+.31,z+.20,y-.02,CLAY);coping(x-.31,Z-.20,X+.31,Z+.19,y-.02,CLAY);
        }else{
            coping(x-.20,z-.31,x+.20,Z+.31,y-.02,CLAY);coping(X-.20,z-.31,X+.20,Z+.31,y-.02,CLAY);
        }
        b.clear(x-.41,z-.41,X+.41,Z+.41,y-.28,y+rise+.31);
    }
    private List<Point> court(double edge){
        double x=138.4,z=8.0,level=-3.69;
        floor(112,23.9,166.2,60.0,level,SLATE);
        for(double k:new double[]{112,166.2})wall(k-.39,24,k+.38,60.04,level,1.11,RICE);
        for(double k:new double[]{24,60.0})wall(112,k-.39,166.23,k+.39,level,1.11,RICE);
        for(double q:new double[]{116.61,155.3}){
            wall(q-.63,49.11,q+.63,50.37,level,7.89,SLATE);
            wall(q-.63,58.3,q+.63,59.57,level,7.89,SLATE);
        }
        floor(116.7,47.6,158.2,59.55,8.11,CELADON);
        shield(119.2,51.14,154.8,51.33,8.12,3.94,true);
        shield(119.2,56.94,154.8,57.15,8.12,3.94,true);
        floor(119.2,50.9,154.8,57.13,12.1,INK);
        for(double q:new double[]{48.04,59.47}){
            for(int k=0;k<5;k++)
                coping(116.47+k*.43,q-.20-k*.16,158.49-k*.43,q+.20+k*.16,8.24+k*.26,k%2==0?CLAY:CELADON);
        }
        for(double a:new double[]{113.12,163.29}){
            for(int k=0;k<7;k++){
                double q=26.3+4.59*k;
                wall(a-.17,q-.25,a+.18,q+.25,level+.18,.87,SLATE);
                coping(a-.43,q-.68,a+.45,q+.68,-1.03,CLAY);
                lamp(a,q,-.91,PAPER);
            }
            coping(a-.48,24.91,a+.54,59.3,.85,CLAY);
        }
        for(double q:new double[]{112.6,165.55}){
            floor(q-.41,24.6,q+(.36),59.4,1.11,RICE);
            shield(q-.52,24.85,q-.33,59.3,1.11,.91,true);
        }
        // Two broad shelter blades make clear that the court is a
        // split-level garden, not a quarry. They do not close its skyline.
        floor(118.40,44.16,131.34,50.43,3.11,SLATE);
        floor(118.40,54.62,131.34,58.81,3.11,SLATE);
        floor(147.0,44.16,158.89,58.81,3.11,SLATE);
        wall(119.19,54.8,121.2,58.17,level,3.11,SLATE);
        wall(155.37,54.8,157.35,58.17,level,3.11,SLATE);
        for(double q:new double[]{44.04,58.89}){
            coping(118.13,q-.22,131.61,q+.23,3.16,CLAY);
            coping(146.77,q-.22,159.1,q+.23,3.16,CLAY);
        }
        floor(128.77,6.84,145.67,12.001,1.11,RICE);
        b.clear(111.65,23.55,166.54,60.37,level-.53,8.3);
        for(int k=0;k<7;k++)for(double j:new double[]{115.4,157.5}){
            double q=28.8+3.99*k;
            box(j-.88,level,q-.79,j+.88,level+.37,q+.79,SLATE,Part.FURNITURE);
            box(j-.94,level+.37,q-.84,j+.94,level+.51,q+.84,k%2==0?CLAY:RICE,Part.FURNITURE);
        }
        // Tall chipped stones and two non-identical lotus bays turn the
        // open excavation into a garden connected to, not pasted onto, the station.
        lotus(130.35,42.11,level,6.40,9.05);
        lotus(148.02,42.75,level,5.18,6.84);
        wall(114.25,38.62,115.84,50.34,level,1.13,SLATE);
        wall(116.32,42.18,117.84,45.42,level,2.19,RICE);
        stoneBand(162.22,31.4,164.35,37.8,level,4.12,false);
        stoneBand(163.41,37.68,165.11,40.4,level,5.39,true);
        // Attic screens pick up the stone cartouche proportions, while
        // the open well is ringed by green, lit alcoves and some private seating.
        for(double a:new double[]{112.04,165.99}){
            for(int i=0;i<6;i++){
                double q=27.8+i*5.38;
                stoneBand(a-.43,q-1.30,a+.58,q+1.55,level,4.72,a>130);
                grove(a>130?a-3.10:a+3.56,level,q+1.8,.95+(i%2)*.19);
            }
        }
        for(double q:new double[]{36.7,44.7}){
            box(129.57,level,q-1.03,132.10,level+.46,q+1.02,SLATE,Part.LANDSCAPE);
            box(144.39,level,q-1.03,146.91,level+.46,q+1.02,SLATE,Part.LANDSCAPE);
            for(double a:new double[]{130.89,145.44}){
                grove(a,level+.4,q,.84);
                lamp(a-.59,q,level+.58,PAPER);
            }
        }
        for(double a:new double[]{124.13,153.01}){
            box(a-1.11,level,55.0,a+1.10,level+.52,56.11,CLAY,Part.FURNITURE);
            coping(a-2.09,54.78,a+2.07,56.37,level+.67,CELADON);
        }
        var r=new ArrayList<Point>(List.of(g(edge-2.4,0),g(x,0),g(x,11.99)));
        for(int k=0;k<12;k++){
            double w=12.0+k*1.03,y=1.11-.40*(k+1);
            box(x-2.28,y-.48,w,x+2.28,y,w+1.0303,RICE,Part.STAIR);
            b.clear(x-2.42,w-.035,x+2.42,w+1.06,y-.49,y+2.25);
            for(double s:new double[]{-1,1})box(x+s*2.35-.067,y-.48,w,x+s*2.35+.067,y+.88,w+1.033,SLATE,Part.RAILING);
            r.add(at(x,y,w+.52));
        }
        r.add(at(x,level,30.73));
        r.add(at(x,level,27.37));
        r.add(at(120.38,level,27.37));
        // A rising spiral around the lotus bay. The intermediate floor is
        // a shaded bridge of real stonework, not a staircase drawn on a wall.
        r.add(at(120.38,level,30.73));
        Point shore=courtFlight(r,120.38,31.19,level,0,1,9,.91);
        floor(117.62,shore.z()-.023,123.05,54.92,shore.y(),RICE);
        b.clear(117.59,39.29,123.31,55.01,shore.y()-.45,shore.y()+5.02);
        r.add(at(120.38,shore.y(),52.55)); r.add(at(122.76,shore.y(),52.55));
        Point ridge=courtFlight(r,123.22,52.55,shore.y(),1,0,11,.91);
        floor(ridge.x()-.02,49.05,144.63,55.94,ridge.y(),SLATE);
        r.add(at(140.71,ridge.y(),52.55));
        CourtCraft.shrine(b);
        r.add(at(140.71,ridge.y(),40.75)); r.add(at(139.1,ridge.y(),40.75));
        int turn=r.size();
        for(int k=turn-2;k>=0;k--){
            Point pt=r.get(k);r.add(pt);
            if(Math.abs(pt.x()-x)<.01&&Math.abs(pt.z()-30.73)<.023)break;
        }
        r.add(at(x,level,39.8));
        for(double q:new double[]{40.11,54.51}){
            wall(118.2,q-.36,119.1,q+.36,level,4.50,SLATE);
            wall(121.89,q-.35,122.79,q+.35,level,4.50,SLATE);
        }
        waved(116.91,39.74,123.71,55.61,4.53,2.61,false,CELADON);
        waved(133.24,48.44,145.58,56.53,8.94,2.68,true,CELADON);
        for(double q:new double[]{49.28,55.78})
            wall(144.04,q-.21,144.54,q+.22,ridge.y(),8.93,CLAY);
        for(double q:new double[]{43.31,49.72,53.8})lamp(119.24,q,shore.y()+3.0,PAPER);
        for(double q:new double[]{50.13,54.97})lamp(139.94,q,ridge.y()+3.13,PAPER);
        // Two boulder islands occupy only the shoulders; the visitor
        // central axis stays clear and the reflective edges remain walkable.
        for(double q:new double[]{30.76,42.85,49.20})for(double a:new double[]{125.20,151.65}){
            stoneBand(a-.73,q-.46,a+.74,q+.43,level,.84,a>130);
            box(a-.89,level+.81,q-.39,a+.91,level+1.02,q+.39,RICE,Part.EAVE);
        }
        // Cross-door at the stair throat in the inner retaining wall.
        for(int k=b.boxes.size()-1;k>=0;k--){
            Box p=b.boxes.get(k);
            if(p.part()!=Part.WALL||Math.abs(p.z0()-23.61)>.001||Math.abs(p.y0()-level)>.001)continue;
            b.boxes.remove(k);wall(p.x0(),p.z0(),x-2.38,p.z1(),p.y0(),p.y1(),p.rgb());
            wall(x+2.38,p.z0(),p.x1(),p.z1(),p.y0(),p.y1(),p.rgb());
        }
        // Repeated terraces on the axis are places to be, not empty blocks.
        for(double w:new double[]{85.2,109.1,165.7}){
            floor(w-4.2,-14.1,w+4.6,-6.97,1.11,SLATE);
            box(w-2.1,1.11,-12.45,w+2.10,1.57,-11.48,CLAY,Part.FURNITURE);
            lamp(w,-13.19,3.66,PAPER);
        }
        return r;
    }
    private void cityHall(double x,double z,double X,double Z,double e,double rise,boolean across,boolean tall){
        // Surrounding real occupied rooms. The north crosswall has a cut-out
        // facing the village lane; lower windows shelter a short bench.
        double mid=(x+X)*.5;
        wall(x,z,x+.54,Z,1.11,e,RICE);
        wall(X-.58,z,X,Z,1.11,e,RICE);
        wall(x,z,X,z+.49,1.11,e,SLATE);
        for(double[] bay:new double[][]{{x,mid-1.78},{mid+1.78,X}}){
            wall(bay[0],Z-.28,bay[1],Z,1.11,2.14,SLATE);
            wall(bay[0],Z-.25,bay[1],Z,4.06,e,RICE);
            glassWall(bay[0]+.12,Z-.17,bay[1]-.12,Z-.08,2.14,4.06);
        }
        box(mid-1.79,4.36,Z-.22,mid+1.79,e,Z,SLATE,Part.WALL);
        box(x+.87,1.11,z+2.78,x+4.1,1.65,z+3.43,CLAY,Part.FURNITURE);
        lamp((x+X)*.5,z+4.41,4.21,PAPER);
        double w=(Z-z)*.50,d=(X-x)*.5;
        for(int i=0;i<11;i++){
            double a=i/11.,t=(i+1)/11.,h=e+rise*(.29*a+.71*a*a),v=e+rise*(.29*t+.71*t*t)+.11;
            if(across){
                box(x-.65+i*.11,h,z-.47+w*a,X+.64-i*.11,v,z-.47+w*t+.04,i<2?CLAY:INK,Part.ROOF);
                box(x-.65+i*.11,h,Z+.47-w*t-.04,X+.64-i*.11,v,Z+.47-w*a,i<2?CLAY:INK,Part.ROOF);
            }else{
                box(x-.60+d*a,h,z-.51+i*.11,x-.6+d*t+.04,v,Z+.54-i*.11,i<2?CLAY:SLATE,Part.ROOF);
                box(X+.61-d*t-.04,h,z-.51+i*.11,X+.61-d*a,v,Z+.54-i*.11,i<2?CLAY:SLATE,Part.ROOF);
            }
        }
        if(tall){
            for(double q:new double[]{z+.91,Z-.94}){
                coping(x-.68,q-.52,X+.69,q+.53,e+.46,CLAY);
                coping(x+.52,q-.42,X-.53,q+.44,e+rise*.66,CELADON);
            }
        }
        b.clear(x-.94,z-.91,X+.97,Z+.93,.7,e+rise+.33);
    }
    private void glassWall(double x,double z,double X,double Z,double lo,double hi){
        box(x,lo,z,X,hi,Z,CELADON,Part.GLASS);
        for(double q=x+1.92;q<X;q+=2.85)box(q-.054,lo,z-.046,q+.055,hi,Z+.046,CLAY,Part.WALL);
    }
    private List<Point> street(double edge){
        double x=126.0;
        var r=new ArrayList<Point>(List.of(g(edge-2.4,0),g(x,0),g(x,10.32)));
        // Opposite skyline is built as a completed narrow town rather than
        // leaving an empty station pad: varied civic halls around a tree court.
        floor(94.31,-43.67,178.45,-6.93,1.11,RICE);
        floor(117.8,-12.2,124.49,-5.94,1.11,RICE);
        floor(150.38,-19.8,157.95,-5.87,1.11,CELADON);
        for(double q:new double[]{-40.41,-38.03})wall(94.4,q-.12,178.2,q+.12,1.11,1.99,SLATE);
        // Four masses have unrelated frontage and roof grammar, arranged
        // around an inhabited tree plaza rather than parallel dummy blocks.
        cityHall(95.46,-39.07,111.35,-20.38,5.76,2.23,false,false);
        cityHall(113.72,-36.30,131.62,-23.14,5.11,3.11,true,true);
        cityHall(137.2,-37.71,149.83,-26.15,8.38,2.22,false,true);
        cityHall(160.54,-33.12,175.83,-18.58,5.97,3.71,true,false);
        floor(128.11,-21.93,146.54,-14.60,1.11,CELADON);
        for(double a:new double[]{128.91,137.36,144.84}){
            grove(a,1.43,-18.41,.94+(a%3)*.24);
            box(a-1.3,1.11,-19.87,a+1.3,1.42,-17.05,CELADON,Part.LANDSCAPE);
            box(a-1.47,1.42,-20.02,a+1.47,1.64,-19.58,CLAY,Part.FURNITURE);
            lamp(a,-16.61,2.62,PAPER);
        }
        var town=new ArrayList<Point>(List.of(g(edge-2.4,0),g(153.72,0),g(153.72,-15.20),
             g(148.17,-15.20),g(148.17,-23.11),g(152.60,-23.11)));
        town.addAll(List.copyOf(town.reversed()).subList(1,town.size()));
        town.addAll(r.subList(1,r.size()));
        r=town;
        floor(76.2,6.55,89.36,20.7,1.11,SLATE);
        floor(93.84,6.55,169.1,20.7,1.11,SLATE);
        floor(89.36,6.55,93.84,18.101,1.11,SLATE);
        floor(87.8,6.96,170.2,17.68,-5.29,RICE);
        floor(73.7,25.58,175.3,54.59,1.11,RICE);
        floor(114.2,21.78,141.7,31.1,7.51,RICE);
        floor(123.46,21.77,128.58,27.0,7.51,SLATE);
        floor(73.7,25.58,175.3,54.59,-5.29,RICE);
        for(double a:new double[]{81.5,113.8,141.9,166.8}){
            double c=a+(a<90?15.5:7.2);
            wall(a,27.25,a+.43,51.1,-5.29,14.91,RICE);
            wall(c-.43,27.25,c,51.1,-5.29,14.91,RICE);
            floor(a,27.24,c,51.1,14.91,SLATE);
            double upper=17.7+(a>=140?1.72:0);
            wall(a+.72,29.56,c-.73,29.80,14.91,upper,SLATE);
            shield(a+.72,48.89,c-.73,49.12,14.91,upper-14.91,true);
            floor(a+.67,29.45,c-.68,49.17,upper,INK);
            for(double v:new double[]{27.1,51.13})for(int row=0;row<3;row++){
                for(double j=a+.51;j<c-.67;j+=2.05){
                    coping(j,v-.18,j+1.31,v+.21,12.25+row*.41+(row%2)*.11,row<1?CLAY:SLATE);
                }
            }
            coping(a-.21,26.94,c+.21,51.34,14.94,CLAY);
            for(double j:new double[]{29.11,49.24}){
                shield(a+.43,j-.1,c-.43,j+.10,7.51,4.69,true);
                if(a<90 && j<40){
                    shield(a+.43,j-.1,89.23,j+.1,-5.29,4.69,true);
                    shield(93.9,j-.1,c-.43,j+.1,-5.29,4.69,true);
                }else shield(a+.43,j-.1,c-.43,j+.10,-5.29,4.69,true);
            }
        }
        for(int i=0;i<16;i++){
            double q=10.71+i*.68,y=1.11+.40*(i+1);
            box(x-1.95,y-.44,q,x+1.95,y,q+.6804,RICE,Part.STAIR);
            b.clear(x-2.08,q-.03,x+2.09,q+.71,y-.47,y+2.25);
            for(double s:new double[]{-1,1})
                box(x+s*2.0-.08,y-.44,q,x+s*2+.08,y+.85,q+.681,CLAY,Part.RAILING);
            r.add(at(x,y,q+.34));
        }
        r.add(at(x,7.51,24.51));
        r.add(at(137.2,7.51,24.51));
        floor(133.1,20.54,141.5,35.72,7.51,SLATE);
        shield(128.42,21.83,141.66,21.97,7.51,.85,false);
        shield(128.42,30.77,135.16,30.91,7.51,.85,false);
        shield(139.34,30.77,141.66,30.91,7.51,.85,false);
        r.add(at(137.2,7.51,31.93));
        r.add(at(125.4,7.51,31.93));
        // Two elongated timber eaves span the usable balcony streets while
        // their return walls support occupied apartments, not null shells.
        for(double a:new double[]{79.10,151.74}){
            double c=a+21.57;
            wall(a+1.08,44.91,a+1.55,49.30,1.11,10.02,CLAY);
            wall(c-1.41,44.91,c-.92,49.30,1.11,10.02,CLAY);
            for(int i=0;i<7;i++){
                double y=10.10+Math.pow(i*.071,1.6)*6.7, q=42.70+i*.97;
                box(a-.31,y,q,c+.36,y+.22,q+.99,i%3==1?CELADON:INK,Part.ROOF);
            }
            coping(a-.59,42.61,c+.60,42.90,10.10,CLAY);
            for(double t:new double[]{a+2.97,c-3.71})lamp(t,44.63,8.23,PAPER);
            b.clear(a-.78,42.5,c+.77,49.75,9.9,12.82);
        }
        // The street elevation alternates rammed clay and light stone
        // inset bays. Facade beams stay at the outer edge of usable rooms.
        for(double a:new double[]{83.41,100.21,117.37,144.04,169.52}){
            double c=a+(a<108?4.82:3.84);
            stoneBand(a,28.63,c,28.92,-5.29,5.69,a>115);
            wall(a,28.64,c,28.95,1.11,3.96,CLAY);
            shield(a+.15,28.91,c-.14,29.11,4.17,2.81,true);
            for(int k=0;k<4;k++)
                coping(a-.65+k*.09,27.83-k*.17,c+.64-k*.09,29.37-k*.15,7.0+k*.19,k%2==0?SLATE:CLAY);
            for(double t:new double[]{a+.63,c-.63})lamp(t,28.2,3.64,PAPER);
        }
        for(double a:new double[]{76.4,103.3,150.6,171.7}){
            grove(a,1.11,51.76,1.55);
            box(a-1.57,1.11,50.26,a+1.57,1.34,53.37,CELADON,Part.LANDSCAPE);
        }
        for(double a=78.8;a<176.0;a+=11.2){
            floor(a-3.51,-10.30,a+4.42,-6.80,1.11,CELADON);
            box(a-1.51,1.11,-9.54,a+1.61,1.54,-8.65,CLAY,Part.FURNITURE);
            lamp(a,-9.55,3.18,PAPER);
        }
        // Sheltered negative floor is lower than the forecourt and the
        // occupied masonry rooms, not merely a bridge façade.
        b.clear(73.62,6.88,175.38,54.77,-5.79,1.12);
        // Continuous inhabited market street: deep eaves lead to the
        // actual station, with open transverse alleys at all access points.
        for(double[] span:new double[][]{{56.0,76.80,7.20},{76.29,103.25,6.18},{102.68,131.30,7.16},
                {130.84,156.67,6.73},{156.14,176.17,5.88},{175.64,187.02,6.52}}){
            double A=span[0],B=span[1],h=span[2];
            waved(A,-6.89,B,6.89,h,2.56,true,CELADON);
            for(double q:new double[]{-6.56,6.56}){
                coping(A,q-.17,B,q+.17,h-.22,CLAY);
                for(double u=A+3.1;u<B-.58;u+=5.11)lamp(u,q*.68,h-.96,PAPER);
            }
        }
        for(double u:new double[]{58.9,72.5,82.56,98.97,110.52,118.77,134.78,144.05,161.21,170.42,179.62,185.19}){
            // Paired wall blades, spaced well away from the true crosspaths
            // at x91.6, x126, and x153.72.
            for(double q:new double[]{-6.63,6.63}){
                double h=u<76.6?7.22:u<102.8?6.20:u<131.0?7.18:u<156.7?6.75:u<175.9?5.90:6.54;
                wall(u-.81,q-.39,u+.81,q+.39,1.11,h,RICE);
                box(u-.93,1.11,q-.44,u+.93,1.62,q+.44,SLATE,Part.WALL);
                coping(u-.96,q-.47,u+.97,q+.48,h-.14,CLAY);
            }
        }
        // Human-sized commerce fronts; no blank windowless wall runs the
        // entire length. Their warm lamps alternate with unfilled openings.
        for(double u:new double[]{78.4,106.5,134.0,159.1,175.2}){
            floor(u-3.9,-12.32,u+4.1,-6.49,1.11,RICE);
            wall(u-3.24,-12.1,u+3.6,-11.82,1.11,4.37,SLATE);
            waved(u-4.2,-12.9,u+4.45,-7.91,4.38,1.56,true,CLAY);
            box(u-1.84,1.11,-10.85,u+1.78,1.71,-9.93,CLAY,Part.FURNITURE);
            for(double q:new double[]{u-1.80,u+1.71})lamp(q,-9.88,3.51,PAPER);
        }
        // First lower lane is accessed from street-level side by a short stair
        // visible through the portal; the upper visitor route crosses the lane.
        var alley=new ArrayList<Point>(List.of(g(edge-2.4,0),g(91.6,0),g(91.6,17.78)));
        for(int i=0;i<16;i++){
            double q=18.1+i*.69,h=1.11-.40*(i+1);
            box(89.4,h-.47,q,93.8,h,q+.691,RICE,Part.STAIR);
            b.clear(89.36,q-.04,93.88,q+.73,h-.51,h+2.25);
            alley.add(at(91.6,h,q+.345));
        }
        alley.add(at(91.6,-5.29,38.72));
        alley.addAll(List.copyOf(alley.reversed()).subList(1,alley.size()));
        alley.addAll(r.subList(1,r.size()));
        CourtCraft.ware(b);
        return alley;
    }
}
