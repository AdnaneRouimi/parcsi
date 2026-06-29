// src/app/core/services/auth.service.ts
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, BehaviorSubject, throwError } from 'rxjs';
import { map, catchError, tap } from 'rxjs/operators';
import { MessageService } from 'primeng/api';
import { environment } from '../../../environments/environment';
import {
  LoginRequest, LoginResponse, RefreshTokenResponse, User
} from '../../features/auth/auth.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API_URL = `${environment.apiUrl}/auth`;
  private currentUserSubject = new BehaviorSubject<User | null>(null);
  public currentUser$ = this.currentUserSubject.asObservable();

  private tokenExpirationTimer: any;
  private inactivityTimer: any;
  private lastActivityTime: Date = new Date();

  private readonly TOKEN_KEY          = 'access_token';
  private readonly USER_KEY           = 'current_user';
  private readonly INACTIVITY_TIMEOUT = 30 * 60 * 1000;
  private readonly TOKEN_WARNING_TIME = 10 * 60 * 1000;

  constructor(
    private http: HttpClient,
    private router: Router,
    private messageService: MessageService
  ) {
    this.loadStoredUser();
    this.initActivityListeners();
  }

   
  login(credentials: LoginRequest): Observable<LoginResponse> {
    console.log('Tentative de login avec :', credentials);
    return this.http
      .post<LoginResponse>(`${this.API_URL}/login`, credentials)
      .pipe(
        tap(response => this.handleLoginResponse(response))
        
      );
      
  }

  logout(redirectToLogin = true): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
    sessionStorage.clear();
    this.currentUserSubject.next(null);
    this.clearTimers();
    if (redirectToLogin) this.router.navigate(['/auth/login']);
  }

  refreshToken(): Observable<string> {
    const oldToken = this.getToken();
    return this.http
      .post<RefreshTokenResponse>(`${this.API_URL}/refresh-token`, { token: oldToken })
      .pipe(
        tap(r => localStorage.setItem(this.TOKEN_KEY, r.token)),
        map(r => r.token)
      );
  }

  private handleLoginResponse(response: LoginResponse): void {
    localStorage.setItem(this.TOKEN_KEY, response.token);
    const user: User = response.user;
    localStorage.setItem(this.USER_KEY, JSON.stringify(user));
    this.currentUserSubject.next(user);
    this.startTokenExpirationTimer();
    this.resetInactivityTimer();
  }

  getToken(): string | null { return localStorage.getItem(this.TOKEN_KEY); }

  isAuthenticated(): boolean {
    const token = this.getToken();
    if (!token) return false;
    try {
      const payload = this.decodeToken(token);
      return payload.exp > Date.now() / 1000;
    } catch { return false; }
  }

  private decodeToken(token: string): any {
    try { return JSON.parse(atob(token.split('.')[1])); }
    catch { throw new Error('Token invalide'); }
  }

  getTokenExpiration(): Date | null {
    const token = this.getToken();
    if (!token) return null;
    try { return new Date(this.decodeToken(token).exp * 1000); }
    catch { return null; }
  }

  getTimeUntilExpiration(): { minutes: number; seconds: number; totalMs: number } {
    const exp = this.getTokenExpiration();
    if (!exp) return { minutes: 0, seconds: 0, totalMs: 0 };
    const remaining = exp.getTime() - Date.now();
    if (remaining <= 0) return { minutes: 0, seconds: 0, totalMs: 0 };
    return { totalMs: remaining, minutes: Math.floor(remaining / 60000), seconds: Math.floor((remaining % 60000) / 1000) };
  }

  private startTokenExpirationTimer(): void {
    this.clearTokenTimer();
    const remaining = this.getTimeUntilExpiration();
    if (remaining.totalMs <= 0) return;
    const timeUntilWarning = remaining.totalMs - this.TOKEN_WARNING_TIME;
    if (timeUntilWarning > 0) {
      this.tokenExpirationTimer = setTimeout(() => this.showExpirationWarning(), timeUntilWarning);
    }
    setTimeout(() => { if (this.isAuthenticated()) this.handleTokenExpired(); }, remaining.totalMs);
  }

  private showExpirationWarning(): void {
    const { minutes } = this.getTimeUntilExpiration();
    this.messageService.add({ severity: 'warn', summary: 'Session bientôt expirée', detail: `Votre session expire dans ${minutes} minutes.`, life: 10000 });
    window.dispatchEvent(new CustomEvent('session-expiring'));
  }

  private handleTokenExpired(): void {
    this.messageService.add({ severity: 'error', summary: 'Session expirée', detail: 'Veuillez vous reconnecter.', life: 5000 });
    this.logout(true);
  }

  private clearTokenTimer(): void { if (this.tokenExpirationTimer) clearTimeout(this.tokenExpirationTimer); }

  private initActivityListeners(): void {
    if (typeof document === 'undefined') return;
    ['mousedown', 'keydown', 'scroll', 'touchstart', 'click'].forEach(ev =>
      document.addEventListener(ev, () => this.onUserActivity(), { passive: true })
    );
  }

  private onUserActivity(): void {
    if (!this.isAuthenticated()) return;
    this.lastActivityTime = new Date();
    this.resetInactivityTimer();
  }

  private resetInactivityTimer(): void {
    this.clearInactivityTimer();
    this.inactivityTimer = setTimeout(() => this.handleInactivityTimeout(), this.INACTIVITY_TIMEOUT);
  }

  private handleInactivityTimeout(): void {
    if (!this.isAuthenticated()) return;
    const minutes = Math.round((Date.now() - this.lastActivityTime.getTime()) / 60000);
    this.messageService.add({ severity: 'warn', summary: 'Déconnexion pour inactivité', detail: `Inactif depuis ${minutes} min. Vous avez été déconnecté.`, life: 5000 });
    this.logout(true);
  }

  private clearInactivityTimer(): void { if (this.inactivityTimer) clearTimeout(this.inactivityTimer); }
  private clearTimers(): void { this.clearTokenTimer(); this.clearInactivityTimer(); }

  private loadStoredUser(): void {
    const stored = localStorage.getItem(this.USER_KEY);
    if (stored && this.isAuthenticated()) {
      this.currentUserSubject.next(JSON.parse(stored) as User);
      this.startTokenExpirationTimer();
      this.resetInactivityTimer();
    }
  }

  getCurrentUser(): User | null { return this.currentUserSubject.value; }
  hasRole(role: string): boolean {const user = this.getCurrentUser();if (!user) return false;return user.role === role;}
  isAdmin(): boolean { return this.hasRole('ADMIN'); }
  notifyHttpActivity(): void { this.onUserActivity(); }
}