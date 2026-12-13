import {ActionFormData,FormCancelationReason} from '@minecraft/server-ui';
import {Tickets} from './ticket-ui.js';
import {Journey} from './journey.js';
import {Terrain} from './terrain.js';
import {StationCollision} from './station-collision.js';
import {world,system,Player,GameMode,EquipmentSlot,ButtonState,InputButton} from '@minecraft/server';
import {sample,pose,length,duration} from './motion.js';
import {Gangway,lateral,sitting} from './passage.js';
import {BOTTLE,waterCar,fillBottle} from './water.js';
import {TrainCollision} from './train-collision.js';

const KEY='h380:line', DWELL=300;
/** @typedef {import('@minecraft/server').Entity} Entity */
/** @typedef {import('@minecraft/server').Dimension} Dimension */
/** @type {Dimension} */
let dim;
/** @type {Player | undefined} */
let occupant;
/** @type {{mode:string, train:string,x:number,y:number,z:number,yaw:number,rev:boolean,run:boolean,works?:boolean,second?:boolean,tick:number,dwell:number}|undefined} */
let line;
/** @type {Terrain | undefined} */
let terrain;
function startTerrain(){
    terrain=dual()&&line.works===true?new Terrain(dim,line):undefined;
}
function terrainInfo(){
    return terrain?terrain.status():'自动施工关闭 · 用 terrain on 开启，会永久修改地形';
}
let occupied=-1, waiting=false, clock=0, fromB=false;
  /** @type {Map<number,Entity>} */
const cars=new Map();
/** @type {Map<number,Entity>} */
const deck=new Map();
/** @type {Map<number,Entity>} */
const bays=new Map();
/** @type {Map<number,Entity>} */
const building=new Map();
/** @type {WeakMap<Entity,number>} */
const shown=new WeakMap();
// One world clock for both directions. Entities are expendable views, never clocks.
const S=70000,L=2*S+204,LONG=1200,names=['舒城东','桐城东','安庆西'];
const dual=()=>line?.mode==='shuttle';
const seats=[null,null],reserve='h380:travel',returnKey='h380:home';
let passages=[new Gangway(),new Gangway()],newWalkers=0;
const gangCache=new WeakMap();
const stationCollision=new StationCollision();
const trainCollision=new TrainCollision();
const laneOf=p=>seats.findIndex(s=>s?.user.id===p.id);
const onTrain=p=>occupant?.id===p.id||laneOf(p)>=0;
const here=i=>!line.second?1:line.rev===(i===0)?0:2;
const docked=(st,i)=>line.dwell>0&&here(i)===st;
const boarding=(st,i)=>docked(st,i)&&line.dwell>=60&&line.dwell<=LONG-40;
const goingBack=i=>line.rev!==Boolean(line.second&&line.dwell)!==Boolean(i);
function advice(st,to){
    const late=line.dwell>0&&line.dwell<60;
    const reverse=st===1?line.rev!==Boolean(line.second||late):line.rev===Boolean(line.second&&late);
    return (to<st)===reverse?0:1;
}
function gateInfo(st,lane,p){
    if(p&&journey.lane(p)!==lane)return '§e下一班方向变化 · 跳跃换站台';
    if(seats[lane])return '§6本班列车席位已用，请等下一班';
    const destination=st===1?(advice(1,0)===lane?0:2):st===0?2:0;
    const label=(lane+1)+' 站台 · '+names[destination]+'方向 · ';
    return boarding(st,lane)?'§a'+label+'跳跃上车':docked(st,lane)?'§6'+label+(line.dwell<60?'停止检票':'正在开门'):'§b'+label+'候车中';
}
function project(v){
    const a=radians(line.yaw);
    return (v.z-line.z)*Math.cos(a)-(v.x-line.x)*Math.sin(a)+S+102;
}
function twinPoint(s,lane=0){
    const a=radians(line.yaw),x=-15*lane,z=(lane?L-s:s)-S-102;
    return {x:line.x+Math.cos(a)*x-Math.sin(a)*z,y:line.y+7,
        z:line.z+Math.sin(a)*x+Math.cos(a)*z,yaw:line.yaw+180*lane};
}
function centre(st){return twinPoint(102+st*S);}
function nearest(v){return Math.max(0,Math.min(2,Math.round((project(v)-102)/S)));}
function baseline(k=line.tick){
    const m=sample('shuttle',line.rev,k).nose-(line.rev?0:204);
    return (line.rev?!line.second:line.second)?S+m:m;
}
function position(i,j,k=line.tick){
    const p=twinPoint(baseline(k)+12.75+j*25.5,i);
    if(j<4)p.yaw+=180;
    return p;
}
// A passenger leaves the car's fixed seat only on the first walking input.
// Keep this carrier through every joint, including the 05/04 orientation change.
function carrier(i){
    const s=seats[i];return s&&(s.walker??cars.get(8*i+s.index));
}
function riderPoint(i,k=line.tick){
    const s=seats[i];
    if(!s.walker)return position(i,s.index,k);
    const p=twinPoint(baseline(k)+s.offset,i);
    const x=lateral(s.index,s.offset,s.standing),a=radians(p.yaw);
    p.x+=x*Math.cos(a);p.z+=x*Math.sin(a);
    if(s.standing)p.y+=.13;
    return p;
}
function walker(p){
    const e=create('walker',p);
    if(e)newWalkers++;
    return e;
}
function attach(e,p){
    try{
        const view=p.getRotation();
        if(!seat(e)?.addRider(p))return false;
        try{p.setRotation(view);}catch{}
        return true;
    }catch{return false;}
}
function walk(i){
    const s=seats[i];
    if(s.cab)return;
    let axis=0;
    try{
        const v=s.user.inputInfo.getMovementVector();
        const a=radians(s.user.getRotation().y-line.yaw-180*i);
        const projected=v.y*Math.cos(a)+v.x*Math.sin(a);
        if(Math.abs(projected)>.15)axis=projected;
    }catch{}
    if(!axis)s.latch=false;
    if(s.sit){
        s.sit=false;s.latch=true;
        if(!loaded(position(i,s.index)))return;
        s.standing=false;s.offset=sitting(s.index);s.dirty=true;
        return;
    }
    if(!axis||s.latch)return;
    const next=passages[i].step(s.offset,axis),j=Math.floor(next/25.5);
    if(!cars.get(8*i+j)?.isValid||!loaded(twinPoint(baseline()+next,i)))return;
    if(!s.walker){
        const previous=carrier(i),e=walker(twinPoint(baseline()+s.offset,i));
        if(!e)return;
        try{seat(previous).ejectRider(s.user);}catch{discard(e);return;}
        if(!attach(e,s.user)){
            discard(e);
            if(!attach(previous,s.user))s.restore=1;
            return;
        }
        s.walker=e;
    }
    s.standing=true;s.offset=next;s.index=j;s.dirty=true;
}
function rideOK(i){
    const s=seats[i];return s&&s.user.isValid&&s.user.dimension.id===dim.id&&
        seat(carrier(i))?.getRiders().some(p=>p.id===s.user.id);
}
function nearWater(i){
    const j=waterCar(seats[i]);
    return j>=0&&cars.get(8*i+j)?.isValid&&rideOK(i);
}
/** @param {Player} p */
function drawWater(p){
    const i=laneOf(p),s=seats[i];
    if(!dual()||!nearWater(i))throw Error('请步行到车厢连接处的饮水机旁');
    if(clock<s.waterReady)throw Error('请稍候再接水');
    s.waterNotice=fillBottle(p);
    s.waterReady=s.waterNoticeUntil=clock+20;
    try{p.playSound('bottle.fill',{volume:.38});}catch{}
    return s.waterNotice;
}
function useWater(p){
    const s=seats[laneOf(p)];
    if(!s||clock<s.waterReady)return;
    let message;
    try{message=drawWater(p);}
    catch(err){
        message=s.waterNotice='§e饮水机 · '+err.message;
        s.waterNoticeUntil=clock+20;
    }
    p.onScreenDisplay.setActionBar(message);
}
function releaseSeat(i,completed=false){
    const s=seats[i];if(!s)return;
    try{seat(carrier(i))?.ejectRider(s.user);}catch{}
    discard(s.walker);
    seats[i]=null;
    if(completed&&s.user.isValid)s.user.setDynamicProperty(reserve,undefined);
}
function recover(p){
    const ticket=p.getDynamicProperty(reserve);
    if(typeof ticket!=='string'||laneOf(p)>=0)return;
    if(!p.getDynamicProperty('h380:single'))p.setDynamicProperty('h380:single',ticket);
    p.setDynamicProperty(reserve,undefined);
    if(/^S[012][012]$/.test(ticket))p.setDynamicProperty(returnKey,ticket);
    p.sendMessage('§e乘坐中断，原票已退回。输入 /scriptevent h380:train 12306 返回出发站。');
}
function twinBoard(p,cab){
    if(laneOf(p)>=0)throw Error('已经就座');
    journey.requireBoard(p);
    const st=journey.end(p),i=journey.lane(p),to=journey.destination(p);
    if(!boarding(st,i)||goingBack(i)!==(to<st))throw Error(gateInfo(st,i,p));
    if(seats[i])throw Error('当前列车席位已占用');
    const index=cab?(goingBack(0)?0:7):4;
    const e=cars.get(8*i+index),gate=bays.get(16*st+8*i+4);
    if(!gate?.isValid||shown.get(gate)!==1||!e?.isValid||Math.abs(shown.get(e))!==1)
        throw Error('请等待车门开好，驾驶室需要对应区块已加载');
    if(!seat(e)?.addRider(p))throw Error('未能入座，已保留车票');
    seats[i]={user:p,index,to,st,restore:0,cab,offset:sitting(index),standing:false};
    try{
        p.setDynamicProperty(returnKey,undefined);
        p.setDynamicProperty(reserve,'S'+st+to);
        journey.boarded(p);
    }catch(err){releaseSeat(i);throw err;}
    p.setRotation(angle(position(i,index)));
    save();
    return '§b已乘 C380'+(1+i)+' · 到'+names[to]+'自动下车'+
        (cab?'':' · 推摇杆或按 W/S 在车内行走，跳跃就座');
}
function canMove(i,k){
    const s=seats[i];if(!s)return true;
    const p=position(i,s.index,k);
    const lead=twinPoint(baseline(k)+(s.walker?s.offset:12.75+s.index*25.5)+(line.rev?-10:10),i);
    return loaded(p)&&loaded(lead)&&(!s.walker||loaded(riderPoint(i,k)))&&
        (!terrain||terrain.clear(riderPoint(i),lead));
}
function carryTwin(i,k){
    const s=seats[i];if(!s)return true;
    const p=riderPoint(i,k),e=carrier(i);
    if(!e?.isValid||!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false}))return false;
    s.dirty=false;
    if(!rideOK(i)&&!attach(e,s.user))s.restore=1;
    return true;
}
function updateTwin(){
    // An unloaded rideable is temporary. Keep the logical seat reserved and hold
    // both trains while renderTwin regenerates that specific car nearby.
    let restoring=false;
    for(let i=0;i<2;i++){
        const s=seats[i];if(!s)continue;
        if(!rideOK(i)){
            let e=carrier(i);
            if(s.user.isValid && s.user.dimension.id===dim.id && (!e?.isValid||s.restore>0)
                    && distance(s.user.location,riderPoint(i))<8 && s.restore++<80){
                if(s.walker&&!e?.isValid){
                    e=walker(riderPoint(i));
                    if(e)s.walker=e;
                }
                if(!e?.isValid||!attach(e,s.user)){restoring=true;continue;}
            }else{releaseSeat(i);continue;}
        }
        s.restore=0;
        if(s.walker&&!cars.get(8*i+s.index)?.isValid){restoring=true;continue;}
        if(line.dwell===LONG-54&&s.to===here(i)){
            const p=s.user;
            releaseSeat(i,true);
            try{
                journey.arrival(p,s.to,i,s.offset);
                p.sendMessage('§a已到 '+names[s.to]+'，本次行程结束');
            }catch(err){p.sendMessage(err.message);}
        }else walk(i);
    }
    for(const p of dim.getPlayers())recover(p);
    journey.tick(dim.getPlayers());
    waiting=restoring;
    if(restoring||!line.run)return;
    if(line.dwell>0){
        if(--line.dwell===0){
            if(line.second)line.rev=!line.rev;
            line.second=!line.second;line.tick=0;save();
        }
        return;
    }
    const k=line.tick+1;
    if(!canMove(0,k)||!canMove(1,k)){waiting=true;return;}
    if(!carryTwin(0,k)){waiting=true;return;}
    if(!carryTwin(1,k)){carryTwin(0,line.tick);waiting=true;return;}
    line.tick=k;
    if(k>=duration('shuttle',line.rev)){line.dwell=LONG;save();}
}
function twinStatus(i){
    const m=sample('shuttle',line.rev,line.tick);
    const dest=goingBack(i)?0:2;
    let text=line.dwell?names[here(i)]+' 停站 '+Math.ceil(line.dwell/20)+'s':'下一站 '+names[here(i)];
    if(waiting)text=terrain?'等待区块或施工 · '+terrain.status():'等待区块';
    if(!line.run)text='已暂停';
    const s=seats[i];
    if(s&&clock<s.waterNoticeUntil)return s.waterNotice;
    if(nearWater(i))return '§b饮水机 · 手持空玻璃瓶按跳跃接水';
    return 'C380'+(i+1)+' · '+text+' · 开往'+names[dest]+' · '+(waiting||!line.run?0:m.kmh).toFixed(1)+' km/h'+
        (s&&!s.cab?' · 0'+(8-s.index)+'车 '+(s.standing?'跳跃就座':s.unfold?'跳跃收桌板':'跳跃放桌板'):'');
}
const CLIP_TICKS=80, STARTUP_CLIPS=8;
let cueLine, cueTick=-1;
function traction(){
    if(!line.run||line.dwell||waiting||line.tick%CLIP_TICKS!==0)return;
    if(cueLine===line&&cueTick===line.tick)return;
    cueLine=line;cueTick=line.tick;
    const group=line.tick/CLIP_TICKS,kmh=sample('shuttle',line.rev,line.tick).kmh;
    // Legacy timetable has slower acceleration than the Java ring. Reuse
    // the synthetic bands by speed and never restart them during braking.
    const k=kmh<200&&line.tick<duration('shuttle',line.rev)/2?
        Math.max(0,Math.min(5,Math.floor(kmh/35))):STARTUP_CLIPS+group;
    const u=baseline()+102;
    for(const p of dim.getPlayers()){
        const inside=laneOf(p)>=0,mix=inside?'in':'out';
        let gain=.85;
        if(!inside){
            // Both trains share the same clock. Play one exterior mix per listener.
            const s=project(p.location);
            const d=Math.min(...[0,1].map(i=>{
                const along=Math.max(u-90,Math.min(u+90,i?L-s:s));
                return distance(twinPoint(along,i),p.location);
            }));
            if(d>=68)continue;gain=.87*(1-d/68)**1.7;
        }
        if(k>=STARTUP_CLIPS)gain*=Math.min(1,kmh/110);
        const key=k<STARTUP_CLIPS?'motor_'+line.train+'_'+mix+'_'+String(k).padStart(2,'0'):
            'rolling_'+mix+'_'+((k-STARTUP_CLIPS)%3);
        if(gain>.005)try{p.playSound('h380.'+key,{volume:gain,pitch:1});}catch{}
    }
}
// Keep the entire announcement on the same leg clock as the displayed speed.
// One property is enough: the low 10 bits are the horizontal pixel offset.
const screenCache=new WeakMap();
function panel(i){
    const tick=line.tick, approach=duration('shuttle',line.rev)-1200;
    const slot=line.dwell?-1:tick>=80&&tick<250?80:tick>=400&&tick<570?400:
        tick>=approach&&tick<approach+170?approach:-1;
    const s=seats[i];
    if(s){
        if(s.standing||s.cab)s.unfold=false;
        s.angle=Math.max(0,Math.min(12,(s.angle||0)+(s.unfold?1:-1)));
        if(line.dwell||tick<80)s.lastPA=-1;
    }
    if(slot===-1){
        const speed=!line.run||waiting||line.dwell?0:Math.max(0,Math.min(380,Math.round(sample('shuttle',line.rev,tick).kmh)));
        return 1024*Math.floor(speed/6)+168*(speed%6)+4;
    }
    const t=tick-slot, msg=slot===400?3:here(i);
    if(s&&line.run&&!waiting&&t<=20&&s.lastPA!==slot&&rideOK(i)){
        s.lastPA=slot;
        try{s.user.playSound('h380.pa_'+['sc','tc','aq','smoke'][msg],{volume:.65,pitch:1});}catch{}
    }
    return (64+msg)*1024+Math.round(t<70?t*224/70:224+(t-70)*(msg===3?546:412)/100);
}
function showPanel(e,led,s,j){
    if(!e?.isValid)return;
    const prior=screenCache.get(e);
    const tray=s?.index===j?(s.angle||0)/12:0;
    if(prior?.led!==led)e.setProperty('h380:panel',led);
    if((prior?.tray??0)!==tray)e.setProperty('h380:tray',tray);
    if(prior?.led!==led||prior?.tray!==tray)screenCache.set(e,{led,tray});
}
function toggleTray(p){
    const i=laneOf(p),s=seats[i];
    if(!s||s.standing||s.cab||!rideOK(i))return '请先在客室座位就座';
    s.unfold=!s.unfold;
    return s.unfold?'小桌板已放下':'小桌板已收起';
}
function renderTwin(){
    const leds=[panel(0),panel(1)];
    for(let i=0;i<2;i++){
        const s=seats[i];
        // A dwell, pause or chunk hold has no train-motion teleport this tick.
        if(s?.dirty&&rideOK(i)&&loaded(riderPoint(i)))carryTwin(i,line.tick);
        passages[i].tick(s?.standing?s.offset:Infinity,s?.user,trainCollision.sensors[i]);
    }
    const players=dim.getPlayers(),near=players.map(p=>p.location);
    const origins=['sc','td','aq'],letters='snx',want=new Map();
    const amount=opening();
    let budget=7-newWalkers;
    function show(pool,key,kind,p,d,move=false){
        let keys=want.get(pool);
        if(!keys){keys=new Set();want.set(pool,keys);}
        keys.add(key);
        let e=pool.get(key);
        if(!e?.isValid){
            if(budget>0&&loaded(p)){
                e=create(kind,p);if(e){pool.set(key,e);budget--;}
            }
        }else if(move){
            try{if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false})){discard(e);pool.delete(key);return;}}
            catch{discard(e);pool.delete(key);return;}
        }
        if(e?.isValid&&d!==null)lights(e,d);
    }
    const close=(p,r)=>near.some(v=>distance(p,v)<r);
    for(let i=0;i<2;i++)for(const j of [4,3,5,2,6,1,7,0]){
        const p=position(i,j),key=8*i+j;
        if(close(p,148)||seats[i]?.index===j){
            const seated=seats[i]?.index===j&&!seats[i].walker;
            show(cars,key,kind(j),p,j<4?-amount:amount,!seated&&line.run&&!waiting&&!line.dwell);
            passages[i].sync(cars.get(key),j,gangCache);
            showPanel(cars.get(key),leds[i],seats[i],j);
        }
    }
    for(let st=0;st<3;st++){
        const c=centre(st);
        if(!close(c,370))continue;
        for(const [j,offset] of [0,54,135].entries()){
            const r=radians(line.yaw);
            const p={...c,x:c.x+offset*Math.cos(r),z:c.z+offset*Math.sin(r)};
            if(close(p,200))show(building,3*st+j,origins[st]+'_'+['track','hall','square'][j],p,null);
        }
        syncLifts(st);
        for(let i=0;i<2;i++)for(const j of [4,3,5,2,6,1,7,0]){
            const p=twinPoint((i?2-st:st)*S+12.75+j*25.5,i);
            if(close(p,158))show(bays,16*st+8*i+j,'stop_'+(i?'i':letters[st])+(8-j),p,docked(st,i)?amount:0);
        }
    }
    const spans=new Set();
    for(const v of near){
        const a=Math.floor(project(v)/8);
        for(let j=0;j<=14;j++)for(const dir of j?[1,-1]:[1]){
            const k=a+j*dir;if(k>=0&&k*8<L)spans.add(k);
        }
    }
    for(const k of spans)for(let i=0;i<2;i++){
        const s=k*8+4,p=twinPoint(i?L-s:s,i);
        if(!close(p,117))continue;
        const station=Math.abs(s-102-Math.round((s-102)/S)*S)<108;
        show(deck,2*k+i,!station&&k%4===0?'pillar':'deck',p,null);
    }
    for(const pool of [cars,bays,deck,building])for(const [key,e] of pool)
        if(!e.isValid||!want.get(pool)?.has(key)){discard(e);pool.delete(key);}
    for(const [k,e] of cars){
        const ride=seat(e),s=seats[k>>3];
        if(ride)for(const p of ride.getRiders())if(s?.walker||s?.index!==(k%8)||p.id!==s.user.id)ride.ejectRider(p);
    }
    if(clock%10===0)for(let i=0;i<2;i++)if(seats[i])seats[i].user.onScreenDisplay.setActionBar(twinStatus(i));
    if(clock%20===0&&line.run)save();
}

const journey=new Journey({
    dual,nearest,lane:advice,
    landing:v=>!terrain||terrain.landing(v),
    center:end=>dual()?centre(end):point(end?length(line.mode)-102:102),loaded,
    cancelForm:id=>tickets.cancel(id),
    offhand:EquipmentSlot.Offhand,
    allowed:p=>!onTrain(p)&&p.getGameMode()===GameMode.Creative,
    gate:(end,lane=0,p=null)=>dual()?gateInfo(end,lane,p):occupant?'§e04 车 · 当前席位已占用，等候下一班':
        line.rev===end||!line.dwell?'§e站台门已关闭 · 等候列车进站':
        line.dwell>260?'§6正在开门…':line.dwell<60?'§6停止检票 · 请等下一班':
        '§a04 车 · 绿灯亮起，跳跃上车 · 入座后自动发车'
});
const tickets=new Tickets({
    journey,line:()=>line,active:p=>p.dimension.id===dim.id&&p.getGameMode()===GameMode.Creative&&!onTrain(p),
    busyReason:FormCancelationReason.UserBusy,form:()=>new ActionFormData(),
    time:(mode,end)=>duration(mode,mode==='shuttle'?false:end)/20,
    defer:(f,t)=>system.runTimeout(f,t),status,
    lane:advice,availability:(end,lane=0)=>dual()?gateInfo(end,lane,null):occupant?'§6本趟已有乘客，可购买下一趟单程票':
        line.dwell&&line.rev!==end&&line.dwell>=60&&line.dwell<=260?'§a正在检票 · 以开门状态为准':'§b下一趟可乘 · 请留意站台门'
});
const modes=['demo','curve','real'];
const distance=(a,b)=>Math.hypot(a.x-b.x,a.y-b.y,a.z-b.z);
const radians=a=>Math.PI*a/180;
const discard=e=>{try{if(e?.isValid)e.remove();}catch{}};
function save(){world.setDynamicProperty(KEY,line?JSON.stringify(line):undefined);}
function init(){
    journey.clear();tickets.clear();
    dim=world.getDimension('overworld');
    for(const e of dim.getEntities({families:['h380']}))discard(e);
    const data=world.getDynamicProperty(KEY);
    if(typeof data!=='string')return;
    try{
        const l=JSON.parse(data);
        if((modes.includes(l.mode)||l.mode==='shuttle')&&/^[abcd]$/.test(l.train)&&[l.x,l.y,l.z,l.yaw,l.tick,l.dwell].every(Number.isFinite)
            &&l.tick>=0&&l.tick<=duration(l.mode,l.rev)&&l.dwell>=0&&l.dwell<=(l.mode==='shuttle'?LONG:DWELL)){
            line=l;startTerrain();if(!dual())line.run=false; // Do not start moving an unloaded ride on world entry.
        }
    }catch(e){console.warn('Harmony380 save: '+e);}
}
world.afterEvents.worldLoad.subscribe(init);
function blockChanged(event){
    if(terrain&&event.dimension.id===dim.id)terrain.changed(event.block.location);
}
world.afterEvents.playerPlaceBlock?.subscribe(blockChanged);
world.afterEvents.playerBreakBlock?.subscribe(blockChanged);

function point(s){
    const p=pose(line.mode,s),a=radians(line.yaw),c=Math.cos(a),d=Math.sin(a);
    return {x:line.x+c*p.x-d*p.z,y:line.y+p.y,z:line.z+d*p.x+c*p.z,yaw:line.yaw+p.yaw};
}
function coords(v){return {x:v.x,y:v.y,z:v.z};}
function angle(v){return {x:0,y:((v.yaw%360)+540)%360-180};}
function car(i,nose){
    const center=nose-(line.rev?0:204)+12.75+25.5*i;
    const a=point(center-8.75),b=point(center+8.75);
    return {x:(a.x+b.x)/2,y:a.y,z:(a.z+b.z)/2,
        yaw:Math.atan2(a.x-b.x,b.z-a.z)*180/Math.PI+(i<4?180:0)};
}
function opening(){
    if(!line.dwell)return 0;
    const t=Math.max(0,Math.min(1,((dual()?LONG:DWELL)-10-line.dwell)/30,(line.dwell-14)/36));
    return t*t*(3-2*t);
}
function lights(entity,value){
    if(!entity?.isValid || shown.get(entity)===value)return;
    entity.setProperty('h380:opening',value);shown.set(entity,value);
}
function dock(end,index){
    const s=(end?length(line.mode)-204:0)+12.75+index*25.5;
    const a=point(s-8.75),b=point(s+8.75);
    return {x:(a.x+b.x)/2,y:a.y,z:(a.z+b.z)/2,yaw:Math.atan2(a.x-b.x,b.z-a.z)*180/Math.PI};
}
function syncDoors(){
    const amount=opening();
    for(const [i,car] of cars){
        lights(car,i<4?-amount:amount);
        passages[0].sync(car,i,gangCache);
    }
    for(const [key,e] of bays)lights(e,(key<8)===line.rev?amount:0);
}
// Only changed cabin/door fractions are sent. The two lifts are separate
// animated bones in tc_hall, so a moving lift consumes no entity slots.
const liftCache=new WeakMap();
function syncLifts(st=0){
    const e=building.get(3*st+1);
    if(!e?.isValid)return;
    const old=liftCache.get(e)||{};
    for(const l of journey.lifts){
        const side=l.side>0?'l':'r';
        for(const key of ['level','door']){
            const id='h380:'+side+'_'+key;
            if(old[id]!==l[key]){e.setProperty(id,l[key]);old[id]=l[key];}
        }
    }
    const alarm=Array.from(journey.alarms.keys()).some(id=>dual()?journey.trips.get(id)?.end===st:!journey.trips.get(id)?.end)?1:0;
    if(old.alarm!==alarm){e.setProperty('h380:alarm',alarm);old.alarm=alarm;}
    liftCache.set(e,old);
}
function station(near,budget){
    const wanted=new Set(),items=[];
    for(const end of [0,1]){
        if(!near.some(w=>distance(w,point(end?length(line.mode):0))<350))continue;
        for(let i=0;i<8;i++){
            const p=dock(end,i),d=near.reduce((a,w)=>Math.min(a,distance(p,w)),Infinity);
            if(d<154)items.push({key:end*8+i,p,d});
        }
    }
    items.sort((a,b)=>a.d-b.d);
    for(const {key,p} of items.slice(0,8)){
        wanted.add(key);
        if(!bays.get(key)?.isValid && budget>0){
            const e=create('stop_'+(key<8?'a':'b')+(8-key%8),p);
            if(e){bays.set(key,e);budget--;}
        }
    }
    for(const [key,e] of bays)if(!wanted.has(key)||!e.isValid){discard(e);bays.delete(key);}
    // Three fixed anchor entities, independent of moving train chunks and the active cab.
    const base=point(102), r=radians(base.yaw);
    for(const [i,offset] of [0,54,135].entries()){
        const p={...base,x:base.x+Math.cos(r)*offset,z:base.z+Math.sin(r)*offset};
        const e=building.get(i);
        if(!near.some(w=>distance(p,w)<185)){
            discard(e);building.delete(i);
        }else if(!e?.isValid && budget>0){
            const added=create(['tc_track','tc_hall','tc_square'][i],p);
            if(added){building.set(i,added);budget--;}
        }
    }
    return budget;
}
// Optional, explicit construction. Only fill air in the nearest visible bay, never replace builds.
function pave(player){
    let closest,best=40;
    for(const entity of bays.values())if(entity.isValid){
        const d=distance(entity.location,player.location);
        if(d<best){closest=entity;best=d;}
    }
    if(!closest)throw Error('请靠近已加载站台再铺地面');
    const p=closest.location,angle=radians(closest.getRotation().y);
    const y=Math.round(p.y+1.11)-1;
    if(Math.abs(y+1-p.y-1.11)>.02)throw Error('旧线路高度未对齐，请重新建线');
    const cells=[];
    for(let s=-12;s<=12;s++)for(let x=2.5;x<7.5;x++){
        const X=Math.floor(p.x+x*Math.cos(angle)-s*Math.sin(angle)),Z=Math.floor(p.z+x*Math.sin(angle)+s*Math.cos(angle));
        const block=dim.getBlock({x:X,y,z:Z});
        if(!block)throw Error('站台下方区块未加载');
        if(block.isAir)cells.push(block);
    }
    for(const b of cells)b.setType('minecraft:smooth_stone');
    return '已用平滑石铺设 '+cells.length+' 格，清除线路后保留这些方块。';
}
function loaded(p){
    try{return !!dim.getBlock({x:Math.floor(p.x),y:Math.floor(p.y),z:Math.floor(p.z)});}
    catch{return false;}
}
function create(id,p){
    if(!loaded(p))return;
    let e;
    try{e=dim.spawnEntity('h380:'+id,coords(p));e.setRotation(angle(p));return e;}
    catch{discard(e);}
}
function kind(i){return line.train+'_'+(i===0||i===7?'head':i===2||i===5?'pantograph':'coach');}
/** @param {Entity} e */
function seat(e){return e?.isValid?e.getComponent('minecraft:rideable'):undefined;}
function riding(e){return !!occupant?.isValid && !!seat(e)?.getRiders().some(p=>p.id===occupant.id);}
function leave(){
    const user=occupant,vehicle=cars.get(occupied);
    try{if(riding(vehicle))seat(vehicle).ejectRider(user);}catch{}
    occupant=undefined;occupied=-1;waiting=false;
}
function clear(){
    releaseSeat(0,true);releaseSeat(1,true);leave();journey.clear();tickets.clear();
    passages=[new Gangway(),new Gangway()];
    for(const collection of [cars,deck,bays,building]){for(const e of collection.values())discard(e);collection.clear();}
    line=undefined;terrain=undefined;save();
}
function carry(nose){
    const e=cars.get(occupied);
    if(!riding(e)){leave();return true;}
    const p=car(occupied,nose);
    const front=occupied===0||occupied===7?4.4:0;
    const eye={x:p.x-front*Math.sin(radians(p.yaw)),y:p.y+2,z:p.z+front*Math.cos(radians(p.yaw))};
    if(!loaded(p)||!loaded(eye))return false;
    const rideable=seat(e),user=occupant;
    try{
        if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false}))return false;
        // Only restore an attachment that existed immediately before this teleport.
        if(!riding(e)&&!rideable.addRider(user)){
            leave();line.run=false;user.setDynamicProperty('h380:single',line.rev?'B':true);user.sendMessage('§e连接中断，已暂停并退回电子票。用 go 恢复空车运行。');
        }
        return true;
    }catch{return false;}
}
/** @param {Player} user */
function board(user,cab=false){
    if(occupant)throw Error('席位已被占用');
    journey.requireBoard(user);
    const end=journey.end(user);
    if(line.rev===end||line.dwell<60||line.dwell>260)throw Error('请等列车到站，站台门完全打开后上车');
    const index=cab?(end?0:7):4;
    const e=cars.get(index),gate=bays.get(4+(end?8:0));
    if(!gate?.isValid||shown.get(gate)!==1||!e?.isValid||Math.abs(shown.get(e))!==1)
        throw Error('站台与车辆尚未就绪，请稍后再试');
    if(!seat(e)?.addRider(user))throw Error('未能入座，车票已保留');
    occupied=index;occupant=user;fromB=end;
    try{journey.boarded(user);}catch(err){leave();throw err;}
    try{user.setRotation(angle(car(index,sample(line.mode,line.rev,line.tick).nose)));}catch{}
    if(!line.run){line.dwell=Math.max(line.dwell,108);line.run=true;}
    save();
    return '§b已核销 · '+(cab?'驾驶位':'04 车')+'就座，屏蔽门将关闭并自动发车';
}
function render(nose,move){
    const near=dim.getPlayers().map(p=>p.location);
    let budget=station(near,3);
    if(!cars.size&&!deck.size&&!near.some(w=>distance(w,point(nose+(line.rev?102:-102)))<260))return;

    // The eight slots never change physical ends, even during turnback.
    for(let i=0;i<8;i++){
        if(i===occupied)continue;
        let e=cars.get(i);
        const p=car(i,nose);
        if(!near.some(w=>distance(p,w)<144)){
            discard(e);cars.delete(i);continue;
        }
        if(!e?.isValid){
            if(budget>0){e=create(kind(i),p);if(e){cars.set(i,e);budget--;}}
        } else if(move){
            try{
                if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false})){
                    discard(e);cars.delete(i);
                }
            }catch{discard(e);cars.delete(i);}
        }
    }
    // Fixed eight-metre spans, reused until the train moves past them. Never modify terrain.
    const wanted=new Set(),center=Math.floor((nose+(line.rev?102:-102))/8);
    const indices=[];
    for(let j=-26;j<=26;j++){
        const key=center+j,s=8*key+4;
        if(s<0||s>length(line.mode))continue;
        const p=point(s);
        const d=near.reduce((best,w)=>Math.min(best,distance(p,w)),Infinity);
        if(d<116)indices.push({key,p,d});
    }
    indices.sort((a,b)=>a.d-b.d);
    for(const {key,p} of indices.slice(0,30-building.size)){
        wanted.add(key);
        if(!deck.get(key)?.isValid && budget>0){
            const e=create(key%4===0?'pillar':'deck',p);
            if(e){deck.set(key,e);budget--;}
        }
    }
    for(const [key,e] of deck)if(!wanted.has(key)||!e.isValid){discard(e);deck.delete(key);}
}
function status(){
    if(dual())return twinStatus(0)+'\n'+twinStatus(1)+'\n'+terrainInfo();
    const now=sample(line.mode,line.rev,line.tick);
    const label=!line.run?'暂停':waiting?'等待区块':line.dwell?'停站 '+Math.ceil(line.dwell/20)+' s':line.rev?'B→A':'A→B';
    const stop=line.dwell?(line.dwell>260?'开门中':line.dwell>=60?'请上车':line.dwell>14?'关门中':'门已锁闭'):'';
    const dest=line.rev?'桐城东':'安庆西';
    return (line.dwell?dest+stop:'开往'+dest)+' · CRH380'+line.train.toUpperCase()+'  '+label+'  '+(waiting||!line.run?0:now.kmh).toFixed(1)+' km/h  余 '+Math.round(line.rev?now.nose:length(line.mode)-now.nose)+' m';
}
function advance(){
    if(!line||!dim)return;
    clock++;
    if(dual()){
        newWalkers=0;
        if(terrain){
            const riders=[];
            for(let i=0;i<2;i++)if(seats[i])
                riders.push({position:riderPoint(i),lane:i,direction:(line.rev?-1:1)*(i?-1:1)});
            terrain.tick(dim.getPlayers(),riders);
        }
        updateTwin();renderTwin();traction();
        const amount=opening();
        try{
            stationCollision.tick(line,dim.getPlayers(),p=>onTrain(p)||journey.trips.has(p.id),
                st=>[0,1].map(i=>docked(st,i)?amount:0),journey.lifts,
                st=>Array.from(journey.alarms.keys()).some(id=>journey.trips.get(id)?.end===st),
                p=>p.inputInfo?.getButtonState?.(InputButton.Jump)===ButtonState.Pressed);
        }catch(e){console.warn('Harmony380 station collision: '+e);}
        return;
    }
    if(occupant && (!occupant.isValid||occupant.dimension.id!==dim.id||!riding(cars.get(occupied))))leave();
    if(occupant&&fromB===line.rev&&line.dwell===260){
        // Full opening at destination. Arrival is a separate guided stage;
        // never carry a rider on a second journey with the previous ticket.
        const p=occupant,end=!line.rev;
        leave();
        try{
            journey.arrival(p,end);
            p.sendMessage('§a已到'+(end?'安庆西':'桐城东')+'，请下车。返程请跳跃购票。');
        }catch(err){p.sendMessage('§e已下车 · '+err.message);}
    }
    journey.tick(dim.getPlayers());
    let move=false;
    waiting=false;
    if(line.run){
        if(line.dwell>0){
            if(--line.dwell===0){line.rev=!line.rev;line.tick=0;save();}
        }else{
            const next=sample(line.mode,line.rev,line.tick+1);
            if(occupant&&!carry(next.nose))waiting=true;
            else{
                line.tick++;move=true;
                if(line.tick>=duration(line.mode,line.rev)){line.dwell=DWELL;save();}
            }
        }
    }
    if(move||clock%4===0)render(sample(line.mode,line.rev,line.tick).nose,move);
    syncDoors();syncLifts();
    // The native rideable interaction cannot grant an unverified seat.
    for(const e of cars.values()){
        const ride=seat(e);
        if(ride)for(const p of ride.getRiders())if(e!==cars.get(occupied)||!onTrain(p))ride.ejectRider(p);
    }
    if(clock%8===0&&occupant?.isValid)occupant.onScreenDisplay.setActionBar(status());
    if(line.run&&clock%100===0)save();
}
system.runInterval(()=>{
    try{advance();}catch(e){if(line)line.run=false;leave();console.warn('Harmony380 stopped: '+e);}
    if(line&&dim)try{
        trainCollision.tick(dim.getPlayers(),cars,p=>onTrain(p)||journey.trips.has(p.id),shown,passages,seats);
    }catch(e){console.warn('Harmony380 collision: '+e);}
},1);
/** @param {Player} player @param {string} message */
function handle(player,message){
    const [op='help',train='a']=message.trim().toLowerCase().split(/\s+/);
    if(!dim||player.dimension.id!==dim.id||player.getGameMode()!==GameMode.Creative)
        throw Error('请在主世界创造模式使用');
    if(!op||op==='help')return '§b/scriptevent h380:train try A §r· 12306 引导 · buy 购票 · check 安检 · ticket 查票 · lift 电梯 · platform 站台 · board 上车 · water 接水 · free 解除引导 · demo/curve/real A–D · go · pause · status · leave · clear · terrain on/off/status 永久铺轨开挖 · pave 铺地';
    if(tickets.busy(player.id)&&!['free','status','clear','ticket','terrain'].includes(op))throw Error('请先完成或关闭购票窗口');
    if(op==='try'||op==='demo'){
        if(line)throw Error('已有线路。确认移除时用 clear');
        if(!/^[abcd]$/.test(train))throw Error('车型可选 A B C D');
        const v=player.location;
        line={mode:'shuttle',works:true,train,x:Math.round(v.x),y:Math.max(-63,Math.min(Math.round(v.y),286))-.11,z:Math.round(v.z),
            yaw:90*Math.round(player.getRotation().y/90),rev:false,second:false,run:true,tick:duration('shuttle',false)-1800,dwell:0};
        const a=radians(line.yaw);
        if(op==='try'){
            line.x+=Math.round(-Math.cos(a)*75+Math.sin(a)*3.3);
            line.z+=Math.round(-Math.sin(a)*75-Math.cos(a)*3.3);
        }
        startTerrain();save();
        player.sendMessage('§e已开启实体铺轨和自动隧道。施工会永久改变附近地形，terrain off 停止，clear 不回填。');
        if(op==='try'){const result=journey.begin(player);tickets.open(player);return result;}
        return '§b三站双线 · 140 km · 双车自动运行 · 输入 12306 购票';
    }
    if(modes.includes(op)){
        if(line)throw Error('已有线路。确认移除时用 clear');
        if(!/^[abcd]$/.test(train))throw Error('车型可选 A B C D');
        const v=player.location;
        line={mode:op==='try'?'demo':op,train,x:Math.round(v.x),y:Math.max(-50,Math.min(Math.round(v.y),300))-.11,z:Math.round(v.z),
               yaw:90*Math.round(player.getRotation().y/90),rev:true,run:false,tick:duration(op==='try'?'demo':op,true),dwell:65};
        if(op==='try'){
            // Keep the kiosk in the creator's current simulation area.
            const c=point(102),a=radians(c.yaw);
            line.x+=Math.round(v.x-(c.x+Math.cos(a)*75-Math.sin(a)*3.3));
            line.z+=Math.round(v.z-(c.z+Math.sin(a)*75+Math.cos(a)*3.3));
        }
        save();
        if(op==='try'){const result=journey.begin(player);tickets.open(player);return result;}
        return '§b线路已创建。输入 12306 购票乘车，go 让列车空车运行。';
    }
    if(!line)throw Error('请先输入 /scriptevent h380:train try A');
    if(['12306','buy','ticket','check','lift','platform','free'].includes(op)){
        if(onTrain(player))throw Error('请在到站下车后操作');
        if(dual()&&op==='buy'&&/^[123]$/.test(train)){
            const result=journey.purchase(player,Number(train)-1);journey.toEntry(player);return result;
        }
        // Only a refunded ticket can take the passenger back over unloaded terrain.
        const home=player.getDynamicProperty(returnKey);
        if(op==='12306'&&dual()&&typeof home==='string'&&/^S[012][012]$/.test(home)
                && player.getDynamicProperty('h380:single')===home){
            const c=centre(Number(home[1])),a=radians(c.yaw);
            const target={x:c.x+74*Math.cos(a),y:c.y+1.11,z:c.z+74*Math.sin(a)};
            try{player.teleport(target,{keepVelocity:false,checkForBlocks:true});}
            catch{throw Error('站房暂时无法到达，请穿过已加载区再试，或到 '+[target.x,target.y,target.z].map(Math.round).join(' '));}
            if(distance(player.location,target)>4)throw Error('出发站尚未加载，请稍后重试 12306');
            journey.release(player.id);
            player.setDynamicProperty(returnKey,undefined);
        }
        const result=journey.use(player,op);
        if(op==='12306')tickets.open(player);
        return result;
    }
    switch(op){
        case 'terrain':
            if(!dual())throw Error('施工仅适用于三站双线');
            if(train==='status'||message.trim().toLowerCase()==='terrain')return terrainInfo();
            if(!['on','off'].includes(train))throw Error('terrain on / off / status');
            line.works=train==='on';startTerrain();save();
            return terrain?'已启用实体铺轨和自动隧道，施工会永久改变地形。':'施工已停，现有方块和隧道保留。';
        case 'pave':return pave(player);
        case 'board':return dual()?twinBoard(player,train==='cab'):board(player,train==='cab');
        case 'tray':return toggleTray(player);
        case 'water':return drawWater(player);
        case 'go':line.run=true;save();return status();
        case 'pause':line.run=false;save();return status();
        case 'status':return status();
        case 'leave':if(dual()){
            const i=laneOf(player);
            if(i<0||!boarding(here(i),i))throw Error('请在乘车时等待站台门开启');
            const along=seats[i].offset;
            releaseSeat(i,true);journey.arrival(player,here(i),i,along);return '已下车';
        }
        if(line.dwell<60||line.dwell>260)throw Error('请等站台门开好');if(player.id!==occupant?.id)throw Error('你不在车上');leave();return '已下车，创造模式可飞行参观';
        case 'clear':clear();return '已移除列车和线路模型，实体方块及已开挖地形保留';
        default:return '输入 /scriptevent h380:train help 查看指令';
    }
}
// Only intercept an empty bottle at a dispenser. Item-use events run in a
// read-only phase, so recheck both the rider and the hand on the writable tick.
world.beforeEvents.itemUse.subscribe(event=>{
    if(event.itemStack.typeId!==BOTTLE)return;
    const p=event.source,i=laneOf(p),s=seats[i];
    if(!nearWater(i))return;
    event.cancel=true;
    const hand=p.selectedSlotIndex;
    system.run(()=>{
        if(p.isValid&&seats[laneOf(p)]===s&&p.selectedSlotIndex===hand)useWater(p);
    });
});
// On touch, using a bottle in air may produce no event. Provide the same
// action via Jump only while holding a bottle at the dispenser.
world.afterEvents.playerButtonInput.subscribe(event=>{
    if(!line||event.newButtonState!==ButtonState.Pressed)return;
    if(event.button!==InputButton.Jump&&event.button!==InputButton.Sneak)return;
    const p=event.player,sneak=event.button===InputButton.Sneak;
    const i=laneOf(p),rider=seats[i];
    if(rider){
        if(!sneak&&!rider.standing&&!rider.cab){
            p.onScreenDisplay.setActionBar(toggleTray(p));
        }else if(!sneak&&rider.standing){
            if(nearWater(i)&&p.getComponent('minecraft:inventory')?.container?.getItem(p.selectedSlotIndex)?.typeId===BOTTLE)useWater(p);
            else rider.sit=true;
        }
        return;
    }
    const op=journey.action(p,sneak);
    if(!op||tickets.busy(p.id))return;
    system.run(()=>{
        if(!p.isValid||tickets.busy(p.id)||op!==journey.action(p,sneak))return;
        try{p.sendMessage(handle(p,op));}
        catch(err){p.sendMessage('§e12306 · '+err.message);}
    });
});
system.afterEvents.scriptEventReceive.subscribe(event=>{
    if(event.id!=='h380:train')return;
    const user=event.sourceEntity;
    if(!(user instanceof Player))return;
    const message=event.message;
    system.run(()=>{
        if(!user.isValid)return;
        try{user.sendMessage(handle(user,message));}
        catch(e){user.sendMessage('§eHarmony 380 · '+e.message);}
    });
});
