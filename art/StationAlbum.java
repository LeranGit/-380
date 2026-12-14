import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Twenty original little panoramas for Harmony380. Pixel forms drawn directly
 * in Java; independent of the installed locale, platform fonts and network.
 * java -Djava.awt.headless=true art/StationAlbum.java
 */
public final class StationAlbum {
    static final int W=256,H=160;
    static final int PAPER=0xffefc9, JADE=0x337673, LAKE=0x4f928c, INK=0x1b3a40, RUST=0xad4030, LEAF=0x6e8a59,
        GOLD=0xeab866, HAZE=0xbcc6a9, PINK=0xeb9a84, DEEP=0x244e50, MIST=0xe4dbb4, SOIL=0xa36a43, SNOW=0xfff6d9;
    final BufferedImage sheet=new BufferedImage(1024,1024,BufferedImage.TYPE_INT_RGB);
    Graphics2D g;
    void ink(int c){g.setColor(new Color(c));}
    void area(int c,int x,int y,int w,int h){ink(c);g.fillRect(x,y,w,h);}
    void disk(int c,int x,int y,int r){ink(c);g.fillOval(x-r,y-r,r*2,r*2);}
    void shape(int color,int... xy){
        int n=xy.length/2;int[] x=new int[n],y=new int[n];
        for(int i=0;i<n;i++){x[i]=xy[i*2];y[i]=xy[i*2+1];}
        ink(color);g.fillPolygon(x,y,n);
    }
    void stroke(int color,int thickness,int... xy){
        int n=xy.length/2;int[] x=new int[n],y=new int[n];
        for(int i=0;i<n;i++){x[i]=xy[i*2];y[i]=xy[i*2+1];}
        ink(color);g.setStroke(new BasicStroke(thickness,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
        g.drawPolyline(x,y,n);
    }
    void begin(int id){
        if(g!=null)g.dispose();
        g=sheet.createGraphics();g.translate((id%4)*W,(id/4)*H);g.clipRect(0,0,W,H);
    }
    void wash(int sky,int low,int lowY,int light,int x,int y,int size){
        area(sky,0,0,W,H);
        for(int k=0;k<9;k++){
            int r=((sky>>16&255)*(9-k)+(low>>16&255)*k)/9,
                g=((sky>>8&255)*(9-k)+(low>>8&255)*k)/9,b=((sky&255)*(9-k)+(low&255)*k)/9;
            area(r<<16|g<<8|b,0,k*lowY/9,W,H);
        }
        disk(light,x,y,size);
        area(low,x-size-20,y+size*2/3,size*2+24,2);
    }
    void mountains(int c,int x,int y,int a,int h){
        shape(c,x-a,y,x-63*a/100,y-21*h/100,x-49*a/100,y-44*h/100,
              x-34*a/100,y-38*h/100,x-19*a/100,y-70*h/100,x-a/8,y-68*h/100,x,y-h,
              x+31*a/100,y-h/2,x+a/2,y-h*37/100,x+61*a/100,y-h*44/100,x+a,y);
    }
    void lake(int c,int q,int y){
        area(c,0,y,W,H-y);
        for(int j=0;j<26;j++){
            int x=(j*27+j*j*9)%277-26,t=y+(3+11*j*j+13*j)%(H-y);
            area(q,x,t,11+j*7%36,1);if(j%6==0)area(q,x-12,t-2,9,1);
        }
    }
    void pine(int x,int y,int h,int c){
        int r=h/4;
        stroke(INK,2,x,y,x+1,y-h/3,x-2,y-h/2,x,y-9*h/10);
        for(int j=0;j<4;j++){
            int a=y-h+h*j/5, d=(j+1)*r/4+2;
            shape(c,x,a,x+d,a+h/4,x+1,a+h/5,x-d,a+h/4);
        }
    }
    void tree(int x,int y,int h,int c){
        int r=h/4;
        stroke(INK,2,x,y,x+2,y-h/2,x-r,y-h+r,x+2,y-h/2,x+r,y-h+r);
        disk(c,x-r,y-h+r*3/2,r);
        disk(c,x+r,y-h+r,r);
        disk(c,x-r/3,y-h+r/2,r);
        disk(c,x+r/2,y-h+r*5/3,r*2/3);
    }
    void pavilion(int x,int y,int w,int h,int c,int roof){
        int e=h/3;
        for(int i=-1;i<=1;i+=2)area(c,x+i*(w-6),y-h,3,h);
        area(c,x-w+4,y-h+1,w*2-8,3);
        area(roof,x-w+1,y,w*2,3);
        shape(roof,x-w-7,y-h-4,x-w+6,y-h-2,x-w/2,y-h-5,x-2,y-h-e,x,y-h-e-4,
              x+3,y-h-e,x+w/2,y-h-5,x+w-6,y-h-2,x+w+7,y-h-4,x+w-3,y-h+3,x-w+3,y-h+3);
        stroke(GOLD,1,x-w-5,y-h-4,x-w+6,y-h-2,x-w/2,y-h-5,x,y-h-e-2,x+w/2,y-h-5,x+w-6,y-h-2,x+w+4,y-h-4);
        disk(GOLD,x,y-h+6,2);
    }
    void village(int x,int y,int n,int c){
        for(int i=0;i<n;i++){
            int a=x+i*17,h=9+(i*i+7)%8;
            area(PAPER,a,y-h,16,h);area(c,a+4,y-h+4,3,4);area(c,a+10,y-6,3,6);
            shape(c,a-3,y-h+1,a+4,y-h-5,a+12,y-h-5,a+18,y-h+1);
        }
    }
    void birds(int x,int y,int n,int c){
        for(int j=0;j<n;j++){
            int a=x+j*10,v=y+j*j%6-j;
            stroke(c,1,a,v,a+3,v+2,a+7,v-2);
        }
    }
    void rail(int y,int x,int wide){
        for(int q=7;q<W;q+=36)area(DEEP,q,y,3,25);
        area(INK,0,y,W,3);
        shape(SNOW,x,y-1,x+12,y-8,x+wide,y-8,x+wide+12,y-1);
        area(INK,x+12,y-6,wide-12,2);
        area(RUST,x+8,y-3,wide-3,1);
        for(int k=x+24;k<x+wide-1;k+=24)area(SNOW,k,y-6,1,4);
    }
    void finish(){
        // Little shared artist's mark; never imitating a historic seal.
        area(RUST,235,130,10,16);
        stroke(PAPER,1,237,132,242,132,242,134,239,134,239,140,242,140,242,143,237,143,237,137,243,137);
    }
    void ridge(){
        wash(0xb5c9c3,PAPER,86,0xd15d3e,90,43,19);
        mountains(0xb5bba1,177,98,190,70);mountains(LAKE,64,131,172,76);
        mountains(JADE,211,149,148,82);shape(DEEP,0,116,68,105,112,125,148,124,230,82,256,78,256,160,0,160);
        rail(99,15,125);pavilion(183,95,19,17,RUST,INK);
        for(int i=0;i<5;i++)pine(16+11*i,156+(i%2)*10,45-i*4,INK);
        birds(114,46,4,INK);
    }
    void peach(){
        wash(0xd3d0af,0xffe6c2,85,0xf0ad67,183,45,20);
        mountains(HAZE,112,88,168,57);area(LEAF,0,83,W,77);
        village(100,99,7,JADE);lake(0x8ead99,MIST,106);
        shape(DEEP,0,112,30,102,65,110,117,113,66,143,0,143);
        for(int j=0;j<4;j++)tree(62+j*30,113,27+7*(j%3),j%2==0?PINK:0xd5746b);
        stroke(INK,6,0,125,28,101,44,61,43,42,84,13);
        stroke(DEEP,3,19,98,16,51,9,28,61,51,132,39,149,29,89,38,86,22);
        for(int[] a:new int[][]{{20,40},{49,24},{88,20},{139,33},{104,44},{53,52}}){
            disk(PINK,a[0],a[1],11);disk(0xf5b7a0,a[0]+8,a[1]-6,9);disk(0xd76b5f,a[0]+1,a[1]-8,4);
        }
        for(int i=0;i<14;i++)area(PINK,54+17*i%177,59+(i*i*7)%86,2,2);
        birds(193,26,3,DEEP);
    }
    void gate(){
        wash(0xabc1bd,MIST,102,SNOW,62,50,24);
        mountains(0x819a8b,140,120,155,72);area(0xc8a679,0,110,256,50);
        shape(SNOW,118,115,153,115,223,160,75,160);
        for(int j=0;j<3;j++){
            int x=20+80*j,h=53+(j==1?24:5);
            area(DEEP,x-18,120-h,86,h);
            area(SOIL,x-18,123-h,86,4);
            pavilion(x+24,120-h,39,16,RUST,INK);
            int r=14+(j==1?5:0);
            disk(MIST,x+24,111-r,r); area(MIST,x+24-r,111-r,2*r,r+9);
            if(j==1)pavilion(x+24,120-h-18,24,13,RUST,INK);
        }
        for(int j=0;j<9;j++)area(JADE,0,122+j*4,80-j*3,2);
        birds(187,32,5,INK);
    }
    void alley(){
        wash(0xb6cfc2,SNOW,95,0xe4834e,143,50,18);mountains(0x9eaf95,78,103,165,66);
        lake(0x568e86,0x8fb6ac,110);
        village(30,110,13,DEEP);
        for(int i=0;i<4;i++){
            int a=8+i*26,e=39+i*13;
            shape(i%2==0?0xf6e1be:0xe7c597,a-11,e+10,a,e,a+23,e,a+23,125-i*3,a-11,126-i*3);
            area(INK,a,e-4,26,5);area(JADE,a+8,e+19,7,16);
        }
        stroke(INK,6,95,125,120,108,142,102,167,103,207,119);
        stroke(PAPER,2,95,121,120,104,142,98,167,99,207,115);
        tree(221,119,43,LEAF);pine(237,130,62,DEEP);birds(128,29,3,JADE);
    }
    void mirror(){
        wash(0x17354b,0x7c94a0,83,SNOW,135,44,27);
        mountains(0x3c6770,22,76,93,51);mountains(DEEP,209,91,109,62);
        lake(0x245563,0x48808a,80);
        for(int j=0;j<17;j++){int a=Math.abs(8-j)*2;area(j%3==0?GOLD:MIST,109+a,91+j*3,49-a*2,1);}
        rail(78,113,83);
        pavilion(55,91,30,24,GOLD,INK);pavilion(55,64,20,16,GOLD,INK);
        shape(INK,0,80,44,87,97,90,76,103,0,118);
        for(int k=0;k<4;k++)pine(251-8*k,123-5*k,36+k*4,INK);
        stroke(GOLD,2,172,104,200,104,204,101);
        area(INK,192,93,1,10);shape(PAPER,193,91,201,100,193,100);
    }
    void cloud(){
        wash(0x1a4f56,0x86ada1,121,PAPER,65,40,25);
        mountains(LAKE,214,124,130,70);
        mountains(JADE,46,150,136,79);
        for(int i=0;i<7;i++){
            int w=32-i*2,x=124+i*5,h=131-15*i;
            area(DEEP,x-w,h-12,2*w,12);
            for(int k=x-w+5;k<x+w-3;k+=9)area(GOLD,k,h-9,4,8);
            stroke(INK,4,x-w-11,h-17,x-w,h-13,x+w,h-13,x+w+10,h-17);
            stroke(PAPER,1,x-w-7,h-17,x-w,h-14,x+w,h-14,x+w+8,h-17);
        }
        pavilion(158,29,22,14,RUST,INK);
        area(INK,8,110,104,5);area(PAPER,17,108,90,2);
        shape(0xaac7ba,0,123,82,123,34,130,150,130,132,138,256,135,256,160,0,160);
        birds(60,56,3,DEEP);
    }
    void forest(){
        wash(0xa9c3ab,MIST,115,SNOW,184,40,27);
        mountains(0x86a08a,80,101,129,53);area(0x6f8d69,0,99,256,61);
        for(int i=0;i<20;i++)pine(i*14,99+8*(i%3),28+i*9%46,JADE);
        rail(109,67,136);
        for(int i=0;i<6;i++)pine(i*15-5,156,88-i*4,DEEP);
        for(int i=0;i<4;i++)pine(228+i*12,153,64+i*10,INK);
        shape(INK,0,120,49,139,167,148,256,124,256,161,0,161);
        birds(111,25,4,INK);
    }
    void court(){
        wash(0x9fc2bc,PAPER,90,0xe58650,120,44,17);mountains(LAKE,111,113,98,58);
        pavilion(120,119,29,25,RUST,INK);area(LEAF,0,122,256,38);
        tree(75,123,46,0xe58b5b);
        shape(INK,0,0,256,0,256,160,170,160,170,111,192,84,192,53,156,13,83,13,48,52,48,91,73,116,73,160,0,160);
        stroke(GOLD,4,67,154,67,119,42,94,42,49,79,8,159,8,198,49,198,88,176,114,176,154);
        for(int x:new int[]{16,213})for(int j=0;j<6;j++)stroke(0x997949,2,x,13+22*j,x+10,3+22*j,x+20,13+22*j,x+10,23+22*j,x,13+22*j);
        shape(PAPER,113,120,127,120,157,160,82,160);
    }
    void market(){
        wash(0x20364d,0xb67957,84,PAPER,139,31,18);mountains(DEEP,105,110,172,65);
        village(55,100,10,INK);area(SOIL,0,99,256,61);
        shape(GOLD,112,99,151,99,235,160,68,160);
        for(int side=0;side<2;side++)for(int i=4;i>=0;i--){
            int x=side==0?12+i*22:246-i*21,y=132-i*8,w=18-i*2,h=77-i*13;
            area(side==0?RUST:DEEP,x-w,y-h,w*2,h);pavilion(x,y-h+14,w,15,GOLD,INK);
            area(GOLD,x-w+6,y-h+11,w+3,h-14);
            if(i<3)disk(0xf17237,x+(side==0?w+1:-w),y-h+20,5);
        }
        stroke(INK,1,0,8,115,50,189,38,256,10);
        for(int j=0;j<7;j++)disk(j%2==0?GOLD:RUST,20+j*33,24+10*(3-Math.abs(j-3)),5);
    }
    void grain(){
        wash(0x92b7b2,PAPER,74,RUST,69,37,20);mountains(0x759683,175,89,147,50);
        village(70,91,10,DEEP);
        area(GOLD,0,91,W,69);
        for(int i=0;i<5;i++){
            int y=91+i*13;
            shape(i%2==0?0x83904a:0xc9903e,0,y,113,y+6,256,y-2,256,y+4,115,y+10,0,y+8);
        }
        rail(85,11,117);shape(MIST,151,91,143,91,28,160,61,160);
        for(int x=174;x<256;x+=11){
            int y=96+(x*17)%29;
            stroke(DEEP,2,x,158,x+9,y);
            for(int k=0;k<5;k++)stroke(k%2==0?INK:DEEP,2,x+7,y+k*6,x+2,y+k*6-6,x+9,y-5+k*6,x+14,y-8+k*6);
        }
    }
    void ports(){
        wash(0x7ea6aa,PAPER,70,RUST,172,35,16);
        mountains(0x648a82,63,79,149,54);mountains(JADE,199,83,115,39);
        village(111,82,9,INK);lake(0x35767c,0x77a997,85);
        for(int i=0;i<4;i++){
            int x=62+35*i,y=101+11*(i%2);
            area(INK,x,y-20,1,22);shape(i%2==0?PAPER:GOLD,x+2,y-22,x+12,y-4,x+2,y-4);
            stroke(INK,3,x-8,y-2,x-3,y+1,x+12,y+1,x+16,y-3);
        }
        for(int i=0;i<7;i++){
            int x=i*13;
            area(DEEP,x,127,4,25);area(DEEP,166+x,134,4,25);
        }
        area(SOIL,0,124,90,6);area(INK,166,131,90,6);
        pavilion(29,124,25,22,RUST,INK);pavilion(211,131,19,16,INK,DEEP);
        birds(102,21,4,INK);
    }
    void moon(){
        wash(0x131e39,0x45707a,95,PAPER,132,48,23);
        mountains(DEEP,89,104,125,57);lake(0x1f535d,LAKE,102);
        for(int i=0;i<10;i++)area(i%2==0?MIST:GOLD,110+i*2,104+i*3,42-i*3,1);
        for(int k=0;k<17;k++){
            int x=k*16;
            int a=(int)(108-25*Math.cos((x-128)*Math.PI/190.));
            area(INK,x,a,7,6);if(k%3==0)area(INK,x,a,4,35-(int)(a-83));
        }
        stroke(GOLD,2,0,121,47,102,83,88,125,82,167,86,220,103,256,122);
        ink(INK);g.setStroke(new BasicStroke(131));g.drawOval(-12,-54,280,278);
        ink(GOLD);g.setStroke(new BasicStroke(3));g.drawOval(51,9,154,154);
        stroke(INK,3,0,154,256,154);
    }
    void pages(){
        wash(0xa1c3b8,0xffe6b7,96,0xd26843,73,42,24);
        mountains(HAZE,179,117,168,65);village(34,102,11,JADE);
        area(LEAF,0,103,256,57);
        for(int j=5;j>=0;j--){
            int y=143-j*7;
            shape(j%2==0?PAPER:0xe5c79e,21,y-18,78,y-15,122,y-4,166,y-15,224,y-18,222,y-12,166,y-10,122,y+1,79,y-10,25,y-12);
            stroke(DEEP,1,21,y-18,78,y-15,122,y-4,166,y-15,224,y-18);
        }
        pavilion(123,99,34,22,RUST,INK);
        stroke(INK,4,243,155,218,92,226,35,212,21,174,14);
        for(int j=0;j<8;j++)disk(j%2==0?LEAF:DEEP,142+j*13,12+7*(j%3),17);
        birds(57,30,4,DEEP);
    }
    void terrace(){
        wash(0xb54330,0xf5c891,91,PAPER,133,58,34);
        mountains(0xbe744d,175,98,204,35);
        area(0x545f54,0,98,256,62);
        shape(PAPER,82,160,124,95,138,95,181,160);
        for(int j=0;j<4;j++){
            int k=j*10+104;
            area(INK,0,k,97-5*j,4);area(DEEP,159+5*j,k,104,4);
        }
        for(int x:new int[]{56,205}){
            area(INK,x-20,67,40,50);area(RUST,x-16,69,32,44);
            for(int k=-1;k<=1;k++)area(GOLD,x+k*10-2,74,4,29);
            pavilion(x,67,25,17,INK,INK);pavilion(x,46,17,14,GOLD,INK);
        }
        for(int j=0;j<8;j++)area(SOIL,113-4*j,111+7*j,36+j*8,2);
        birds(99,65,4,INK);
    }
    void bends(){
        wash(0x97bdb3,MIST,75,RUST,200,28,16);
        mountains(0x81a08b,80,84,161,55);lake(0x489093,0x97bcab,86);
        for(int i=0;i<3;i++){
            int y=86+29*i;
            if(i%2==0){
                shape(i==0?JADE:DEEP,0,y-41,61,y-38,128,y-17,163,y-3,132,y+3,0,y+5);
                shape(PAPER,0,y,133,y-2,77,y+4,0,y+10);
                pavilion(96,y-9,15,13,SOIL,INK);
                for(int j=0;j<5;j++)pine(13+j*13,y-8,27-j*3,INK);
            }else{
                shape(LEAF,256,y-31,197,y-21,131,y-3,195,y+4,256,y+6);
                village(191,y,4,DEEP);
            }
        }
        birds(141,45,3,DEEP);
    }
    void stone(){
        wash(0xf3c379,0xffe8bf,98,RUST,135,53,28);
        mountains(0xb47143,170,120,138,73);
        shape(RUST,0,38,39,21,80,22,87,47,149,65,166,49,207,43,231,29,256,28,256,164,0,164);
        shape(0x893f34,0,74,86,55,159,80,240,48,256,48,256,160,0,160);
        disk(INK,126,112,43);area(INK,83,112,86,48);
        disk(GOLD,126,116,26);area(GOLD,100,116,52,44);
        mountains(0xa25a36,121,130,31,18);
        for(int j=0;j<9;j++)area(j%2==0?INK:PAPER,95-j*6,127+j*4,62+12*j,4);
        for(int j=0;j<3;j++){pine(24+j*15,117,43-j*6,DEEP);pine(190+j*18,122,34+j*5,INK);}
        birds(142,27,4,DEEP);
    }
    void street(){
        wash(0x2a4858,0x849c8e,90,PAPER,175,32,19);
        mountains(0x446d6b,119,97,140,64);
        village(0,102,16,INK);
        area(0x426462,0,103,256,57);
        for(int j=0;j<11;j++){
            int x=j%2==0?13+(j/2)*16:234-(j/2)*17,h=84-6*j;
            area(j%2==0?DEEP:RUST,x-12,130-h,30,h);
            for(int k=0;k<4;k++)if(h>11+15*k)area(j%3==0?PAPER:GOLD,x-6,134-h+15*k,18,6);
            stroke(INK,5,x-16,130-h,x+20,130-h);
        }
        shape(0xcbac75,112,102,150,102,221,160,44,160);
        area(INK,62,67,131,8);area(RUST,69,51,117,16);
        for(int j=0;j<12;j++)area(GOLD,71+j*10,54,6,9);
        shape(INK,58,50,73,47,96,38,153,38,174,45,198,49,176,52,75,52);
        for(int i=0;i<5;i++){disk(RUST,87+i*20,79,4);area(GOLD,86+i*20,77,2,4);}
    }
    void waterside(){
        wash(0xb4d0ca,PAPER,97,0xcf6542,163,54,21);
        mountains(0x88ab9a,133,86,203,49);
        mountains(JADE,33,105,123,66);lake(0x79aaa1,0xb2c2a0,103);
        for(int i=0;i<9;i++)area(DEEP,i*13,106,3,17);
        area(INK,0,104,123,4);pavilion(77,104,39,27,RUST,INK);
        for(int i=0;i<3;i++)tree(13+i*8,99,37+i*8,LEAF);
        stroke(INK,2,163,123,169,127,188,127,195,123);
        area(INK,182,102,1,23);shape(PAPER,181,101,166,122,181,122);
        birds(182,36,4,DEEP);birds(148,75,2,DEEP);
    }
    void board(){
        wash(0xe5be83,PAPER,79,0xc5593e,185,33,18);
        mountains(0x658f82,111,72,176,42);village(14,82,12,DEEP);
        shape(SOIL,-18,161,47,77,209,77,274,161);
        for(int j=0;j<7;j++){
            int x=51-j*8,z=81+j*j*2;
            if(z>=155)break;
            stroke(INK,1,x,z,256-x,z);stroke(INK,1,52+j*25,81,5+j*41,154);
        }
        for(int[] p:new int[][]{{102,89,4,0},{128,89,4,1},{125,99,5,0},{92,113,7,0},{164,113,7,1},{85,131,9,1},{170,131,9,0}}){
            disk(0x604b39,p[0]+2,p[1]+2,p[2]);disk(p[3]==1?PAPER:INK,p[0],p[1],p[2]);
        }
        pine(13,133,93,INK);pine(246,125,71,DEEP);
        birds(45,27,5,JADE);
    }
    void great(){
        wash(0x6d9fa6,PAPER,102,0xed8551,78,58,26);
        mountains(HAZE,197,105,174,83);mountains(LAKE,121,121,153,71);
        mountains(JADE,39,144,83,81);mountains(DEEP,213,165,154,107);
        stroke(PAPER,6,-13,111,46,116,108,99,184,102,265,83);
        stroke(RUST,3,-13,114,46,119,108,102,184,105,265,86);
        for(int i=0;i<6;i++)area(INK,46+i*29,118-4*i,3,54);
        pavilion(178,98,29,23,RUST,INK);pavilion(178,71,18,15,RUST,INK);
        shape(INK,0,128,88,153,189,143,256,112,256,160,0,160);
        for(int i=0;i<6;i++)pine(247-i*11,160,61-i*7,INK);
        birds(72,24,3,DEEP);
    }
    void run()throws Exception{
        for(int i=0;i<20;i++){
            begin(i);
            switch(i){
                case 0->ridge();case 1->peach();case 2->gate();case 3->alley();case 4->mirror();
                case 5->cloud();case 6->forest();case 7->court();case 8->market();case 9->grain();
                case 10->ports();case 11->moon();case 12->pages();case 13->terrace();case 14->bends();
                case 15->stone();case 16->street();case 17->waterside();case 18->board();case 19->great();
            }
            finish();
        }
        g.dispose();
        ImageIO.write(sheet,"png",new File("src/main/resources/assets/harmony380/textures/station_plates.png"));
    }
    public static void main(String[] args)throws Exception{new StationAlbum().run();}
}
