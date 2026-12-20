import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../environments/environment';
import { Booking, BookingRequest, BookingStatus, Driver, FareQuote } from './models';

const SOAP_NS = 'http://cabservice.com/soap/fare';
const SOAP_ENV = 'http://schemas.xmlsoap.org/soap/envelope/';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/api/v1`;

  /** Public REST fare quote (GET /api/v1/fare). */
  restFare(vehicleType: string, distanceKm: number, peak: boolean): Observable<FareQuote> {
    const params = new HttpParams()
      .set('vehicleType', vehicleType)
      .set('distanceKm', String(distanceKm))
      .set('peak', String(peak));
    return this.http.get<FareQuote>(`${this.api}/fare`, { params });
  }

  /** Public SOAP 1.1 fare quote (POST /soap/fare). Returns the raw XML exchange and parsed total. */
  soapFare(
    vehicleType: string,
    distanceKm: number,
    peak: boolean,
  ): Observable<{ requestXml: string; responseXml: string; totalFareLkr: number; currency: string }> {
    const requestXml =
      `<soapenv:Envelope xmlns:soapenv="${SOAP_ENV}" xmlns:tns="${SOAP_NS}">` +
      '<soapenv:Body><tns:FareQuoteRequest>' +
      `<vehicleType>${escapeXml(vehicleType)}</vehicleType>` +
      `<distanceKm>${Number(distanceKm)}</distanceKm>` +
      `<peak>${peak ? 'true' : 'false'}</peak>` +
      '</tns:FareQuoteRequest></soapenv:Body></soapenv:Envelope>';

    const headers = new HttpHeaders({ 'Content-Type': 'text/xml; charset=utf-8' });
    return this.http
      .post(`${environment.apiUrl}/soap/fare`, requestXml, { headers, responseType: 'text' })
      .pipe(
        map((responseXml) => {
          const doc = new DOMParser().parseFromString(responseXml, 'text/xml');
          const total = doc.getElementsByTagName('totalFareLkr')[0]?.textContent ?? '';
          const currency = doc.getElementsByTagName('currency')[0]?.textContent ?? 'LKR';
          const totalFareLkr = Number(total);
          if (!total || Number.isNaN(totalFareLkr)) {
            const fault = doc.getElementsByTagName('faultstring')[0]?.textContent;
            throw { status: 400, error: { error: fault ?? 'Unexpected SOAP response' } };
          }
          return { requestXml, responseXml, totalFareLkr, currency };
        }),
      );
  }

  listBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${this.api}/bookings`);
  }

  getBooking(id: number): Observable<Booking> {
    return this.http.get<Booking>(`${this.api}/bookings/${id}`);
  }

  createBooking(request: BookingRequest): Observable<Booking> {
    return this.http.post<Booking>(`${this.api}/bookings`, request);
  }

  dispatchBooking(id: number): Observable<Booking> {
    return this.http.post<Booking>(`${this.api}/bookings/${id}/dispatch`, {});
  }

  assignDriver(id: number, driverId: number): Observable<Booking> {
    return this.http.post<Booking>(`${this.api}/bookings/${id}/assign`, { driverId });
  }

  updateStatus(id: number, status: BookingStatus): Observable<Booking> {
    return this.http.patch<Booking>(`${this.api}/bookings/${id}/status`, { status });
  }

  listDrivers(): Observable<Driver[]> {
    return this.http.get<Driver[]>(`${this.api}/drivers`);
  }
}

function escapeXml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}
