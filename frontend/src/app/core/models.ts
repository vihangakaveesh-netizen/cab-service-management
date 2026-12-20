export type Role = 'CUSTOMER' | 'DISPATCHER' | 'ADMIN';

export type BookingStatus = 'REQUESTED' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

export const VEHICLE_TYPES = ['Car', 'Bike', 'TukTuk', 'Van'] as const;
export type VehicleType = (typeof VEHICLE_TYPES)[number];

export const STATUS_FLOW: readonly BookingStatus[] = ['REQUESTED', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED'];

export interface AuthResponse {
  token: string;
  email: string;
  fullName: string;
  role: Role;
}

export interface Session {
  token: string;
  email: string;
  fullName: string;
  role: Role;
}

export interface FareQuote {
  vehicleType: string;
  distanceKm: number;
  peakHours: boolean;
  baseFareLkr: number;
  perKmRateLkr: number;
  totalFareLkr: number;
  currency: string;
}

export interface Driver {
  id: number;
  name: string;
  vehicleType: string;
  plateNumber: string;
  latitude: number;
  longitude: number;
  available: boolean;
}

export interface Booking {
  id: number;
  status: BookingStatus;
  customerEmail: string;
  customerName: string;
  vehicleType: string;
  pickupLat: number;
  pickupLng: number;
  dropoffLat: number;
  dropoffLng: number;
  distanceKm: number;
  fareLkr: number;
  currency: string;
  driver: Driver | null;
  createdAt: string;
  updatedAt: string;
}

export interface BookingRequest {
  vehicleType: string;
  pickupLat: number;
  pickupLng: number;
  dropoffLat: number;
  dropoffLng: number;
  peak: boolean;
}

export interface Place {
  name: string;
  lat: number;
  lng: number;
}

/** Sample Colombo-area locations for one-click booking demos. */
export const PLACES: readonly Place[] = [
  { name: 'Colombo Fort', lat: 6.9344, lng: 79.8428 },
  { name: 'Galle Face Green', lat: 6.9271, lng: 79.8454 },
  { name: 'Bambalapitiya', lat: 6.8895, lng: 79.8553 },
  { name: 'Mount Lavinia', lat: 6.8389, lng: 79.8653 },
  { name: 'Nugegoda', lat: 6.8649, lng: 79.8997 },
  { name: 'Rajagiriya', lat: 6.9108, lng: 79.8878 },
];

export function errorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  const e = err as { status?: number; error?: { error?: unknown } | string } | null;
  if (e && e.status === 0) {
    return 'Cannot reach the server. It may be cold-starting on the free tier; retry in about 30 seconds.';
  }
  if (e && typeof e.error === 'object' && e.error && typeof e.error.error === 'string') {
    return e.error.error;
  }
  if (e && typeof e.error === 'string') {
    const fault = /<faultstring>([^<]*)<\/faultstring>/.exec(e.error);
    if (fault?.[1]) {
      return fault[1];
    }
  }
  return fallback;
}
