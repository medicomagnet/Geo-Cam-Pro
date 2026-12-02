import { useCallback, useEffect, useRef, useState } from 'react';
import { GpsStatus } from '../types';
import { reverseGeocodeNominatim } from '../utils/geo';

function haversineMeters(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const R = 6371000;
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export function useGeolocation() {
  const [status, setStatus] = useState<GpsStatus>({ kind: 'searching' });
  const [isRefreshing, setIsRefreshing] = useState(false);

  const lastGeocodeRef = useRef<{
    lat: number;
    lng: number;
    timeMs: number;
    address: string;
    locality: string;
    isPending: boolean;
  } | null>(null);

  const handlePosition = useCallback(
    async (pos: GeolocationPosition, forceGeocode = false) => {
      const { latitude, longitude, accuracy } = pos.coords;
      const now = Date.now();
      const prev = lastGeocodeRef.current;

      const moved = prev ? haversineMeters(prev.lat, prev.lng, latitude, longitude) : Infinity;
      const shouldGeocode =
        forceGeocode ||
        !prev ||
        moved >= 25 ||
        now - prev.timeMs >= 15000 ||
        (prev.isPending && navigator.onLine);

      let address = prev?.address ?? '';
      let locality = prev?.locality ?? '';
      let isPending = prev?.isPending ?? true;

      if (shouldGeocode) {
        const res = await reverseGeocodeNominatim(latitude, longitude);
        address = res.address;
        locality = res.locality;
        isPending = res.isPending;
        lastGeocodeRef.current = {
          lat: latitude,
          lng: longitude,
          timeMs: now,
          address,
          locality,
          isPending,
        };
      }

      setStatus({
        kind: 'ready',
        snapshot: {
          latitude,
          longitude,
          accuracyMeters: accuracy,
          timestampMs: pos.timestamp || now,
          address,
          locality,
          isAddressPending: isPending,
        },
      });
    },
    []
  );

  const handleGeoError = useCallback((err: GeolocationPositionError) => {
    if (err.code === err.PERMISSION_DENIED) {
      setStatus({ kind: 'denied', message: err.message });
    } else {
      setStatus({ kind: 'error', message: err.message });
    }
  }, []);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setStatus({ kind: 'error', message: 'Geolocation not supported' });
      return;
    }

    let watchId: number | null = null;
    try {
      watchId = navigator.geolocation.watchPosition(
        (pos) => {
          void handlePosition(pos);
        },
        handleGeoError,
        {
          enableHighAccuracy: true,
          maximumAge: 15000,
          timeout: 15000,
        }
      );
    } catch {
      setStatus({ kind: 'error', message: 'Geolocation unavailable' });
    }

    return () => {
      if (watchId !== null) {
        navigator.geolocation.clearWatch(watchId);
      }
    };
  }, [handlePosition, handleGeoError]);

  const refreshGps = useCallback(() => {
    if (!navigator.geolocation) return;
    setIsRefreshing(true);
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        await handlePosition(pos, true);
        setIsRefreshing(false);
      },
      (err) => {
        handleGeoError(err);
        setIsRefreshing(false);
      },
      {
        enableHighAccuracy: true,
        maximumAge: 0,
        timeout: 12000,
      }
    );
  }, [handlePosition, handleGeoError]);

  return { status, isRefreshing, refreshGps };
}
