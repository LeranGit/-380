// Compare each script tick to the compiled Java jar. Then run the pack against a bounded test dimension.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { sample,pose,duration,length } from '../BP/scripts/motion.js';
import { TrainCollision } from '../BP/scripts/train-collision.js';
import './train-collision.test.mjs';
import { StationCollision } from '../BP/scripts/station-collision.js';
import './station-collision.test.mjs';
import { Terrain } from '../BP/scripts/terrain.js';
import { BlockWorld } from './terrain.test.mjs';
import { Tickets } from '../BP/scripts/ticket-ui.js';
import { Journey } from '../BP/scripts/journey.js';
import { timetable } from '../BP/scripts/timetable.js';
import { Gangway,lateral,sitting } from '../BP/scripts/passage.js';
import { BOTTLE,waterCar,fillBottle } from '../BP/scripts/water.js';
process.chdir(fileURLToPath(new URL('../../',import.meta.url)));
const version=JSON.parse(readFileSync('src/main/resources/fabric.mod.json','utf8')).version;
const jar='build/verified/harmony380-'+version+'.jar';
const data=execFileSync('java',['-Xmx256m','-cp',jar,'bedrock/tools/Reference.java'],{maxBuffer:9e6});
let i=0,peak=0,vmax=0,position=0,angle=0,ticks=0;
const read=()=>{const v=data.readDoubleBE(i);i+=8;return v};
for(const mode of ['demo','curve','real','shuttle'])for(const rev of [false,true]){
    const end=data.readInt32BE(i);i+=4;assert.equal(duration(mode,rev),end);
    for(let j=0;j<=end;j++){
        const now=sample(mode,rev,j),p=pose(mode,now.nose);
        peak=Math.max(peak,Math.abs(read()-now.nose));
        vmax=Math.max(vmax,Math.abs(read()-now.kmh));
        position=Math.max(position,Math.hypot(read()-p.x,read()-p.z));
        angle=Math.max(angle,Math.abs(read()-p.yaw));ticks++;
    }
}
console.log('Java vs Bedrock',{ticks,metres:peak,speedKmh:vmax,xyz:position,degrees:angle});
assert(i===data.length&&peak<.001&&vmax<.01&&position<.001&&angle<.001);

// Door timing is independent of line speed. Cover both directions and
// a passenger returning while the doors are already closing.
for(let n=0;n<14;n++)for(const sign of [-1,1]){
    const doors=new Gangway(),z=(1+(n>>1))*25.5+(n%2?4.38:-4.38);
    doors.tick(z+sign*2.201,null);assert.equal(doors.opening(n),0);
    const before=z+sign*.38;
    assert.equal(doors.step(before,-sign),before);
    for(let t=0;t<12;t++)doors.tick(z+sign*2.2,null);
    assert(doors.opening(n)>.75&&doors.opening(n)<1);
    assert.equal(doors.step(before,-sign),before);
    doors.tick(z,null);assert.equal(doors.opening(n),1);
    assert(Math.abs(doors.step(before,-sign)-z)<.38);
    for(let t=0;t<24;t++)doors.tick(z+sign*2.201,null);
    assert.equal(doors.opening(n),1);
    for(let t=0;t<6;t++)doors.tick(z+sign*2.201,null);
    assert(doors.opening(n)>.5&&doors.opening(n)<.6);
    for(let t=0;t<6;t++)doors.tick(z,null);
    assert.equal(doors.opening(n),1);
    for(let t=0;t<37;t++)doors.tick(Infinity,null);
    assert.equal(doors.opening(n),0);
}
console.log('Bedrock 14 inner doors × both approaches, interlock, obstruction reversal and 13/24/13 timing PASS');

let test;let tick,command,itemUse,placeBlock,breakBlock,load,persist,dataReady=true,entities=new Set(),spawnCount=0,peakCount=0,maxSpawn=0;
let id=0,input,journey,refuse=false,manual=false,busy=0,now=0,tasks=[],dialog;
const later=(cb,t)=>tasks.push([now+t,cb]);
class ActionFormData{
    buttons=[];
    title(s){this.titleText=s;return this;}
    body(s){this.bodyText=s;return this;}
    button(label,icon){assert(icon.startsWith('textures/ui/h380/'));this.buttons.push([label,icon]);return this;}
    show(player){
        return {then:resolve=>{
            if(busy>0){busy--;resolve({canceled:true,cancelationReason:'UserBusy'});}
            else if(manual){dialog={form:this,resolve};}
            else resolve({canceled:true,cancelationReason:'UserClosed'});
            return {catch:()=>{}};
        }};
    }
}
class Stack{
    constructor(typeId,amount=1){this.typeId=typeId;this.amount=amount;}
    clone(){return new Stack(this.typeId,this.amount);}
    hasTag(id){return id==='h380:alarm'&&this.typeId==='test:alarm';}
}
class Player {
    id='guest';name='访客';location={x:25,y:100,z:-400};dimension;last='';status='';yaw=0;
    items=[];data=new Map();sounds=[];selectedSlotIndex=0;
    input={x:0,y:0}; inputInfo={getMovementVector:()=>this.input};
    onScreenDisplay={setActionBar:s=>this.status=s};
    getGameMode(){return 'Creative';}
    getRotation(){return {x:0,y:this.yaw};} setRotation(v){this.yaw=v.y;}
    isValid=true;sendMessage(s){this.last=s;}
    teleport(v,opts){if(!this.tryTeleport(v,opts))throw Error("blocked");}
    tryTeleport(v,opts){
        if(!dataReady||this.blocked)return false;
        if(opts.rotation)this.setRotation(opts.rotation);
        this.location=v;return true;
    }
    getComponent(key){
        if(key==='minecraft:inventory')return {container:{size:36,getItem:i=>this.items[i],setItem:(i,v)=>{
            if(this.blockedSlot===i)throw Error('slot unavailable');
            this.items[i]=v;
        }}};
        if(key==='minecraft:cursor_inventory')return {item:this.cursor};
        if(key==='minecraft:equippable')return {getEquipment:slot=>slot==='Offhand'?this.offhand:null};
    }
    runCommand(command){
        const match=/^replaceitem entity @s slot\.(hotbar|inventory) (\d+) (keep|destroy) minecraft:potion 1 (\d+)$/.exec(command);
        assert(match,command);
        const [,kind,id,mode,data]=match;
        assert(+id<(kind==='hotbar'?9:27));
        const slot=+id+(kind==='hotbar'?0:9);
        if(mode==='keep')assert(!this.items[slot]);
        else assert(slot===this.selectedSlotIndex&&this.items[slot].typeId===BOTTLE&&this.items[slot].amount===1);
        if(this.noCommands)throw Error('commands disabled');
        if(this.refuseCommand)return {successCount:0};
        this.items[slot]=Object.assign(new Stack('minecraft:potion'),{data:+data});
        return {successCount:1};
    }
    playSound(id,o){this.sounds.push(id);}
    setDynamicProperty(key,v){
        if(this.full)throw Error('dynamic property write failed');
        if(v==null)this.data.delete(key);else this.data.set(key,v);
    }
    getDynamicProperty(key){return this.data.get(key);}
}
const bottle=(n=1)=>new Stack(BOTTLE,n);
{
    for(const n of [1,2,3,4,5,6,7])for(const direction of [-1,1]){
        const s={standing:true,offset:n*25.5-3.32+direction*.86};
        assert.equal(waterCar(s),n-1);assert.equal(waterCar({...s,standing:false}),-1);assert.equal(waterCar({...s,cab:true}),-1);
        assert.equal(waterCar({...s,offset:s.offset+.001*direction}),-1);
    }
    for(const offset of [0,204])assert.equal(waterCar({standing:true,offset}),-1);
    const p=new Player();p.selectedSlotIndex=6;
    const names=['迅捷','夜视','水下呼吸','治疗','跳跃','抗火'],values=[14,5,19,21,9,12];
    const random=Math.random;
    try{
        p.items=Array.from({length:36},()=>new Stack('minecraft:dirt',64));
        for(const [k,name] of names.entries()){
            p.items[6]=bottle();Math.random=()=>(k+.5)/6;
            assert(fillBottle(p).includes(name));assert.equal(p.items[6].data,values[k]);
        }
    }finally{Math.random=random;}
    p.items[6]=bottle(4);assert.throws(()=>fillBottle(p),/已满/);
    assert.equal(p.items[6].amount,4);
    for(const dest of [35,9,1]){
        p.items[dest]=undefined;
        for(const fault of ['noCommands','refuseCommand','blockedSlot']){
            const previous=structuredClone(p.items);p[fault]=fault==='blockedSlot'?6:true;
            assert.throws(()=>fillBottle(p),/失败/);assert.deepEqual(structuredClone(p.items),previous);
            delete p[fault];
        }
        const amount=p.items[6].amount;fillBottle(p);
        assert.equal(p.items[6].amount,amount-1);assert(values.includes(p.items[dest].data));
    }
    console.log('Bedrock dispenser range, 6 vanilla potions, full inventory, split stacks and command/write rollback PASS');
}
const user=new Player();
class Entity {
    id=++id;isValid=true;riders=[];
    constructor(kind,p){this.typeId=kind;this.location=p;entities.add(this);spawnCount++;}
    setRotation(r){this.rotation=r;}
    getRotation(){return this.rotation}
    props={};
    setProperty(k,v){
        if(k==='h380:car')assert(Number.isInteger(v)&&v>=1&&v<=8);
        else if(k==='h380:panel')assert(Number.isInteger(v)&&v>=0&&v<69632);
        else assert(Math.abs(v)<=1);
        if(k==='h380:opening')this.open=v;
        else if(/^h380:(car|gang_front|gang_back|panel|tray)$/.test(k))assert(/_(head|pantograph|coach)$/.test(this.typeId)&&v>=0);
        else assert(this.typeId.endsWith('_hall')&&/^h380:([lr]_(level|door)|alarm)$/.test(k)&&v>=0);
        this.props[k]=v;
    }
    getComponent(type){return type==='minecraft:rideable'?this:undefined;}
    getRiders(){return this.riders;}
    addRider(p){if(refuse)return false;this.riders=[p];p.location=this.location;return true;}
    ejectRider(){this.riders=[];}
    tryTeleport(pos,opts){
        assert(dataReady);this.location=pos;this.rotation=opts.rotation;
        for(const p of this.riders)p.location=pos;
        return true;
    }
    remove(){this.isValid=false;entities.delete(this);}
}
const blocks=new BlockWorld();
let users=[user];
const dim={id:'minecraft:overworld',getBlock:p=>dataReady?blocks.getBlock(p):undefined,
    getEntities:()=>[...entities],getPlayers:()=>users,spawnEntity:(t,p)=>new Entity(t,p)};
user.dimension=dim;
const world={beforeEvents:{itemUse:{subscribe:f=>itemUse=f}},afterEvents:{
    worldLoad:{subscribe:f=>load=f},playerButtonInput:{subscribe:f=>input=f},
    playerPlaceBlock:{subscribe:f=>placeBlock=f},playerBreakBlock:{subscribe:f=>breakBlock=f}
},getDimension:()=>dim,
    getDynamicProperty:()=>persist,setDynamicProperty:(_,s)=>persist=s};
const system={afterEvents:{scriptEventReceive:{subscribe:f=>command=f}},runInterval:f=>tick=f,run:f=>f(),runTimeout:later};
const source=readFileSync('bedrock/BP/scripts/main.js','utf8').replace(/^import .*;$/gm,'');
const start=()=>{
    tasks=[];dialog=undefined;
    test=new Function('StationCollision','world','system','Player','GameMode','sample','pose','duration','length','Journey','EquipmentSlot','ButtonState','InputButton','Tickets','ActionFormData','FormCancelationReason',
        'Gangway','lateral','sitting','BOTTLE','waterCar','fillBottle','Terrain','TrainCollision',source+'\nreturn {journey,seats,here,cars,bays,centre,position,baseline,advice,world,save,traction,current:()=>line};')(
            StationCollision,world,system,Player,{Creative:'Creative'},sample,pose,duration,length,Journey,
            {Offhand:'Offhand'},{Pressed:'Pressed'},{Jump:'Jump',Sneak:'Sneak'},Tickets,ActionFormData,{UserBusy:'UserBusy'},Gangway,lateral,sitting,BOTTLE,waterCar,fillBottle,Terrain,TrainCollision);
    journey=test.journey;load();
};
const cmd=(message,p=user)=>command({id:'h380:train',sourceEntity:p,message});
const press=(button='Jump',player=user)=>input({button,newButtonState:'Pressed',player});
function useHeld(p){
    const event={source:p,itemStack:p.items[p.selectedSlotIndex],cancel:false};
    itemUse(event);return event.cancel;
}
const stage=(p=user)=>journey.trips.get(p.id)?.stage;
const getEntity=type=>[...entities].find(e=>e.typeId==='h380:'+type&&e.isValid);
const ride=()=>[...entities].find(e=>e.riders.length);
const fare=(p=user)=>p.getDynamicProperty('h380:single');
const beeps=(p=user)=>p.sounds.filter(s=>s==='note.pling').length;
const gem=(n=1)=>new Stack('minecraft:emerald',n);
const distance3=(a,b)=>Math.hypot(a.x-b.x,a.z-b.z);
function advance(n){
    for(let k=0;k<n;k++){
        now++;const callbacks=tasks.filter(([t])=>t<=now);tasks=tasks.filter(([t])=>t>now);
        for(const [,fn] of callbacks)fn();
        spawnCount=0;tick();maxSpawn=Math.max(maxSpawn,spawnCount);
        peakCount=Math.max(peakCount,entities.size);
        assert(entities.size<=190&&spawnCount<=7);
        const trains=[...entities].filter(e=>e.typeId.endsWith('_coach')&&e.isValid);
        const ride=trains.find(e=>e.riders.length);
        if(ride&&ride.last&&distance3(ride.last,ride.location)>1e-5)assert.equal(Math.abs(ride.open),0);
        for(const e of trains)e.last=e.location;
    }
}
function click(selection){
    const current=dialog;assert(current&&current.form.buttons[selection]);
    dialog=undefined;current.resolve({canceled:false,selection});advance(3);
}
manual=true;busy=2;start();cmd('try C');advance(18);
assert.equal(test.current().works,true);
assert.match(dialog.form.titleText,/火车票/);
assert.match(dialog.form.bodyText,/桐城东.*安庆西/);
click(2);assert.match(dialog.form.bodyText,/桐城东.*舒城东/);
click(1);assert.match(dialog.form.titleText,/车站大屏/);click(0);click(0);
assert.match(dialog.form.titleText,/确认订单/);click(0);
assert.match(dialog.form.titleText,/余额不足/);click(0);
user.items[0]=gem(9);cmd('12306');advance(6);click(2);click(0);click(0);click(0);
assert.match(dialog.form.titleText,/电子客票/);assert.equal(fare(),'S10');
user.items[1]=new Stack('test:alarm');click(0);advance(60);assert(beeps()>=3);
user.items[1]=null;advance(55);assert.equal(stage(),'lobby');
// The multi-hour timetable regressions below do not need to retain the
// entire 140 km of block changes in the in-memory test world.
cmd('terrain off');assert.equal(test.current().works,false);
press();advance(225);assert.equal(stage(),'upper');
press();advance(345);assert.equal(stage(),'platform');
assert.equal(journey.lane(user),1);
const run=test.current();assert(run.run&&!run.second&&!run.rev);
function until(fn,limit=21000){
  while(!fn()&&limit-->0)advance(1);
  assert(fn(),JSON.stringify([test.current(),stage(),user.last]));
}
until(()=>run.dwell===1100);
assert.equal(test.cars.size,16);assert.equal(test.bays.size,16);
for(const c of test.bays.values())assert.equal(c.open,1);
press();advance(2);assert(ride(),user.last);assert.equal(fare(),undefined);
assert.equal(user.items[0].amount,8);assert(test.seats[1]);
const rider=test.seats[1],firstDoor=test.cars.get(12),nextDoor=test.cars.get(11);
user.selectedSlotIndex=1;user.items[1]=bottle(3);
assert(!useHeld(user));cmd('water');assert.match(user.last,/连接处/);assert.equal(user.items[1].amount,3);
assert.equal(firstDoor.props['h380:car'],4);assert.equal(nextDoor.props['h380:car'],5);
assert.equal(firstDoor.props['h380:panel'],4);
press();advance(12);assert.equal(firstDoor.props['h380:tray'],1);
assert(!nextDoor.props['h380:tray']);
cmd('tray');advance(6);assert.equal(firstDoor.props['h380:tray'],.5);
press();advance(6);assert.equal(firstDoor.props['h380:tray'],1);
const motorSound=(user,part)=>user.sounds.filter(key=>key==='h380.door_'+part).length;
user.input.y=-1;advance(66);assert(rider.standing&&rider.walker===ride());
assert.equal(motorSound(user,'open'),0);
assert.equal(firstDoor.props['h380:tray'],0);
advance(1);assert.equal(motorSound(user,'open'),1);assert(firstDoor.props['h380:gang_back']>0);
advance(12);assert.equal(firstDoor.props['h380:gang_back'],1);
advance(9);user.input.y=0;advance(55);
assert(Math.abs(rider.offset-106.38)<.05);
assert.equal(firstDoor.props['h380:gang_back'],1);
assert.equal(motorSound(user,'close'),0);assert.equal(firstDoor.open,1);
user.input.y=-1;advance(23);user.input.y=0;advance(23);
assert.equal(firstDoor.props['h380:gang_back'],1);
advance(13);assert.equal(motorSound(user,'close'),1);assert.equal(firstDoor.props['h380:gang_back'],0);
user.input.y=-1;until(()=>rider.offset<=98.70,65);user.input.y=0;advance(10);
assert.equal(waterCar(rider),3);assert.match(user.status,/饮水机.*跳跃/);
test.cars.delete(11);assert(!useHeld(user));cmd('water');assert.match(user.last,/连接处/);
test.cars.set(11,nextDoor);user.noCommands=true;press();advance(10);
assert.match(user.status,/失败/);assert.equal(user.items[1].amount,3);delete user.noCommands;
// Before-use must not modify a hand changed before the writable script tick.
const immediate=system.run;system.run=f=>later(f,1);
assert(useHeld(user));user.selectedSlotIndex=0;advance(1);system.run=immediate;
assert.equal(user.items[1].amount,3);assert(!useHeld(user));cmd('water');assert.match(user.last,/玻璃瓶/);
user.selectedSlotIndex=1;press();assert.match(user.status,/药水/);assert.equal(user.items[1].amount,2);
assert(useHeld(user));cmd('water');advance(19);press();assert.equal(user.items[1].amount,2);
advance(1);cmd('water');assert.equal(user.items[1].amount,1);assert.match(user.last,/药水/);
advance(20);assert(useHeld(user));advance(1);assert.equal(user.items[1].typeId,'minecraft:potion');
assert.equal(user.items.filter(t=>t?.typeId==='minecraft:potion').length,3);
assert.equal(user.sounds.filter(s=>s==='bottle.fill').length,3);
assert(rider.standing);
user.selectedSlotIndex=0;user.input.y=-1;advance(20);
assert.equal(nextDoor.props['h380:gang_back'],1);
assert.equal(rider.index,3);assert.equal(rider.walker,ride());
assert.equal(motorSound(user,'open'),2);
press();advance(4);assert(!rider.standing);assert.equal(rider.offset,sitting(3));
user.input.y=0;advance(40);assert.equal(nextDoor.props['h380:gang_back'],0);
// Face the other way and repeat the backward input. The 05/04 connection has two back doors.
user.yaw+=180;user.input.y=-1;advance(260);user.input.y=0;advance(50);
assert.equal(rider.index,4);assert.equal(motorSound(user,'open'),4);
assert.equal(motorSound(user,'close'),3);
press();advance(1);assert.equal(rider.offset,sitting(4));assert.equal(firstDoor.open,1);
cmd('pause');const held=run.dwell;user.input.y=.1;advance(10);
assert(!rider.standing);
user.input.y=-.5;advance(10);
assert(Math.abs(rider.offset-sitting(4)-.5)<1e-8);assert.equal(run.dwell,held);
user.input.y=0;press();advance(1);cmd('go');
assert.equal(rider.offset,sitting(4));
console.log('Bedrock mirrored 04–05 vestibule, held doorway, turn, two independent doors, seat and audio PASS');
until(()=>run.tick===95);assert.deepEqual(user.sounds.filter(s=>s.startsWith('h380.motor')),['h380.motor_c_in_00','h380.motor_c_in_00']);
const announcements=()=>user.sounds.filter(s=>s.startsWith('h380.pa_'));
assert.deepEqual(announcements(),['h380.pa_sc']);
const panelA=firstDoor.props['h380:panel'];
assert.equal(Math.floor(panelA/1024),64);
dataReady=false;advance(30);assert.equal(run.tick,95);assert.equal(firstDoor.props['h380:panel'],panelA);
dataReady=true;advance(10);assert(firstDoor.props['h380:panel']>panelA);
assert.equal(run.tick,105);assert(ride());assert(run.second);
const durationTicks=duration('shuttle',false);
until(()=>run.tick===320);assert(firstDoor.props['h380:panel']<64*1024);
until(()=>run.tick===430);assert.equal(Math.floor(firstDoor.props['h380:panel']/1024),67);
assert.deepEqual(announcements(),['h380.pa_sc','h380.pa_smoke']);
until(()=>run.tick===7200);
const actual=Math.round(sample('shuttle',run.rev,run.tick).kmh);
assert.equal(firstDoor.props['h380:panel'],Math.floor(actual/6)*1024+actual%6*168+4);
console.log('Bedrock reversible tray, independent cars, speed, bilingual station and smoke PA PASS');
// At line speed the occupied car travels almost five blocks per tick. A
// one-block obstruction in the bore must stop the common clock even when the
// car would skip that exact coordinate. Remove it and check the whole passage.
{
    until(()=>run.tick===8500);
    assert.equal(Math.round(sample('shuttle',run.rev,run.tick).kmh),350);
    const obstacle={x:Math.floor(user.location.x),y:Math.round(user.location.y)+1,z:Math.floor(user.location.z)-50};
    let chest=true;
    blocks.base=({x,y,z})=>{
        if(chest&&x===obstacle.x&&y===obstacle.y&&z===obstacle.z)return 'minecraft:chest';
        return y<150&&Math.abs(z-obstacle.z)<=35?'minecraft:stone':'minecraft:air';
    };
    cmd('terrain on');assert(run.works);
    advance(80);
    assert.equal(blocks.at(obstacle),'minecraft:chest');
    assert(user.location.z>obstacle.z+1,'passed the protected section');
    const heldAt=run.tick;advance(10);assert.equal(run.tick,heldAt);
    chest=false;
    until(()=>user.location.z<obstacle.z-45,200);
    assert(ride());
    for(let z=obstacle.z-40;z<=obstacle.z+40;z++){
        assert.equal(blocks.at({...obstacle,z}),'minecraft:air');
        assert.equal(blocks.at({...obstacle,z,y:obstacle.y-2}),'minecraft:smooth_stone_slab');
    }
    cmd('terrain off');blocks.base=()=>'minecraft:air';
    console.log('Bedrock 350 km/h terrain hold, removal, common clock restart and full tunnel traversal PASS');
}
until(()=>stage()==='arrival');assert.equal(journey.end(user),0);
assert.deepEqual(announcements(),['h380.pa_sc','h380.pa_smoke','h380.pa_sc']);
assert(!ride());assert.equal(test.here(1),0);assert.equal(test.here(0),2);
assert(Math.abs(user.location.z-test.centre(0).z)<5);
manual=false;cmd('12306');advance(14);cmd('buy 3');advance(20);cmd('check');advance(61);
assert.equal(fare(),'S02');assert.equal(stage(),'lobby');cmd('platform');advance(225);cmd('platform');advance(335);
assert.equal(stage(),'platform');cmd('board');advance(4);assert(ride(),user.last);
until(()=>run.dwell===0);until(()=>run.dwell===1050);assert(ride());assert.equal(test.here(1),1);
until(()=>stage()==='arrival',23000);assert.equal(journey.end(user),2);assert(!ride());
console.log('Bedrock guided 70 km + 140 km through trip, both platforms, doors, sound and unload hold PASS');
cmd('free');users=[];advance(100);assert.equal(entities.size,0);cmd('status');
advance(38000);test.save();const previous=structuredClone(test.current());start();
assert.deepEqual(test.current(),previous);advance(8);
assert.notDeepEqual(test.current(),previous);
assert.equal(entities.size,0);
users=[user];user.location=test.position(0,4);advance(10);
assert(test.cars.size>=8);assert(distance3(test.cars.get(4).location,test.position(0,4))<.002);
const first=test.cars.get(4);first.remove();advance(2);assert.notEqual(first,test.cars.get(4));
cmd('pause');const t=test.current().tick;advance(50);assert.equal(test.current().tick,t);cmd('go');advance(10);
cmd('clear');assert.equal(entities.size,0);assert.equal(persist,undefined);
console.log('38,000 unobserved ticks, despawn, restore, reload, pause and clear PASS',{peakCount,maxSpawn,durationTicks});
// Two paying players depart Tongcheng East on opposite services. Lose one
// occupied entity in a missing chunk, restore it and verify each destination.
const b=new Player(); b.id='other'; b.dimension=dim; users=[user,b];
user.items=[gem(4)];b.items=[gem(4)];user.location={x:45,y:81,z:-20};user.yaw=90;
cmd('try B');advance(12);b.location={...user.location};cmd('12306',b);advance(12);
cmd('buy 1',user);cmd('buy 3',b);advance(28);cmd('check');cmd('check',b);advance(80);
assert.equal(stage(),'lobby');assert.equal(stage(b),'lobby');
cmd('terrain off');assert.equal(test.current().works,false);
cmd('platform');cmd('platform',b);advance(225);cmd('platform');advance(345);
assert.equal(stage(),'platform');assert.equal(stage(b),'platform');
const pair=test.current();until(()=>pair.dwell===1100);cmd('board');cmd('board',b);advance(5);
assert.equal(test.seats[0]?.user.id,b.id);assert.equal(test.seats[1]?.user.id,user.id);
until(()=>pair.tick===8100);
assert(distance3(user.location,b.location)>40000);
const ck=pair.tick;test.cars.get(12).remove();dataReady=false;advance(20);
assert.equal(pair.tick,ck);assert(test.seats[1]);dataReady=true;advance(6);
assert(pair.tick>ck);assert.equal(test.cars.get(12).getRiders()[0].id,user.id);
assert.equal(test.seats[0]?.user.id,b.id);
const walker=test.seats[0];
b.input.y=-1;advance(88);
assert(walker.standing);assert(walker.walker.riders.includes(b));
assert.equal(test.cars.get(4).props['h380:gang_back'],1);
assert.equal(Math.abs(test.cars.get(4).open),0);
const oldWalker=walker.walker,at=pair.tick,was=walker.offset;
oldWalker.remove();dataReady=false;advance(12);
assert.equal(pair.tick,at);assert.equal(walker.offset,was);assert.equal(test.seats[0],walker);
dataReady=true;advance(4);assert(pair.tick>at);assert.notEqual(oldWalker,walker.walker);
assert(walker.walker.riders.includes(b));
assert.equal(test.cars.get(4).props['h380:gang_back'],1);
test.cars.get(4).remove();advance(2);
assert.equal(test.cars.get(4).props['h380:gang_back'],1);
advance(1000);assert.equal(walker.index,0);assert.equal(walker.offset,10.75);
b.selectedSlotIndex=1;b.items[1]=bottle(7);b.input.y=1;
for(let n=1;n<=7;n++){
    until(()=>walker.offset>=n*25.5-3.32,260);
    assert.equal(waterCar(walker),n-1);press('Jump',b);
    assert.equal(b.items.filter(t=>t?.typeId==='minecraft:potion').length,n);
    assert(walker.standing);assert.equal(test.seats[1].standing,false);
}
b.selectedSlotIndex=0;advance(193);assert.equal(walker.index,7);assert.equal(walker.offset,193.25);
console.log('Bedrock tap, touch Jump, water command, stale hand, cooldown and all 7 dispensers at speed PASS');
b.input.y=0;advance(40);
assert.equal(motorSound(b,'open'),22);assert.equal(motorSound(b,'close'),22);
assert.equal(test.seats[1].index,4);
assert.equal(motorSound(user,'open'),4);
assert.equal(Math.abs(test.cars.get(7).open),0);
assert(Math.abs(distance3(b.location,test.position(0,7))-2)<.0001);
// Unloaded 04 at the destination must not strand a walker in 01.
const getBlock=dim.getBlock;
dim.getBlock=p=>distance3(p,b.location)<54||distance3(p,user.location)<54?getBlock(p):undefined;
until(()=>stage()==='arrival'&&stage(b)==='arrival');
dim.getBlock=getBlock;
assert(!walker.walker.isValid);
assert(Math.abs(distance3(b.location,test.centre(2))-91.36)<.2);
console.log('Bedrock high speed train, all 7 joints, 22 opening/closing cues, walker despawn, local platform fallback PASS');
assert.equal(journey.end(user),0);assert.equal(journey.end(b),2);
assert(!fare(user)&&!fare(b));assert(!test.seats[0]&&!test.seats[1]);
cmd('water',b);assert.match(b.last,/连接处/);assert(!useHeld(b));
assert(distance3(user.location,b.location)>139980);
console.log('Two simultaneous riders, occupied car removal, chunk wait, remount and 140 km separation PASS');
cmd('free');user.location=test.position(0,4);
const savedFare=user.items[0].amount;
user.setDynamicProperty('h380:travel','S12');start();advance(10);
assert.equal(fare(),'S12');assert.equal(user.getDynamicProperty('h380:home'),'S12');
assert(distance3(user.location,test.centre(1))>65000);
user.blocked=true;cmd('12306');advance(3);assert.equal(user.getDynamicProperty('h380:home'),'S12');
user.blocked=false;cmd('12306');advance(14);
assert(distance3(user.location,test.centre(1))<80);
assert.equal(fare(),'S12');assert.equal(stage(),'entry');
assert.equal(user.getDynamicProperty('h380:home'),undefined);
assert.equal(user.items[0].amount,savedFare);
console.log('Bedrock interruption, refunded ticket, failed landing, one-time return to departure hall PASS');

// Saving and restoring a 0.8.6 shuttle must not silently enable excavation.
{
    const legacy=JSON.parse(persist);
    delete legacy.works;
    legacy.x=0;legacy.y=63.89;legacy.z=0;legacy.yaw=0;
    persist=JSON.stringify(legacy);
    users=[user];user.location={x:0,y:71,z:2048};
    blocks.base=({y})=>y<=100?'minecraft:stone':'minecraft:air';
    const initial=blocks.writes;
    start();advance(25);
    assert(!test.current().works);assert.equal(blocks.writes,initial);
    cmd('terrain on');advance(60);
    assert.equal(JSON.parse(persist).works,true);
    assert.equal(blocks.at(user.location),'minecraft:air');
    assert.equal(blocks.at({...user.location,y:70}),'minecraft:smooth_stone_slab');
    start();assert.equal(test.current().works,true);advance(60);
    const block=blocks.getBlock(user.location);
    block.setType('minecraft:chest');placeBlock({block,dimension:dim});advance(8);
    cmd('terrain status');assert.match(user.last,/minecraft:chest/);
    block.setType('minecraft:air');breakBlock({block,dimension:dim});
    const rail=blocks.getBlock({...user.location,y:70});
    rail.setType('minecraft:air');breakBlock({block:rail,dimension:dim});advance(8);
    assert.equal(rail.typeId,'minecraft:smooth_stone_slab');
    cmd('terrain off');assert.equal(JSON.parse(persist).works,false);
    user.location.z=4096;
    const stopped=blocks.writes;
    advance(25);assert.equal(blocks.writes,stopped);
    cmd('clear');assert.equal(blocks.at({x:0,y:70,z:2048}),'minecraft:smooth_stone_slab');
    assert.deepEqual(blocks.invalid,[]);
    console.log('Bedrock legacy opt-in, save/load, placement and break events, disabled construction and clear PASS');
}

// Isolate the mixer from boarding and exercise both cabins and the platform.
// The outside listener follows a moving carriage to check the speed bands and old, slower timetable.
for(const model of 'abcd')for(const rev of [false,true]){
    persist=undefined;
    users=['cab0','cab1','platform','distant'].map(id=>{
        const p=new Player();p.id=id;p.dimension=dim;
        p.playSound=(key,settings)=>p.sounds.push({key,...settings});
        return p;
    });
    const [left,right,platform,far]=users;
    start();cmd('demo '+model,left);
    const line=test.current();assert.equal(line.train,model);
    Object.assign(line,{rev,second:true,tick:0,dwell:35});
    test.seats[0]={user:left};test.seats[1]={user:right};
    test.traction();line.dwell=0;line.run=false;test.traction();
    assert(users.every(p=>!p.sounds.length));
    line.run=true;
    const checkCue=(tick,inside,outside)=>{
        line.tick=tick;
        platform.location=test.position(Number(rev),4);
        far.location={...platform.location,x:platform.location.x+300};
        test.traction();test.traction();
        for(const p of users.slice(0,3)){
            assert.equal(p.sounds.length,1);
            const event=p.sounds.pop();
            assert.equal(event.key,'h380.'+(p===platform?outside:inside));
            assert.equal(event.pitch,1);assert(event.volume>0&&event.volume<=1);
            p.gain=event.volume;
        }
        assert(!far.sounds.length);
        line.tick++;test.traction();
        assert(users.every(p=>!p.sounds.length));
    };
    let steady=0;
    for(let n=0;n<=50;n++){
        const speed=sample('shuttle',rev,80*n).kmh;
        if(speed>=200){
            checkCue(80*n,'rolling_in_'+n%3,'rolling_out_'+n%3);
            steady++;
        }else{
            const num=String(Math.min(5,Math.floor(speed/35))).padStart(2,'0');
            checkCue(80*n,'motor_'+model+'_in_'+num,'motor_'+model+'_out_'+num);
        }
        assert(left.gain===right.gain&&left.gain>=.8&&left.gain<=.9);
    }
    assert(steady>=4,'never reached cruising phase');
    const full=left.gain,approach=Math.floor((duration('shuttle',rev)-240)/80);
    checkCue(approach*80,'rolling_in_'+approach%3,'rolling_out_'+approach%3);
    assert(left.gain<full*.5);
}
console.log('Bedrock A/B/C/D both directions, synthetic velocity bands, rolling cues, braking, distance and deduplication PASS');
