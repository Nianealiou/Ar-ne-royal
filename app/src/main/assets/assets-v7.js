/* Arène Royale V6.2 — intégration des packs 3D et audio, chargement différé pour Android. */
(function () {
  'use strict';
  if (!window.THREE || !THREE.GLTFLoader) return;
  var loader = new THREE.GLTFLoader();
  var gunFiles = {
    0:'compact_polymer_pistol_low.glb', 1:'six_shot_revolver_low.glb', 2:'compact_submachine_gun_low.glb',
    3:'pump_action_shotgun_low.glb', 4:'sawed_off_double_barrel_low.glb', 5:'blunderbuss_low.glb',
    6:'wood_furniture_assault_rifle_low.glb', 7:'modern_tactical_carbine_low.glb', 8:'bullpup_rifle_low.glb',
    9:'bolt_action_sniper_rifle_low.glb', 10:'railgun_sniper_low.glb', 11:'lever_action_rifle_low.glb',
    12:'rocket_launcher_low.glb', 13:'revolving_grenade_launcher_low.glb',
    16:'drum_magazine_submachine_gun_low.glb', 17:'belt_fed_light_machine_gun_low.glb', 18:'handheld_minigun_low.glb',
    19:'handheld_flamethrower_low.glb', 20:'flare_gun_low.glb', 21:'flintlock_pistol_low.glb',
    22:'retro_ray_gun_low.glb', 23:'plasma_rifle_low.glb', 24:'scrap_pipe_pistol_low.glb',
    25:'sci_fi_blaster_pistol_low.glb', 26:'flintlock_musket_low.glb'
  };
  var gunCache = Object.create(null), gunPending = Object.create(null), gunGroups = Object.create(null);
  var oldMkW = null;
  function installWeaponHooks() {
    oldMkW = window.mkW;
  function makeMuzzle(group, id) {
    if (group.userData.mz) return;
    var tip = (typeof WD !== 'undefined' && WD[id] && WD[id].tip) || 0.45;
    var f = new THREE.Mesh(new THREE.SphereGeometry(0.045, 7, 5), new THREE.MeshBasicMaterial({ color:0xffd27a, transparent:true, opacity:0.9, blending:THREE.AdditiveBlending }));
    f.position.set(0, 0, -Math.max(0.25, tip * 0.5)); f.visible = false; group.add(f); group.userData.mz = f;
  }
  function cloneWeapon(template, weaponId) {
    var root = template.clone(true);
    root.rotation.y = -Math.PI / 2; // le pack indique un canon orienté vers -X : conversion vers l'avant -Z du jeu
    // L'identifiant est toujours local à cette fonction : aucun accès à une variable globale "id".
    var safeId = Number.isFinite(Number(weaponId)) ? Number(weaponId) : 0;
    var cat = (typeof WD !== 'undefined' && WD[safeId]) ? WD[safeId].cat : 'Fusil';
    var scales = { Pistolet:0.56, Pompe:0.56, Mitraillette:0.56, Mitrailleuse:0.52, Fusil:0.56, Sniper:0.58, Roquette:0.54 };
    root.scale.setScalar(scales[cat] || 0.56);
    root.traverse(function (o) { if (o.isMesh) { o.castShadow = false; o.receiveShadow = false; } });
    var box = new THREE.Box3().setFromObject(root), center = new THREE.Vector3();
    box.getCenter(center); root.position.sub(center);
    // Décalage du centre géométrique vers la poignée, pour que la main saisisse le grip et non le milieu du canon.
    var grip = { Pistolet:[0,0.07,-0.13], Pompe:[0,0.07,-0.18], Mitraillette:[0,0.07,-0.16], Mitrailleuse:[0,0.09,-0.18], Fusil:[0,0.07,-0.19], Sniper:[0,0.08,-0.22], Roquette:[0,0.06,-0.14] }[cat] || [0,0.07,-0.18];
    root.position.add(new THREE.Vector3(grip[0],grip[1],grip[2]));
    root.userData.arGripOffset = root.position.clone();
    return root;
  }
  function applyGun(group, id) {
    if (!group || !gunCache[id] || group.userData.arGunApplied === id) return;
    var muzzle = group.userData.mz;
    while (group.children.length) {
      var child = group.children[0];
      if (child === muzzle) { group.remove(child); continue; }
      group.remove(child);
    }
    var visual = cloneWeapon(gunCache[id], id);
    group.add(visual);
    if (muzzle) group.add(muzzle);
    group.userData.arGunApplied = id;
    group.userData.arGunModel = true;
  }
  function ensureGun(id, group) {
    if (!gunFiles[id]) return;
    if (group) {
      makeMuzzle(group, id);
      if (!gunGroups[id]) gunGroups[id] = [];
      gunGroups[id].push(group);
    }
    if (gunCache[id]) { if (group) applyGun(group, id); return; }
    if (gunPending[id]) return;
    gunPending[id] = true;
    loader.load('models/weapons/' + gunFiles[id], function (gltf) {
      gunCache[id] = gltf.scene;
      gunPending[id] = false;
      (gunGroups[id] || []).forEach(function (g) { applyGun(g, id); });
      gunGroups[id] = (gunGroups[id] || []).filter(function (g) { return g && g.parent; });
    }, undefined, function (err) {
      gunPending[id] = false;
      console.warn('[AR V6] Arme GLB indisponible :', gunFiles[id], err);
    });
  }
    window.mkW = function (id) {
      var group = oldMkW ? oldMkW(id) : new THREE.Group();
      if (!(group && group.isGroup)) { var wrap = new THREE.Group(); if (group) wrap.add(group); group = wrap; }
      group.userData.arGunId = id;
      ensureGun(id, group);
      return group;
    };
    window.AR_GUN_FILES = gunFiles;
    // Le modèle tenu est le même que celui du viseur ; décaler uniquement la vue FPS.
    var oldSetW = window.setW;
    if (typeof oldSetW === 'function') window.setW = function () {
      oldSetW.apply(this, arguments);
      if (typeof wm !== 'undefined' && wm) wm.position.set(0.27, -0.23, -0.62);
    };
    try { var starter = window.mkW((typeof CFG !== 'undefined' && CFG.w0) || 6); if (starter && starter.parent) starter.parent.remove(starter); } catch (e) {}
  }

  // Sons OGG du pack militaire : lecture légère, les sons synthétiques restent le secours.
  var audioCache = Object.create(null);
  function playPackSound(file, volume) {
    try {
      var path = 'audio/military/ogg/' + file;
      if (!audioCache[path]) { var a = new Audio(path); a.preload = 'auto'; audioCache[path] = a; }
      var copy = audioCache[path].cloneNode(); copy.volume = volume == null ? 0.78 : volume;
      var p = copy.play(); if (p && p.catch) p.catch(function () {});
      return true;
    } catch (e) { return false; }
  }
  function currentWeapon() {
    try { var id = inv && inv[ci] ? inv[ci].w : CFG.w0; return WD[id] || WD[0]; } catch (e) { return WD[0]; }
  }
  var oldSfx = window.sfx;
  var soundMap = {
    shotgun:'guns/shotgun_pump_shot_01.ogg', sniper:'guns/sniper_bolt_shot_01.ogg', rocket:'vehicles/tank_cannon_01.ogg',
    grenade:'explosions/grenade_throw_bounce_01.ogg', explosion:'explosions/grenade_explosion_01.ogg',
    step:'footsteps/boots_dirt_run_01.ogg', foot:'footsteps/boots_concrete_walk_01.ogg', land:'footsteps/boots_gravel_run_01.ogg',
    hitwall:'bullets/bullet_hit_concrete_01.ogg', melee:'melee/knife_slash_01.ogg', reload:'guns/assault_rifle_reload_01.ogg',
    hit:'ui/hitmarker_01.ogg', ricochet:'bullets/ricochet_01.ogg', gear:'gear/gear_rattle_walk_01.ogg'
  };
  // Sons de mouvement/rechargement du pack : remplace les bips synthétiques trop artificiels.
  var oldSnd = window.snd;
  var movementSoundMap = {
    fs0:'footsteps/boots_concrete_walk_01.ogg', fs1:'footsteps/boots_metal_walk_01.ogg',
    fs2:'footsteps/boots_dirt_run_01.ogg', fs3:'footsteps/boots_gravel_run_01.ogg',
    rustle:'gear/gear_rattle_walk_01.ogg', prone:'gear/gear_rattle_walk_01.ogg',
    land2:'footsteps/boots_gravel_run_01.ogg', bolt:'guns/assault_rifle_reload_01.ogg',
    pump:'guns/shotgun_pump_rack_01.ogg', rlP:'guns/pistol_9mm_reload_01.ogg',
    rlF:'guns/assault_rifle_reload_01.ogg', rlS:'guns/sniper_bolt_shot_01.ogg',
    rlH:'vehicles/tank_cannon_01.ogg', whoosh:'melee/knife_slash_01.ogg'
  };
  if (typeof oldSnd === 'function') window.snd = function (name, volume) {
    var file = movementSoundMap[name];
    if (file && (typeof soundEnabled === 'undefined' || soundEnabled) && playPackSound(file, Math.min(0.72, volume == null ? 0.62 : volume * 0.62))) return;
    return oldSnd.apply(this, arguments);
  };
  window.sfx = function (name) {
    var w = currentWeapon(), file = soundMap[name];
    if (name === 'shot') {
      if (w.cat === 'Pistolet') file = 'guns/pistol_9mm_shot_01.ogg';
      else if (w.cat === 'Pompe') file = 'guns/shotgun_pump_shot_01.ogg';
      else if (w.cat === 'Sniper') file = 'guns/sniper_bolt_shot_01.ogg';
      else if (w.cat === 'Roquette') file = 'vehicles/tank_cannon_01.ogg';
      else file = 'guns/assault_rifle_burst_01.ogg';
    }
    if (name === 'reload') {
      if (w.cat === 'Pistolet') file = 'guns/pistol_9mm_reload_01.ogg';
      else if (w.cat === 'Pompe') file = 'guns/shotgun_pump_rack_01.ogg';
      else file = 'guns/assault_rifle_reload_01.ogg';
    }
    if (file && (typeof soundEnabled === 'undefined' || soundEnabled) && playPackSound(file)) return;
    if (typeof oldSfx === 'function') return oldSfx.apply(this, arguments);
  };
  // Le lance-flammes utilise un cône de particules et des dégâts courts à courte portée.
  var oldShoot = window.shoot;
  if (typeof oldShoot === 'function') window.shoot = function () {
    var it = inv && inv[ci], w = it && WD[it.w];
    if (!w || w.fx !== 'flame') return oldShoot.apply(this, arguments);
    if (phase !== 'play' || rl > 0) return;
    if (it.mag <= 0) { if (it.res > 0) reload(); return; }
    cd = w.rate; it.mag--; if (typeof sfx === 'function') sfx('shot');
    var d = dir(), origin = new THREE.Vector3(P.x, P.y + eh, P.z);
    for (var k=0;k<7;k++) {
      var dist = 1.2 + Math.random()*5.5;
      var p = origin.clone().addScaledVector(d, dist);
      p.x += (Math.random()-.5)*dist*.22; p.y += (Math.random()-.5)*dist*.18; p.z += (Math.random()-.5)*dist*.22;
      ef(SG, k%2 ? 0xffa52a : 0xff4b12, p, 0.055+Math.random()*0.055, 0.18+Math.random()*0.12,
        new THREE.Vector3((Math.random()-.5)*1.2, 1+Math.random()*1.5, (Math.random()-.5)*1.2), 2.5, 0, 1);
    }
    if (bots) bots.forEach(function (b) {
      if (!b || b.hp <= 0) return;
      var dx=b.x-P.x, dz=b.z-P.z, dist=Math.hypot(dx,dz);
      if (dist < 9 && dist > .1 && (dx*d.x+dz*d.z)/dist > .82) hurtB(b,w.dmg);
    });
  };

  // Grenade 3D à corps cannelé (le pack sonore ne fournit pas de modèle de grenade à main).
  window.makeGrenadeMesh = function () {
    var g = new THREE.Group();
    var green = new THREE.MeshStandardMaterial({ color:0x46533a, roughness:0.88, metalness:0.12 });
    var dark = new THREE.MeshStandardMaterial({ color:0x252b25, roughness:0.72, metalness:0.45 });
    var body = new THREE.Mesh(new THREE.CylinderGeometry(0.09, 0.105, 0.22, 10, 1), green); body.castShadow = true; g.add(body);
    var cap = new THREE.Mesh(new THREE.CylinderGeometry(0.052, 0.07, 0.055, 8), dark); cap.position.y = 0.135; g.add(cap);
    var neck = new THREE.Mesh(new THREE.CylinderGeometry(0.025, 0.035, 0.07, 8), dark); neck.position.y = 0.19; g.add(neck);
    for (var i=0;i<6;i++) { var a=i*Math.PI/3; var rib=new THREE.Mesh(new THREE.BoxGeometry(0.018,0.17,0.018),dark); rib.position.set(Math.cos(a)*0.094,0,Math.sin(a)*0.094); rib.rotation.y=-a; g.add(rib); }
    var pin = new THREE.Mesh(new THREE.TorusGeometry(0.035,0.008,5,10),dark); pin.position.set(0.055,0.205,0); pin.rotation.y=Math.PI/2; g.add(pin);
    g.scale.setScalar(0.82); return g;
  };
  // Cargo freighter : cabine procédurale conservée à l'intérieur, vrai fuselage visible à l'extérieur.
  var cargoTemplate = null, cargoLoading = false, cargoWaiters = [];
  function loadCargo(done) {
    if (cargoTemplate) { done(cargoTemplate); return; }
    cargoWaiters.push(done); if (cargoLoading) return; cargoLoading = true;
    loader.load('models/vehicles/cargo-freighter-b4377e.glb', function (gltf) {
      cargoTemplate = gltf.scene; cargoLoading = false;
      var q = cargoWaiters.slice(); cargoWaiters.length = 0; q.forEach(function (fn) { fn(cargoTemplate); });
    }, undefined, function (err) {
      cargoLoading = false; console.warn('[AR V6] Avion cargo indisponible', err); cargoWaiters.length = 0;
    });
  }
  function planeInside() {
    return phase === 'plane' || (window.PB || []).some(function (b) { return b && b.pl === 'in'; });
  }
  function syncPlaneVisual() {
    var p = window._plane; if (!p || !p.userData) return;
    if (p.userData.arCabin) p.userData.arCabin.visible = planeInside();
    if (p.userData.arCargo) p.userData.arCargo.visible = !planeInside();
  }
  var oldPlaneBuild = window.planeBuild;
  if (typeof oldPlaneBuild === 'function') window.planeBuild = function () {
    oldPlaneBuild.apply(this, arguments);
    var p = window._plane; if (!p) return;
    var cabin = new THREE.Group();
    while (p.children.length) cabin.add(p.children[0]);
    p.add(cabin); p.userData.arCabin = cabin; cabin.visible = true;
    loadCargo(function (template) {
      if (window._plane !== p || p.userData.arCargo) return;
      var ext = template.clone(true); ext.rotation.y = -Math.PI/2; ext.scale.setScalar(0.56);
      ext.traverse(function (o) { if (o.isMesh) { o.castShadow = true; o.receiveShadow = true; } });
      var box = new THREE.Box3().setFromObject(ext), center = new THREE.Vector3(); box.getCenter(center);
      ext.position.x -= center.x; ext.position.z -= center.z; ext.position.y -= box.min.y;
      p.add(ext); p.userData.arCargo = ext; window._planeExterior = ext; syncPlaneVisual();
    });
    syncPlaneVisual();
  };
  ['planeTick','planeLife'].forEach(function (name) {
    var original = window[name]; if (typeof original !== 'function') return;
    window[name] = function () { var r=original.apply(this,arguments); syncPlaneVisual(); return r; };
  });

  // Modèles jouables déjà présents dans le pack de personnages de la V5.
  var characterOptions = [
    ['Swat','models/Male/Swat.glb'], ['Punk','models/Male/Punk.glb'],
    ['Hoodie','models/Male/Casual_Hoodie.glb'], ['Ouvrier','models/Male/Worker.glb'],
    ['Punk féminin','models/Female/Punk.glb'], ['Soldate','models/Female/Soldier.glb']
  ];
  function renderCharacterChoices() {
    var row = document.getElementById('charModels'); if (!row) return;
    row.innerHTML = '';
    characterOptions.forEach(function (entry) {
      var b = document.createElement('button'); b.className = 'cd'; b.textContent = entry[0];
      if ((CFG.charModel || 'models/Male/Swat.glb') === entry[1]) b.classList.add('on');
      b.addEventListener('click', function () {
        CFG.charModel = entry[1];
        Array.prototype.forEach.call(row.children, function (x) { x.classList.toggle('on', x === b); });
        if (window.CharAnim && window.CharAnim.setModel) window.CharAnim.setModel(entry[1]);
        else window.AR_SELECTED_CHARACTER = entry[1];
        if (window.AR_SAVE) window.AR_SAVE();
        if (typeof buildLobby === 'function' && !run && (!window.CharAnim || !window.CharAnim.ready)) buildLobby();
      });
      row.appendChild(b);
    });
  }
  function initUI() {
    // char-anim.js installe d'abord son générateur de secours au même événement DOMContentLoaded.
    // Décaler notre hook d'un tour garantit qu'on l'enveloppe au lieu de l'écraser ensuite.
    setTimeout(installWeaponHooks, 0);
    renderCharacterChoices();
    if (window.CharAnim && window.CharAnim.setModel && CFG.charModel) window.CharAnim.setModel(CFG.charModel);
    var swatches = document.getElementById('cs'), wanted = '#' + Number(CFG.col || 0).toString(16).padStart(6, '0');
    if (swatches) Array.prototype.forEach.call(swatches.children, function (b) { b.classList.toggle('on', (b.style.background || '').toLowerCase() === wanted); });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', initUI);
  else initUI();
  // Le modèle cargo est léger ; les armes sont chargées à la demande après l'installation des hooks.
  loadCargo(function () {});
})();
