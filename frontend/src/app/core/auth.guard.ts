import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './models';
import { AuthService } from './auth.service';

/** Allows the route only for logged-in users holding one of the given roles. */
export function roleGuard(...allowed: Role[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const role = auth.role();
    if (role === null) {
      return router.createUrlTree(['/login']);
    }
    if (allowed.includes(role)) {
      return true;
    }
    return router.createUrlTree([auth.homeFor(role)]);
  };
}
