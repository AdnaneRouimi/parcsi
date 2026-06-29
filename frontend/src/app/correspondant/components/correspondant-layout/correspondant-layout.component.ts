// correspondant-layout.component.ts
import {
  Component, OnDestroy, HostListener, ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, NavigationEnd } from '@angular/router';
import { Subject, takeUntil, filter } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-correspondant-layout',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './correspondant-layout.component.html',
  styleUrls: ['./correspondant-layout.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantLayoutComponent implements OnDestroy {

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
      prenom: 'Correspondant', nom: '', email: '', role: 'Correspondant_informatique'
    };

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