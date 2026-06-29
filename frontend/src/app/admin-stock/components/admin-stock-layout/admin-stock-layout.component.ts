// src/app/admin-stock/components/admin-stock-layout/admin-stock-layout.component.ts
import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-admin-stock-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './admin-stock-layout.component.html',
  styleUrls: ['./admin-stock-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AdminStockLayoutComponent implements OnDestroy {

  @ViewChild('profileRef') profileRef!: ElementRef;

  sidebarCollapsed = false;
  profileMenuOpen  = false;
  currentUser: any = null;
  currentPath      = '';
  profileModalOpen = false;

  private destroy$ = new Subject<void>();

  // ← Même liens que Admin SAUF utilisateurs
  readonly navLinks = [
    { path: '/admin-stock/stats',       label: 'Tableau de bord', icon: 'dashboard'  },
    { path: '/admin-stock/referentiels', label: 'Référentiels',   icon: 'refs'       },
    { path: '/admin-stock/catalogues',   label: 'Catalogues',     icon: 'catalogues' },
    { path: '/admin-stock/stocks',       label: 'Stocks',         icon: 'stocks'     },
  ];

  constructor(
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.currentUser = this.authService.getCurrentUser();

    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      takeUntil(this.destroy$)
    ).subscribe((e: any) => {
      this.currentPath = e.urlAfterRedirects;
      this.cdr.markForCheck();
    });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  toggleSidebar()     { this.sidebarCollapsed = !this.sidebarCollapsed; }
  toggleProfileMenu() { this.profileMenuOpen  = !this.profileMenuOpen;  }
  isActive(path: string): boolean { return this.currentPath.startsWith(path); }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.profileRef && !this.profileRef.nativeElement.contains(event.target)) {
      this.profileMenuOpen = false;
      this.cdr.markForCheck();
    }
  }
  openProfile(): void {
    this.profileMenuOpen = false;  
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