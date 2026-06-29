// src/app/bons-sortie/bons-sortie-niv2/bons-sortie-niv2.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, takeUntil } from 'rxjs';

import { AuthService } from '../../../../core/services/auth.service';
import { BonSortieService, BonSortieDTO } from '../../../../features/bons-sortie/bon-sortie.service';
import { WsService } from '../../../../features/websocket/ws.service';

// Import du viewer PDF (identique à NIV.1)
import { PdfViewerModalComponent } from '../../pdf-viewer-modal/pdf-viewer-modal.component';

@Component({
  selector: 'app-bons-sortie-niv2',
  standalone: true,
  imports: [CommonModule, PdfViewerModalComponent],   
  templateUrl: './bons-sortie-niv2.component.html',
  styleUrls: ['./bons-sortie-niv2.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BonsSortieNiv2Component implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  bons: BonSortieDTO[] = [];
  tableLoading          = false;

  // ── Recherche locale ──────────────────────────────────────────
  searchQuery = '';

  // ── Filtres ───────────────────────────────────────────────────
  filterStatut = '';

  // ── Confirmation ──────────────────────────────────────────────
  confirmBon:    BonSortieDTO | null = null;
  confirmLoading = false;
  confirmError   = '';
  confirmSuccess = false;

  // Viewer PDF
  pdfBon: BonSortieDTO | null = null;

  // ── Utilisateur courant ───────────────────────────────────────
  utilisateurId!: number;

  // ── Statuts ───────────────────────────────────────────────────
  readonly statutColors: Record<string, string> = {
    En_attente:   's-attente',
    Valide_niv1:  's-niv1',
    Valide_niv2:  's-niv2',
    Valide_agent: 's-agent',
    Rejete:       's-rejete',
  };

  readonly statutLabels: Record<string, string> = {
    En_attente:   'En attente',
    Valide_niv1:  'Validé Niv.1',
    Valide_niv2:  'Validé Niv.2',
    Valide_agent: 'Validé Agent',
    Rejete:       'Rejeté',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private authService:  AuthService,
    private bonSortieSvc: BonSortieService,
    private ws:           WsService,
    private cdr:          ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.id) return;
    this.utilisateurId = user.id;

    this.loadBons();

    this.ws.listen('/topic/bons-sortie')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => { this.loadBons(); });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT
  // ══════════════════════════════════════════════════════════════

  loadBons(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.bonSortieSvc.getBonsVisiblesNiv2()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: list => {
          this.bons         = list;
          this.tableLoading = false;
          this.cdr.detectChanges();
        },
        error: () => { this.tableLoading = false; this.cdr.detectChanges(); }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRAGE LOCAL
  // ══════════════════════════════════════════════════════════════

  get bonsFiltered(): BonSortieDTO[] {
    let result = [...this.bons];
    if (this.searchQuery) {
      const q = this.searchQuery.toLowerCase();
      result = result.filter(b =>
      b.numeroBon?.toLowerCase().includes(q) ||
      b.numeroCommande?.toLowerCase().includes(q) ||
      b.numeroRecuperation?.toLowerCase().includes(q) ||
      b.siteDestinationNom?.toLowerCase().includes(q) ||
      b.siteSourceNom?.toLowerCase().includes(q)
    );
    }
    if (this.filterStatut) {
      result = result.filter(b => b.statut === this.filterStatut);
    }
    return result;
  }

  get bonsEnAttente(): BonSortieDTO[] {
    return this.bons.filter(b => b.statut === 'Valide_niv1');
  }

  get bonsDejaValides(): BonSortieDTO[] {
    return this.bons.filter(b => b.statut === 'Valide_niv2');
  }

  onSearch(e: Event): void {
    this.searchQuery = (e.target as HTMLInputElement).value.trim();
    this.cdr.detectChanges();
  }

  clearSearch(): void { this.searchQuery = ''; this.cdr.detectChanges(); }

  onFilterStatut(s: string): void {
    this.filterStatut = this.filterStatut === s ? '' : s;
    this.cdr.detectChanges();
  }

  // ══════════════════════════════════════════════════════════════
  //  VIEWER PDF (identique à NIV.1)
  // ══════════════════════════════════════════════════════════════

  openPdf(b: BonSortieDTO): void {
    this.pdfBon = b;
    this.cdr.detectChanges();
  }

  closePdf(): void {
    this.pdfBon = null;
    this.cdr.detectChanges();
  }

  // Téléchargement direct depuis le tableau
  downloadPdf(b: BonSortieDTO, event: Event): void {
    event.stopPropagation();
    if (!b.id) return;
    this.bonSortieSvc.downloadPdf(b.id, b.numeroBon ?? `bon-sortie-${b.id}`);
  }

  // ══════════════════════════════════════════════════════════════
  //  VALIDATION NIV2
  // ══════════════════════════════════════════════════════════════

  openConfirm(b: BonSortieDTO): void {
    this.confirmBon     = b;
    this.confirmError   = '';
    this.confirmSuccess = false;
    this.confirmLoading = false;
    this.cdr.detectChanges();
  }

  closeConfirm(): void {
    this.confirmBon     = null;
    this.confirmError   = '';
    this.confirmSuccess = false;
    this.cdr.detectChanges();
  }

  executeValiderNiv2(): void {
    if (!this.confirmBon?.id) return;
    this.confirmLoading = true;
    this.confirmError   = '';
    this.cdr.detectChanges();

    this.bonSortieSvc.validerNiv2(this.confirmBon.id, this.utilisateurId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.confirmLoading = false;
          this.confirmSuccess = true;
          this.cdr.detectChanges();
          setTimeout(() => { this.closeConfirm(); this.loadBons(); }, 1500);
        },
        error: err => {
          this.confirmLoading = false;
          this.confirmError   = err.error ?? 'Une erreur est survenue.';
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  canValider(b: BonSortieDTO): boolean {
    return b.statut === 'Valide_niv1';
  }

  dejaValideParMoi(b: BonSortieDTO): boolean {
    const user = this.authService.getCurrentUser();
    if (!user) return false;
    const fullName = `${user.prenom} ${user.nom}`;
    return (b.approbateursNiv2Noms ?? []).includes(fullName);
  }

  trackById(_: number, b: BonSortieDTO): number { return b.id!; }
}