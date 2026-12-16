# Royal Checkers — Backend Firebase (Functions & Storage)

Este diretório contém o código de servidor autoritativo do **Royal Checkers**:

- `functions/index.js`: Cloud Functions v2 HTTP (`spinRoulette`, `purchaseStoreOffer`, `grantMatchReward`) configuradas para o banco Firestore Enterprise `ai-studio-android-damaclss-87ef8c39-da65-4b5b-81e7-be3de26bdbe9`, validando ID Token do Firebase Auth, utilizando `crypto.randomInt` no sorteio da roleta e transações atômicas idempotentes por `requestId`.
- `storage.rules`: Regras de segurança para upload de avatares personalizados (máximo 2 MB, apenas imagens PNG/JPEG/WEBP, somente pelo próprio jogador).

## Implantação manual no projeto `gen-lang-client-0543823447`

1. Ative **Firebase Functions** e **Firebase Storage** no Console do Firebase (plano Blaze para Cloud Functions).
2. Se desejar habilitar o modo convidado anônimo, ative **Authentication > Sign-in method > Anonymous**.
3. Na pasta `firebase_backend/functions`, instale e faça deploy:
   ```bash
   npm install
   firebase deploy --only functions,storage --project gen-lang-client-0543823447
   ```
