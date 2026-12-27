const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const { getFirestore } = require("firebase-admin/firestore");
const Stripe = require("stripe");

const stripeSecretKey = defineSecret("STRIPE_SECRET_KEY");
const stripeWebhookSecret = defineSecret("STRIPE_WEBHOOK_SECRET");
const openaiApiKey = defineSecret("OPENAI_API_KEY");

const FIRESTORE_DATABASE_ID =
  "ai-studio-android-neuronet-6aa1821f-9ed3-4a2f-96bd-ad0966ef995b";

admin.initializeApp();
const db = getFirestore(FIRESTORE_DATABASE_ID);

// Replace these with your live/test Stripe Price IDs from the Stripe Dashboard.
const PLAN_PRICE_IDS = {
  Pro: process.env.STRIPE_PRICE_ID_PRO || "price_replace_with_pro",
  Business: process.env.STRIPE_PRICE_ID_BUSINESS || "price_replace_with_business",
};

const PRICE_TO_PLAN = () =>
  Object.fromEntries(
    Object.entries(PLAN_PRICE_IDS).map(([plan, priceId]) => [priceId, plan])
  );

exports.createCheckoutSession = onRequest(
  { secrets: [stripeSecretKey], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed." });
      return;
    }

    const authHeader = req.headers.authorization || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      res.status(401).json({ error: "Missing Authorization Bearer token." });
      return;
    }

    let decoded;
    try {
      decoded = await admin.auth().verifyIdToken(match[1]);
    } catch (_err) {
      res.status(401).json({ error: "Invalid or expired sign-in token." });
      return;
    }

    const plan = req.body && typeof req.body.plan === "string" ? req.body.plan : "";
    const priceId = PLAN_PRICE_IDS[plan];
    if (!priceId) {
      res.status(400).json({ error: "Invalid plan requested." });
      return;
    }

    const stripe = new Stripe(stripeSecretKey.value());
    try {
      const session = await stripe.checkout.sessions.create({
        mode: "subscription",
        line_items: [{ price: priceId, quantity: 1 }],
        client_reference_id: decoded.uid,
        customer_email: decoded.email || undefined,
        metadata: { uid: decoded.uid, plan },
        subscription_data: { metadata: { uid: decoded.uid, plan } },
        success_url: "https://neuronetworks.app/billing/success",
        cancel_url: "https://neuronetworks.app/billing/cancel",
      });
      res.status(200).json({ checkoutUrl: session.url });
    } catch (err) {
      console.error("Stripe checkout session error:", err.message);
      res.status(500).json({ error: "Unable to create checkout session." });
    }
  }
);

exports.stripeWebhook = onRequest(
  { secrets: [stripeSecretKey, stripeWebhookSecret], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).send("Method not allowed");
      return;
    }

    const sig = req.headers["stripe-signature"];
    if (!sig || !req.rawBody) {
      res.status(400).send("Missing signature or raw body");
      return;
    }

    const stripe = new Stripe(stripeSecretKey.value());
    let event;
    try {
      event = stripe.webhooks.constructEvent(
        req.rawBody,
        sig,
        stripeWebhookSecret.value()
      );
    } catch (err) {
      console.error("Webhook signature verification failed:", err.message);
      res.status(400).send("Invalid signature");
      return;
    }

    const priceMap = PRICE_TO_PLAN();

    try {
      if (event.type === "checkout.session.completed") {
        const session = event.data.object;
        const uid = session.metadata?.uid || session.client_reference_id;
        const plan = session.metadata?.plan;
        if (uid && (plan === "Pro" || plan === "Business")) {
          await db.collection("users").doc(uid).set(
            {
              plan,
              updatedAt: admin.firestore.FieldValue.serverTimestamp(),
            },
            { merge: true }
          );
        }
      } else if (
        event.type === "customer.subscription.updated" ||
        event.type === "customer.subscription.deleted"
      ) {
        const sub = event.data.object;
        const uid = sub.metadata?.uid;
        if (uid) {
          const isActive =
            event.type !== "customer.subscription.deleted" &&
            (sub.status === "active" || sub.status === "trialing");
          const priceId = sub.items?.data?.[0]?.price?.id;
          const resolvedPlan = isActive
            ? priceMap[priceId] || sub.metadata?.plan || "Pro"
            : "Free";
          await db.collection("users").doc(uid).set(
            {
              plan: resolvedPlan,
              updatedAt: admin.firestore.FieldValue.serverTimestamp(),
            },
            { merge: true }
          );
        }
      }
      res.status(200).json({ received: true });
    } catch (err) {
      console.error("Webhook processing error:", err.message);
      res.status(500).send("Webhook handler error");
    }
  }
);

exports.openaiFallback = onRequest(
  { secrets: [openaiApiKey], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed." });
      return;
    }

    const authHeader = req.headers.authorization || "";
    const match = authHeader.match(/^Bearer\s+(.+)$/i);
    if (!match) {
      res.status(401).json({ error: "Missing Authorization Bearer token." });
      return;
    }

    try {
      await admin.auth().verifyIdToken(match[1]);
    } catch (_err) {
      res.status(401).json({ error: "Invalid or expired sign-in token." });
      return;
    }

    const rawSystem = typeof req.body?.systemInstruction === "string"
      ? req.body.systemInstruction.slice(0, 4000)
      : "";
    const rawPrompt = typeof req.body?.prompt === "string"
      ? req.body.prompt.trim().slice(0, 8000)
      : "";
    const rawHistory = Array.isArray(req.body?.history) ? req.body.history.slice(-10) : [];

    if (!rawPrompt) {
      res.status(400).json({ error: "Prompt is required." });
      return;
    }

    const messages = [];
    if (rawSystem) {
      messages.push({ role: "system", content: rawSystem });
    }
    for (const msg of rawHistory) {
      if (!msg || typeof msg.text !== "string") continue;
      const role = msg.role === "assistant" || msg.role === "model" ? "assistant" : "user";
      const text = msg.text.slice(0, 4000);
      if (text) messages.push({ role, content: text });
    }
    messages.push({ role: "user", content: rawPrompt });

    try {
      const apiRes = await fetch("https://api.openai.com/v1/chat/completions", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${openaiApiKey.value()}`,
        },
        body: JSON.stringify({
          model: "gpt-4o-mini",
          messages,
          max_tokens: 1200,
          temperature: 0.6,
        }),
      });

      const data = await apiRes.json().catch(() => ({}));
      if (!apiRes.ok) {
        console.error("OpenAI fallback error:", apiRes.status, data?.error?.message || "");
        res.status(502).json({ error: "OpenAI fallback request failed." });
        return;
      }

      const text = data?.choices?.[0]?.message?.content || "";
      res.status(200).json({ text, model: "gpt-4o-mini" });
    } catch (err) {
      console.error("OpenAI fallback exception:", err.message);
      res.status(500).json({ error: "OpenAI fallback service unavailable." });
    }
  }
);
