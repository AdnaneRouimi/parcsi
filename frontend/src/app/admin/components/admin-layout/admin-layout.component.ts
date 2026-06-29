// src/app/admin/components/admin-layout/admin-layout.component.ts
import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './admin-layout.component.html',
  styleUrls: ['./admin-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AdminLayoutComponent implements OnDestroy {

  @ViewChild('profileRef') profileRef!: ElementRef;

  sidebarCollapsed = false;
  profileMenuOpen  = false;
  today            = new Date();
  currentUser: any = null;
  profileModalOpen = false;

  // Pour highlight de la nav active
  currentPath = '';

  private destroy$ = new Subject<void>();

  // Liens de navigation
  readonly navLinks = [
    { path: '/admin/stats',        label: 'Tableau de bord', icon: 'dashboard' },
    { path: '/admin/utilisateurs', label: 'Utilisateurs',    icon: 'users'     },
    { path: '/admin/referentiels', label: 'Référentiels',    icon: 'refs'      },
    { path: '/admin/catalogues',    label: 'Catalogues',       icon: 'catalogues' },
    { path: '/admin/stocks',    label: 'Stocks',       icon: 'stocks' },  
  ];

  constructor(
    private authService: AuthService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.currentUser = this.authService.getCurrentUser() ?? {
      prenom: 'Admin', nom: 'ParcFlow', email: 'admin@parcflow.ma', role: 'Admin'
    };

    // Suivre la route active pour le highlight sidebar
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
  openProfile(): void {
    this.profileMenuOpen = false; 
    this.profileModalOpen = true;
    this.cdr.markForCheck();
  }

  closeProfile(): void {
    this.profileModalOpen = false;
    this.cdr.markForCheck();
  }

  isActive(path: string): boolean {
    return this.currentPath.startsWith(path);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (this.profileRef && !this.profileRef.nativeElement.contains(event.target)) {
      this.profileMenuOpen = false;
      this.cdr.markForCheck();
    }
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/auth/login']);
  }
}