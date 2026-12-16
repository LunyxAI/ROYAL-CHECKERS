const crypto = require("node:crypto");
const admin = require("firebase-admin");
const { onRequest } = require("firebase-functions/v2/https");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-damaclss-87ef8c39-da65-4b5b-81e7-be3de26bdbe9";
const db = getFirestore(admin.app(), DATABASE_ID);

const ROULETTE_COST = 250;

const STORE_OFFERS = {
  offer_skin_03: { skinId: "skin_03", price: 150, title: "Carvalho Antigo" },
  offer_skin_04: { skinId: "skin_04", price: 150, title: "Nogueira Polida" },
  offer_skin_05: { skinId: "skin_05", price: 150, title: "Pinho Dourado" },
  offer_skin_06: { skinId: "skin_06", price: 180, title: "Ébano Fosco" },
  offer_skin_07: { skinId: "skin_07", price: 180, title: "Terracota de Salão" },
  offer_skin_08: { skinId: "skin_08", price: 200, title: "Ardósia Cinzenta" },
  offer_skin_09: { skinId: "skin_09", price: 200, title: "Cedro Aromático" },
  offer_skin_10: { skinId: "skin_10", price: 200, title: "Areia do Deserto" },
  offer_skin_11: { skinId: "skin_11", price: 220, title: "Cerejeira Escura" },
  offer_skin_12: { skinId: "skin_12", price: 220, title: "Bambu Torneado" },
  offer_skin_13: { skinId: "skin_13", price: 220, title: "Grafite Clássico" },
  offer_skin_14: { skinId: "skin_14", price: 250, title: "Osso Antigo" },
  offer_skin_15: { skinId: "skin_15", price: 250, title: "Azeitona Rústica" },
  offer_skin_16: { skinId: "skin_16", price: 400, title: "Bronze Envelhecido" },
  offer_skin_17: { skinId: "skin_17", price: 400, title: "Latão de Biblioteca" },
  offer_skin_18: { skinId: "skin_18", price: 420, title: "Cobre Martelado" },
  offer_skin_19: { skinId: "skin_19", price: 450, title: "Mármore Bege" },
  offer_skin_20: { skinId: "skin_20", price: 450, title: "Granito Noturno" },
  offer_skin_21: { skinId: "skin_21", price: 480, title: "Jacarandá Real" },
  offer_skin_22: { skinId: "skin_22", price: 480, title: "Porcelana Imperial" },
  offer_skin_23: { skinId: "skin_23", price: 500, title: "Ferro Forjado" },
  offer_skin_24: { skinId: "skin_24", price: 500, title: "Âmbar Opaco" },
  offer_skin_25: { skinId: "skin_25", price: 520, title: "Bordo Flamejado" },
  offer_skin_26: { skinId: "skin_26", price: 520, title: "Basalto Vulcânico" },
  offer_skin_28: { skinId: "skin_28", price: 850, title: "Prata Esterlina" },
  offer_skin_29: { skinId: "skin_29", price: 900, title: "Mármore Nero Portoro" },
  offer_skin_30: { skinId: "skin_30", price: 900, title: "Mármore Carrara" },
  offer_skin_31: { skinId: "skin_31", price: 950, title: "Âmbar Báltico" },
  offer_skin_32: { skinId: "skin_32", price: 950, title: "Malaquita Verde" },
  offer_skin_34: { skinId: "skin_34", price: 1000, title: "Ônix Entalhado" },
  offer_skin_36: { skinId: "skin_36", price: 1050, title: "Madrepérola Antiga" },
  offer_skin_37: { skinId: "skin_37", price: 1100, title: "Cornalina Escarlate" },
  offer_skin_38: { skinId: "skin_38", price: 1800, title: "Lápis-Lazúli Real" },
  offer_skin_39: { skinId: "skin_39", price: 1900, title: "Ébano e Filigrana" },
  offer_skin_40: { skinId: "skin_40", price: 2000, title: "Obsidiana Dourada" },
  offer_skin_41: { skinId: "skin_41", price: 2000, title: "Jade Imperial" },
  offer_skin_43: { skinId: "skin_43", price: 2100, title: "Ametista Erudita" },
  offer_skin_45: { skinId: "skin_45", price: 2200, title: "Turquesa Persa" },
  offer_skin_47: { skinId: "skin_47", price: 4000, title: "Safira da Coroa" },
  offer_skin_49: { skinId: "skin_49", price: 4500, title: "Sol da Biblioteca" },
};

const SKINS_BY_RARITY = {
  comum: { duplicateCoins: 90, ids: Array.from({ length: 13 }, (_, i) => `skin_${String(i + 3).padStart(2, "0")}`) },
  incomum: { duplicateCoins: 180, ids: Array.from({ length: 12 }, (_, i) => `skin_${String(i + 16).padStart(2, "0")}`) },
  rara: { duplicateCoins: 350, ids: Array.from({ length: 10 }, (_, i) => `skin_${String(i + 28).padStart(2, "0")}`) },
  epica: { duplicateCoins: 700, ids: Array.from({ length: 8 }, (_, i) => `skin_${String(i + 38).padStart(2, "0")}`) },
  lendaria: { duplicateCoins: 1500, ids: Array.from({ length: 5 }, (_, i) => `skin_${String(i + 46).padStart(2, "0")}`) },
};

const ROULETTE_TIERS = [
  { id: "coins_small", weight: 320, type: "COINS", coins: 100, label: "Bolsa Pequena (100 Moedas)" },
  { id: "coins_medium", weight: 180, type: "COINS", coins: 250, label: "Bolsa Média (250 Moedas)" },
  { id: "skin_comum", weight: 250, type: "SKIN", rarity: "comum", label: "Skin Comum" },
  { id: "skin_incomum", weight: 140, type: "SKIN", rarity: "incomum", label: "Skin Incomum" },
  { id: "skin_rara", weight: 75, type: "SKIN", rarity: "rara", label: "Skin Rara" },
  { id: "skin_epica", weight: 28, type: "SKIN", rarity: "epica", label: "Skin Épica" },
  { id: "skin_lendaria", weight: 7, type: "SKIN", rarity: "lendaria", label: "Skin Lendária" },
];

async function verifyBearerUser(req) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    throw new Error("UNAUTHENTICATED");
  }
  const idToken = authHeader.slice(7);
  return admin.auth().verifyIdToken(idToken);
}

function pickWeightedTier() {
  const totalWeight = ROULETTE_TIERS.reduce((acc, t) => acc + t.weight, 0);
  const roll = crypto.randomInt(0, totalWeight);
  let cumulative = 0;
  for (const tier of ROULETTE_TIERS) {
    cumulative += tier.weight;
    if (roll < cumulative) return tier;
  }
  return ROULETTE_TIERS[0];
}

exports.spinRoulette = onRequest(async (req, res) => {
  if (req.method !== "POST") return res.status(405).json({ error: "Method not allowed" });
  try {
    const decoded = await verifyBearerUser(req);
    const uid = decoded.uid;
    const requestId = String(req.body?.requestId || "").trim();
    if (!requestId || requestId.length > 100) {
      return res.status(400).json({ error: "requestId inválido." });
    }

    const userRef = db.collection("users").document(uid);
    const logRef = userRef.collection("roulette_logs").doc(requestId);

    const outcome = await db.runTransaction(async (tx) => {
      const existingLog = await tx.get(logRef);
      const userSnap = await tx.get(userRef);
      if (!userSnap.exists) throw new Error("Perfil do jogador não encontrado.");

      if (existingLog.exists) {
        const d = existingLog.data();
        return { ...d, requestId, newCoins: userSnap.data().coins || 0 };
      }

      const currentCoins = userSnap.data().coins || 0;
      if (currentCoins < ROULETTE_COST) {
        throw new Error("Moedas insuficientes para girar a Roleta Real.");
      }

      const tier = pickWeightedTier();
      let rewardType = tier.type;
      let rewardLabel = tier.label;
      let coinsGranted = 0;
      let skinId = "";
      let convertedDuplicate = false;

      if (tier.type === "COINS") {
        coinsGranted = tier.coins;
      } else {
        const pool = SKINS_BY_RARITY[tier.rarity];
        skinId = pool.ids[crypto.randomInt(0, pool.ids.length)];
        const invRef = userRef.collection("inventory").doc(skinId);
        const invSnap = await tx.get(invRef);
        if (invSnap.exists) {
          convertedDuplicate = true;
          coinsGranted = pool.duplicateCoins;
        } else {
          tx.set(invRef, {
            source: "ROULETTE",
            unlockedAt: FieldValue.serverTimestamp(),
          });
        }
      }

      const newCoins = currentCoins - ROULETTE_COST + coinsGranted;
      tx.update(userRef, {
        coins: newCoins,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.set(logRef, {
        rewardType,
        rewardLabel,
        coinsGranted,
        skinId,
        convertedDuplicate,
        createdAt: FieldValue.serverTimestamp(),
      });

      return {
        requestId,
        rewardType,
        rewardLabel,
        coinsGranted,
        skinId,
        convertedDuplicate,
        newCoins,
      };
    });

    return res.status(200).json(outcome);
  } catch (err) {
    const code = err.message === "UNAUTHENTICATED" ? 401 : 400;
    return res.status(code).json({ error: err.message });
  }
});

exports.purchaseStoreOffer = onRequest(async (req, res) => {
  if (req.method !== "POST") return res.status(405).json({ error: "Method not allowed" });
  try {
    const decoded = await verifyBearerUser(req);
    const uid = decoded.uid;
    const offerId = String(req.body?.offerId || "").trim();
    const requestId = String(req.body?.requestId || "").trim();
    const offer = STORE_OFFERS[offerId];
    if (!offer || !requestId) {
      return res.status(400).json({ error: "Oferta ou requestId inválido." });
    }

    const userRef = db.collection("users").doc(uid);
    const invRef = userRef.collection("inventory").doc(offer.skinId);
    const txRef = userRef.collection("transactions").doc(requestId);

    const result = await db.runTransaction(async (tx) => {
      const [userSnap, invSnap, existingTx] = await Promise.all([
        tx.get(userRef),
        tx.get(invRef),
        tx.get(txRef),
      ]);
      if (!userSnap.exists) throw new Error("Perfil não encontrado.");
      if (existingTx.exists) {
        return { offerId, skinId: offer.skinId, newCoins: userSnap.data().coins || 0 };
      }
      if (invSnap.exists) throw new Error("Você já possui esta skin no Cofre.");

      const currentCoins = userSnap.data().coins || 0;
      if (currentCoins < offer.price) throw new Error("Moedas insuficientes para esta compra.");

      const newCoins = currentCoins - offer.price;
      tx.update(userRef, { coins: newCoins, updatedAt: FieldValue.serverTimestamp() });
      tx.set(invRef, { source: "STORE", unlockedAt: FieldValue.serverTimestamp() });
      tx.set(txRef, {
        offerId,
        skinId: offer.skinId,
        priceCoins: offer.price,
        createdAt: FieldValue.serverTimestamp(),
      });

      return { offerId, skinId: offer.skinId, newCoins };
    });

    return res.status(200).json(result);
  } catch (err) {
    const code = err.message === "UNAUTHENTICATED" ? 401 : 400;
    return res.status(code).json({ error: err.message });
  }
});

exports.grantMatchReward = onRequest(async (req, res) => {
  if (req.method !== "POST") return res.status(405).json({ error: "Method not allowed" });
  try {
    const decoded = await verifyBearerUser(req);
    const uid = decoded.uid;
    const matchId = String(req.body?.matchId || "").trim();
    const outcome = String(req.body?.outcome || "").trim(); // WIN | LOSS | DRAW
    if (!matchId || !["WIN", "LOSS", "DRAW"].includes(outcome)) {
      return res.status(400).json({ error: "Parâmetros de partida inválidos." });
    }

    const userRef = db.collection("users").doc(uid);
    const pubRef = db.collection("public_profiles").doc(uid);
    const txRef = userRef.collection("transactions").doc(`match_${matchId}`);

    const rewardMap = {
      WIN: { coins: 120, xp: 100 },
      DRAW: { coins: 60, xp: 55 },
      LOSS: { coins: 35, xp: 35 },
    };

    const updated = await db.runTransaction(async (tx) => {
      const [userSnap, txSnap] = await Promise.all([tx.get(userRef), tx.get(txRef)]);
      if (!userSnap.exists) throw new Error("Perfil não encontrado.");
      if (txSnap.exists) {
        const d = userSnap.data();
        return { level: d.level, xp: d.xp, coins: d.coins };
      }

      const d = userSnap.data();
      let level = d.level || 1;
      let xp = (d.xp || 0) + rewardMap[outcome].xp;
      let needed = 200 + (level - 1) * 120;
      while (xp >= needed) {
        xp -= needed;
        level += 1;
        needed = 200 + (level - 1) * 120;
      }

      const coins = (d.coins || 0) + rewardMap[outcome].coins;
      const gamesPlayed = (d.gamesPlayed || 0) + 1;
      const wins = (d.wins || 0) + (outcome === "WIN" ? 1 : 0);
      const losses = (d.losses || 0) + (outcome === "LOSS" ? 1 : 0);
      const draws = (d.draws || 0) + (outcome === "DRAW" ? 1 : 0);

      tx.update(userRef, {
        level,
        xp,
        coins,
        gamesPlayed,
        wins,
        losses,
        draws,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.update(pubRef, {
        level,
        gamesPlayed,
        wins,
        updatedAt: FieldValue.serverTimestamp(),
      });
      tx.set(txRef, {
        type: "MATCH_REWARD",
        outcome,
        coinsGranted: rewardMap[outcome].coins,
        xpGranted: rewardMap[outcome].xp,
        createdAt: FieldValue.serverTimestamp(),
      });

      return { level, xp, coins };
    });

    return res.status(200).json(updated);
  } catch (err) {
    const code = err.message === "UNAUTHENTICATED" ? 401 : 400;
    return res.status(code).json({ error: err.message });
  }
});
