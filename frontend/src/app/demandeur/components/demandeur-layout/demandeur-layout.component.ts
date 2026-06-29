// src/app/demandeur/components/demandeur-layout/demandeur-layout.component.ts
import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { TicketService, TicketStats } from '../../../features/tickets/ticket.service';

@Component({
  selector: 'app-demandeur-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './demandeur-layout.component.html',
  styleUrls: ['./demandeur-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DemandeurLayoutComponent implements OnDestroy {

  @ViewChild('profileRef') profileRef!: ElementRef;

  sidebarCollapsed = false;
  profileMenuOpen  = false;
  currentUser: any = null;
  currentPath      = '';
  profileModalOpen = false;

  stats: TicketStats = {
    total: 0, ouverts: 0, acceptes: 0,
    enCours: 0, traites: 0, refuses: 0,
    commandes: 0, incidents: 0, recuperations: 0,
  };

  private destroy$ = new Subject<void>();

  constructor(
    private authService: AuthService,
    private ticketSvc: TicketService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.currentUser = this.authService.getCurrentUser() ?? {
      prenom: 'Demandeur', nom: '', email: '', role: 'Demandeur'
    };

    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      takeUntil(this.destroy$)
    ).subscribe((e: any) => {
      this.currentPath = e.urlAfterRedirects;
      this.cdr.markForCheck();
    });

    this.loadStats();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  private loadStats(): void {
    this.ticketSvc.getStats().pipe(takeUntil(this.destroy$)).subscribe({
      next: (s) => { this.stats = s; this.cdr.markForCheck(); }
    });
  }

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
    this.profileMenuOpen = false;  // ferme le dropdown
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