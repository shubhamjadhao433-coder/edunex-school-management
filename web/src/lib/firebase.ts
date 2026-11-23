import { initializeApp, getApps, type FirebaseApp } from "firebase/app";
import { getAuth, GoogleAuthProvider, type Auth } from "firebase/auth";
import { getFirestore, connectFirestoreEmulator, type Firestore } from "firebase/firestore";

export const SUPER_ADMIN_EMAIL = "shubhamjadhao433@gmail.com";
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
    authDomain: (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN ?? "").trim(),
    projectId: (import.meta.env.VITE_FIREBASE_PROJECT_ID ?? "").trim(),
    storageBucket: (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET ?? "").trim(),
    messagingSenderId: (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID ?? "").trim(),
    appId: (import.meta.env.VITE_FIREBASE_APP_ID ?? "").trim(),
    databaseId: (import.meta.env.VITE_FIRESTORE_DATABASE_ID ?? DEFAULT_FIRESTORE_DB_ID).trim() || DEFAULT_FIRESTORE_DB_ID,
    emulatorHost: (import.meta.env.VITE_FIRESTORE_EMULATOR_HOST ?? "").trim(),
  };
}

export function hasFirebaseWebConfig(cfg = readFirebaseEnv()): boolean {
  return Boolean(cfg.apiKey && cfg.authDomain && cfg.projectId && cfg.appId);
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
