import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Original pixel drawings for the twenty local station interiors.
 * No third-party pictures, texture packs, fonts, or random noise.
 * Rebuild from the repository root: java -Djava.awt.headless=true art/StationArt.java
 */
public final class StationArt {
    static final String DEST="src/main/resources/assets/harmony380/textures/";
    final BufferedImage sheet=new BufferedImage(1024,1024,BufferedImage.TYPE_INT_RGB);
    Graphics2D g;
    void ink(int rgb){g.setColor(new Color(rgb));}
    void line(int rgb,int stroke,int... p){
        ink(rgb);g.setStroke(new BasicStroke(stroke,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
        int n=p.length/2; int[] x=new int[n],y=new int[n];
        for(int i=0;i<n;i++){x[i]=p[i*2];y[i]=p[i*2+1];}
        g.drawPolyline(x,y,n);
    }
    void fill(int rgb,int x,int y,int w,int h){ink(rgb);g.fillRect(x,y,w,h);}
    void tile(int index,int rgb){
        if(g!=null)g.dispose();
        g=sheet.createGraphics();
        g.translate(256*(index%4),256*(index/4));g.clipRect(0,0,256,256);
        fill(rgb,0,0,256,256);
    }
    void border(int rgb,int w,int margin){
        int n=255-margin;
        line(rgb,w,margin,margin,n,margin,n,n,margin,n,margin,margin+w);
    }
    void paving(){
        tile(1,0xd0d1cf);
        for(int j=0;j<4;j++)for(int i=0;i<4;i++){
            int x=64*i,y=64*j;
            int face=0xeeeeeb+0x010101*((i*7+j*3+i*j*11)%9);
            fill(0xfffffe,x+1,y+1,62,62);
            fill(face,x+2,y+2,61,61);
            // Only corner stone, a spare eight-petal knot on the diagonal.
            if((i==0||i==3)&&(j==0||j==3)){
                line(0xd7d9d5,2,x+32,y+13,x+51,y+32,x+32,y+51,x+13,y+32,x+32,y+13);
                for(int k=-1;k<=1;k+=2){
                    line(0xe0e1df,2,x+32,y+32+14*k,x+38,y+32+6*k,x+32,y+32,x+26,y+32+6*k,x+32,y+32+14*k);
                }
            }
        }
    }
    void plaster(){
        tile(2,0xf6f4ee);
        for(int j=0;j<8;j++){
            int n=0xf0efec+0x010101*((j*7)%12);
            fill(n,0,j*32,256,32);
        }
        // Paired incised stone sill, not false entrances.
        fill(0xdad7ce,0,239,256,3);
        fill(0xeae5df,0,242,256,10);
        fill(0xc7c6c3,0,252,256,4);
        line(0xfffcf5,2,0,238,256,238);
    }
    void brick(){
        tile(3,0xc2c3be);
        for(int j=0;j<8;j++)for(int i=-1;i<4;i++){
            int x=64*i+32*(j%2),y=32*j;
            int n=0xe1e0de+0x010101*((100+i*13+j*11+i*i+j*j)%22);
            fill(0xffffff,x+1,y+1,62,30);
            fill(n,x+2,y+2,61,29);
        }
    }
    void wood(){
        tile(4,0xc5bdb8);
        for(int j=0;j<6;j++){
            int y=j*43;
            fill(0xfff4e6,0,y+1,256,42);
            fill(0xede1d9+0x010101*(j*11%14),0,y+2,256,40);
            for(int k=0;k<3;k++){
                int p=y+6+k*12;
                line(0xe7d9d2,2,0,p,50,p,94,p+4,110,p,160,p,198,p-3,222,p,256,p);
            }
        }
    }
    void roof(){
        tile(5,0xa5aeb5);
        for(int x=0;x<256;x+=16)for(int y=-32;y<256;y+=32){
            int Y=y+x%32;
            fill(0xbcc7cb,x,Y,15,31);
            fill(0xdfebee,x+2,Y,12,30);
            fill(0xf4f8f6,x+3,Y,7,29);
            fill(0xffffff,x+5,Y,2,30);
            fill(0xd4e1de,x+1,Y+28,14,2);
        }
    }
    void relief(int tile) {
        tile(tile,0xb7bcb4);
        fill(0xb2cdc8,0,8,256,240);
        fill(0xece2c8,0,22,256,210);
        fill(0x9aaeb1,0,36,256,184);
        fill(0xd5e6e4,0,45,256,166);
        for(int x=-128;x<=256;x+=128){
            if(tile==6){
                // A curled cloud passing through an auspicious knot.
                line(0x91aaa9,16,x,164,x+31,164,x+31,116,x+45,87,x+60,92,x+64,111,x+80,85,x+98,92,x+103,118,x+88,147,x+69,147);
                line(0xffedc9,9,x,158,x+27,158,x+27,112,x+44,83,x+59,88,x+63,107,x+78,81,x+96,88,x+101,114,x+87,142,x+68,142);
                line(0xffebc7,7,x+91,158,x+128,158);
            }else{
                line(0x809496,18,x,169,x+115,169,x+115,78,x+15,78,x+15,134,x+79,134,x+79,108,x+48,108);
                line(0xffeec8,11,x,165,x+112,165,x+112,74,x+12,74,x+12,130,x+76,130,x+76,104,x+45,104);
            }
        }
    }
    void coffer(){
        tile(8,0xb4c6c7);
        border(0xffedcf,5,5);border(0x7e8f91,7,12);
        border(0xf7f2dd,9,22);border(0x8da6a8,5,31);
        fill(0xebede7,35,35,186,186);
        for(int i=0;i<8;i++){
            line(0xc3b39a,5,128,38,143,83,128,120,113,83,128,38);
            line(0x788f8c,3,128,44,136,83,128,106,120,83,128,44);
            line(0xd7caab,4,128,91,143,106,143,137,113,137,113,106,128,91);
            g.rotate(Math.PI/4,128,128);
        }
        fill(0xfff0cb,113,113,31,31);
        line(0xac9b83,4,113,113,144,113,144,144,113,144,113,113);
    }
    void window(){
        tile(9,0xb6aa9f);border(0xfff6de,9,8);border(0x786d6a,6,16);
        fill(0xc0b8b5,23,22,210,210);
        for(int i=0;i<5;i++){
            int x=30+49*i;
            line(0xf8e4c8,6,x,22,x,234);line(0xfff2d4,5,22,x,234,x);
            if(i==4)break;
            for(int j=0;j<4;j++){
                int y=30+49*j;
                line(0xf5deb8,5,x+24,y,x+49,y+24,x+24,y+49,x,y+24,x+24,y);
            }
        }
        fill(0xe8dcc4,104,104,48,48);
        line(0x98796c,5,128,105,151,128,128,151,105,128,128,105);
        fill(0xfff9da,121,121,15,15);
    }
    void pier(){
        tile(10,0xeee8dd);
        for(int j=0;j<2;j++){
            fill(0xbeb7b0,0,0,256,8);
            fill(0xffe1ac,0,9,256,5);
            fill(0xcdc6b1,0,14,256,2);
            for(int x=0;x<256;x+=32)line(0xe0c8ac,5,x,16,x+16,24,x+32,16);
            g.rotate(Math.PI,128,128);
        }
        fill(0xd3d3cb,4,0,5,256);fill(0xfefbf6,12,0,3,256);
        fill(0xe4dcd2,232,0,10,256);
    }
    void pool(){
        tile(11,0xd9e8e6);
        for(int j=0;j<12;j++){
            int x=(31*j+7*j*j+5)%256,y=j*21+7;
            line(0xafccc9,2,x,y,x+16,y,x+22,y-3,x+29,y,x+56,y);
            line(0xf6fff4,2,x-17,y+3,x+21,y+3);
            line(0xc1d3d7,2,x-52,y+12,x-15,y+12);
        }
    }
    void rim(){
        tile(12,0xe7e6df);
        fill(0xfff1d5,0,4,256,11);fill(0xb8b5a9,0,15,256,12);
        fill(0xadafa9,0,225,256,15);fill(0xf6e6c5,0,241,256,10);
        for(int i=0;i<8;i++){
            int x=i*32;
            fill(0xf6efdb,x+1,34,28,171);fill(0xc5cccb,x+24,42,7,176);
        }
        tile(13,0xf0ebe1);fill(0xfffff7,0,0,256,9);fill(0xb2aca1,0,238,256,18);
        for(int i=0;i<4;i++)fill(0xc9c5bf,64*i,0,2,256);
        tile(14,0xb5c7c5);
        for(int i=0;i<256;i+=16){
            fill(0xf8f9e4,i,0,12,256);fill(0xe3e7db,i+6,0,6,256);
        }
        fill(0xe9debd,0,6,256,4);fill(0xe9debd,0,238,256,4);
        tile(15,0xfff6e4);
        fill(0xb79a6e,0,0,256,13);fill(0xc9af7d,0,239,256,17);
        for(int x=0;x<256;x+=16)fill(0xffe7cd,x,13,3,226);
    }
    void run()throws Exception{
        tile(0,0xffffff);paving();plaster();brick();wood();roof();relief(6);relief(7);
        coffer();window();pier();pool();rim();g.dispose();
        ImageIO.write(sheet,"png",new File(DEST+"station_ink.png"));
    }
    public static void main(String[] args)throws Exception{new StationArt().run();}
}
