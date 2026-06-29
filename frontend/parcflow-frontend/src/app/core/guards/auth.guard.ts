// src/app/core/guards/auth.guard.ts
import { inject } from '@angular/core';
import { CanActivateFn, Router, ActivatedRouteSnapshot } from '@angular/router';
import { AuthService } from '../services/auth.service';

export const AuthGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const authService = inject(AuthService);
  const router      = inject(Router);

  // 1. Non authentifié → login
  if (!authService.isAuthenticated()) {
    router.navigate(['/auth/login']);
    return false;
  }

  const user = authService.getCurrentUser();
  if (!user) {
    router.navigate(['/auth/login']);
    return false;
  }

  // 2. Vérification du rôle principal
  const allowedRoles: string[] = route.data?.['roles'] ?? [];
  if (allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
    router.navigate(['/auth/login']);
    return false;
  }

  // 3. Vérification du miniRole
  const allowedMiniRoles: string[] = route.data?.['miniRoles'] ?? [];
  if (allowedMiniRoles.length > 0) {
    //  user.miniRole peut être undefined → fallback sur 'Standard'
    const userMiniRole = user.miniRole ?? 'Standard';
    if (!allowedMiniRoles.includes(userMiniRole)) {
      router.navigate(['/gestionnaire/stats']);
      return false;
    }
  }

  return true;
};