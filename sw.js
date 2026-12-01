const V='ar-v6-3-animation-audio-20261130',FILES=[
  './','./index.html','./manifest.webmanifest',
  './icon-192.png','./icon-512.png','./icon-maskable-512.png',
  './GLTFLoader.js','./SkeletonUtils.js','./char-anim.js','./assets-v7.js',
  './models/Male/Swat.glb','./models/Male/Punk.glb',
  './models/Male/Casual_Hoodie.glb','./models/Male/Worker.glb',
  './models/Female/Soldier.glb','./models/Female/Punk.glb',
  './models/decor/city-kit.glb',
  './models/weapons/compact_polymer_pistol_low.glb','./models/weapons/wood_furniture_assault_rifle_low.glb',
  './models/vehicles/cargo-freighter-b4377e.glb',
  './audio/military/ogg/guns/pistol_9mm_shot_01.ogg','./audio/military/ogg/guns/assault_rifle_shot_01.ogg',
  './audio/military/ogg/guns/assault_rifle_reload_01.ogg','./audio/military/ogg/guns/shotgun_pump_shot_01.ogg',
  './audio/military/ogg/explosions/grenade_throw_bounce_01.ogg','./audio/military/ogg/explosions/grenade_explosion_01.ogg'
];
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting()).catch(err=>console.warn(err)))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==V).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{if(e.request.method!=='GET')return;
 e.respondWith(caches.match(e.request,{ignoreSearch:true}).then(r=>r||fetch(e.request).then(res=>{if(res&&res.ok&&new URL(e.request.url).origin===location.origin){const c=res.clone();caches.open(V).then(k=>k.put(e.request,c)).catch(()=>{})}return res}).catch(err=>{if(e.request.mode==='navigate')return caches.match('./index.html');throw err}))) });
