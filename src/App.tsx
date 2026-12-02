import { useEffect, useState } from 'react';
import { Camera, History, Home, Settings } from 'lucide-react';
import { AppSettings, AppTab, GeoPhotoRecord } from './types';
import { t } from './i18n/translations';
import { useGeolocation } from './hooks/useGeolocation';
import {
  deletePhotoRecord,
  getAllPhotoRecords,
  loadSettings,
  savePhotoRecord,
  saveSettings,
  updatePhotoRecordAddress,
} from './utils/storage';
import { HomeView } from './pages/HomeView';
import { CameraView } from './pages/CameraView';
import { PreviewView } from './pages/PreviewView';
import { HistoryView } from './pages/HistoryView';
import { SettingsView } from './pages/SettingsView';

export function App() {
  const [activeTab, setActiveTab] = useState<AppTab>('home');
  const [settings, setSettings] = useState<AppSettings>(() => loadSettings());
  const [photos, setPhotos] = useState<GeoPhotoRecord[]>([]);
  const [latestPhoto, setLatestPhoto] = useState<GeoPhotoRecord | null>(null);

  const { status: gpsStatus, isRefreshing, refreshGps } = useGeolocation();

  useEffect(() => {
    void getAllPhotoRecords().then(setPhotos).catch(() => setPhotos([]));
  }, []);

  useEffect(() => {
    const root = document.documentElement;
    const media = window.matchMedia('(prefers-color-scheme: dark)');

    const applyTheme = () => {
      const dark =
        settings.themeMode === 'dark' ||
        (settings.themeMode === 'system' && media.matches);
      root.classList.toggle('dark', dark);
    };

    applyTheme();
    media.addEventListener('change', applyTheme);
    return () => media.removeEventListener('change', applyTheme);
  }, [settings.themeMode]);

  const handleUpdateSettings = (next: AppSettings) => {
    setSettings(next);
    saveSettings(next);
  };

  const handlePhotoCaptured = async (record: GeoPhotoRecord) => {
    await savePhotoRecord(record);
    setPhotos((prev) => [record, ...prev]);
    setLatestPhoto(record);
    setActiveTab('preview');
  };

  const handleDeletePhoto = async (id: string) => {
    await deletePhotoRecord(id);
    setPhotos((prev) => prev.filter((p) => p.id !== id));
  };

  const handleRetake = async (id: string) => {
    await handleDeletePhoto(id);
    setLatestPhoto(null);
    setActiveTab('camera');
  };

  const handleUpdateAddress = async (
    id: string,
    address: string,
    locality: string
  ) => {
    await updatePhotoRecordAddress(id, address, locality);
    setPhotos((prev) =>
      prev.map((p) =>
        p.id === id ? { ...p, address, locality, isAddressPending: false } : p
      )
    );
  };

  const lang = settings.language;
  const hideBottomBar = activeTab === 'camera' || activeTab === 'preview';

  return (
    <div className="flex h-full flex-col bg-[#f5f8f6] text-[#141d1a] dark:bg-[#0b1210] dark:text-[#e0e6e3]">
      <main className="flex-1 overflow-y-auto">
        {activeTab === 'home' && (
          <HomeView
            lang={lang}
            gpsStatus={gpsStatus}
            isRefreshingGps={isRefreshing}
            onRefreshGps={refreshGps}
            photos={photos}
            onOpenCamera={() => setActiveTab('camera')}
            onOpenHistory={() => setActiveTab('history')}
            onSelectPhoto={(photo) => {
              setLatestPhoto(photo);
              setActiveTab('preview');
            }}
          />
        )}

        {activeTab === 'camera' && (
          <CameraView
            lang={lang}
            settings={settings}
            gpsStatus={gpsStatus}
            onBack={() => setActiveTab('home')}
            onCaptured={handlePhotoCaptured}
          />
        )}

        {activeTab === 'preview' && latestPhoto && (
          <PreviewView
            lang={lang}
            photo={latestPhoto}
            onDone={() => setActiveTab('home')}
            onRetake={handleRetake}
          />
        )}

        {activeTab === 'history' && (
          <HistoryView
            lang={lang}
            photos={photos}
            onDeletePhoto={handleDeletePhoto}
            onUpdateAddress={handleUpdateAddress}
          />
        )}

        {activeTab === 'settings' && (
          <SettingsView
            settings={settings}
            onUpdateSettings={handleUpdateSettings}
          />
        )}
      </main>

      {!hideBottomBar && (
        <nav className="safe-pb fixed inset-x-0 bottom-0 z-20 border-t border-slate-200/80 bg-white/95 backdrop-blur-md dark:border-emerald-950/60 dark:bg-[#121c18]/95">
          <div className="mx-auto grid max-w-xl grid-cols-4">
            {(
              [
                ['home', t(lang, 'navHome'), Home],
                ['camera', t(lang, 'navCamera'), Camera],
                ['history', t(lang, 'navHistory'), History],
                ['settings', t(lang, 'navSettings'), Settings],
              ] as const
            ).map(([tab, label, Icon]) => {
              const active = activeTab === tab;
              return (
                <button
                  key={tab}
                  type="button"
                  onClick={() => setActiveTab(tab)}
                  className={`flex min-h-[58px] flex-col items-center justify-center gap-0.5 text-[11px] font-semibold transition ${
                    active
                      ? 'text-emeraldBrand-700 dark:text-emerald-300'
                      : 'text-slate-500 dark:text-slate-400'
                  }`}
                >
                  <Icon className="h-5 w-5" />
                  <span>{label}</span>
                </button>
              );
            })}
          </div>
        </nav>
      )}
    </div>
  );
}

export default App;
