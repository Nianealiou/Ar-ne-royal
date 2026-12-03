/**
 * Fix priorité :
 * - Lobby : toujours le GLB (pas de cube au personnaliser)
 * - Couleur : teinte le GLB au lieu de rebuild mkC
 * - Partie : joueur = GLB, supprimer le "sosie" au centre
 * - Animations sur le vrai perso, pas sur la statue
 */
(function () {
  const MODELS = {
    player: 'models/Male/Swat.glb',
    lobby: 'models/Male/Casual_Hoodie.glb',
    botEnemy: [
      'models/Male/Punk.glb',
      'models/Female/Punk.glb',
      'models/Male/Worker.glb',
      'models/Female/Soldier.glb'
    ],
    botAlly: 'models/Female/Soldier.glb'
  };

  const GRIP = {
    Pistolet: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.02, 0.03, 0.05], rot: [-Math.PI/2, 0, Math.PI/2], scale: 1.0 },
    Pompe: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.03, 0.04, 0.08], rot: [-Math.PI/2, 0.1, Math.PI/2], scale: 0.95 },
    Mitraillette: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.025, 0.035, 0.07], rot: [-Math.PI/2, 0.05, Math.PI/2], scale: 0.95 },
    Mitrailleuse: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.04, 0.05, 0.1], rot: [-Math.PI/2, 0.1, Math.PI/2], scale: 0.88 },
    Fusil: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.03, 0.03, 0.09], rot: [-Math.PI/2, 0.08, Math.PI/2], scale: 0.95 },
    Sniper: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.03, 0.04, 0.12], rot: [-Math.PI/2, 0.05, Math.PI/2], scale: 0.9 },
    Roquette: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.05, 0.06, 0.1], rot: [-Math.PI/2, 0.15, Math.PI/2], scale: 0.92 },
    Couteau: { bone: ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand'], pos: [0.01, 0.03, 0.04], rot: [-Math.PI/2, 0, Math.PI/2], scale: 1.1 }
  };

  function safeClone(src) {
    if (THREE.SkeletonUtils && THREE.SkeletonUtils.clone) return THREE.SkeletonUtils.clone(src);
    return src.clone(true);
  }

  function removeObj(o) {
    if (!o) return;
    if (o.parent) o.parent.remove(o);
    else if (typeof scene !== 'undefined' && scene) scene.remove(o);
  }

  function findBone(root, names) {
    let found = null;
    // Priorité aux noms exacts / listés (main droite)
    root.traverse(function (o) {
      if (found || !o.isBone) return;
      for (let i = 0; i < names.length; i++) {
        if (o.name === names[i] || o.name.indexOf(names[i]) >= 0) { found = o; return; }
      }
    });
    if (!found) {
      // Fallback: chercher explicitement main / poignet DROIT
      root.traverse(function (o) {
        if (found || !o.isBone) return;
        const n = o.name.toLowerCase();
        if ((n.indexOf('righthand') >= 0 || n.indexOf('righthand') >= 0 || n.indexOf('hand_r') >= 0 || n.indexOf('wrist_r') >= 0 || 
             ((n.indexOf('wrist') >= 0 || n.indexOf('hand') >= 0) && (n.indexOf('.r') >= 0 || n.endsWith('r') || n.indexOf('_r') >= 0 || n.indexOf('right') >= 0))) &&
            n.indexOf('left') < 0 && n.indexOf('.l') < 0 && n.indexOf('_l') < 0) {
          found = o;
        }
      });
    }
    return found;
  }

  function tintCharacter(root, colorHex) {
    if (!root || colorHex == null) return;
    const target = new THREE.Color(colorHex);
    root.traverse(function (o) {
      if (!o.isMesh || !o.material) return;
      const mats = Array.isArray(o.material) ? o.material : [o.material];
      mats.forEach(function (m) {
        if (!m || !m.color) return;
        const name = (m.name || o.name || '').toLowerCase();
        // ne pas recolorer peau / yeux / metal sombre
        if (name.indexOf('skin') >= 0 || name.indexOf('eye') >= 0 || name.indexOf('hair') >= 0) return;
        // teinte légère sur vêtements
        const c = m.color;
        const lum = c.r * 0.2 + c.g * 0.2 + c.b * 0.2;
        if (lum > 0.05) {
          if (!m.userData) m.userData = {};
          if (!m.userData.arBaseColor) m.userData.arBaseColor = m.color.clone();
          m.color.copy(m.userData.arBaseColor).lerp(target, 0.48);
        }
      });
    });
  }

  function isCubeChar(obj) {
    if (!obj) return false;
    if (obj.userData && obj.userData.charGLB) return false;
    if (obj.userData && obj.userData.k1) return true; // pose system
    return false;
  }

  const CharAnim = {
    ready: false,
    loading: false,
    cache: {},

    loadAll(done) {
      if (this.ready) {
        if (done) done();
        return;
      }
      if (this.loading) return;
      if (location.protocol === 'file:') {
        console.warn('[AR] Ouvre le jeu via un serveur HTTP local, pas en double-clic.');
        return;
      }
      if (!THREE.GLTFLoader) {
        console.warn('[AR] GLTFLoader manquant.');
        return;
      }
      this.loading = true;
      const urls = Array.from(new Set([MODELS.player, MODELS.lobby, MODELS.botAlly].concat(MODELS.botEnemy)));
      const loader = new THREE.GLTFLoader();
      const self = this;
      let left = urls.length;
      let ok = 0;

      urls.forEach(function (url) {
        loader.load(
          url,
          function (gltf) {
            const root = gltf.scene;
            root.userData.charGLB = true;
            root.userData.isTemplate = true;
            const clips = {};
            (gltf.animations || []).forEach(function (c) {
              clips[c.name] = c;
            });
            root.position.set(0, 0, 0);
            root.rotation.set(0, 0, 0);
            root.scale.set(1, 1, 1);
            root.updateMatrixWorld(true);
            let box = new THREE.Box3().setFromObject(root);
            const size = new THREE.Vector3();
            box.getSize(size);
            if (size.y > 0.01) {
              root.scale.setScalar(1.7 / size.y);
              root.updateMatrixWorld(true);
              box = new THREE.Box3().setFromObject(root);
            }
            root.position.y = -box.min.y;
            root.updateMatrixWorld(true);
            self.cache[url] = { template: root, clips: clips };
            ok++;
            if (--left <= 0) {
              self.ready = true;
              self.loading = false;
              if (done) done();
            }
          },
          undefined,
          function () {
            if (--left <= 0) {
              self.loading = false;
              if (ok) {
                self.ready = true;
                if (done) done();
              } else console.warn('[AR] Aucun modèle de personnage n’a pu être chargé.');
            }
          }
        );
      });
    },

    create(url, uniqueMaterials) {
      const pack = this.cache[url];
      if (!pack) return null;
      const root = safeClone(pack.template);
      if (uniqueMaterials !== false) root.traverse(function (o) {
        if (!o.isMesh || !o.material) return;
        o.material = Array.isArray(o.material) ? o.material.map(function (m) { return m.clone(); }) : o.material.clone();
      });
      root.userData.charGLB = true;
      root.userData.isTemplate = false;
      root.traverse(function (o) { if (o.isMesh) { o.castShadow = false; o.receiveShadow = false; } });
      root.userData.k1 = null;
      root.visible = true;
      root.position.set(0, 0, 0);
      const mixer = new THREE.AnimationMixer(root);
      const actions = {};
      Object.keys(pack.clips).forEach(function (n) {
        try {
          actions[n] = mixer.clipAction(pack.clips[n]);
        } catch (e) {}
      });
      const bones = {};
      root.traverse(function (o) { if (o.isBone) bones[o.name] = { ref:o, rest:o.quaternion.clone() }; });
      const idle = actions.Idle_Gun ? 'Idle_Gun' : actions.Idle ? 'Idle' : actions.Idle_Neutral ? 'Idle_Neutral' : null;
      if (idle) actions[idle].reset().setLoop(THREE.LoopRepeat, Infinity).play();
      return { root: root, mixer: mixer, actions: actions, bones:bones, current: idle || '', url: url };
    },

    play(rig, name, opts) {
      if (!rig || !rig.actions) return;
      opts = opts || {};
      if (!rig.actions[name]) {
        const fallbacks = {
          Idle: ['Idle_Gun','Idle_Neutral','Idle','Idle_Loop'],
          Walk: ['Walk','Jog_Fwd_Loop','Walk_forwards'],
          Run: ['Run','Sprint_Loop','Jog_Fwd_Loop','Run_Sprint'],
          Shoot: ['Idle_Gun_Shoot','Gun_Shoot','Pistol_Shoot','Idle_Gun_Pointing'],
          Aim: ['Idle_Gun_Pointing','Pistol_Aim_Neutral','Idle_Gun'],
          Death: ['Death','Death01','Death_fall_backwards'],
          Roll: ['Roll','Dodge_roll','Slide_Loop'],
          Jump: ['Jump_Loop','Jump_in_the_air','NinjaJump_Idle_Loop'],
          Crouch: ['Crouch_Idle_Loop','Idle_crouching']
        };
        const list = fallbacks[name] || [];
        name = list.find(function (n) { return !!rig.actions[n]; }) || '';
        if (!name) return;
      }
      if (rig.current === name && !opts.force) return;
      const fade = opts.fade != null ? opts.fade : 0.14;
      const prev = rig.actions[rig.current], next = rig.actions[name];
      if (prev && prev !== next) prev.fadeOut(fade);
      if (next) {
        next.reset().setEffectiveWeight(1).fadeIn(fade).play();
        next.setLoop(opts.once ? THREE.LoopOnce : THREE.LoopRepeat, opts.once ? 1 : Infinity);
        next.clampWhenFinished = !!opts.once;
      }
      rig.current = name;
    },

    applyState(rig, st, dt) {
      if (!rig || !rig.mixer) return;
      st = st || {};
      // Remet les os à leur pose de repos avant l'animation du clip : les poses
      // procédurales (accroupi, couché, parachute) sont ensuite superposées.
      if (rig.bones) Object.keys(rig.bones).forEach(function (n) {
        const b = rig.bones[n]; b.ref.quaternion.copy(b.rest);
      });
      const crouch = st.st === 1, prone = st.st === 2, chute = st.para === 2, freefall = st.para === 1;
      // Priorité des états aériens distincts
      const isJet = !!st.jet;
      const isPara = st.para === 2;
      const isFreefall = st.para === 1 || (st.air && !isJet && !isPara);

      if (st.dead) this.play(rig, 'Death', { once:true });
      else if (st.slide) this.play(rig, 'Roll', { once:true });
      else if (isJet || isPara || isFreefall) {
        // Pas de marche / course en l'air
        this.play(rig, 'Idle');
      }
      else if (st.shoot && st.mv > 0.25) this.play(rig, 'Run_Shoot');
      else if (st.shoot) this.play(rig, 'Shoot');
      else if (st.aim) this.play(rig, 'Aim');
      else if (st.mv > 0.55) this.play(rig, st.back ? 'Run_Back' : st.left ? 'Run_Left' : st.right ? 'Run_Right' : 'Run');
      else if (st.mv > 0.12) this.play(rig, 'Walk');
      else this.play(rig, 'Idle');
      const a = rig.actions[rig.current];
      if (a && (rig.current === 'Walk' || rig.current === 'Run' || rig.current === 'Run_Shoot'))
        a.timeScale = 0.85 + Math.min(1, st.mv || 0) * 0.45;
      else if (a) a.timeScale = 1;
      rig.mixer.update(Math.min(0.05, Math.max(0, dt || 0)));

      function bend(name, x, y, z) {
        const b = rig.bones && rig.bones[name]; if (!b) return;
        const e = new THREE.Euler(x || 0, y || 0, z || 0, 'XYZ');
        b.ref.quaternion.multiply(new THREE.Quaternion().setFromEuler(e));
      }
      const swing = Math.sin((st.t || 0) * 8) * Math.min(1, st.mv || 0) * 0.12;

      if (isJet) {
        // === JETPACK : corps droit, bras vers l'avant comme s'il tenait des guidons ===
        bend('UpperArm.L', -0.95, 0.15, -0.35);
        bend('UpperArm.R', -0.95, -0.15, 0.35);
        bend('LowerArm.L', -0.55, 0, -0.1);
        bend('LowerArm.R', -0.55, 0, 0.1);
        bend('Hand.L', 0.2, 0, 0); bend('Hand.R', 0.2, 0, 0);
        bend('Hips', 0.05, 0, 0);
        bend('UpperLeg.L', 0.08, 0, 0); bend('UpperLeg.R', 0.08, 0, 0);
        bend('LowerLeg.L', -0.12, 0, 0); bend('LowerLeg.R', -0.12, 0, 0);
        bend('Torso', -0.06, 0, 0);
      } else if (isPara) {
        // === PARACHUTE OUVERT : bras levés tenant les suspentes ===
        bend('UpperArm.L', 0, 0, -1.65); bend('UpperArm.R', 0, 0, 1.65);
        bend('LowerArm.L', -0.4, 0, -0.25); bend('LowerArm.R', -0.4, 0, 0.25);
        bend('Hips', 0.1, 0, 0);
        bend('UpperLeg.L', 0.35, 0, 0); bend('UpperLeg.R', 0.35, 0, 0);
        bend('LowerLeg.L', -0.55, 0, 0); bend('LowerLeg.R', -0.55, 0, 0);
      } else if (isFreefall) {
        // === CHUTE LIBRE (saut avion) : bras écartés ===
        bend('UpperArm.L', 0, 0, -1.25); bend('UpperArm.R', 0, 0, 1.25);
        bend('LowerArm.L', -0.15, 0, -0.2); bend('LowerArm.R', -0.15, 0, 0.2);
        bend('Hips', 0.15, 0, 0);
        bend('UpperLeg.L', -0.2, 0, 0); bend('UpperLeg.R', -0.2, 0, 0);
        bend('LowerLeg.L', 0.15, 0, 0); bend('LowerLeg.R', 0.15, 0, 0);
      } else if (prone) {
        bend('Hips', 1.18, 0, 0); bend('Torso', -0.18, 0, 0); bend('Chest', -0.1, 0, 0);
        bend('UpperLeg.L', -0.25 + swing, 0, 0); bend('UpperLeg.R', -0.25 - swing, 0, 0);
        bend('LowerLeg.L', 0.45, 0, 0); bend('LowerLeg.R', 0.45, 0, 0);
        bend('UpperArm.L', -0.75, 0, -0.22); bend('UpperArm.R', -0.75, 0, 0.22);
      } else if (crouch) {
        bend('Hips', -0.18, 0, 0); bend('Torso', 0.12, 0, 0);
        bend('UpperLeg.L', 0.68 + swing, 0, 0); bend('UpperLeg.R', 0.68 - swing, 0, 0);
        bend('LowerLeg.L', -1.05, 0, 0); bend('LowerLeg.R', -1.05, 0, 0);
        bend('UpperArm.L', -0.12, 0, -0.08); bend('UpperArm.R', -0.12, 0, 0.08);
      }
    }

  };

  // Optional: load Universal Animation Library clips (for future retarget / extra poses)
  window._ualClips = null;
  CharAnim.loadUAL = function(done) {
    if (window._ualClips) { if (done) done(window._ualClips); return; }
    if (typeof THREE === 'undefined' || !THREE.GLTFLoader) { if (done) done(null); return; }
    var loader = new THREE.GLTFLoader();
    var urls = ['models/anims/UAL1_Standard.glb', 'models/anims/UAL2_Standard.glb'];
    var remaining = urls.length, all = {};
    urls.forEach(function(url) {
      loader.load(url, function(gltf) {
        (gltf.animations || []).forEach(function(clip) {
          if (clip && clip.name) all[clip.name] = clip;
        });
        remaining--;
        if (remaining <= 0) {
          window._ualClips = all;
          console.log('[CharAnim] UAL clips loaded:', Object.keys(all).length);
          if (done) done(all);
        }
      }, undefined, function() {
        remaining--;
        if (remaining <= 0) { window._ualClips = all; if (done) done(all); }
      });
    });
  };

  window.CharAnim = CharAnim;
  CharAnim.setModel = function (url) {
    if (!url || typeof url !== 'string') return false;
    MODELS.player = url;
    MODELS.lobby = url;
    window.AR_SELECTED_CHARACTER = url;
    if (CharAnim.ready && CharAnim.cache[url]) {
      if (window._lobbyRig && window._lobbyRig.root) removeObj(window._lobbyRig.root);
      window._lobbyRig = null;
      if (typeof lch !== 'undefined' && lch) removeObj(lch);
      replaceLobbyChar();
      if (typeof gameStarted !== 'undefined' && gameStarted && typeof scene !== 'undefined' && scene) {
        if (window._playerRig && window._playerRig.root) removeObj(window._playerRig.root);
        if (typeof pm !== 'undefined' && pm) removeObj(pm);
        window._playerRig = null;
        pm = null;
        window.pm = null;
        swapPlayer();
      }
    }
    return true;
  };

  function clearHandWeapons(rigRoot) {
    if (!rigRoot) return;
    const names = ['Wrist.R', 'Hand.R', 'mixamorigRightHand', 'RightHand', 'Wrist.L', 'Hand.L'];
    const bones = [];
    rigRoot.traverse(function (o) {
      if (!o.isBone) return;
      const n = o.name;
      for (let i = 0; i < names.length; i++) {
        if (n === names[i] || n.indexOf(names[i]) >= 0) { bones.push(o); break; }
      }
    });
    // Also clear any marked weapon groups on the root
    const toRemove = [];
    rigRoot.traverse(function (o) {
      if (o.userData && (o.userData.arWeapon || o.userData.arGunApplied != null)) toRemove.push(o);
    });
    toRemove.forEach(function (o) { if (o.parent) o.parent.remove(o); });
    bones.forEach(function (bone) {
      // Remove non-bone children (old weapons) from the hand/wrist
      const kids = bone.children.slice();
      kids.forEach(function (ch) {
        if (!ch.isBone) bone.remove(ch);
      });
    });
  }

  function attachWeapon(rigRoot, weaponMesh, cat) {
    if (!rigRoot || !weaponMesh) return;
    // Toujours retirer l'ancienne arme (ex: pistolet collé) avant d'en mettre une nouvelle
    clearHandWeapons(rigRoot);
    const g = GRIP[cat] || GRIP.Fusil;
    const bone = findBone(rigRoot, g.bone);
    if (weaponMesh.parent) weaponMesh.parent.remove(weaponMesh);
    weaponMesh.userData.arWeapon = true;
    if (bone) {
      bone.add(weaponMesh);
      weaponMesh.position.set(g.pos[0], g.pos[1], g.pos[2]);
      weaponMesh.rotation.set(g.rot[0], g.rot[1], g.rot[2]);
      weaponMesh.scale.setScalar(g.scale);
    } else {
      rigRoot.add(weaponMesh);
      weaponMesh.position.set(0.25, 1.1, 0.3);
      weaponMesh.rotation.set(0, Math.PI, 0);
    }
  }

  function buildSolidWeapon(cat) {
    const g = new THREE.Group();
    const M = function (c) {
      return new THREE.MeshLambertMaterial({ color: c, side: THREE.DoubleSide });
    };
    const box = function (w, h, d, x, y, z, c) {
      const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), M(c));
      m.position.set(x, y, z);
      g.add(m);
    };
    const cyl = function (r, h, x, y, z, c, rx) {
      const m = new THREE.Mesh(new THREE.CylinderGeometry(r, r, h, 10), M(c));
      m.position.set(x, y, z);
      if (rx) m.rotation.x = rx;
      g.add(m);
    };
    if (cat === 'Pistolet') {
      box(0.05, 0.12, 0.22, 0, 0.04, 0, 0x2a2d32);
      box(0.04, 0.1, 0.08, 0, -0.06, 0.06, 0x1a1a1a);
      cyl(0.012, 0.14, 0, 0.05, -0.14, 0x555, Math.PI / 2);
    } else if (cat === 'Pompe') {
      cyl(0.028, 0.55, 0, 0.04, -0.05, 0x3a3a40, Math.PI / 2);
      box(0.06, 0.08, 0.28, 0, 0.02, 0.12, 0x4a4030);
      box(0.05, 0.1, 0.14, 0, -0.02, 0.28, 0x2a2018);
      box(0.04, 0.05, 0.12, 0, 0, -0.28, 0x222);
    } else if (cat === 'Fusil') {
      box(0.05, 0.08, 0.45, 0, 0.03, 0, 0x2a2d30);
      cyl(0.015, 0.35, 0, 0.04, -0.35, 0x111, Math.PI / 2);
      box(0.04, 0.12, 0.08, 0, -0.05, 0.1, 0x1a1a1a);
    } else if (cat === 'Sniper') {
      box(0.05, 0.07, 0.55, 0, 0.03, 0, 0x2a2d30);
      cyl(0.012, 0.45, 0, 0.04, -0.4, 0x111, Math.PI / 2);
      box(0.04, 0.05, 0.12, 0, 0.1, 0.05, 0x222);
    } else if (cat === 'Roquette') {
      cyl(0.06, 0.55, 0, 0.05, 0, 0x4a5a3a, Math.PI / 2);
      cyl(0.08, 0.12, 0, 0.05, 0.28, 0x333, Math.PI / 2);
    } else {
      box(0.03, 0.012, 0.22, 0, 0.02, -0.05, 0xb8bec4);
      box(0.035, 0.04, 0.08, 0, 0, 0.08, 0x3a2a1a);
    }
    return g;
  }

  function patchWeapons() {
    if (window.__wepV6) return;
    window.__wepV6 = true;
    window.mkW = function (i) {
      let cat = 'Fusil';
      try {
        if (typeof WD !== 'undefined' && WD[i]) cat = WD[i].cat;
      } catch (e) {}
      return buildSolidWeapon(cat);
    };
    window.holdW = function (c, id) {
      const w = mkW(id);
      const cat = typeof WD !== 'undefined' && WD[id] ? WD[id].cat : 'Fusil';
      if (c && c.userData && c.userData.charGLB) {
        attachWeapon(c, w, cat);
      } else {
        // Personnage procédural : enlever l'ancienne arme attachée au torso/groupe
        if (c) {
          const kids = c.children.slice();
          kids.forEach(function (ch) {
            if (ch.userData && ch.userData.arWeapon) c.remove(ch);
            // Anciens holdW sans flag : petits groupes d'armes près de la main
            if (ch.type === 'Group' && ch.children && ch.children.length && ch.position && ch.position.y > 0.8) {
              // ne pas supprimer le corps du perso, seulement d'éventuels groupes d'armes
            }
          });
          // Nettoyage ciblé : si un ancien holdW a mis l'arme en enfant direct
          for (let i = c.children.length - 1; i >= 0; i--) {
            const ch = c.children[i];
            if (ch.userData && ch.userData.arWeapon) c.remove(ch);
          }
        }
        w.userData.arWeapon = true;
        w.position.set(0.22, 1.15, 0.35);
        w.rotation.set(0, Math.PI, 0);
        if (c) c.add(w);
      }
      return w;
    };
  }

  /** Lobby : remplacer le personnage procédural par un GLB, sans conserver de doublon. */
  function installLobbyGLB() {
    if (!CharAnim.ready || typeof buildLobby !== 'function') return;
    if (!window.__buildLobby0) window.__buildLobby0 = buildLobby;
    window.buildLobby = function () {
      window.__buildLobby0.apply(this, arguments);
      replaceLobbyChar();
    };
    replaceLobbyChar();
  }

  function replaceLobbyChar() {
    if (!CharAnim.ready || typeof lb === 'undefined' || !lb) return;
    if (window._lobbyRig && window._lobbyRig.root) removeObj(window._lobbyRig.root);
    if (typeof lch !== 'undefined' && lch) removeObj(lch);
    const lobbyUrl = (typeof CFG !== 'undefined' && CFG.charModel) || window.AR_SELECTED_CHARACTER || MODELS.lobby;
    const rig = CharAnim.create(lobbyUrl, true);
    if (!rig) return;
    // lch est une liaison lexicale globale (let lch), pas window.lch uniquement.
    lch = rig.root;
    window.lch = rig.root;
    window._lobbyRig = rig;
    lb.add(rig.root);
    if (typeof CFG !== 'undefined') tintCharacter(rig.root, CFG.col);
    try {
      const wid = typeof CFG !== 'undefined' ? CFG.w0 : 0;
      if (typeof holdW === 'function') window._lobbyW = holdW(rig.root, wid);
    } catch (e) {}
    CharAnim.play(rig, 'Idle');
    if (!window.__lobbyAnimLoop) {
      window.__lobbyAnimLoop = true;
      const spin = function () {
        if (window._lobbyRig && (!window.run || window.phase === 'menu'))
          window._lobbyRig.mixer.update(0.016);
        requestAnimationFrame(spin);
      };
      requestAnimationFrame(spin);
    }
  }

  /** Quand on change couleur, retinte au lieu de garder le cube */
  function watchColor() {
    if (window.__colorWatch) return;
    window.__colorWatch = true;
    let last = typeof CFG !== 'undefined' ? CFG.col : null;
    setInterval(function () {
      if (typeof CFG === 'undefined') return;
      if (CFG.col !== last) {
        last = CFG.col;
        if (window._lobbyRig) tintCharacter(window._lobbyRig.root, CFG.col);
        if (window._playerRig) tintCharacter(window._playerRig.root, CFG.col);
        // si buildLobby a remis un cube, le virer
        if (typeof lch !== 'undefined' && lch && isCubeChar(lch)) replaceLobbyChar();
      }
    }, 200);
  }

  function swapPlayer() {
    if (!CharAnim.ready || typeof scene === 'undefined' || !scene) return;
    if (window._playerRig && window._playerRig.root && window._playerRig.root.parent === scene) {
      window.pm = window._playerRig.root;
      return;
    }
    const playerUrl = (typeof CFG !== 'undefined' && CFG.charModel) || window.AR_SELECTED_CHARACTER || MODELS.player;
    const rig = CharAnim.create(playerUrl, true);
    if (!rig) return;
    if (typeof pm !== 'undefined' && pm) removeObj(pm);
    if (window.pm && window.pm !== pm) removeObj(window.pm);
    if (window._playerRig && window._playerRig.root) removeObj(window._playerRig.root);
    pm = rig.root;
    window.pm = rig.root;
    window._playerRig = rig;
    scene.add(rig.root);
    rig.root.visible = typeof CFG !== 'undefined' ? !!CFG.tp : true;
    rig.root.userData.k1 = null;
    if (typeof CFG !== 'undefined') tintCharacter(rig.root, CFG.col);
    try { if (typeof setW === 'function') setW(); } catch (e) {}
  }

  function swapOneBot(b, i) {
    if (!b || !scene || (b._rig && b.m === b._rig.root)) return;
    const ally = typeof MODE !== 'undefined' && MODE && b.team === 0;
    const url = ally ? MODELS.botAlly : MODELS.botEnemy[i % MODELS.botEnemy.length];
    const rig = CharAnim.create(url, false);
    if (!rig) return;
    const old = b.m;
    const oldVisible = old ? old.visible : true;
    if (old && old.position) rig.root.position.copy(old.position);
    if (old && old.rotation) rig.root.rotation.copy(old.rotation);
    removeObj(old);
    b.m = rig.root;
    b._rig = rig;
    b.m.userData.k1 = null;
    b.m.visible = oldVisible;
    scene.add(b.m);
    if (b.pl !== 'in') b.m.position.set(b.x || 0, b.y || 0, b.z || 0);
  }

  // botsBoard() déplace les bots de bots[] vers PB[] avant le début du vol.
  function swapBots() {
    if (!CharAnim.ready || typeof bots === 'undefined' || !scene) return;
    let i = 0;
    bots.forEach(function (b) { swapOneBot(b, i++); });
    const airborne = window.PB || [];
    airborne.forEach(function (b) { swapOneBot(b, i++); });
  }

  /** Supprime GLB orphelins (statue centre) et cubes joueur en double */
  function purgeSceneClones() {
    if (typeof scene === 'undefined' || !scene) return;
    const keep = {};
    if (window._playerRig) keep[window._playerRig.root.uuid] = true;
    if (typeof bots !== 'undefined') bots.forEach(function (b) { if (b.m) keep[b.m.uuid] = true; });
    (window.PB || []).forEach(function (b) { if (b.m) keep[b.m.uuid] = true; });
    const rm = [];
    scene.children.forEach(function (c) {
      if (c.userData && c.userData.charGLB && !keep[c.uuid]) rm.push(c);
      // cube avec k1 qui n'est pas un bot
      if (c.userData && c.userData.k1 && !keep[c.uuid] && c !== window.pm) rm.push(c);
    });
    rm.forEach(removeObj);

    // si pm est encore un cube alors qu'on a un rig, forcer
    if (window.pm && isCubeChar(window.pm) && CharAnim.ready) {
      removeObj(window.pm);
      if (window._playerRig) {
        window.pm = window._playerRig.root;
        if (!window.pm.parent) scene.add(window.pm);
      }
    }
  }

  let gameStarted = false;
  function ensureGameCharacters() {
    if (!gameStarted || !CharAnim.ready || typeof scene === 'undefined' || !scene) return;
    swapPlayer();
    swapBots();
    purgeSceneClones();
  }

  function patchStart() {
    if (typeof start !== 'function' || window.__startV6) return;
    window.__startV6 = true;
    const s0 = start;
    window.start = function () {
      const result = s0.apply(this, arguments);
      gameStarted = true;
      if (typeof pm !== 'undefined' && pm && pm.userData && pm.userData.k1) pm.visible = false;
      // botsBoard() a déjà déplacé les bots dans PB à la sortie de start().
      setTimeout(ensureGameCharacters, 0);
      return result;
    };
  }

  function patchTick() {
    if (window.__tickV6) return;
    window.__tickV6 = true;
    const prev = window.animTick;
    window.animTick = function (dt) {
      if (typeof prev === 'function') {
        try { prev(dt); } catch (e) {}
      }
      if (!CharAnim.ready) return;

      // Le menu possède sa propre boucle d'animation du personnage de lobby.
      if (window._lobbyRig && (!window.run || !run) && typeof lb !== 'undefined' && lb) {
        // lch est la référence réellement utilisée par lobLoop().
        if (typeof lch !== 'undefined' && lch !== window._lobbyRig.root) lch = window._lobbyRig.root;
      }

      if (window._playerRig && typeof P !== 'undefined' && P) {
        if (window.pm !== window._playerRig.root) {
          if (window.pm && isCubeChar(window.pm)) removeObj(window.pm);
          pm = window._playerRig.root;
          window.pm = pm;
          if (!pm.parent && scene) scene.add(pm);
        }
        const mv = Math.min(1, Math.hypot(typeof jx === 'number' ? jx : 0, typeof jy === 'number' ? jy : 0));
        const inPlane = typeof phase !== 'undefined' && phase === 'plane';
        const air = typeof phase !== 'undefined' &&
          (phase === 'drop' || (phase === 'play' && typeof groundAt === 'function' && P.y > groundAt(P.x, P.z, P.y) + 0.12));
        CharAnim.applyState(window._playerRig, {
          mv: inPlane ? mv : mv,
          air: air,
          jet: typeof jetting !== 'undefined' && jetting,
          slide: typeof sliding !== 'undefined' && sliding,
          dead: P.hp <= 0,
          shoot: !inPlane && typeof fh !== 'undefined' && fh,
          aim: !inPlane && typeof aiming !== 'undefined' && aiming,
          st: typeof st !== 'undefined' ? st : 0,
          para: typeof phase !== 'undefined' && phase === 'drop' ? (typeof paraOpen !== 'undefined' && paraOpen ? 2 : 1) : 0,
          t: typeof animT !== 'undefined' ? animT : 0
        }, dt);
        // planeTick() calcule une position monde depuis l'avion. Ne jamais l'écraser
        // avec P.x/P.z, qui restent les coordonnées de départ pendant cette phase.
        if (!inPlane) {
          pm.position.set(P.x, P.y, P.z);
          pm.rotation.set(0, P.yaw + Math.PI, 0);
        }
        pm.userData.k1 = null;
        pm.visible = inPlane || (typeof CFG !== 'undefined' ? !!CFG.tp || phase === 'drop' : true);
      }

      function animateBot(b, inAircraft) {
        if (!b || !b._rig || b.m !== b._rig.root) return;
        const isAir = b.pl === 'fall' || b.pl === 'open' || (b.y != null && b.y > 1.5);
        const sp = b.pl === 'in' ? (b.wt > 0 ? 0.25 : 0.45) :
          (isAir ? 0 : (b._v != null ? Math.min(1, b._v / 4.5) : 0));
        CharAnim.applyState(b._rig, { 
          mv: sp, 
          air: isAir, 
          dead: b.hp <= 0, 
          shoot: !!b.mz,
          para: b.pl === 'open' ? 2 : (b.pl === 'fall' ? 1 : 0)
        }, dt);
        // Dans l'avion, planeBotStep() vient de positionner le rig : conserver cette position.
        if (!inAircraft) {
          b.m.position.set(b.x || 0, b.y || 0, b.z || 0);
          // Toujours remettre rotation.x à 0 (évite les bots "de profil coincés dans les airs")
          b.m.rotation.x = 0;
          b.m.rotation.z = 0;
          if (b.yaw != null) b.m.rotation.y = b.yaw + Math.PI;
          else if (b.tg && typeof P !== 'undefined' && P) b.m.rotation.y = Math.atan2(P.x - b.x, P.z - b.z) + Math.PI;
        }
      }
      if (typeof bots !== 'undefined') bots.forEach(function (b) { animateBot(b, false); });
      (window.PB || []).forEach(function (b) { animateBot(b, b.pl === 'in'); });

      window.__arPurgeTicks = (window.__arPurgeTicks || 0) + 1;
      if (window.__arPurgeTicks >= 360) { window.__arPurgeTicks = 0; purgeSceneClones(); }
    };
  }

  function boot() {
    if (typeof THREE === 'undefined' || !THREE.GLTFLoader) {
      setTimeout(boot, 250);
      return;
    }
    try { CharAnim.loadUAL(); } catch(e) {}
    patchWeapons();
    patchTick();
    patchStart();
    CharAnim.loadAll(function () {
      installLobbyGLB();
      watchColor();
      patchStart();
      ensureGameCharacters();
      // forcer un rebuild lobby propre
      if (typeof buildLobby === 'function') {
        try {
          buildLobby();
        } catch (e) {}
      } else replaceLobbyChar();
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
