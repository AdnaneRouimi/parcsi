// src/app/correspondant-site/components/correspondant-destination-recuperations/correspondant-destination-recuperations.component.ts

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
  selector: 'app-correspondant-destination-recuperations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './correspondant-destination-recuperations.component.html',
  styleUrls: ['./correspondant-destination-recuperations.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantDestinationRecuperationsComponent implements OnInit, OnDestroy {

  // ── Data ─────────────────────────────────────────────────────────────────
  recuperations: RecuperationDTO[] = [];
  tableLoading   = false;

  // ── Stats header ──────────────────────────────────────────────────────────
  stats = { enRoute: 0, aReceptionner: 0 };

  // ── Pagination ────────────────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────────────────
  filterStatut = '';

  // ── Modal "Confirmer réception" ───────────────────────────────────────────
  receptionTarget:  RecuperationDTO | null = null;
  receptionLoading: Record<number, boolean> = {};

  /** Numéros de série saisis manuellement lors de la réception */
  serielIdsSaisis: string[] = [];
  nouveauSeriel   = '';

  // ── Drawer détail ─────────────────────────────────────────────────────────
  detailRecuperation: RecuperationDTO | null = null;

  // ── Identité ──────────────────────────────────────────────────────────────
  siteId!: number;
  siteNom  = '';
  userId!: number;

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
    if (!user?.id || !user?.siteId) return;   // ← garde complète comme dans commandes

    this.userId  = user.id; 

    this.siteId  = user.siteId;
    this.siteNom = user.siteNom ?? `Site #${this.siteId}`;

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
      .getRecuperationsPourSiteDestination(
        this.siteId,
        this.currentPage,
        this.pageSize,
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
    this.stats.enRoute      = this.recuperations.filter(r => r.statut === 'Expedier').length;
    this.stats.aReceptionner = this.recuperations.filter(r =>
      r.statut === 'Expedier' || r.statut === 'En_cours'
    ).length;
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════════════════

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
  //  ACTION : CONFIRMER RÉCEPTION
  // ══════════════════════════════════════════════════════════════════════════

  openReceptionConfirm(r: RecuperationDTO): void {
    this.receptionTarget  = r;
    this.serielIdsSaisis  = [];
    this.nouveauSeriel    = '';
    this.cdr.detectChanges();
  }

  openReceptionFromDrawer(r: RecuperationDTO): void {
    this.closeDetail();
    this.openReceptionConfirm(r);
  }

  closeReceptionConfirm(): void {
    this.receptionTarget = null;
    this.serielIdsSaisis = [];
    this.nouveauSeriel   = '';
    this.cdr.detectChanges();
  }

  ajouterSeriel(): void {
    const s = this.nouveauSeriel.trim().toUpperCase();
    if (s && !this.serielIdsSaisis.includes(s)) {
      this.serielIdsSaisis = [...this.serielIdsSaisis, s];
    }
    this.nouveauSeriel = '';
    this.cdr.detectChanges();
  }

  retirerSeriel(s: string): void {
    this.serielIdsSaisis = this.serielIdsSaisis.filter(x => x !== s);
    this.cdr.detectChanges();
  }

  onSerielKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter') {
      event.preventDefault();
      this.ajouterSeriel();
    }
  }

  confirmerReception(): void {
    if (!this.receptionTarget?.id) return;

    const recuperationId = this.receptionTarget.id;
    this.receptionLoading[recuperationId] = true;
    this.cdr.markForCheck();

    this.recuperationSvc
      .confirmerReception(
        recuperationId,
        this.userId,
        this.serielIdsSaisis.length ? this.serielIdsSaisis : undefined
      )
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (updated: RecuperationDTO) => {
          const idx = this.recuperations.findIndex(r => r.id === recuperationId);
          if (idx !== -1) this.recuperations[idx] = updated;
          this.recuperations = [...this.recuperations];
          this.updateStats();
          this.receptionLoading[recuperationId] = false;
          this.receptionTarget  = null;
          this.serielIdsSaisis  = [];
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('[confirmerReception] erreur:', err.error);
          this.receptionLoading[recuperationId] = false;
          this.receptionTarget = null;
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════════════════

  canReceptionner(r: RecuperationDTO): boolean {
    return r.statut === 'Expedier';
  }

  trackByRec(_: number, r: RecuperationDTO): number { return r.id ?? 0; }
}