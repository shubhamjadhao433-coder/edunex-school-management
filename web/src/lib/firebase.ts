import { initializeApp, getApps, type FirebaseApp } from "firebase/app";
import { getAuth, GoogleAuthProvider, type Auth } from "firebase/auth";
import { getFirestore, connectFirestoreEmulator, type Firestore } from "firebase/firestore";

export const SUPER_ADMIN_EMAIL = "shubhamjadhao433@gmail.com";
export const DEFAULT_FIREBASE_PROJECT_ID = "gen-lang-client-0899325634";
export const DEFAULT_FIREBASE_AUTH_DOMAIN = "gen-lang-client-0899325634.firebaseapp.com";
export const DEFAULT_FIREBASE_STORAGE_BUCKET = "gen-lang-client-0899325634.firebasestorage.app";
export const DEFAULT_FIREBASE_MESSAGING_SENDER_ID = "837629440169";
export const DEFAULT_FIRESTORE_DB_ID = "ai-studio-android-edunexon-33c144d8-19c7-41fb-b8df-7165bb9426dc";

export interface FirebaseEnvConfig {
  apiKey: string;
  authDomain: string;
  projectId: string;
  storageBucket: string;
  messagingSenderId: string;
  appId: string;
  databaseId: string;
  emulatorHost: string;
}

export function readFirebaseEnv(): FirebaseEnvConfig {
  return {
    apiKey: (import.meta.env.VITE_FIREBASE_API_KEY ?? "").trim(),
    authDomain: (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN ?? DEFAULT_FIREBASE_AUTH_DOMAIN).trim() || DEFAULT_FIREBASE_AUTH_DOMAIN,
    projectId: (import.meta.env.VITE_FIREBASE_PROJECT_ID ?? DEFAULT_FIREBASE_PROJECT_ID).trim() || DEFAULT_FIREBASE_PROJECT_ID,
    storageBucket: (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET ?? DEFAULT_FIREBASE_STORAGE_BUCKET).trim() || DEFAULT_FIREBASE_STORAGE_BUCKET,
    messagingSenderId: (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID ?? DEFAULT_FIREBASE_MESSAGING_SENDER_ID).trim() || DEFAULT_FIREBASE_MESSAGING_SENDER_ID,
    appId: (import.meta.env.VITE_FIREBASE_APP_ID ?? "").trim(),
    databaseId: (import.meta.env.VITE_FIRESTORE_DATABASE_ID ?? DEFAULT_FIRESTORE_DB_ID).trim() || DEFAULT_FIRESTORE_DB_ID,
    emulatorHost: (import.meta.env.VITE_FIRESTORE_EMULATOR_HOST ?? "").trim(),
  };
}

export function getMissingFirebaseEnvVars(cfg = readFirebaseEnv()): string[] {
  const missing: string[] = [];
  if (!cfg.apiKey) missing.push("VITE_FIREBASE_API_KEY");
  if (!cfg.authDomain) missing.push("VITE_FIREBASE_AUTH_DOMAIN");
  if (!cfg.projectId) missing.push("VITE_FIREBASE_PROJECT_ID");
  if (!cfg.appId) missing.push("VITE_FIREBASE_APP_ID");
  return missing;
}

export function hasFirebaseWebConfig(cfg = readFirebaseEnv()): boolean {
  return getMissingFirebaseEnvVars(cfg).length === 0;
}

let cachedApp: FirebaseApp | null = null;
let cachedAuth: Auth | null = null;
let cachedDb: Firestore | null = null;
let emulatorConnected = false;

export function getFirebaseClients(): {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  googleProvider: GoogleAuthProvider;
  databaseId: string;
} | null {
  const cfg = readFirebaseEnv();
  if (!hasFirebaseWebConfig(cfg)) {
    return null;
  }

  if (!cachedApp) {
    cachedApp =
      getApps().length > 0
        ? getApps()[0]
        : initializeApp({
            apiKey: cfg.apiKey,
            authDomain: cfg.authDomain,
            projectId: cfg.projectId,
            storageBucket: cfg.storageBucket || undefined,
            messagingSenderId: cfg.messagingSenderId || undefined,
            appId: cfg.appId,
          });
  }

  if (!cachedAuth) {
    cachedAuth = getAuth(cachedApp);
  }

  if (!cachedDb) {
    cachedDb = getFirestore(cachedApp, cfg.databaseId);
    if (cfg.emulatorHost && !emulatorConnected) {
      const [host, portStr] = cfg.emulatorHost.split(":");
      const port = Number.parseInt(portStr || "8085", 10);
      connectFirestoreEmulator(cachedDb, host, port);
      emulatorConnected = true;
    }
  }

  const googleProvider = new GoogleAuthProvider();
  googleProvider.setCustomParameters({ prompt: "select_account" });

  return {
    app: cachedApp,
    auth: cachedAuth,
    db: cachedDb,
    googleProvider,
    databaseId: cfg.databaseId,
  };
}

export function formatFirebaseAuthError(
  err: unknown,
  lang: "en" | "hi" = "en",
  hostname = typeof window !== "undefined" ? window.location.hostname : "",
  projectId = readFirebaseEnv().projectId
): string {
  const code =
    typeof err === "object" && err !== null && "code" in err
      ? String((err as { code?: unknown }).code || "")
      : "";
  const message =
    err instanceof Error
      ? err.message
      : typeof err === "string"
      ? err
      : "Authentication failed.";

  if (code === "auth/unauthorized-domain" || message.includes("auth/unauthorized-domain")) {
    const domainLabel = hostname || "this domain";
    return lang === "hi"
      ? `डोमेन अधिकृत नहीं है (auth/unauthorized-domain): "${domainLabel}" को Firebase Console → प्रोजेक्ट "${projectId}" → Authentication → Settings → Authorized domains में जोड़ें।`
      : `Domain "${domainLabel}" is not authorized for Firebase Sign-In (auth/unauthorized-domain). Add "${domainLabel}" under Firebase Console → Project "${projectId}" → Authentication → Settings → Authorized domains.`;
  }

  if (code === "auth/popup-closed-by-user") {
    return lang === "hi"
      ? "Google साइन-इन पॉपअप पूरा होने से पहले बंद कर दिया गया। कृपया पुनः प्रयास करें।"
      : "Google Sign-In window was closed before completing sign-in. Please try again.";
  }

  if (code === "auth/popup-blocked") {
    return lang === "hi"
      ? "ब्राउज़र ने साइन-इन पॉपअप ब्लॉक किया है। कृपया पॉपअप अनुमति दें या रीडायरेक्ट साइन-इन पूरा करें।"
      : "Sign-in popup was blocked by your browser. Allow popups or continue via redirect sign-in.";
  }

  return message;
}
