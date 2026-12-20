import { Routes } from '@angular/router';
import { roleGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'fare' },
  {
    path: 'fare',
    title: 'Fare Estimator | Cab Service',
    loadComponent: () => import('./pages/fare-estimator.component').then((m) => m.FareEstimatorComponent),
  },
  {
    path: 'login',
    title: 'Sign in | Cab Service',
    loadComponent: () => import('./pages/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'customer',
    title: 'My Rides | Cab Service',
    canActivate: [roleGuard('CUSTOMER')],
    loadComponent: () => import('./pages/customer-dashboard.component').then((m) => m.CustomerDashboardComponent),
  },
  {
    path: 'dispatcher',
    title: 'Dispatch | Cab Service',
    canActivate: [roleGuard('DISPATCHER', 'ADMIN')],
    loadComponent: () => import('./pages/dispatcher-dashboard.component').then((m) => m.DispatcherDashboardComponent),
  },
  { path: '**', redirectTo: 'fare' },
];
