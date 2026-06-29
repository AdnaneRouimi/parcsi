// src/app/prestataire/components/prestataire-destination-recuperations/prestataire-destination-recuperations.component.ts

import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule }  from '@angular/common';
import { FormsModule }   from '@angular/forms';
import { Subject, takeUntil } from 'rxjs';

import {
  RecuperationService, RecuperationDTO, PageResponse
} from '../../../features/recuperations/recuperation.service';
import { AuthService }  from '../../../core/services/auth.service';
import { WsService }    from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-prestataire-destination-recuperations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './prestataire-destination-recuperations.component.html',
  styleUrls: ['./prestataire-destination-recuperations.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PrestataireDestinationRecuperationsComponent implements OnInit, OnDestroy {

  // ── Data ─────────────────────────────────────────────────────────────────
  recuperations: RecuperationDTO[] = [];
  tableLoading   = false;

  // ── Stats header ──────────────────────────────────────────────────────────
  stats = { enRoute: 0, retourStock: 0 };

  // ── Pagination ────────────────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────────────────
  filterStatut = '';

  // ── Modal "Confirmer réception" ────────────────────────────────────────────
  receptionTarget:  RecuperationDTO | null = null;
  receptionLoading: Record<number, boolean> = {};

  serielIdsSaisis: string[] = [];
  nouveauSeriel   = '';

  // ── Drawer détail ─────────────────────────────────────────────────────────
  detailRecuperation: RecuperationDTO | null = null;

  // ── Identité ──────────────────────────────────────────────────────────────
  fournisseurId!: number;        // ← remplace siteId
  fournisseurNom  = '';          // ← remplace siteNom
  userId!:  number;

  // ── Labels / couleurs ─────────────────────────────────────────────────────
  readonly statutColors: Record<string, string | undefined> = {
    Initiee:      's-initiee',
    En_cours:     's-encours',
    A_expedier:   's-aexpedier',
    Expedier:     's-expedier',
    Receptionnee: 's-receptionnee',
    Annulee:      's-annulee',
  };

  readonly statutLabels: Record<string, string | undefined> = {
    Initiee:      'Initiée',
    En_cours:     'En cours',
    A_expedier:   'À expédier',
    Expedier:     'Expédiée',
    Receptionnee: 'Réceptionnée',
    Annulee:      'Annulée',
  };

  readonly typeLabels: Record<string, string | undefined> = {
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
    if (!user?.fournisseurId) return;          // ← même garde que prestataire-commandes

    this.userId        = user.id!;
    this.fournisseurId = user.fournisseurId;
    this.fournisseurNom = user.fournisseurNom ?? `Fournisseur #${this.fournisseurId}`;

    this.loadRecuperations();

    this.ws.listen('/topic/recuperations')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.loadRecuperations());
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  loadRecuperations(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.recuperationSvc
      .getRecuperationsPourFournisseur(
        this.fournisseurId,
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
    this.stats.enRoute     = this.recuperations.filter(r => r.statut === 'Expedier').length;
    this.stats.retourStock = this.recuperations.filter(
      r => r.typeRecuperation === 'RETOUR_STOCK'
        && r.statut !== 'Annulee' && r.statut !== 'Receptionnee'
    ).length;
  }

  // ── Filtres & Pagination ──────────────────────────────────────────────────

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

  // ── Drawer détail ─────────────────────────────────────────────────────────

  openDetail(r: RecuperationDTO): void  { this.detailRecuperation = r;    this.cdr.detectChanges(); }
  closeDetail(): void                   { this.detailRecuperation = null; this.cdr.detectChanges(); }

  // ── Confirmer réception ───────────────────────────────────────────────────

  openReceptionConfirm(r: RecuperationDTO): void {
    this.receptionTarget = r;
    this.serielIdsSaisis = [];
    this.nouveauSeriel   = '';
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
    if (event.key === 'Enter') { event.preventDefault(); this.ajouterSeriel(); }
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

  // ── Helpers ───────────────────────────────────────────────────────────────

  canReceptionner(r: RecuperationDTO): boolean { return r.statut === 'Expedier'; }
  isRetourStock(r: RecuperationDTO): boolean   { return r.typeRecuperation === 'RETOUR_STOCK'; }
  trackByRec(_: number, r: RecuperationDTO): number { return r.id ?? 0; }
}