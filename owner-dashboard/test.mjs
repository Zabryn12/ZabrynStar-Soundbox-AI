import assert from 'node:assert/strict';
import worker from './worker.mjs';
import {generateKeyPairSync,verify} from 'node:crypto';
const {privateKey,publicKey}=generateKeyPairSync('rsa',{modulusLength:2048});
const secret='a'.repeat(40), device='b'.repeat(64);let row=null;
const env={ADMIN_TOKEN:secret,ISSUER_PRIVATE_KEY:privateKey.export({format:'pem',type:'pkcs8'}),DB:{prepare(sql){return {args:[],bind(...args){this.args=args;return this},async first(){return row},async all(){return {results:row?[row]:[]}},async run(){if(sql.startsWith('INSERT')){const [device,name,plan,expires,now,delta]=this.args;row={device,name,plan,expires:row?Math.max(row.expires,now)+delta:expires,enabled:1}}else if(sql.startsWith('UPDATE'))row.enabled=0;return {success:true}}}}}};
async function req(path,data,auth=true){return worker.fetch(new Request('https://example.test'+path,{method:data?'POST':'GET',headers:{'Content-Type':'application/json',...(auth?{Authorization:'Bearer '+secret}:{})},body:data?JSON.stringify(data):undefined}),env)}
assert.equal((await req('/api/admin/customers',null,false)).status,401);
assert.equal((await req('/api/admin/save',{device,name:'Toko',plan:'BUSINESS',days:30})).status,400);
assert.equal((await req('/api/lease',{device},false)).status,404);
assert.equal((await req('/api/admin/save',{device,name:'Toko',plan:'BASIC',days:30})).status,200);
let r=await req('/api/lease',{device},false);assert.equal(r.status,200);let [p,s]=(await r.json()).token.split('.');assert.ok(verify('sha256',Buffer.from(p,'base64url'),publicKey,Buffer.from(s,'base64url')));assert.match(Buffer.from(p,'base64url').toString(),/^ZSB2O\|[a-f0-9]{64}\|BASIC\|\d+$/);
const prior=row.expires;await req('/api/admin/save',{device,name:'Toko',plan:'PREMIUM',days:30});assert.equal(row.expires,prior+30*86400000);r=await req('/api/lease',{device},false);[p,s]=(await r.json()).token.split('.');assert.match(Buffer.from(p,'base64url').toString(),/\|PREMIUM\|/);assert.ok(Number(Buffer.from(p,'base64url').toString().split('|')[3])<=Date.now()+86400000);
await req('/api/admin/disable',{device});assert.equal((await req('/api/lease',{device},false)).status,404);
console.log('PASS: auth, invalid plan, missing device, Basic, signature, renewal, Premium, lease cap, disable (mock D1)');
