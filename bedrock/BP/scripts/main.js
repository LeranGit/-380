import {world,system,Player,GameMode} from '@minecraft/server';
import {sample,pose,length,duration} from './motion.js';

const KEY='h380:line', DWELL=300;
/** @typedef {import('@minecraft/server').Entity} Entity */
/** @typedef {import('@minecraft/server').Dimension} Dimension */
/** @type {Dimension} */
let dim;
/** @type {Player | undefined} */
let occupant;
/** @type {{mode:string, train:string,x:number,y:number,z:number,yaw:number,rev:boolean,run:boolean,tick:number,dwell:number}|undefined} */
let line;
let occupied=-1, waiting=false, clock=0;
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
const modes=['demo','curve','real'];
const distance=(a,b)=>Math.hypot(a.x-b.x,a.y-b.y,a.z-b.z);
const radians=a=>Math.PI*a/180;
const discard=e=>{try{if(e?.isValid)e.remove();}catch{}};
function save(){world.setDynamicProperty(KEY,line?JSON.stringify(line):undefined);}
function init(){
    dim=world.getDimension('overworld');
    for(const e of dim.getEntities({families:['h380']}))discard(e);
    const data=world.getDynamicProperty(KEY);
    if(typeof data!=='string')return;
    try{
        const l=JSON.parse(data);
        if(modes.includes(l.mode)&&/^[abcd]$/.test(l.train)&&[l.x,l.y,l.z,l.yaw,l.tick,l.dwell].every(Number.isFinite)
            &&l.tick>=0&&l.tick<=duration(l.mode,l.rev)&&l.dwell>=0&&l.dwell<=DWELL){
            line=l; line.run=false; // Do not start moving an unloaded ride on world entry.
        }
    }catch(e){console.warn('Harmony380 save: '+e);}
}
world.afterEvents.worldLoad.subscribe(init);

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
    const t=Math.max(0,Math.min(1,(290-line.dwell)/30,(line.dwell-14)/36));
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
    for(const [i,car] of cars)lights(car,i<4?-amount:amount);
    for(const [key,e] of bays)lights(e,(key<8)===line.rev?amount:0);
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
    leave();
    for(const collection of [cars,deck,bays,building]){for(const e of collection.values())discard(e);collection.clear();}
    line=undefined;save();
}
function carry(nose){
    const e=cars.get(occupied);
    if(!riding(e)){leave();return true;}
    const p=car(occupied,nose);
    const eye={x:p.x-4.4*Math.sin(radians(p.yaw)),y:p.y+2,z:p.z+4.4*Math.cos(radians(p.yaw))};
    if(!loaded(p)||!loaded(eye))return false;
    const rideable=seat(e),user=occupant;
    try{
        if(!e.tryTeleport(coords(p),{rotation:angle(p),checkForBlocks:false,keepVelocity:false}))return false;
        // Only restore an attachment that existed immediately before this teleport.
        if(!riding(e)&&!rideable.addRider(user)){
            leave();line.run=false;user.sendMessage('§e乘坐连接中断，已暂停。可用 board 重新入座。');
        }
        return true;
    }catch{return false;}
}
/** @param {Player} user */
function board(user,automatic=false){
    if(occupant)throw Error('驾驶位已被占用');
    if(line.dwell?(line.dwell<60||line.dwell>260):line.tick>0)throw Error('请在停站开门后上车');
    const index=(line.dwell>0)===line.rev?7:0;
    const nose=sample(line.mode,line.rev,line.tick).nose;
    const p=car(index,nose);
    if(distance(user.location,p)>56)throw Error('请靠近车头 '+[p.x,p.y,p.z].map(Math.round).join(' '));
    let e=cars.get(index);
    if(!e?.isValid){e=create(kind(index),p);if(e)cars.set(index,e);}
    if(!e||!seat(e)?.addRider(user))throw Error('未能入座，请确认驾驶室在已加载区域内');
    occupied=index;occupant=user;
    try{user.setRotation(angle(p));}catch{}
    if(automatic)line.run=true;
    save();
    return '§b已入座。潜行或 leave 下车。';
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
    const now=sample(line.mode,line.rev,line.tick);
    const label=!line.run?'暂停':waiting?'等待区块':line.dwell?'停站 '+Math.ceil(line.dwell/20)+' s':line.rev?'B→A':'A→B';
    const stop=line.dwell?(line.dwell>260?'开门中':line.dwell>=60?'请上车':line.dwell>14?'关门中':'门已锁闭'):'';
    const dest=line.rev?'桐城东':'安庆西';
    return (line.dwell?dest+stop:'开往'+dest)+' · CRH380'+line.train.toUpperCase()+'  '+label+'  '+(waiting||!line.run?0:now.kmh).toFixed(1)+' km/h  余 '+Math.round(line.rev?now.nose:length(line.mode)-now.nose)+' m';
}
function advance(){
    if(!line||!dim)return;
    clock++;
    if(occupant && (!occupant.isValid||occupant.dimension.id!==dim.id||!riding(cars.get(occupied))))leave();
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
    syncDoors();
    if(clock%8===0&&occupant?.isValid)occupant.onScreenDisplay.setActionBar(status());
    if(line.run&&clock%100===0)save();
}
system.runInterval(()=>{
    try{advance();}catch(e){if(line)line.run=false;leave();console.warn('Harmony380 stopped: '+e);}
},1);
/** @param {Player} player @param {string} message */
function handle(player,message){
    const [op='help',train='a']=message.trim().toLowerCase().split(/\s+/);
    if(!dim||player.dimension.id!==dim.id||player.getGameMode()!==GameMode.Creative)
        throw Error('请在主世界创造模式使用');
    if(!op||op==='help')return '§b/scriptevent h380:train try A §r· demo/curve/real A–D · board · go · pause · status · leave · clear · pave 永久铺地';
    if(modes.includes(op)||op==='try'){
        if(line)throw Error('已有线路。确认移除时用 clear');
        if(!/^[abcd]$/.test(train))throw Error('车型可选 A B C D');
        const v=player.location;
        line={mode:op==='try'?'demo':op,train,x:Math.round(v.x),y:Math.max(-50,Math.min(Math.round(v.y),300))-.11,z:Math.round(v.z),
               yaw:90*Math.round(player.getRotation().y/90),rev:true,run:false,tick:duration(op==='try'?'demo':op,true),dwell:65};
        save();
        if(op==='try')return board(player,true);
        return '§b线路已创建。使用 board 上车，go 发车。';
    }
    if(!line)throw Error('请先输入 /scriptevent h380:train try A');
    switch(op){
        case 'pave':return pave(player);
        case 'board':return board(player);
        case 'go':line.run=true;save();return status();
        case 'pause':line.run=false;save();return status();
        case 'status':return status();
        case 'leave':if(line.dwell&&(line.dwell<60||line.dwell>260))throw Error('请等站台门开好');if(player.id!==occupant?.id)throw Error('你不在车上');leave();return '已下车';
        case 'clear':clear();return '已移除列车和虚拟轨道';
        default:return '输入 /scriptevent h380:train help 查看指令';
    }
}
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
