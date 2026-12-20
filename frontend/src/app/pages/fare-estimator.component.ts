import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { FareQuote, VEHICLE_TYPES, errorMessage } from '../core/models';

interface SoapResult {
  requestXml: string;
  responseXml: string;
  totalFareLkr: number;
  currency: string;
}

@Component({
  selector: 'app-fare-estimator',
  imports: [FormsModule],
  template: `
    <h1>Live fare estimator</h1>
    <p class="lead">
      Public, no sign-in needed. The same quote is available through the REST and SOAP 1.1 contracts.
    </p>

    <form class="card" (ngSubmit)="estimate()" #f="ngForm">
      <div class="grid">
        <div class="field">
          <label for="vehicle">Vehicle type</label>
          <select id="vehicle" name="vehicle" [(ngModel)]="vehicleType">
            @for (v of vehicles; track v) {
              <option [value]="v">{{ v }}</option>
            }
          </select>
        </div>
        <div class="field">
          <label for="distance">Distance (km)</label>
          <input
            id="distance"
            name="distance"
            type="number"
            min="0.1"
            step="0.1"
            required
            [(ngModel)]="distanceKm"
          />
        </div>
      </div>
      <label class="checkbox field">
        <input type="checkbox" name="peak" [(ngModel)]="peak" />
        Peak hours (+25%)
      </label>
      <div class="row">
        <button class="btn" type="submit" [disabled]="loading() || !f.valid">
          {{ loading() ? 'Calculating...' : 'Get quote (REST + SOAP)' }}
        </button>
      </div>
      @if (error()) {
        <div class="alert error" role="alert">{{ error() }}</div>
      }
    </form>

    @if (loading()) {
      <div class="alert info" aria-live="polite">Contacting the API. The free-tier server may take up to 30 seconds to wake up.</div>
    }

    @if (rest() || soap()) {
      <div class="grid">
        @if (rest(); as r) {
          <section class="card" aria-label="REST quote">
            <h2>REST <small class="muted">GET /api/v1/fare</small></h2>
            <div class="big-number">{{ r.totalFareLkr }} {{ r.currency }}</div>
            <p class="muted">
              Base {{ r.baseFareLkr }} + {{ r.perKmRateLkr }}/km x {{ r.distanceKm }} km{{ r.peakHours ? ', peak x1.25' : '' }}
            </p>
          </section>
        }
        @if (soap(); as s) {
          <section class="card" aria-label="SOAP quote">
            <h2>SOAP 1.1 <small class="muted">POST /soap/fare</small></h2>
            <div class="big-number">{{ s.totalFareLkr }} {{ s.currency }}</div>
            <details>
              <summary>View XML exchange</summary>
              <pre>{{ s.requestXml }}</pre>
              <pre>{{ s.responseXml }}</pre>
            </details>
          </section>
        }
      </div>
    }
  `,
})
export class FareEstimatorComponent {
  private readonly api = inject(ApiService);

  readonly vehicles = VEHICLE_TYPES;
  vehicleType: string = 'Car';
  distanceKm = 12.5;
  peak = false;

  readonly loading = signal(false);
  readonly error = signal('');
  readonly rest = signal<FareQuote | null>(null);
  readonly soap = signal<SoapResult | null>(null);

  estimate(): void {
    if (!(this.distanceKm > 0)) {
      this.error.set('Distance must be greater than 0.');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.rest.set(null);
    this.soap.set(null);

    let pending = 2;
    const done = () => {
      pending -= 1;
      if (pending === 0) {
        this.loading.set(false);
      }
    };

    this.api.restFare(this.vehicleType, this.distanceKm, this.peak).subscribe({
      next: (q) => this.rest.set(q),
      error: (e: unknown) => {
        this.error.set(errorMessage(e));
        done();
      },
      complete: done,
    });

    this.api.soapFare(this.vehicleType, this.distanceKm, this.peak).subscribe({
      next: (r) => this.soap.set(r),
      error: (e: unknown) => {
        this.error.set(errorMessage(e));
        done();
      },
      complete: done,
    });
  }
}
