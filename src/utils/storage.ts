import { AppSettings, GeoPhotoRecord } from '../types';

const SETTINGS_STORAGE_KEY = 'geocam_pro_settings_v1';
const DB_NAME = 'geocam_pro_db';
const DB_VERSION = 1;
const PHOTO_STORE = 'photos';

export const DEFAULT_SETTINGS: AppSettings = {
  watermark: {
    template: 'minimal_professional',
    position: 'bottom',
    cardStyle: 'dark',
    fontSize: 'medium',
    opacity: 0.78,
    showDateTime: true,
    showAddress: true,
    showCoordinates: true,
    showAccuracy: true,
    showMapsUrl: true,
    showCustomNote: true,
  },
  gridLinesEnabled: false,
  weakGpsThresholdMeters: 40,
  themeMode: 'system',
  language: 'en',
};

export function loadSettings(): AppSettings {
  try {
    const raw = localStorage.getItem(SETTINGS_STORAGE_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<AppSettings>;
    return {
      ...DEFAULT_SETTINGS,
      ...parsed,
      watermark: {
        ...DEFAULT_SETTINGS.watermark,
        ...(parsed.watermark ?? {}),
      },
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export function saveSettings(settings: AppSettings): void {
  try {
    localStorage.setItem(SETTINGS_STORAGE_KEY, JSON.stringify(settings));
  } catch {
    // Ignore storage quota issues
  }
}

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(PHOTO_STORE)) {
        const store = db.createObjectStore(PHOTO_STORE, { keyPath: 'id' });
        store.createIndex('captureTimeMs', 'captureTimeMs', { unique: false });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

export async function savePhotoRecord(record: GeoPhotoRecord): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(PHOTO_STORE, 'readwrite');
    tx.objectStore(PHOTO_STORE).put(record);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}

export async function getAllPhotoRecords(): Promise<GeoPhotoRecord[]> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(PHOTO_STORE, 'readonly');
    const req = tx.objectStore(PHOTO_STORE).getAll();
    req.onsuccess = () => {
      db.close();
      const rows = (req.result as GeoPhotoRecord[]) ?? [];
      rows.sort((a, b) => b.captureTimeMs - a.captureTimeMs);
      resolve(rows);
    };
    req.onerror = () => {
      db.close();
      reject(req.error);
    };
  });
}

export async function updatePhotoRecordAddress(
  id: string,
  address: string,
  locality: string
): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(PHOTO_STORE, 'readwrite');
    const store = tx.objectStore(PHOTO_STORE);
    const getReq = store.get(id);
    getReq.onsuccess = () => {
      const existing = getReq.result as GeoPhotoRecord | undefined;
      if (existing) {
        store.put({
          ...existing,
          address,
          locality,
          isAddressPending: false,
        });
      }
    };
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}

export async function deletePhotoRecord(id: string): Promise<void> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(PHOTO_STORE, 'readwrite');
    tx.objectStore(PHOTO_STORE).delete(id);
    tx.oncomplete = () => {
      db.close();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}
