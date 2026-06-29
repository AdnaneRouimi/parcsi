import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-gestionnaire-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './gestionnaire-layout.component.html',
  styleUrls: ['./gestionnaire-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GestionnaireLayoutComponent implements OnDestroy {

  @ViewChild('profileRef') profileRef!: ElementRef;

  sidebarCollapsed = false;
  profileMenuOpen  = false;
  currentUser: any = null;
  currentPath      = '';
  profileModalOpen = false;

  private destroy$ = new Subject<void>();

  constructor(
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.currentUser = this.authService.getCurrentUser() ?? {
      prenom: 'Gestionnaire', nom: '', email: '',
      role: 'Gestionnaire_parc', miniRole: 'Standard'
    };

    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      takeUntil(this.destroy$)
    ).subscribe((e: any) => {
      this.currentPath = e.urlAfterRedirects;
      this.cdr.markForCheck();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  toggleSidebar()     { this.sidebarCollapsed = !this.sidebarCollapsed; }
  toggleProfileMenu() { this.profileMenuOpen  = !this.profileMenuOpen;  }
  isActive(path: string): boolean { return this.currentPath.startsWith(path); }

  // ── Helpers miniRole ─────────────────────────────────────────
  get isApprobateurDepartement(): boolean {
    return this.currentUser?.miniRole === 'Approbateur_departement';
  }

  get isApprobateurDirection(): boolean {
    return this.currentUser?.miniRole === 'Approbateur_direction';
  }

  get hasApprovalAccess(): boolean {
    return this.isApprobateurDepartement || this.isApprobateurDirection;
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.profileRef && !this.profileRef.nativeElement.contains(event.target)) {
      this.profileMenuOpen = false;
      this.cdr.markForCheck();
    }
  }

  openProfile(): void {
    this.profileMenuOpen  = false;
    this.profileModalOpen = true;
    this.cdr.markForCheck();
  }

  closeProfile(): void {
    this.profileModalOpen = false;
    this.cdr.markForCheck();
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/auth/login']);
  }
}