// src/app/agent-securite/components/agent-securite-layout/agent-securite-layout.component.ts
import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-agent-securite-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './agent-securite-layout.component.html',
  styleUrls: ['./agent-securite-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AgentSecuriteLayoutComponent implements OnDestroy {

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
      prenom: 'Agent', nom: '', email: '', role: 'Agent_Securite'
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

  toggleSidebar():     void { this.sidebarCollapsed = !this.sidebarCollapsed; this.cdr.markForCheck(); }
  toggleProfileMenu(): void { this.profileMenuOpen  = !this.profileMenuOpen;  this.cdr.markForCheck(); }

  isActive(path: string): boolean { return this.currentPath.includes(path); }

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