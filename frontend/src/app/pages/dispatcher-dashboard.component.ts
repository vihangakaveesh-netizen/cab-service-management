import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { forkJoin, timer } from 'rxjs';
import { ApiService } from '../core/api.service';
import { Booking, BookingStatus, Driver, errorMessage } from '../core/models';

const POLL_MS = 5000;

@Component({
  selector: 'app-dispatcher-dashboard',
  imports: [FormsModule, DatePipe, DecimalPipe],
  template: `
    <h1>Dispatch</h1>
    <p class="lead">Auto-dispatch to the nearest driver, assign manually, and move rides through their lifecycle.</p>

    <div class="row no-print" style="margin-bottom: 1rem">
      <label class="checkbox">
        <input type="checkbox" name="showAll" [ngModel]="showAll()" (ngModelChange)="showAll.set($event)" />
        Show completed and cancelled
      </label>
      <button class="btn ghost small" type="button" (click)="refresh()">Refresh</button>
    </div>

    @if (error()) {
      <div class="alert error" role="alert">{{ error() }}</div>
    }

    @if (loading()) {
      <div class="alert info" aria-live="polite">Loading bookings...</div>
    } @else if (visible().length === 0 && !error()) {
      <div class="alert info">No {{ showAll() ? '' : 'active ' }}bookings.</div>
    }

    @if (visible().length > 0) {
      <div class="card table-wrap">
        <table>
          <thead>
            <tr>
              <th scope="col">#</th>
              <th scope="col">Customer</th>
              <th scope="col">Vehicle</th>
              <th scope="col">Distance</th>
              <th scope="col">Fare (LKR)</th>
              <th scope="col">Status</th>
              <th scope="col">Driver</th>
              <th scope="col">Actions</th>
            </tr>
          </thead>
          <tbody>
            @for (b of visible(); track b.id) {
              <tr>
                <td>{{ b.id }}</td>
                <td>
                  {{ b.customerName }}<br />
                  <small class="muted">{{ b.createdAt | date: 'short' }}</small>
                </td>
                <td>{{ b.vehicleType }}</td>
                <td>{{ b.distanceKm | number: '1.1-2' }} km</td>
                <td>{{ b.fareLkr | number: '1.2-2' }}</td>
                <td><span [class]="'badge ' + b.status">{{ b.status }}</span></td>
                <td>{{ b.driver ? b.driver.name + ' (' + b.driver.plateNumber + ')' : 'Unassigned' }}</td>
                <td>
                  <div class="row">
                    @if (b.status === 'REQUESTED') {
                      <button class="btn small" type="button" [disabled]="busyId() === b.id" (click)="autoDispatch(b)">
                        Auto-dispatch
                      </button>
                      <select
                        class="driver-select"
                        [attr.aria-label]="'Driver for booking ' + b.id"
                        [ngModel]="selectedDriver()[b.id] || ''"
                        (ngModelChange)="selectDriver(b.id, $event)"
                        [ngModelOptions]="{ standalone: true }"
                      >
                        <option value="">Manual assign...</option>
                        @for (d of availableFor(b); track d.id) {
                          <option [value]="d.id">{{ d.name }} ({{ d.plateNumber }})</option>
                        }
                      </select>
                      <button
                        class="btn secondary small"
                        type="button"
                        [disabled]="busyId() === b.id || !selectedDriver()[b.id]"
                        (click)="assign(b)"
                      >
                        Assign
                      </button>
                    }
                    @if (nextStatus(b); as next) {
                      <button class="btn secondary small" type="button" [disabled]="busyId() === b.id" (click)="setStatus(b, next)">
                        {{ nextLabel(next) }}
                      </button>
                    }
                    @if (!isTerminal(b)) {
                      <button class="btn danger small" type="button" [disabled]="busyId() === b.id" (click)="setStatus(b, 'CANCELLED')">
                        Cancel
                      </button>
                    }
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }

    <section class="card">
      <h2>Drivers</h2>
      @if (drivers().length === 0) {
        <p class="muted">No drivers loaded.</p>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th scope="col">Name</th>
                <th scope="col">Vehicle</th>
                <th scope="col">Plate</th>
                <th scope="col">Location</th>
                <th scope="col">Availability</th>
              </tr>
            </thead>
            <tbody>
              @for (d of drivers(); track d.id) {
                <tr>
                  <td>{{ d.name }}</td>
                  <td>{{ d.vehicleType }}</td>
                  <td>{{ d.plateNumber }}</td>
                  <td>{{ d.latitude | number: '1.4-4' }}, {{ d.longitude | number: '1.4-4' }}</td>
                  <td>{{ d.available ? 'Available' : 'On a ride' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
})
export class DispatcherDashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly bookings = signal<Booking[]>([]);
  readonly drivers = signal<Driver[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly busyId = signal<number | null>(null);
  readonly showAll = signal(false);
  readonly selectedDriver = signal<Record<number, string>>({});

  readonly visible = computed(() =>
    this.bookings().filter((b) => this.showAll() || (b.status !== 'COMPLETED' && b.status !== 'CANCELLED')),
  );

  ngOnInit(): void {
    timer(0, POLL_MS)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.refresh());
  }

  refresh(): void {
    forkJoin({ bookings: this.api.listBookings(), drivers: this.api.listDrivers() }).subscribe({
      next: ({ bookings, drivers }) => {
        this.bookings.set([...bookings].sort((a, b) => b.id - a.id));
        this.drivers.set(drivers);
        this.error.set('');
        this.loading.set(false);
      },
      error: (e: unknown) => {
        this.error.set(errorMessage(e, 'Could not load dispatch data.'));
        this.loading.set(false);
      },
    });
  }

  availableFor(b: Booking): Driver[] {
    return this.drivers().filter((d) => d.available && d.vehicleType === b.vehicleType);
  }

  selectDriver(bookingId: number, value: string): void {
    this.selectedDriver.update((m) => ({ ...m, [bookingId]: value }));
  }

  autoDispatch(b: Booking): void {
    this.run(b.id, this.api.dispatchBooking(b.id));
  }

  assign(b: Booking): void {
    const driverId = Number(this.selectedDriver()[b.id]);
    if (!driverId) {
      return;
    }
    this.run(b.id, this.api.assignDriver(b.id, driverId));
  }

  setStatus(b: Booking, status: BookingStatus): void {
    this.run(b.id, this.api.updateStatus(b.id, status));
  }

  nextStatus(b: Booking): BookingStatus | null {
    if (b.status === 'ASSIGNED') {
      return 'IN_PROGRESS';
    }
    if (b.status === 'IN_PROGRESS') {
      return 'COMPLETED';
    }
    return null;
  }

  nextLabel(s: BookingStatus): string {
    return s === 'IN_PROGRESS' ? 'Start ride' : 'Complete ride';
  }

  isTerminal(b: Booking): boolean {
    return b.status === 'COMPLETED' || b.status === 'CANCELLED';
  }

  private run(id: number, request: ReturnType<ApiService['dispatchBooking']>): void {
    this.busyId.set(id);
    this.error.set('');
    request.subscribe({
      next: () => {
        this.busyId.set(null);
        this.refresh();
      },
      error: (e: unknown) => {
        this.busyId.set(null);
        this.error.set(errorMessage(e, 'Action failed.'));
      },
    });
  }
}
