package rail380.app;

import static rail380.app.LocalStation.*;

/** Connect the arrival and departure concourses with occupied, walk-in rooms.
 * These rooms are carved out of the old replicated bench rows. Nothing crosses
 * the platform/bridge clearances, the accessible toilet door or the fare line.
 * u runs across a room, v runs from its threshold into it. */
final class Lounges {
    enum Use { LIBRARY,TEA,STAGE,WORKSHOP,GARDEN,MUSEUM }
    record Pair(Use right,String room,Use left,String other,double offset,int accent,int wood){}
    private static Pair plan(int number){
        return switch(number){
            case 2 -> new Pair(Use.LIBRARY,"星图阅览室",Use.MUSEUM,"夜航观测室",-.38,0x386d83,0x795236);
            case 3 -> new Pair(Use.TEA,"桃花茶寮",Use.GARDEN,"种子交换角",.65,0xb95f60,0x7e4b49);
            case 4 -> new Pair(Use.MUSEUM,"城门旧图室",Use.WORKSHOP,"驿道工坊",.9,0x7d5035,0x533735);
            case 5 -> new Pair(Use.WORKSHOP,"木船修造铺",Use.TEA,"河埠茶桌",-.52,0x426e72,0x8f6448);
            case 6 -> new Pair(Use.MUSEUM,"地宫水文室",Use.LIBRARY,"水下阅览舱",0,0x407989,0x553e39);
            case 7 -> new Pair(Use.STAGE,"云上放映厅",Use.MUSEUM,"模型展柜",1.2,0x37777b,0x4a3936);
            case 8 -> new Pair(Use.GARDEN,"兰花温室",Use.WORKSHOP,"香草压花台",-.65,0x587b46,0x704a2e);
            case 9 -> new Pair(Use.LIBRARY,"八面书堂",Use.STAGE,"讲习小堂",.35,0x754462,0x503a4d);
            case 10 -> new Pair(Use.STAGE,"黄梅小戏台",Use.TEA,"票友茶座",-.12,0xab4732,0x5d3234);
            case 11 -> new Pair(Use.WORKSHOP,"碾米手作台",Use.GARDEN,"稻种小园",.29,0xac752a,0x665239);
            case 13 -> new Pair(Use.TEA,"候船长桌",Use.MUSEUM,"潮汐标本室",1.32,0x25798c,0x674938);
            case 14 -> new Pair(Use.GARDEN,"月下花园",Use.LIBRARY,"潭边夜读",-.07,0x556da0,0x454360);
            case 15 -> new Pair(Use.LIBRARY,"桐叶书院",Use.WORKSHOP,"活字工坊",1.61,0x84613b,0x63352d);
            case 16 -> new Pair(Use.MUSEUM,"莲华灯阵",Use.STAGE,"礼乐小院",-.35,0xb74932,0x732f28);
            case 17 -> new Pair(Use.GARDEN,"梯田苗圃",Use.TEA,"山茶围炉",1.02,0x4e7d5a,0x68523a);
            case 18 -> new Pair(Use.MUSEUM,"丹霞岩样厅",Use.GARDEN,"岩生花谷",.8,0x99502d,0x563336);
            case 19 -> new Pair(Use.WORKSHOP,"青花制坯台",Use.MUSEUM,"瓷片展室",1.35,0x335ea8,0x494567);
            case 20 -> new Pair(Use.TEA,"湖上茶亭",Use.LIBRARY,"水鸟图册室",-.56,0x2f7886,0x6b5142);
            case 21 -> new Pair(Use.TEA,"长原对弈厅",Use.STAGE,"复盘讲堂",.78,0x576b57,0x684837);
            case 22 -> new Pair(Use.STAGE,"光影剧场",Use.LIBRARY,"云廊画册室",.09,0x795f91,0x453f59);
            default -> throw new IllegalArgumentException();
        };
    }
    static void fit(Builder b){
        if(b.index==0||b.index==11||b.index==22)return;
        Pair p=plan(b.index+1);
        for(int sign:new int[]{1,-1}){
            var room=new Lounges(b,p,sign);
            if(!b.spatial){
                // The fallback's old Atelier bench banks physically intrude
                // into these aisles. Replace just furnishing in the assigned
                // pocket, not a wall, floor or surrounding district room.
                var first=room.at(0,-4.05);var last=room.at(0,5.55);
                b.boxes.removeIf(q->q.part()==Part.FURNITURE&&q.intersects(
                    first.x()-3.10,first.y()+.001,Math.min(first.z(),last.z()),
                    first.x()+3.10,first.y()+2.1,Math.max(first.z(),last.z())));
            }
            var use=sign==1?p.right:p.left;
            room.compose(use,sign==1?p.room:p.other);
            if(room.y>0)room.island(use);
        }
        StationInteriors.fit(b);
    }
    private final Builder b;
    private final double cx,y,z0;
    private final int dir,tint,wood;
    private static final int GOLD=0xcc9851,PAPER=0xffe7aa,INK=0x203238;
    private Lounges(Builder b,Pair p,int d){
        this.b=b;dir=d;tint=p.accent;wood=p.wood;
        boolean low=b.anchors.get(Spot.SECURITY).y()<0;
        y=b.anchors.get(Spot.SECURITY).y();
        cx=low?(d>0?50.65:54.1):d>0?27.48+p.offset:26.72-p.offset*.42;
        z0=d*(low?11.7:13.89);
    }
    private Point at(double u,double v){return new Point(cx+u,y,z0+dir*v);}
    private void box(double x,double h,double z,double X,double H,double Z,int c,Part m){
        b.box(cx+x,y+h,z0+dir*(dir>0?z:Z),cx+X,y+H,z0+dir*(dir>0?Z:z),c,m==Part.FURNITURE||m==Part.WALL||m==Part.GLASS,m);
    }
    private void put(double x,double h,double z,double X,double H,double Z,int c){
        box(x,h,z,X,H,Z,c,Part.FURNITURE);
    }
    private void light(double x,double h,double z,double X,double H,double Z){
        box(x,h,z,X,H,Z,PAPER,Part.LIGHT);
    }
    private void seat(double x,double z){
        put(x-.36,0,z-.31,x+.36,.34,z+.31,wood);
        put(x-.43,.34,z-.36,x+.43,.51,z+.36,tint);
    }
    private void shelf(int side,double a,double c){
        double x=2.38*side;
        put(x-.17,0,a,x+.17,2.21,c,wood);
        for(int i=0;i<4;i++){
            double h=.14+.49*i;
            put(x-.31,h,a,x+.31,h+.065,c,GOLD);
            int j=0;
            for(double z=a+.09;z<c-.18;z+=.302){
                int color=switch((i+(j++)+b.index)%4){case 0->tint;case 1->PAPER;case 2->0x8f4136;default->0x475a55;};
                put(x-.235,h+.065,z,x+.235,h+.33+(j%3)*.045,z+.265,color);
            }
        }
    }
    private void desk(double x,double z,double width,double length){
        for(double i:new double[]{-1,1})for(double j:new double[]{-1,1}){
            double a=x+i*(width*.5-.13),c=z+j*(length*.5-.13);
            put(a-.054,0,c-.054,a+.054,.74,c+.054,wood);
        }
        put(x-width*.5,.74,z-length*.5,x+width*.5,.86,z+length*.5,wood);
        put(x-width*.46,.86,z-length*.46,x+width*.46,.88,z+length*.46,0xdcb87d);
    }
    private void greenery(double x,double z,int i){
        put(x-.35,0,z-.35,x+.35,.47,z+.35,0x936343);
        put(x-.39,.47,z-.39,x+.39,.58,z+.39,GOLD);
        put(x-.15,.58,z-.15,x+.15,.87,z+.15,0x517147);
        for(int j=-1;j<=1;j++){
            double h=.95+.16*((i+j+4)%3);
            put(x-.16+j*.22,.78,z-.16+j*.07,x+.16+j*.22,h,z+.16+j*.07,0x438354);
            put(x-.095+j*.22,h,z-.11+j*.07,x+.095+j*.22,h+.15,z+.11+j*.07,j==0?PAPER:tint);
        }
    }
    // Deliberately keep the thruway and the accessible path as two separate
    // clear strips. A reader waiting for a call has a work table; an audience
    // faces the programme board; the garden has a freestanding lantern seat.
    // These are in the centre hall, not in the two rooms behind them.
    private void island(Use use){
        double x=Math.min(23.38,b.front-12.55)-cx;
        double z=6.22-dir*z0;
        double n=(b.index%3-1)*.16;
        z+=n;
        switch(use){
            case LIBRARY -> {
                desk(x,z,.87,3.65);
                for(int i=-1;i<=1;i++)for(int d:new int[]{-1,1}){
                    seat(x+d*.99,z+i*1.20);
                    put(x+.21*d-.14,.88,z+i*1.2-.27,x+.21*d+.14,.91,z+i*1.2+.27,PAPER);
                }
                for(int i:new int[]{-1,1}){
                    put(x-.04,.88,z+.6*i-.04,x+.04,1.35,z+.6*i+.04,wood);
                    light(x-.39,1.35,z+.6*i-.126,x+.39,1.45,z+.6*i+.126);
                }
            }
            case TEA -> {
                for(int d:new int[]{-1,1}){
                    double a=x+d*.27, v=z+d*1.24;
                    desk(a,v,.83,1.06);
                    seat(a+1.09,v);seat(a-1.09,v);
                    put(a-.17,.88,v-.13,a+.17,1.01,v+.13,tint);
                    put(a-.08,1.01,v-.06,a+.08,1.10,v+.06,GOLD);
                }
            }
            case STAGE -> {
                for(int i=-1;i<=1;i++){
                    double a=x+i*.94;
                    for(int d=0;d<2;d++){
                        double v=z-1.48+1.16*d+i*i*.34;
                        seat(a,v);
                        put(a-.38,.5,v-.35,a+.38,.94,v-.29,wood);
                    }
                }
                for(int i:new int[]{-1,1})put(x+i*1.27-.055,0,z+1.71,x+i*1.27+.055,1.94,z+1.82,wood);
                put(x-1.39,.55,z+1.61,x+1.39,2.10,z+1.71,wood);
                for(int k=0;k<7;k++){
                    double a=x-1.11+k*.37;
                    put(a-.124,.71,z+1.59,a+.124,1.12+.11*((k+b.index)%7),z+1.61,k%2==0?tint:GOLD);
                }
                light(x-1.14,1.94,z+1.55,x+1.14,2.01,z+1.61);
            }
            case GARDEN -> {
                for(int i=0;i<3;i++)greenery(x-.83+i*.83,z,(b.index+i)%6);
                for(int k:new int[]{-1,1})for(int i=-1;i<=1;i++)seat(x+i*.92,z+k*.97);
            }
            case WORKSHOP -> {
                for(int i=0;i<3;i++){
                    double a=x+(i-1)*1.01;
                    seat(a,z-1.28);seat(a,z+1.17);
                    put(a-.395,.51,z+1.41,a+.395,.93,z+1.51,wood);
                    put(a-.395,.51,z-1.61,a+.395,.93,z-1.51,wood);
                }
                desk(x,z,2.89,.88);
                for(int i=-3;i<=3;i++){
                    double a=x+i*.382;
                    put(a-.15,.88,z-.16,a+.15,.92,z+.16,GOLD);
                    put(a-.094,.92,z-.094,a+.094,1.36-.079*Math.abs(i),z+.094,i%2==0?PAPER:tint);
                }
            }
            case MUSEUM -> {
                for(int i:new int[]{-1,1}){
                    for(int j=-1;j<=1;j++)seat(x+1.01*i,z+j*.87);
                    put(x+.69*i-.12,0,z-1.33,x+.69*i+.12,1.08,z+1.33,wood);
                }
                for(int j=-2;j<=2;j++){
                    double v=z+j*.55;
                    put(x-.47,0,v-.25,x+.47,1.15,v+.25,tint);
                    light(x-.45,1.15,v-.24,x+.45,1.21,v+.24);
                    put(x-.22,1.21,v-.17,x+.22,1.36+(.11*(j+2)),v+.17,GOLD);
                }
            }
        }
    }
    // Header sits in front of the dark screen with a cantilever anchored in
    // each back corner, rather than a floating title or a forest of columns.
    private void fascia(Use use,String name){
        double a=use==Use.LIBRARY?(y<0?.955:1.20):1.83;
        for(int side:new int[]{-1,1}){
            double u=a*side;
            put(u-.066,2.45,5.17,u+.066,2.98,5.30,wood);
            put(u-.084,2.90,4.54,u+.084,3.02,5.33,wood);
            light(u-.11,2.36,4.61,u+.11,2.72,4.83);
        }
        double w=a*2-.37;
        // The proscenium projects 0.81 m further than a cabinet. Its title
        // belongs on the front lip, or the beam masks it at normal eye level.
        double lip=use==Use.STAGE?3.65:4.52;
        put(-a-.19,2.88,lip-.07,a+.19,2.95,lip+.06,GOLD);
        b.sign(Spot.WAITING,cx,y+2.64,z0+dir*lip,0,-dir,w,.49,name);
        if(y>0&&(use==Use.STAGE||use==Use.WORKSHOP||use==Use.LIBRARY)){
            for(int j=0;j<7;j++){
                double v=4.24-j*.46;
                double u=a+.52*(j/6.0);
                put(-u,2.99,v-.08,u,3.09,v+.08,j%2==0?wood:tint);
            }
            for(int d:new int[]{-1,1}){
                put(d*a-.066,2.90,1.14,d*a+.066,3.00,4.69,wood);
                light(d*a-.04,2.83,1.28,d*a+.04,2.90,4.09);
            }
        }
    }
    private void compose(Use use,String name){
        // Central 1.9 m aisle and two distinct thresholds stay walkable.
        Point start=at(0,dir==1?(y<0?-2.85:-3.89):(y<0?-1.7:-2.79));
        b.rooms.add(dir==1?0:1,new Room(name,start,at(0,2.36)));
        box(-2.73,.004,.12,2.73,.015,5.38,tint,Part.MARKING);
        for(int i:new int[]{-1,1}){
            double x=2.54*i;
            box(x-.047,.016,.21,x+.047,.023,5.25,GOLD,Part.MARKING);
        }
        fascia(use,name);
        // Illuminated rear wainscot with an actual second exit on both sides.
        double span=use==Use.STAGE?2.59:use==Use.LIBRARY?1.47:2.07;
        put(-span,0,5.12,span,2.47,5.34,wood);
        put(-span+.14,.38,5.03,span-.14,2.26,5.12,tint);
        light(-span+.13,2.32,5.0,span-.13,2.37,5.14);
        // Each lit panel has its own relief. Nine slivers per panel; no new
        // scene budget and nothing protrudes into the passenger floor.
        for(int i=0;i<9;i++){
            double x=span*(i-4)/5.0;
            double t=(i-4)/4.,r=.5+.5*Math.sin((i+b.index*1.3)*.86);
            switch(use){
                case LIBRARY -> { // stacked page edges of two open books
                    double a=.7+.17*i;
                    put(-1.13+.26*(1-r),a,4.994,1.13-.26*r,a+.063,5.03,i%3==0?GOLD:PAPER);
                }
                case STAGE -> { // fans of nested velvet folds
                    double w=span*.087;
                    put(x-w,1.91-1.38*t*t,4.994,x+w,2.24,5.03,i%2==0?0x97392d:GOLD);
                }
                case TEA -> { // a landscape of rolling tea hills
                    double w=span*.098;
                    put(x-w,.41,4.994,x+w,.79+1.12*r,5.03,i%2==0?0x355c48:0x61774e);
                }
                case GARDEN -> { // an eight-petal flower with a gold centre
                    double u=i==8?0:1.25*Math.cos(i*Math.PI/4);
                    double v=1.32+(i==8?0:.62*Math.sin(i*Math.PI/4));
                    put(u-.23,v-.18,4.994,u+.23,v+.18,5.03,i==8?GOLD:PAPER);
                }
                case MUSEUM -> { // a tapered ink seal on a pale backing
                    double w=span*.094;
                    put(x-w,.49+.52*Math.abs(t),4.994,x+w,2.14-.52*Math.abs(t),5.03,
                        i==4?0x8d312a:i%2==0?GOLD:PAPER);
                }
                case WORKSHOP -> put(x-.069,.46,4.994,x+.069,.59+1.48*r,5.03,i%3==0?PAPER:GOLD);
            }
        }
        switch(use){
            case LIBRARY->{
                shelf(-1,.61,4.31);shelf(1,2.4,4.84);
                desk(1.72,1.10,1.17,1.64);seat(1.64,2.41);
                put(1.35,.88,.66,2.08,.906,1.24,PAPER);
                put(1.72,.906,.69,1.74,.92,1.21,INK);
                desk(-.31,4,2.38,.7);seat(-1.06,3.21);
            }
            case TEA->{
                for(int side:new int[]{-1,1}){
                    double x=side*1.83,z=side==1?1.59:3.24;
                    desk(x,z,1.25,1.11);seat(x,z-.99);seat(x,z+.99);
                    if(b.index==20){
                        for(int j=-2;j<=2;j++){
                            put(x-.44,.88,z+j*.20-.014,x+.44,.90,z+j*.2+.014,INK);
                            put(x+j*.2-.014,.90,z-.44,x+j*.2+.014,.908,z+.44,INK);
                        }
                        for(int j:new int[]{-1,1})put(x+j*.2-.07,.91,z-.07,x+j*.2+.07,.97,z+.07,j>0?PAPER:INK);
                    }else{
                        put(x-.17,.88,z-.16,x+.17,1.15,z+.16,tint);
                        for(int j:new int[]{-1,1})put(x-.06,.88,z+.31*j-.063,x+.06,1.014,z+.31*j+.063,PAPER);
                    }
                }
                greenery(-2.04,.58,0);greenery(2.04,4.43,2);
            }
            case STAGE->{
                put(-2.51,0,3.7,2.51,.41,5.09,wood);
                put(-2.56,.41,3.62,2.56,.45,5.10,0xc77e50);
                for(int i:new int[]{-1,1}){
                    for(int j=0;j<3;j++){
                        double x=i*(2.36-.18*j);
                        put(x-.09,.46,3.8+j*.19,x+.09,2.45,4.14+j*.19,tint);
                        seat(i*(1.11+.64*(j%2)),.38+j*.95);
                    }
                }
                put(-2.63,2.39,3.71,2.63,2.57,4.48,wood);
                light(-1.73,2.34,3.86,1.73,2.39,4.19);
            }
            case WORKSHOP->{
                shelf(-1,1.73,4.8);
                desk(1.9,2.7,1.25,4.22);
                for(int j=0;j<5;j++){
                    double z=1.06+j*.78;
                    put(1.61,.88,z-.23,2.18,.97,z+.23,0x443633);
                    put(1.72,.97,z-.16,2.10,1.08+j*.046,z+.16,tint);
                    put(1.82,1.08+j*.046,z-.09,2,1.21+j*.046,z+.09,PAPER);
                }
                seat(-1.64,.85);seat(-1.39,3.13);
            }
            case GARDEN->{
                for(int i=0;i<4;i++)greenery(-1.87+.29*Math.cos(i),.53+i*1.25,i);
                for(int i=0;i<3;i++)greenery(1.89+.24*Math.sin(i),1.33+i*1.48,4-i);
                for(int i=0;i<4;i++){
                    double v=.46+i*1.28;
                    put(2.49,0,v,2.65,2.38,v+.069,wood);
                    box(2.49,2.35,v-.06,2.66,2.48,v+1.01,0x79a89b,Part.GLASS);
                    light(1.53,2.33,v,2.52,2.39,v+.06);
                }
                seat(.90,3.68);seat(.04,3.68);
            }
            case MUSEUM->{
                for(int i:new int[]{-1,1})for(int j=0;j<2;j++){
                    double x=i*1.84,z=.95+j*2.37+.28*i;
                    put(x-.55,0,z-.54,x+.55,.74,z+.54,wood);
                    light(x-.5,.74,z-.49,x+.5,.79,z+.49);
                    for(int k=0;k<4;k++){
                        double w=.14+.056*((k+b.index)%4);
                        put(x-w,.79+k*.18,z-w,x+w,.97+k*.18,z+w,k%2==0?tint:GOLD);
                    }
                    box(x-.5,.79,z-.49,x+.5,1.76,z+.49,0xaacdc9,Part.GLASS);
                    put(x-.51,1.76,z-.5,x+.51,1.81,z+.5,wood);
                }
            }
        }
    }
}
