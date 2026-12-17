package rail380.client;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import net.minecraft.*;
import rail380.app.Playback;
import rail380.app.Service;
import rail380.app.Stations;
import rail380.app.Circuit;
import rail380.app.FareRide;
import rail380.app.StationAccess;

/** Two scheduled trains, one-way tickets. Only the server can charge or issue. */
public final class TicketScreen extends class_437 {
    private static final int W=296, BLUE=0xff009bfa, DEEP=0xff007be0, WHITE=0xffffffff,
        INK=0xff262c35, GRAY=0xff657081, FAINT=0xffe7ecf2, BG=0xfff3f5f8,
        MINT=0xff008c62, ORANGE=0xffe66e00, ICE=0xffe7f5ff;
    private static final class_2960 BANNER=class_2960.method_60655("harmony380","textures/booking.png");
    private static final String[] STATUS={"待支付","已购票","已检票","乘车中","待出闸","待检票"};
    private static final String[] NAV={"首页","车次","订单"};
    private static final DateTimeFormatter MONTH=DateTimeFormatter.ofPattern("MM.dd");
    private static final LocalDate today(){return LocalDate.now(ZoneId.of("Asia/Shanghai"));}
    private enum Page { HOME, TRAINS, PAY, TICKET, STOPS }
    private Circuit circle;
    private final int balance,stage;
    private final boolean originB;
    private final boolean shuttle;
    private int origin;
    private int dest;
    private int current=-1,fareLane=-1;
    private final String train;
    private final class_1799 gem=new class_1799(class_1802.field_8687);
    private final LocalDate date=today();
    private Page page;
    private int x,y,h,day;
    private boolean back,submitted;
    private Playback live;

    static void ring(int balance,int stage,int origin,int dest,int current,int fareLane,Playback live){
        if(origin<0||origin>=Circuit.STOPS||dest<0||dest>=Circuit.STOPS)return;
        var mc=class_310.method_1551();
        if(mc.field_1724==null||mc.field_1687==null)return;
        var s=new TicketScreen(balance,stage,16,"逆时针环线");
        s.origin=origin;s.dest=dest;s.circle=live.circuit();s.live=live;
        s.current=Math.clamp(current,0,Circuit.STOPS-1);s.fareLane=fareLane;
        mc.method_1507(s);
    }
    public static void show(int emeralds,int state,int fromB,String train){
        var mc=class_310.method_1551();
        if(mc.field_1724!=null && mc.field_1687!=null)
            mc.method_1507(new TicketScreen(emeralds,state,fromB,train));
    }
    public static void update(Playback playback){
        if(class_310.method_1551().field_1755 instanceof TicketScreen s)s.live=playback;
    }
    private TicketScreen(int emeralds,int state,int fromB,String train){
        super(class_2561.method_43470("铁路 12306"));
        balance=Math.max(0,emeralds);
        stage=Math.clamp(state,0,5);
        shuttle=fromB>=16;
        origin=shuttle?(fromB-16)/3:0;
        dest=shuttle?(fromB-16)%3:0;
        originB=back=fromB==1;
        this.train=train;
        page=stage==0?Page.HOME:Page.TICKET;
    }
    @Override public boolean method_25421(){return false;}
    private void go(Page next){
        if(submitted)return;
        if(next==Page.TICKET)back=originB;
        day=0;page=next;
        method_41843();
    }
    private void send(String command){
        if(submitted||field_22787.field_1724==null)return;
        submitted=true;
        field_22787.field_1724.field_3944.method_45730(command);
        method_41843();
    }
    private void choose(){
        if(stage>0)go(Page.TICKET);
        else if(back!=originB){back=originB;go(Page.TRAINS);}
        else go(Page.PAY);
    }

    private int banner(){return 53+(h-228)*47/164;}
    private int routeY(){return banner()+40+(h-228)/7;}
    private int calendarY(){return routeY()+32+(h-228)/9;}
    private int cardY(){return h/2-28-(h-228)/9;}
    private int cardH(){return 65+(h-228)/5;}
    private int dateHeight(){return 28+(h-228)/18;}
    private int primaryY(){return h-64;}
    private String start(){return circle!=null?circle.name(origin):shuttle?Stations.name(origin):Stations.name(back);}
    private String sameStation(){return origin==0||origin==Circuit.STOPS-1?"端站回弯":"环游一周";}
    private String end(){return circle!=null?(dest==origin?sameStation():circle.name(dest)):shuttle?Stations.name(dest):Stations.name(!back);}
    private int lane(){
        if(circle!=null)return stage>0&&fareLane>=0?fareLane:FareRide.issue(origin,dest,true).lane();
        var f=live==null?null:live.sample();
        return f==null?0:stage==3?f.lane():Stations.platform(origin,dest,f.reverse(),f.second(),f.dwell());
    }
    private String platform(){
        if(stage==4)return "绿色出站闸";
        if(!shuttle)return back?"安庆西站台":"桐城东 · 1 站台";
        int side=lane();
        int here=stage>0&&current>=0?current:origin;
        String access=circle!=null&&!Circuit.main(here)?StationAccess.shortWay(circle.layout(here),side):(side==0?"直行":"天桥");
        return (side+1)+" 站台 · "+access;
    }
    private String longDate(){return date.getMonthValue()+"月"+date.getDayOfMonth()+"日";}

    @Override protected void method_25426(){
        h=Math.clamp(field_22790-12,228,392);
        x=(field_22789-W)/2;
        y=(field_22790-h)/2;
        hit(268,0,28,26,"关闭",this::method_25419);
        if(submitted)return;
        if(page!=Page.HOME)hit(0,0,28,26,"返回",()->go(page==Page.PAY?Page.TRAINS:Page.HOME));
        for(int i=0;i<3;i++){
            int n=i;
            hit(99*i,h-29,98,29,NAV[n],()->go(switch(n){case 0->Page.HOME;case 1->Page.TRAINS;default->Page.TICKET;}));
        }
        switch(page){
            case HOME -> {
                if(circle!=null&&stage==0)hit(110,routeY()-15,176,30,"选择环线到站",()->go(Page.STOPS));
                else if(shuttle&&stage==0)hit(122,routeY()-15,164,30,"切换目的站",()->{dest=3-origin-dest;method_41843();});
                else if(!shuttle)hit(126,routeY()-14,44,28,"交换出发站与到达站",()->back=!back);
                hit(19,calendarY()-11,258,22,"查看乘车日期",()->go(Page.TRAINS));
                hit(20,primaryY(),256,24,"查询车票",()->go(Page.TRAINS));
            }
            case STOPS -> {
                for(int i=0;i<=Circuit.STOPS;i++){
                    int st=i==Circuit.STOPS?origin:i;
                    if(i==origin)continue;
                    hit(9+70*(i%4),34+((h-68)/6)*(i/4),68,(h-68)/6-2,
                        st==origin?sameStation():circle.name(st),()->{dest=st;go(Page.HOME);});
                }
            }
            case TRAINS -> {
                for(int i=0;i<6;i++){
                    int n=i;
                    hit(4+48*n,26,47,dateHeight(),"选择"+date.plusDays(n).format(MONTH),()->{
                        day=n;method_41843();
                    });
                }
                if(day==0)hit(9,cardY(),278,cardH(),train+" "+start()+"至"+end(),this::choose);
                else hit(9,cardY(),278,cardH(),"查看今日车次",()->go(Page.TRAINS));
            }
            case PAY -> {
                if(balance>0)hit(20,primaryY(),256,24,"确认支付一颗绿宝石",()->send("h380 buy gui"+(shuttle?" "+(dest+1):"")));
            }
            case TICKET -> {
                if(stage>0)hit(20,primaryY(),256,24,"完成",this::method_25419);
                else hit(20,primaryY(),256,24,"查询车票",()->go(Page.TRAINS));
                if(stage>0)hit(183,34,103,24,"刷新电子票",()->send("h380 12306"));
            }
        }
    }
    private void hit(int a,int b,int w,int height,String label,Runnable action){
        method_37063(new class_4264(x+a,y+b,w,height,class_2561.method_43470(label)){
            @Override public void method_47399(class_6382 out){method_37021(out);}
            @Override public void method_25306(){action.run();}
            @Override protected void method_48579(class_332 d,int mx,int my,float delta){
                if(method_25367()){
                    d.method_25294(x+a,y+b,x+a+w,y+b+height,0x0a116ec3);
                    if(method_25370())d.method_49601(x+a,y+b,w,height,DEEP);
                }
            }
        });
    }
    private class_332 g;
    private void fill(int a,int b,int w,int height,int color){
        g.method_25294(x+a,y+b,x+a+w,y+b+height,color);
    }
    private void round(int a,int b,int w,int height,int radius,int color){
        fill(a,b+radius,w,height-2*radius,color);
        for(int i=0;i<radius;i++){
            double dy=radius-i-.5;
            int inset=(int)Math.round(radius-Math.sqrt(radius*radius-dy*dy));
            fill(a+inset,b+i,w-2*inset,1,color);
            fill(a+inset,b+height-i-1,w-2*inset,1,color);
        }
    }
    private int width(String s){return field_22793.method_1727(s);}
    private void text(String s,int a,int b,int color){
        g.method_51433(field_22793,s,x+a,y+b,color,false);
    }
    private void center(String s,int a,int b,int color){text(s,a-width(s)/2,b-4,color);}
    private void right(String s,int a,int b,int color){text(s,a-width(s),b,color);}
    private void large(String s,int a,int b,int color,float scale){
        var m=g.method_51448();
        m.method_22903();
        m.method_46416(x+a,y+b,0);
        m.method_22905(scale,scale,1);
        g.method_51433(field_22793,s,-width(s)/2,-4,color,false);
        m.method_22909();
    }
    private void exchange(int a,int b){
        round(a-11,b-11,22,22,11,ICE);
        for(int sign:new int[]{1,-1}){
            fill(a-6,b-3*sign,13,1,DEEP);
            for(int j=1;j<=3;j++)fill(a+sign*(6-j),b-sign*(3+j),1,1,DEEP);
        }
    }
    private void arrow(int a,int b){
        fill(a-19,b,38,1,GRAY);
        for(int j=1;j<5;j++)fill(a+18-j,b-j,1,1,GRAY);
    }
    private void title(String s,int height){
        fill(0,0,W,height,BLUE);
        for(int i=-5;i<=5;i++)fill(10+Math.abs(i),13+i,2,1,WHITE);
        large(s,148,13,WHITE,1.25f);
    }
    private void closeIcon(){
        for(int i=-4;i<=4;i++){
            fill(281+i,13+i,2,1,WHITE);fill(281-i,13+i,2,1,WHITE);
        }
    }
    private void button(String s,boolean enabled){
        int b=primaryY();
        round(20,b+1,256,24,4,enabled?0xffaad6ef:FAINT);
        round(20,b,256,24,4,enabled?BLUE:0xffdee4eb);
        large(s,148,b+12,enabled?WHITE:GRAY,1.25f);
    }

    private void stops(){
        title(start()+"出发 · 选择到站",27);
        int cell=(h-68)/6;
        for(int i=0;i<=Circuit.STOPS;i++){
            int left=9+70*(i%4),top=34+cell*(i/4);
            boolean loop=i==Circuit.STOPS,here=i==origin,chosen=loop?dest==origin:i==dest&&!here;
            round(left,top,68,cell-2,3,chosen?DEEP:here?FAINT:WHITE);
            center(loop?sameStation():circle.name(i),left+34,top+cell/2-1,chosen?WHITE:here?GRAY:INK);
        }
    }
    private void home(){
        int b=banner(),r=routeY(),f=calendarY();
        g.method_25293(BANNER,x,y,W,b+10,0,0,592,192,592,192);
        large("铁路 12306",54,16,WHITE,1.5f);
        round(0,29,87,18,9,0xc20a87de);
        fill(0,29,9,18,0xc20a87de);
        g.method_51427(gem,x+6,y+30);
        text("余额  "+balance,26,34,WHITE);

        round(8,b,280,h-35-b,6,WHITE);
        text("火车票",22,b+7,DEEP);
        round(27,b+18,17,2,1,BLUE);
        right("和谐号  ·  "+train,274,b+7,GRAY);
        large(start(),54,r,INK,2);
        large(end(),242,r,INK,2);
        if(shuttle){
            arrow(148,r-5);
            center(stage==0?"点击切换到站":"目的站",148,r+7,DEEP);
            if(stage==0)text("›",273,r-4,DEEP);
        }else exchange(148,r);
        fill(20,(f+r)/2,256,1,FAINT);
        large(longDate(),61,f,INK,1.5f);
        text("今天",109,f-4,GRAY);
        right("单程电子票",260,f-4,GRAY);
        for(int j=-3;j<=3;j++)fill(272-Math.abs(j),f+j,1,1,GRAY);
        if(primaryY()-f>=31){
            round(20,f+13,256,primaryY()-f-20,3,ICE);
            center(shuttle?(platform()+"  ·  到站开门后上车"):back==originB?"随到随购   ·   过检后到站台候车":"返程预览   ·   请在出发站购票",
                    148,(f+primaryY()+6)/2,DEEP);
        }
        button("查询车票",true);
    }

    private String trainStatus(){
        if(circle!=null&&live!=null&&live.fleet()!=null){
            var fleet=live.fleet();
            int n=fleet.calling(origin,lane());
            if(n>=0)return Stations.boarding(fleet.motion(n).door())?"可上车":"站停";
            if(!fleet.running(fleet.focus)&&fleet.sample.state()!=Service.State.BUFFERING)return "已暂停";
            return "约"+((fleet.eta(origin,lane())+19)/20)+"秒发车";
        }
        var info=live==null?null:live.sample();
        if(info==null)return "单程";
        if(info.dwell()>0){
            if(shuttle){
                if(Stations.stop(info.second(),info.reverse(),lane())!=origin)return "候车中";
            }else if(info.reverse()==back)return "对站停靠";
            return Stations.boarding(Stations.doors(info.dwell(),shuttle))?"可上车":"站停";
        }
        return switch(info.state()){
            case BUFFERING->"等候通行";
            case PAUSED->"已暂停";
            case RUNNING->"运行中";
            default->"待发";
        };
    }
    private String duration(){
        if(circle!=null){
            if(dest==origin)return "约108分";
            int ticks=Math.abs(dest-origin)*Circuit.INTERVAL;
            int arrived=Circuit.call(dest,lane());
            ticks-=Circuit.standing(Math.floorMod(arrived-1,Circuit.CALLS));
            return "约"+(ticks+1199)/1200+"分";
        }
        long ticks=live==null?0:live.travelTicks(back);
        if(ticks<=0)return "直达";
        if(shuttle&&Math.abs(dest-origin)==2)ticks=ticks*2+Service.LONG_DWELL;
        long seconds=(ticks+19)/20;
        return "约"+(seconds>=60?seconds/60+"分":"")+seconds%60+"秒";
    }
    private void trains(){
        int a=cardY(),b=cardH(),sep=a+b-22,dh=dateHeight();
        title(start()+"  <>  "+end(),dh+30);
        for(int i=0;i<6;i++){
            LocalDate d=date.plusDays(i);
            int c=28+48*i;
            if(i==day)round(c-19,26,38,dh,5,WHITE);
            int color=i==day?DEEP:WHITE;
            center(i==0?"今天":"周"+"一二三四五六日".charAt(d.getDayOfWeek().getValue()-1),c,26+dh/2-6,color);
            center(d.format(MONTH),c,26+dh/2+6,color);
        }
        int tab=(a+dh+30)/2;
        fill(0,dh+30,W,a-dh-36,WHITE);
        center("直达",42,tab-3,DEEP);
        round(33,a-8,18,2,1,BLUE);
        right("单程  ·  "+(day==0?"今日":"未开售"),277,tab-7,GRAY);
        round(9,a,278,b,6,WHITE);
        if(day>0){
            center("游戏内仅售今日车票",148,a+b/2-9,INK);
            center("返回今日车次",148,a+b/2+11,DEEP);
        }else{
            int m=a+(b-22)/2;
            large(start(),52,m-7,INK,1.5f);
            center(train,125,m-8,INK);
            arrow(125,m);
            large(end(),192,m-7,INK,1.5f);
            center("1 绿宝石",250,m-7,ORANGE);
            center("出发",52,m+10,GRAY);
            center(duration(),125,m+10,GRAY);
            center("到达",192,m+10,GRAY);
            center("单程",250,m+10,GRAY);
            fill(19,sep,258,1,FAINT);
            text("和谐号",20,sep+7,GRAY);
            text(trainStatus(),66,sep+7,DEEP);
            text(back!=originB?"返程预览":stage>0?STATUS[stage]:"可购票",136,sep+7,MINT);
            right(back!=originB&&stage==0?"切回出发站  >":stage>0?"查看车票  >":"预订  >",276,sep+7,DEEP);
        }
        int t=a+b+6;
        round(9,t,278,h-t-35,5,WHITE);
        text("温馨提示",19,t+6,INK);
        text(circle!=null?platform()+" · 两站台交替，本站每两分钟一班":shuttle?(platform()+" · 两车往返，请核对屏幕方向"):back!=originB?"返程仅供预览，请在出发站购票。":"同一列车往返运行，绿灯亮起后上车。",19,t+20,GRAY);
        if(h-t>=80)text("客票绑定当前玩家，每人限持一张。",19,t+34,GRAY);
        if(h-t>=95)text("行程按游戏时间估算，区块加载不计在内。",19,t+48,GRAY);
    }
    private String hint(){
        return switch(stage){
            case 1 -> circle!=null?(current>=0?circle.name(current):circle.name(origin))+" · 请到安检口过检":shuttle?"请到出发站二层大厅通过安检":back?"请到安庆西站台验票":"请前往二层安检口过检";
            case 5 -> "已安检 · 请通过"+platform()+"检票闸";
            case 2 -> circle!=null?"请走 "+platform()+"，核对行车方向":shuttle?"站台随班次变化，请核对列车方向":"黄线内候车，绿灯亮起后走进车门";
            case 3 -> "绿灯时可下车，原票到出口闸机才核销";
            case 4 -> "车票仍有效 · 步行穿过绿色出站闸结束本程";
            default -> balance==0?"请在背包中备好 1 颗绿宝石":"支付后自动绑定当前玩家";
        };
    }
    private void ticket(){
        boolean pay=page==Page.PAY;
        title(pay?"确认订单":"我的订单",27);
        if(!pay&&stage==0){
            round(9,36,278,primaryY()-44,6,WHITE);
            center("暂无可用车票",148,h/2-24,GRAY);
            button("查询车票",true);
            return;
        }
        int r=72+(h-228)/4,b=primaryY()-26;
        round(9,34,278,b-34,6,WHITE);
        text("单程电子票",21,44,INK);
        if(!pay)right("刷新车票",274,44,DEEP);
        large(start(),56,r,INK,2);
        large(end(),240,r,INK,2);
        center(train,148,r-5,BLUE);
        arrow(148,r+5);
        int info=r+20+(h-228)/10;
        center(platform(),56,info,GRAY);
        center(duration(),148,info,GRAY);
        center(STATUS[stage],240,info,stage==0?ORANGE:MINT);
        for(int i=16;i<278;i+=6)fill(i,info+13,3,1,0xffb7d0df);
        for(int edge:new int[]{9,287})round(edge-4,info+9,8,8,4,BG);
        if(b-info>46){
            text("乘车日期",21,info+22,GRAY);
            right(longDate()+"  今天",274,info+22,INK);
        }
        if(b-info>69){
            text("列车状态",21,info+42,GRAY);
            right(trainStatus(),274,info+42,INK);
        }
        text("余额  "+balance,21,b-18,GRAY);
        right((pay?"应付":"已付")+"  1 绿宝石",274,b-18,ORANGE);
        center(hint(),148,b+12,pay&&balance==0?ORANGE:GRAY);
        button(!pay?"完成":submitted?"正在出票…":balance==0?"绿宝石不足":"确认支付 1 绿宝石",!submitted&&(!pay||balance>0));
    }
    private void nav(){
        fill(0,h-30,W,1,FAINT);fill(0,h-29,W,29,WHITE);
        int selected=page==Page.HOME?0:page==Page.TRAINS?1:2;
        for(int i=0;i<3;i++){
            int c=49+99*i,v=h-21,col=selected==i?BLUE:INK;
            if(i==0){
                for(int k=0;k<7;k++)fill(c-k,v-5+k,2*k+1,1,col);
                fill(c-4,v,9,6,col);fill(c-1,v+2,3,4,WHITE);
            }else if(i==1){
                round(c-6,v-5,12,10,3,col);
                fill(c-4,v-3,8,3,WHITE);
                for(int j:new int[]{-4,3}){
                    fill(c+j,v+2,2,1,WHITE);fill(c+j,v+5,2,1,col);
                }
            }else{
                round(c-5,v-5,10,11,2,col);fill(c-4,v-4,8,9,WHITE);
                for(int k=-2;k<=2;k+=2)fill(c-2,v+k,5,1,col);
            }
            center(NAV[i],c,h-7,col);
        }
    }
    @Override public void method_25420(class_332 d,int mx,int my,float partial){
        g=d;
        try{
            d.method_25296(0,0,field_22789,field_22790,0x75031120,0xad031124);
            fill(2,3,W,h,0x5f02142f);
            fill(0,0,W,h,BG);
            switch(page){
                case HOME->home();
                case STOPS->stops();
                case TRAINS->trains();
                case PAY,TICKET->ticket();
            }
            closeIcon();
            nav();
        }finally{g=null;}
    }
}
