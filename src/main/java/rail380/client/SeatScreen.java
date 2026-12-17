package rail380.client;

import net.minecraft.*;
import rail380.app.Seating;
import rail380.app.Service;

/** Non-pausing seat map. A click is a request, never a local change of position. */
final class SeatScreen extends class_437 {
    private static final int W=296,H=218, WHITE=0xffffffff, INK=0xff16344d, GRAY=0xff536d81,
        BLUE=0xff0074c7, ICE=0xffe5f4ff, LINE=0xffadcee6, GREEN=0xff008669;
    private final int mount,coach,current,suggested,rows;
    private final String letters;
    private int x,y;
    private boolean sent;
    SeatScreen(Service.Sample f){
        super(class_2561.method_43470("和谐号 · 车厢选座"));
        mount=f.mount();
        coach=f.coach();
        rows=Seating.rows(coach);
        letters=Seating.letters(coach);
        current=f.walk()<0?Seating.code(coach,Seating.label(coach,f.seat())):0;
        suggested=current!=0?current:Seating.nearest(coach,f.along(),f.side(),f.reverse());
    }
    @Override public boolean method_25421(){return false;}
    void check(Service.Sample f){
        if(f==null||f.mount()!=mount||f.coach()!=coach)method_25419();
    }
    private int rowX(int n){return rows==16?35+n*15:47+n*25;}
    private int seatY(int i){return 62+18*i+(i>=letters.length()-2?(rows==16?12:30):0);}
    private static String number(int n){return n<10?"0"+n:""+n;}
    private void choose(String name){
        if(!sent&&field_22787.field_1724!=null&&Cab.follows(field_22787.field_1724,mount)){
            sent=true;
            field_22787.field_1724.field_3944.method_45730("h380 sit "+name);
        }
        method_25419();
    }
    @Override protected void method_25426(){
        x=(field_22789-W)/2;
        y=(field_22790-H)/2;
        for(int r=0;r<rows;r++)for(int j=0;j<letters.length();j++){
            String name=number(r+1)+letters.charAt(j);
            int code=Seating.code(coach,name);
            int cx=rowX(r),cy=seatY(j),half=rows==16?7:10;
            method_37063(new class_4264(x+cx-half,y+cy-8,half*2,16,class_2561.method_43470(name)){
                @Override public void method_47399(class_6382 out){method_37021(out);}
                @Override public void method_25306(){choose(name);}
                @Override protected void method_48579(class_332 d,int mx,int my,float delta){
                    boolean active=method_25367(),own=code==current;
                    int bg=active?BLUE:own?GREEN:ICE;
                    int rim=active?BLUE:own?GREEN:code==suggested?BLUE:LINE;
                    fill(d,cx-half+1,cy-6,half*2-2,12,rim);
                    fill(d,cx-half+2,cy-5,half*2-4,10,bg);
                    center(d,name.substring(2),cx,cy,active||own?WHITE:INK);
                    if(active){
                        fill(d,12,167,W-24,20,ICE);
                        center(d,"选择  "+name+"   ·   "+position(name),W/2,177,BLUE);
                    }
                }
            });
        }
        method_37063(new class_4264(x+268,y,28,27,class_2561.method_43470("关闭")){
            @Override public void method_47399(class_6382 out){method_37021(out);}
            @Override public void method_25306(){method_25419();}
            @Override protected void method_48579(class_332 d,int mx,int my,float delta){
                if(method_25367())fill(d,268,0,28,27,0x35000000);
                center(d,"×",282,13,WHITE);
            }
        });
    }
    private static String position(String name){
        return switch(name.charAt(2)){case 'A','F'->"靠窗";case 'B'->"中间";default->"靠过道";};
    }
    private void fill(class_332 d,int a,int b,int w,int h,int color){
        d.method_25294(x+a,y+b,x+a+w,y+b+h,color);
    }
    private void center(class_332 d,String label,int a,int b,int color){
        d.method_51433(field_22793,label,x+a-field_22793.method_1727(label)/2,y+b-4,color,false);
    }
    @Override public void method_25420(class_332 d,int mx,int my,float delta){
        d.method_25296(0,0,field_22789,field_22790,0x68031323,0xa1031727);
        fill(d,2,3,W,H,0x60021432);
        fill(d,0,0,W,H,WHITE);
        fill(d,0,0,W,27,BLUE);
        center(d,number(coach)+" 车    ·    "+(rows==16?"二等座":"一等座")+"    ·    选择座位",W/2,13,WHITE);
        fill(d,12,33,W-24,128,0xfff5f9fc);
        for(int r=0;r<rows;r++){
            int a=rowX(r);
            center(d,number(r+1),a,43,GRAY);
            fill(d,a-5,51,10,2,LINE);
            fill(d,a-5,156,10,2,LINE);
        }
        for(int a:new int[]{19,W-19}){
            center(d,"窗",a,62,GRAY);center(d,"窗",a,146,GRAY);
        }
        center(d,"过    道",W/2,rows==16?113:104,GRAY);
        String name=Seating.label(coach,suggested);
        fill(d,12,167,W-24,20,ICE);
        center(d,(current!=0?"当前座位  ":"最近座位  ")+name+"   ·   "+position(name),W/2,177,current!=0?GREEN:BLUE);
        center(d,current!=0?"先按空格或潜行键起身，再到新座位旁选座":mount<0?"近排入座   ·   远排指路   ·   Esc 返回车厢":"点击座位入座    ·    Esc 返回车厢",W/2,201,GRAY);
    }
}
