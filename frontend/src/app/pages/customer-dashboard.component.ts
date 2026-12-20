import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { Booking, PLACES, STATUS_FLOW, VEHICLE_TYPES, errorMessage } from '../core/models';

const POLL_MS = 5000;

@Component({
  selector: 'app-customer-dashboard',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <h1>My rides</h1>
    <p class="lead">Request a ride. The nearest available driver is assigned automatically.</p>

    <form class="card no-print" (ngSubmit)="request()" #f="ngForm">
      <h2>Request a ride</h2>
      <div class="grid">
        <div class="field">
          <label for="pickupPlace">Pickup (quick pick)</label>
          <select id="pickupPlace" name="pickupPlace" [ngModel]="pickupPlace" (ngModelChange)="pickPickup($event)">
            <option value="">Custom coordinates</option>
            @for (p of places; track p.name) {
              <option [value]="p.name">{{ p.name }}</option>
            }
          </select>
        </div>
        <div class="field">
          <label for="dropoffPlace">Drop-off (quick pick)</label>
          <select id="dropoffPlace" name="dropoffPlace" [ngModel]="dropoffPlace" (ngModelChange)="pickDropoff($event)">
            <option value="">Custom coordinates</option>
            @for (p of places; track p.name) {
              <option [value]="p.name">{{ p.name }}</option>
            }
          </select>
        </div>
      </div>
      <div class="grid">
        <div class="field">
          <label for="pickupLat">Pickup latitude</label>
          <input id="pickupLat" name="pickupLat" type="number" step="any" min="-90" max="90" required [(ngModel)]="pickupLat" />
        </div>
        <div class="field">
          <label for="pickupLng">Pickup longitude</label>
          <input id="pickupLng" name="pickupLng" type="number" step="any" min="-180" max="180" required [(ngModel)]="pickupLng" />
        </div>
        <div class="field">
          <label for="dropoffLat">Drop-off latitude</label>
          <input id="dropoffLat" name="dropoffLat" type="number" step="any" min="-90" max="90" required [(ngModel)]="dropoffLat" />
        </div>
        <div class="field">
          <label for="dropoffLng">Drop-off longitude</label>
          <input id="dropoffLng" name="dropoffLng" type="number" step="any" min="-180" max="180" required [(ngModel)]="dropoffLng" />
        </div>
        <div class="field">
          <label for="vehicleType">Vehicle type</label>
          <select id="vehicleType" name="vehicleType" [(ngModel)]="vehicleType">
            @for (v of vehicles; track v) {
              <option [value]="v">{{ v }}</option>
            }
          </select>
        </div>
      </div>
      <label class="checkbox field">
        <input type="checkbox" name="peak" [(ngModel)]="peak" />
        Peak hours (+25%)
      </label>
      <button class="btn" type="submit" [disabled]="submitting() || !f.valid">
        {{ submitting() ? 'Requesting...' : 'Request ride' }}
      </button>
      @if (formError()) {
        <div class="alert error" role="alert">{{ formError() }}</div>
      }
    </form>

    @if (listError()) {
      <div class="alert error" role="alert">{{ listError() }}</div>
    }

    @if (loading()) {
      <div class="alert info" aria-live="polite">Loading your rides...</div>
    } @else if (bookings().length === 0 && !listError()) {
      <div class="alert info">No rides yet. Request your first ride above.</div>
    }

    @for (b of bookings(); track b.id) {
      <article class="card">
        <div class="row" style="justify-content: space-between">
          <h2>Ride #{{ b.id }}</h2>
          <span [class]="'badge ' + b.status">{{ b.status }}</span>
        </div>

        <ol class="tracker" [class.cancelled]="b.status === 'CANCELLED'" aria-label="Booking progress">
          @for (s of flow; track s) {
            <li [class.done]="isDone(b, s)" [class.current]="b.status === s">{{ label(s) }}</li>
          }
        </ol>

        <p class="muted">
          {{ b.vehicleType }}, {{ b.distanceKm | number: '1.1-2' }} km, requested {{ b.createdAt | date: 'medium' }}
        </p>
        @if (b.driver; as d) {
          <p>Driver: <strong>{{ d.name }}</strong> ({{ d.vehicleType }}, {{ d.plateNumber }})</p>
        } @else if (b.status === 'REQUESTED') {
          <p class="muted">Waiting for a driver to be assigned.</p>
        }
        <p>Fare: <strong>{{ b.fareLkr | number: '1.2-2' }} {{ b.currency }}</strong></p>

        <div class="row no-print">
          @if (b.status === 'COMPLETED') {
            <button class="btn secondary small" type="button" (click)="toggleReceipt(b.id)">
              {{ receiptId() === b.id ? 'Hide receipt' : 'View receipt' }}
            </button>
          }
          @if (b.status === 'REQUESTED' || b.status === 'ASSIGNED') {
            <button class="btn danger small" type="button" [disabled]="busyId() === b.id" (click)="cancel(b)">
              Cancel ride
            </button>
          }
        </div>

        @if (receiptId() === b.id) {
          <section class="card" aria-label="Receipt">
            <h2>Receipt</h2>
            <table>
              <tbody>
                <tr><th scope="row">Booking</th><td>#{{ b.id }}</td></tr>
                <tr><th scope="row">Customer</th><td>{{ b.customerName }} ({{ b.customerEmail }})</td></tr>
                <tr><th scope="row">Vehicle</th><td>{{ b.vehicleType }}</td></tr>
                <tr><th scope="row">Driver</th><td>{{ b.driver ? b.driver.name + ' (' + b.driver.plateNumber + ')' : 'n/a' }}</td></tr>
                <tr>
                  <th scope="row">Pickup</th>
                  <td>{{ b.pickupLat | number: '1.4-4' }}, {{ b.pickupLng | number: '1.4-4' }}</td>
                </tr>
                <tr>
                  <th scope="row">Drop-off</th>
                  <td>{{ b.dropoffLat | number: '1.4-4' }}, {{ b.dropoffLng | number: '1.4-4' }}</td>
                </tr>
                <tr><th scope="row">Distance</th><td>{{ b.distanceKm | number: '1.1-2' }} km</td></tr>
                <tr><th scope="row">Completed</th><td>{{ b.updatedAt | date: 'medium' }}</td></tr>
                <tr><th scope="row">Total</th><td><strong>{{ b.fareLkr | number: '1.2-2' }} {{ b.currency }}</strong></td></tr>
              </tbody>
            </table>
            <button class="btn ghost small no-print" type="button" (click)="print()">Print</button>
          </section>
        }
      </article>
    }
  `,
})
export class CustomerDashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly places = PLACES;
  readonly vehicles = VEHICLE_TYPES;
  readonly flow = STATUS_FLOW;

  pickupPlace = PLACES[0].name;
  dropoffPlace = PLACES[3].name;
  pickupLat: number = PLACES[0].lat;
  pickupLng: number = PLACES[0].lng;
  dropoffLat: number = PLACES[3].lat;
  dropoffLng: number = PLACES[3].lng;
  vehicleType: string = 'Car';
  peak = false;

  readonly bookings = signal<Booking[]>([]);
  readonly loading = signal(true);
  readonly submitting = signal(false);
  readonly busyId = signal<number | null>(null);
  readonly receiptId = signal<number | null>(null);
  readonly formError = signal('');
  readonly listError = signal('');

  ngOnInit(): void {
    timer(0, POLL_MS)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.refresh());
  }

  pickPickup(name: string): void {
    this.pickupPlace = name;
    const p = PLACES.find((x) => x.name === name);
    if (p) {
      this.pickupLat = p.lat;
      this.pickupLng = p.lng;
    }
  }

  pickDropoff(name: string): void {
    this.dropoffPlace = name;
    const p = PLACES.find((x) => x.name === name);
    if (p) {
      this.dropoffLat = p.lat;
      this.dropoffLng = p.lng;
    }
  }

  request(): void {
    this.submitting.set(true);
    this.formError.set('');
    this.api
      .createBooking({
        vehicleType: this.vehicleType,
        pickupLat: this.pickupLat,
        pickupLng: this.pickupLng,
        dropoffLat: this.dropoffLat,
        dropoffLng: this.dropoffLng,
        peak: this.peak,
      })
      .subscribe({
        next: () => {
          this.submitting.set(false);
          this.refresh();
        },
        error: (e: unknown) => {
          this.submitting.set(false);
          this.formError.set(errorMessage(e, 'Could not create the booking.'));
        },
      });
  }

  cancel(b: Booking): void {
    this.busyId.set(b.id);
    this.api.updateStatus(b.id, 'CANCELLED').subscribe({
      next: () => {
        this.busyId.set(null);
        this.refresh();
      },
      error: (e: unknown) => {
        this.busyId.set(null);
        this.listError.set(errorMessage(e, 'Could not cancel the ride.'));
      },
    });
  }

  toggleReceipt(id: number): void {
    this.receiptId.set(this.receiptId() === id ? null : id);
  }

  print(): void {
    window.print();
  }

  isDone(b: Booking, step: (typeof STATUS_FLOW)[number]): boolean {
    if (b.status === 'CANCELLED') {
      return false;
    }
    return STATUS_FLOW.indexOf(b.status) >= STATUS_FLOW.indexOf(step);
  }

  label(s: string): string {
    return s.replace('_', ' ');
  }

  private refresh(): void {
    this.api.listBookings().subscribe({
      next: (list) => {
        this.listError.set('');
        this.bookings.set([...list].sort((a, b) => b.id - a.id));
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.listError.set(errorMessage(e, 'Could not load your rides.'));
        this.loading.set(false);
      },
    });
  }
}
