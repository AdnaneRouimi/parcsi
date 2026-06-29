// features/auth/login/login.component.ts
import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';

import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { PasswordModule } from 'primeng/password';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { RippleModule } from 'primeng/ripple';

import { AuthService } from '../../../core/services/auth.service';
import { LoginRequest } from '../auth.models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterModule,
    ButtonModule,
    InputTextModule,
    PasswordModule,
    ProgressSpinnerModule,
    RippleModule,
  ],
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss']
})
export class LoginComponent implements OnInit, OnDestroy {
  loginForm!: FormGroup;
  loading = false;
  serverError = '';
  currentYear = new Date().getFullYear();
  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.loginForm = this.fb.group({
      email:    ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
    });
  }

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.redirectByRole();
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  get emailControl()    { return this.loginForm?.get('email'); }
  get passwordControl() { return this.loginForm?.get('password'); }

  get emailError(): string {
    const ctrl = this.emailControl;
    if (!ctrl?.errors || !ctrl.touched) return '';
    if (ctrl.errors['required']) return 'Email requis';
    if (ctrl.errors['email'])    return "Format d'email invalide";
    return '';
  }

  get passwordError(): string {
    const ctrl = this.passwordControl;
    if (!ctrl?.errors || !ctrl.touched) return '';
    if (ctrl.errors['required'])  return 'Mot de passe requis';
    if (ctrl.errors['minlength']) return 'Minimum 6 caractères';
    return '';
  }

  onSubmit(): void {
    this.serverError = '';

    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.loading = true;
    this.cdr.detectChanges();

    const credentials: LoginRequest = {
      email:    this.loginForm.value.email.trim().toLowerCase(),
      password: this.loginForm.value.password
    };

    this.authService.login(credentials)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.loading = false;
          this.cdr.detectChanges();
          this.redirectByRole();
        },
        error: (err) => {
          this.loading = false;

          if (err.status === 401) {
            this.serverError = 'Email ou mot de passe incorrect.';
          } else if (err.status === 403) {
            this.serverError = err.error?.error ?? "Compte inactif ou bloqué. Contactez l'administrateur.";
          } else if (err.status === 0) {
            this.serverError = 'Serveur indisponible. Vérifiez votre connexion.';
          } else {
            this.serverError = 'Une erreur est survenue. Veuillez réessayer.';
          }

          this.cdr.detectChanges();
        }
      });
  }

  private redirectByRole(): void {
    const user = this.authService.getCurrentUser();
    if (!user) { this.router.navigate(['/auth/login']); return; }

    switch (user.role) {
      case 'Admin':
        this.router.navigate(['/admin']);
        break;

      case 'Admin_stock':
        this.router.navigate(['/admin-stock']);
        break;

      case 'Gestionnaire_parc':
        this.router.navigate(['/gestionnaire']);
        break;

      case 'Demandeur':
        this.router.navigate(['/demandeur']);
        break;

      case 'Correspondant_informatique':
          this.router.navigate(['/correspondant']);
        break;

      case 'Prestataire':
        this.router.navigate(['/prestataire']);
        break;

      case 'Agent_Securite':
        this.router.navigate(['/agent-securite']);
        break;

      default:
        this.router.navigate(['/auth/login']);
        break;
    }
  }
}