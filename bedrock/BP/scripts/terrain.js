// Station and train origins sit 0.11 m below the next whole block. Work in
// integer cells relative to that whole block, never round a rotated corner.
const SPACING=70000, END=SPACING+102;
const AIR='minecraft:air', BED='minecraft:smooth_stone', SLAB='minecraft:smooth_stone_slab';
const WALL='minecraft:stone_bricks', ARCH='minecraft:polished_andesite', LIGHT='minecraft:sea_lantern';
const names=s=>new Set(s.trim().split(/\s+/).map(id=>'minecraft:'+id));
// Only ordinary Overworld terrain. Unknown IDs (including other packs), crafted
// blocks, containers, redstone, foundations and archaeological blocks stop work.
// A raw stone or dirt block carries no record of who originally placed it.
const rock=names(`
    grass_block dirt coarse_dirt dirt_with_roots podzol mycelium mud clay gravel
    stone granite diorite andesite calcite tuff deepslate dripstone_block
    sand sandstone red_sand red_sandstone hardened_clay white_terracotta
    orange_terracotta yellow_terracotta brown_terracotta red_terracotta light_gray_terracotta
    snow powder_snow ice packed_ice moss_block pale_moss_block
    water flowing_water lava flowing_lava
    iron_ore gold_ore coal_ore copper_ore lapis_ore redstone_ore emerald_ore diamond_ore
    deepslate_iron_ore deepslate_gold_ore deepslate_coal_ore deepslate_copper_ore
    deepslate_lapis_ore deepslate_redstone_ore deepslate_emerald_ore deepslate_diamond_ore
`);
const growth=names(`
    snow_layer short_grass tall_grass short_dry_grass tall_dry_grass fern large_fern
    deadbush cactus cactus_flower vine hanging_roots moss_carpet pale_moss_carpet
    seagrass kelp pointed_dripstone azalea flowering_azalea glow_lichen bamboo
    dandelion poppy cornflower blue_orchid oxeye_daisy lily_of_the_valley allium
    azure_bluet red_tulip orange_tulip white_tulip pink_tulip sunflower lilac peony
    rose_bush brown_mushroom red_mushroom sweet_berry_bush
`);
const leaves=names(`oak_leaves spruce_leaves birch_leaves jungle_leaves acacia_leaves
    dark_oak_leaves pale_oak_leaves cherry_leaves mangrove_leaves azalea_leaves azalea_leaves_flowered`);
const tree=names('oak_log spruce_log birch_log jungle_log acacia_log dark_oak_log pale_oak_log cherry_log mangrove_log');
const naturalLeaves=b=>leaves.has(b.typeId)&&b.permutation?.getState('persistent_bit')===false;
const offset=k=>k-Math.round(k/SPACING)*SPACING;
const station=k=>k>=-END&&k<END&&Math.abs(offset(k)+.5)<102;
const rowId=(k,lane)=>2*k+lane;
const MAX_READS=1800, MAX_WRITES=560;

export class Terrain {
    constructor(dim,line){
        const a=line.yaw*Math.PI/180;
        this.c=Math.round(Math.cos(a));this.s=Math.round(Math.sin(a));
        this.x=line.x;this.z=line.z;this.y=Math.round(line.y+7);
        this.dim=dim;
        this.rows=new Map();
        this.columns=new Map();
        this.sites=new WeakMap();
        this.piers=new Map();
        this.clock=0;this.reads=0;this.writes=0;this.reserve=true;
        this.last='';this.issueUntil=0;
    }
    local(v){
        const x=v.x-this.x,z=v.z-this.z;
        return {u:x*this.c+z*this.s,k:z*this.c-x*this.s};
    }
    pos(u,h,k){
        return {x:Math.floor(this.x+(u+.5)*this.c-(k+.5)*this.s),y:this.y+h,
            z:Math.floor(this.z+(u+.5)*this.s+(k+.5)*this.c)};
    }
    read(p){
        if(this.reads>=MAX_READS+(this.reserve?850:180))throw Error('budget');
        this.reads++;
        const b=this.dim.getBlock(p);
        if(!b)throw Error('unloaded');
        return b;
    }
    // A vertical trunk with a matching naturally decaying canopy. Do not
    // guess from a log name alone: beams and stripped timbers are protected.
    trunk(p,id){
        const crown=id.slice(0,-3)+'leaves';
        for(let i=1;i<=16;i++){
            const b=this.read({...p,y:p.y+i});
            if(b.typeId!==id)return (b.typeId===crown||id==='minecraft:oak_log'&&
                b.typeId.startsWith('minecraft:azalea_leaves'))&&naturalLeaves(b);
        }
        return false;
    }
    // Resolve a complete transverse section before making its first change.
    // Blocks are never held across ticks or read from unavailable chunks.
    plan(changes,p,b,id){
        const old=b.typeId;
        if(old===id)return true;
        if(old!==AIR&&!rock.has(old)&&!growth.has(old)&&!naturalLeaves(b)&&
                !(tree.has(old)&&this.trunk(p,old))){
            this.last='保留 '+old+'，受阻坐标 '+p.x+' '+p.y+' '+p.z;
            this.issueUntil=this.clock+80;
            return false;
        }
        changes.push([b,id]);
        return true;
    }
    write(changes){
        if(this.writes+changes.length>MAX_WRITES+(this.reserve?300:0))return false;
        // Seal walls and crown before removing water or loose material.
        for(const clear of [false,true])for(const [b,id] of changes)if((id===AIR)===clear){
            this.writes++;
            b.setType(id);
        }
        return true;
    }
    // The exit tunnel under the tracks connects both platform stairs.
    under(u,k){
        const z=offset(k);
        return (z>=-24&&z<-16&&u>=-26&&u<54)||
            (u>=46&&u<54&&z>=-16&&z<16)||(u>=46&&u<107&&z>=16&&z<24);
    }
    lower(u,k,out){
        for(let y=-6;y<-2;y++){
            const p=this.pos(u,y,k),id=y===-6?BED:y===-5?SLAB:AIR;
            if(!this.plan(out,p,this.read(p),id))return false;
        }
        return true;
    }
    rail(k,lane){
        const mid=-15*lane,stop=station(k),over=stop&&Math.abs(offset(k)+.5)<4;
        const width=stop?2:3,changes=[];
        let tunnel=false;
        for(let u=-width;u<width;u++){
            const x=mid+u;
            if(stop&&this.under(x,k)&&!this.lower(x,k,changes))return false;
            for(let h=-2;h<=(over?13:6);h++){
                const p=this.pos(x,h,k),b=this.read(p);
                const id=h===-2?BED:h===-1&&(u===-1||u===0)?SLAB:
                    over&&h===7?BED:over&&h===8?SLAB:AIR;
                if(h>=-1&&rock.has(b.typeId))tunnel=true;
                if(!this.plan(changes,p,b,id))return false;
            }
        }
        if(!stop){
            // An existing crown also identifies this bore on world reload.
            // The lining is integral to each section, so the first and last
            // rings are complete portals even if either neighbouring chunk
            // has not loaded yet. Preserve the 6.38 m catenary mast envelope.
            const cap=this.read(this.pos(mid,8,k)).typeId;
            tunnel=tunnel||cap===ARCH||rock.has(cap);
            if(tunnel){
                for(let u=-4;u<=3;u++){
                    const side=u===-4||u===3,top=Math.abs(u+.5)>2?7:8;
                    for(let h=side?-1:7;h<=top;h++){
                        const p=this.pos(mid+u,h,k);
                        const id=h===top?ARCH:!side?AIR:h===3&&k%8===0?LIGHT:
                            h===0||h===5||k%8===0?ARCH:WALL;
                        if(!this.plan(changes,p,this.read(p),id))return false;
                    }
                }
            }
        }
        if(!this.write(changes))return false;
        if(!stop&&!tunnel&&((k+END)%32===3||(k+END)%32===4))
            this.piers.set(rowId(k,lane),{k,u:mid-1,mid,h:-3});
        return true;
    }
    // A 2 x 2 pier across a deep ravine can be taller than a whole tick's
    // budget. Keep integer cursors, never live Block objects, between slices.
    foundations(near){
        const until=Math.min(this.writes+180,MAX_WRITES),limit=Math.min(this.reads+320,MAX_READS);
        for(const [key,t] of this.piers){
            if(!near.some(v=>Math.abs(v.k-t.k)<128)){
                // If a player leaves mid-pour, revisit the pier on return.
                this.piers.delete(key);this.rows.delete(key);continue;
            }
            try{
                while(t.u<=t.mid&&this.reads<limit&&this.writes<until){
                    if(t.h+this.y< -64){t.u++;t.h=-3;continue;}
                    const b=this.read(this.pos(t.u,t.h,t.k)),id=b.typeId;
                    if(id===AIR||id==='minecraft:water'||id==='minecraft:flowing_water'||growth.has(id)){
                        b.setType(BED);this.writes++;
                    }else if(id!==BED){t.u++;t.h=-3;continue;}
                    t.h--;
                }
            }catch{continue;}
            if(t.u>t.mid)this.piers.delete(key);
        }
    }
    // A station column can contain the exit passage, platform and overpass.
    // Leave the lift shafts free for Journey's continuously moving cabin.
    column(u,k){
        const z=offset(k),az=Math.abs(z+.5),hall=u>=18&&u<84&&az<79;
        const plaza=u>=107,over=(u<18&&az<4)||(hall&&u<48&&
            !(u>=41&&u<46&&az>=4&&az<8));
        const stair=(u>=10&&u<15)||(u>=-23&&u<-19);
        const up=stair&&z>=4&&z<19,down=stair&&z>=-16&&z<-5;
        // The forecourt has an open arcade under the drop-off road.
        // Do not pave over its two escalator shafts or the gap between rails.
        const arcade=u>=84&&u<107,flight=arcade&&u>=87&&u<92&&az>=26&&az<41;
        const middle=u>=-13&&u< -2;
        const foot=down?-4.5+(z+16)*.5:plaza||arcade&&(flight||az>=80)?-4.5:middle?-1:1;
        const high=over?(stair&&z===3?8:8.5):up?1+(18-z)*.5:null;
        const top=hall?Math.min(29,319-this.y):over?14:up?13:plaza?7:9;
        const out=[],under=this.under(u,k)||arcade&&!flight&&az<80;
        if(under&&!this.lower(u,k,out))return false;
        for(let h=under?-2:Math.floor(foot)-1;h<=top;h++){
            const p=this.pos(u,h,k);
            const id=h===Math.floor(foot)-1?BED:h===foot-.5?SLAB:
                high!==null&&h===Math.floor(high)-1?BED:high!==null&&h===high-.5?SLAB:AIR;
            if(!this.plan(out,p,this.read(p),id))return false;
        }
        return this.write(out);
    }
    // Cache success only after the last write. Unloaded or protected rows
    // are retried; there is no persistent claim on chunks or named areas.
    ensure(cache,key,build){
        const state=cache.get(key);
        if(state===true)return true;
        if(state>this.clock)return false;
        if(this.reads>=MAX_READS+(this.reserve?850:0)||this.writes>=MAX_WRITES+(this.reserve?300:0))return false;
        try{
            if(build()){cache.set(key,true);return true;}
            cache.set(key,this.clock+(this.writes+150>MAX_WRITES?1:20));
        }catch{cache.set(key,this.clock+4);}
        return false;
    }
    section(k,lane){
        if(k< -END||k>=END+4)return true;
        return this.ensure(this.rows,rowId(k,lane),()=>this.rail(k,lane));
    }
    site(u,k){
        if(Math.abs(k+.5)>SPACING+112||u< -26||u>=177||
            Math.abs(offset(k)+.5)>=(u<18?102:u<84?79:112))return true;
        if(u>=-2&&u<2)return this.section(k,0);
        if(u>=-17&&u< -13)return this.section(k,1);
        return this.ensure(this.columns,k*256+u,()=>this.column(u,k));
    }
    // Called before each guided teleport, including the very first ticket
    // machine. Four cells at most for the 0.6 m player bounding box.
    landing(v){
        const {u,k}=this.local(v);
        for(let x=Math.floor(u-.3);x<=Math.floor(u+.3);x++)
            for(let z=Math.floor(k-.3);z<=Math.floor(k+.3);z++)
                if(!this.site(x,z))return false;
        return true;
    }
    // Block changes by players invalidate the corresponding one-metre
    // section. A new chest on an already-built line must stop the train.
    changed(p){
        const v=this.local({x:p.x+.5,z:p.z+.5}),u=Math.floor(v.u),k=Math.floor(v.k);
        const lane=u< -7.5?1:0;
        if(Math.abs(u+15*lane+.5)<4)this.rows.delete(rowId(k,lane));
        if(u>=-26&&u<177)this.columns.delete(k*256+u);
    }
    ready(v){
        const {u,k}=this.local(v);
        return this.rows.get(rowId(Math.floor(k),u< -7.5?1:0))===true;
    }
    // At 350 km/h the rider can cross five rows in a single tick. Check
    // every one, in either direction, before either train may advance.
    clear(from,to){
        const a=this.local(from),b=this.local(to),lane=a.u< -7.5?1:0;
        for(let k=Math.floor(Math.min(a.k,b.k)-1);k<=Math.floor(Math.max(a.k,b.k)+1);k++)
            if(!this.section(k,lane))return false;
        return true;
    }
    status(){
        return this.clock<this.issueUntil?this.last:'轨道和隧道 · 在已加载区段施工';
    }
    // Visit 8x8 station tiles nearest first. Scan each tile once per pass
    // instead of repeatedly iterating all 40,000 station cells every tick.
    stationWork(player,center,u,k){
        let q=this.sites.get(player);
        const a=Math.floor(u/8),b=Math.floor(k/8);
        if(!q||q.center!==center||Math.abs(a-q.a)+Math.abs(b-q.b)>5||(q.index>=q.work.length&&q.retry<=this.clock)){
            const work=[];
            for(let x=-4;x<=22;x++)for(let z=-14;z<14;z++){
                const dist=(x-a)**2+(z-b)**2;
                if(dist<=15*15)work.push({x,z,dist});
            }
            work.sort((p,q)=>p.dist-q.dist);
            q={center,a,b,work,index:0,cell:0,retry:this.clock+80};
            this.sites.set(player,q);
        }
        for(let n=0;n<160&&q.index<q.work.length&&this.reads<MAX_READS&&this.writes<MAX_WRITES;n++){
            const {x,z}=q.work[q.index],i=q.cell++;
            this.site(x*8+i%8,center*SPACING+z*8+Math.floor(i/8));
            if(q.cell===64){q.cell=0;q.index++;}
        }
    }
    tick(players,riders=[]){
        this.clock++;this.reads=this.writes=0;this.reserve=true;
        // Both directions compete for one budget. Survey upcoming occupied
        // bores before spending it on an empty neighbouring viaduct. At
        // 350 km/h a pair of trains needs up to ten new sections per tick.
        if(riders.length){
            const heads=riders.map(r=>({...r,k:Math.floor(this.local(r.position).k)}));
            for(let d=-1;d<=32;d++)for(const h of heads)this.section(h.k+d*h.direction,h.lane);
        }
        this.reserve=false;
        // Bounded memory even after many end-to-end trips.
        const trim=(map,limit)=>{while(map.size>limit)map.delete(map.keys().next().value);};
        trim(this.rows,4096);
        trim(this.columns,65536);
        const near=[];
        for(const p of players){
            const v=this.local(p.location),c=Math.round(v.k/SPACING);
            if(Math.abs(c)>1)continue;
            if(Math.abs(v.k-c*SPACING)<118&&v.u>=-28&&v.u<180)this.landing(p.location);
            if(v.u< -128||v.u>190||Math.abs(v.k)>END+128)continue;
            near.push({...v,player:p});
        }
        if(!near.length){this.reserve=true;return;}
        near.push(...near.splice(0,this.clock%near.length));
        for(let d=0;d<=112&&this.reads<MAX_READS-240&&this.writes<MAX_WRITES-100;d++){
            for(const v of near){
                if(v.u< -116||v.u>102)continue;
                const lane=v.u< -7.5?1:0,z=Math.floor(v.k);
                for(const i of [lane,1-lane]){
                    this.section(z+d,i);
                    if(d>0)this.section(z-d,i);
                }
            }
        }
        this.foundations(near);
        for(const v of near){
            const c=Math.round(v.k/SPACING),z=v.k-c*SPACING;
            if(Math.abs(z)<214)this.stationWork(v.player,c,v.u,z);
        }
        // Reserve the remaining tick budget for the boarding guide and riders.
        this.reserve=true;
    }
}
