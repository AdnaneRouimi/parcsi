// src/app/correspondant-site/components/correspondant-source-recuperations/correspondant-source-recuperations.component.ts

import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule }  from '@angular/common';
import { FormsModule }   from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import {
  RecuperationService, RecuperationDTO, PageResponse
} from '../../../features/recuperations/recuperation.service';
import { AuthService }  from '../../../core/services/auth.service';
import { WsService }    from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-correspondant-source-recuperations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './correspondant-source-recuperations.component.html',
  styleUrls: ['./correspondant-source-recuperations.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantSourceRecuperationsComponent implements OnInit, OnDestroy {

  // ── Data ─────────────────────────────────────────────────────────────────
  recuperations: RecuperationDTO[] = [];
  tableLoading   = false;

  // ── Stats header ──────────────────────────────────────────────────────────
  stats = { initiee: 0, enCours: 0 };

  // ── Pagination ────────────────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────────────────
  filterStatut = '';
  searchQuery  = '';

  private search$ = new Subject<string>();

  // ── Modal "Passer en cours" ───────────────────────────────────────────────
  enCoursTarget:  RecuperationDTO | null = null;
  enCoursLoading: Record<number, boolean> = {};

  // ── Drawer détail ─────────────────────────────────────────────────────────
  detailRecuperation: RecuperationDTO | null = null;

  // ── Identité ──────────────────────────────────────────────────────────────
  siteId!: number;
  siteNom  = '';

  // ── Labels / couleurs ─────────────────────────────────────────────────────
  readonly statutColors: Record<string, string> = {
    Initiee:      's-initiee',
    En_cours:     's-encours',
    A_expedier:   's-aexpedier',
    Expedier:     's-expedier',
    Receptionnee: 's-receptionnee',
    Annulee:      's-annulee',
  };

  readonly statutLabels: Record<string, string> = {
    Initiee:      'Initiée',
    En_cours:     'En cours',
    A_expedier:   'À expédier',
    Expedier:     'Expédiée',
    Receptionnee: 'Réceptionnée',
    Annulee:      'Annulée',
  };

  readonly typeLabels: Record<string, string> = {
    DEPLACEMENT:  'Déplacement',
    RETOUR_STOCK: 'Retour stock',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private recuperationSvc: RecuperationService,
    private authService:     AuthService,
    private cdr:             ChangeDetectorRef,
    private ws:              WsService
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.siteId) return;

    this.siteId  = user.siteId;
    this.siteNom = user.siteNom ?? `Site #${this.siteId}`;

    // Debounce recherche 350 ms  
    this.search$
      .pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(query => {
        this.searchQuery = query;
        this.currentPage = 0;
        this.loadRecuperations();
      });

    this.loadRecuperations();

    // Refresh WebSocket
    this.ws.listen('/topic/recuperations')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.loadRecuperations());
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════════════════
  //  CHARGEMENT
  // ══════════════════════════════════════════════════════════════════════════

  loadRecuperations(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.recuperationSvc
      .getRecuperationsPourSite(
        this.siteId,
        this.currentPage,
        this.pageSize,
        this.searchQuery,
        this.filterStatut
      )
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<RecuperationDTO>) => {
          this.recuperations = page.content;
          this.totalElements = page.totalElements;
          this.totalPages    = page.totalPages;
          this.updateStats();
          this.tableLoading  = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.tableLoading = false;
          this.cdr.detectChanges();
        }
      });
  }

  private updateStats(): void {
    if (this.filterStatut) return;
    this.stats.initiee  = this.recuperations.filter(r => r.statut === 'Initiee').length;
    this.stats.enCours  = this.recuperations.filter(r => r.statut === 'En_cours').length;
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════════════════

  onSearchInput(value: string): void { this.search$.next(value); }

  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage  = 0;
    this.loadRecuperations();
  }

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadRecuperations();
  }

  get pages(): number[]  { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number  { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  // ══════════════════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════════════════

  openDetail(r: RecuperationDTO): void  { this.detailRecuperation = r;    this.cdr.detectChanges(); }
  closeDetail(): void                   { this.detailRecuperation = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════════════════
  //  ACTION : PASSER EN COURS
  // ══════════════════════════════════════════════════════════════════════════

  openEnCoursConfirm(r: RecuperationDTO): void {
    this.enCoursTarget = r;
    this.cdr.detectChanges();
  }

  openEnCoursFromDrawer(r: RecuperationDTO): void {
    this.closeDetail();
    this.openEnCoursConfirm(r);
  }

  closeEnCoursConfirm(): void {
    this.enCoursTarget = null;
    this.cdr.detectChanges();
  }

  confirmerEnCours(): void {
    if (!this.enCoursTarget?.id) return;

    const recuperationId = this.enCoursTarget.id;
    this.enCoursLoading[recuperationId] = true;
    this.cdr.markForCheck();

    this.recuperationSvc.passerEnCours(recuperationId, this.siteId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (updated: RecuperationDTO) => {
          const idx = this.recuperations.findIndex(r => r.id === recuperationId);
          if (idx !== -1) this.recuperations[idx] = updated;
          this.recuperations = [...this.recuperations];
          this.updateStats();
          this.enCoursLoading[recuperationId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('[passerEnCours récupération] erreur:', err.error);
          this.enCoursLoading[recuperationId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════════════════

  isUrgent(r: RecuperationDTO): boolean {
    if (r.statut !== 'Initiee' || !r.dateRecuperation) return false;
    return Date.now() - new Date(r.dateRecuperation).getTime() > 24 * 60 * 60 * 1000;
  }

  trackByRec(_: number, r: RecuperationDTO): number { return r.id ?? 0; }
}