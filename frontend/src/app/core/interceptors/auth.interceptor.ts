// interceptors/auth.interceptor.ts
import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  
  // Récupérer le token
  const token = authService.getToken();
  
  
  if (req.url.includes('/login')) {
    console.log(' Requête de login, pas de token ajouté');
    return next(req);
  }
  
  if (token && isApiCall(req.url)) {
    console.log(' Ajout du token à la requête:', req.url);
    console.log(' Token utilisé:', token.substring(0, 10) + '...');
    
    
    const authRequest = req.clone({
      headers: req.headers.set('Authorization', `Bearer ${token}`)
    });
    
    return next(authRequest);
  }
  
  return next(req);
};

function isApiCall(url: string): boolean {
  return url.includes('localhost:8080') || url.includes('/api/');
}