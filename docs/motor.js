import {des} from './des.js';
export const xor=(a,b)=>a.map((v,i)=>v^b[i]);
export const hex=a=>Array.from(a,v=>v.toString(16).padStart(2,'0').toUpperCase()).join(' ');
const mul=(a,b)=>{let r=0;while(b){if(b&1)r^=a;a=((a<<1)^((a&128)?0x11b:0))&255;b>>=1;}return r;};
const S=new Uint8Array(256), I=new Uint8Array(256);
for(let x=0;x<256;x++){let y=x?1:0;if(x)for(let k=0;k<254;k++)y=mul(y,x);const rot=n=>((y<<n)|(y>>(8-n)))&255;S[x]=y^rot(1)^rot(2)^rot(3)^rot(4)^99;I[S[x]]=x;}
const M=[2,3,1,1], N=[14,11,13,9];
const tables=Array.from({length:16},(_,i)=>Uint8Array.from({length:256},(_,j)=>mul(i,j)));
export function aes(key){
 const rk=new Uint8Array(176);rk.set(key);let rc=1;
 for(let i=16;i<176;i+=4){let q=rk.slice(i-4,i);if(i%16===0){q=Uint8Array.of(S[q[1]]^rc,S[q[2]],S[q[3]],S[q[0]]);rc=mul(rc,2);}for(let j=0;j<4;j++)rk[i+j]=rk[i+j-16]^q[j];}
 function run(b,rev){let a=b.slice();const add=r=>{for(let j=0;j<16;j++)a[j]^=rk[16*r+j];};const sub=s=>{for(let j=0;j<16;j++)a[j]=s[a[j]];};const shift=d=>{let q=a.slice();for(let c=0;c<4;c++)for(let r=0;r<4;r++)a[4*c+r]=q[4*((c+d*r+4)%4)+r];};const mix=m=>{for(let c=0;c<16;c+=4){let q=a.slice(c,c+4);for(let r=0;r<4;r++){let v=0;for(let j=0;j<4;j++)v^=tables[m[(j-r+4)%4]][q[j]];a[c+r]=v;}}};
 if(!rev){add(0);for(let r=1;r<=10;r++){sub(S);shift(1);if(r!==10)mix(M);add(r);}}else{add(10);for(let r=9;r>=0;r--){shift(-1);sub(I);add(r);if(r)mix(N);}}return a;}
 return {t:16,enc:b=>run(b,false),dec:b=>run(b,true)};
}
export function hill(key){
 let seed=0n;for(let j=0;j<8;j++)seed=(seed<<8n)|BigInt(key[j]);const mask=(1n<<48n)-1n;seed=(seed^0x5deece66dn)&mask;
 const rand=bits=>{seed=(seed*0x5deece66dn+11n)&mask;return Number(seed>>BigInt(48-bits));};
 const matrix=()=>Array.from({length:8},()=>Array(8).fill(0));const l=matrix(),u=matrix();for(let i=0;i<8;i++)for(let j=0;j<8;j++){if(i===j)l[i][j]=u[i][j]=rand(7)*2+1;else if(i>j)l[i][j]=rand(8);else u[i][j]=rand(8);}
 const K=l.map(row=>row.map((_,j)=>row.reduce((s,v,k)=>s+v*u[k][j],0)&255));
 const a=K.map((row,i)=>[...row,...row.map((_,j)=>+(i===j))]);for(let j=0;j<8;j++){let p=j;while(p<8&&!(a[p][j]&1))p++;if(p===8)throw Error('Matriz no invertible');[a[j],a[p]]=[a[p],a[j]];let inv=1;while((a[j][j]*inv&255)!==1)inv+=2;a[j]=a[j].map(v=>v*inv&255);for(let i=0;i<8;i++)if(i!==j){const f=a[i][j];a[i]=a[i].map((v,k)=>(v-f*a[j][k])&255);}}
 const KI=a.map(row=>row.slice(8));const product=(m,b)=>Uint8Array.from(m,row=>row.reduce((s,v,j)=>s+v*b[j],0)&255);return {t:8,K,KI,enc:b=>product(K,b),dec:b=>product(KI,b)};
}
export const create=(alg,key)=>alg==='AES'?aes(key.slice(0,16)):alg==='DES'?des(key.slice(0,8)):hill(key);
export async function hash(b){return new Uint8Array(await crypto.subtle.digest('SHA-256',typeof b==='string'?new TextEncoder().encode(b):b));}
export async function transform(data,c,mode,iv,decrypt=false,onProgress=()=>{}){
 const t=c.t,out=new Uint8Array(Math.ceil(data.length/t)*t);let prev=iv;for(let i=0;i<out.length;i+=t){const b=new Uint8Array(t);b.set(data.subarray(i,i+t));let r;
 if(mode==='ECB')r=decrypt?c.dec(b):c.enc(b);else if(mode==='CBC')r=decrypt?xor(c.dec(b),prev):c.enc(xor(b,prev));else r=xor(b,c.enc(prev));out.set(r,i);prev=decrypt?b:r;if(i%65536===0){onProgress(i/out.length);await new Promise(r=>setTimeout(r,0));}}
 onProgress(1);return out;
}
// Formato binario CIM1 compatible con DataOutputStream de Java (nombres ASCII).
export function content(a){const enc=new TextEncoder(),alg=enc.encode(a.alg),mode=enc.encode(a.mode);const out=new Uint8Array(4+2+alg.length+2+mode.length+16+a.iv.length+a.data.length);const dv=new DataView(out.buffer);let p=0;const int=v=>{dv.setUint32(p,v);p+=4;};const bytes=b=>{out.set(b,p);p+=b.length;};const utf=b=>{dv.setUint16(p,b.length);p+=2;bytes(b);};int(0x43494d31);utf(alg);utf(mode);int(a.w);int(a.h);int(a.iv.length);bytes(a.iv);int(a.data.length);bytes(a.data);return out;}
export async function tag(a,key){const k=new Uint8Array(33);k[0]=1;k.set(key,1);const h=await hash(k);const ck=await crypto.subtle.importKey('raw',h,{name:'HMAC',hash:'SHA-256'},false,['sign']);return new Uint8Array(await crypto.subtle.sign('HMAC',ck,content(a)));}
export function read(buf){const d=new DataView(buf),u=new Uint8Array(buf);let p=0;const int=()=>{const x=d.getUint32(p);p+=4;return x;};const bytes=n=>{if(n>u.length-p)throw Error('Archivo incompleto');const b=u.slice(p,p+n);p+=n;return b;};const utf=()=>{const n=d.getUint16(p);p+=2;return new TextDecoder().decode(bytes(n));};if(int()!==0x43494d31)throw Error('Formato CIM1 inválido');const alg=utf(),mode=utf(),w=int(),h=int();if(!['AES','DES','Hill'].includes(alg)||!['ECB','CBC','CFB'].includes(mode)||!w||!h||w*h>20000000)throw Error('Cabecera inválida');const t=alg==='AES'?16:8;if(int()!==t)throw Error('IV inválido');const iv=bytes(t),n=int();if(n!==Math.ceil(w*h*3/t)*t)throw Error('Longitud inválida');const data=bytes(n),mac=bytes(32);if(p!==u.length)throw Error('Datos adicionales');return {alg,mode,w,h,iv,data,mac};}
export const equal=(a,b)=>a.length===b.length&&a.reduce((s,v,i)=>s|(v^b[i]),0)===0;
