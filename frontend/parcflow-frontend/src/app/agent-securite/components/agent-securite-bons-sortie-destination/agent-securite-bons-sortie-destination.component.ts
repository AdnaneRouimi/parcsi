// src/app/agent-securite/components/agent-securite-bons-sortie-destination/agent-securite-bons-sortie-destination.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subject, takeUntil } from 'rxjs';

import { AuthService }    from '../../../core/services/auth.service';
import { BonSortieService, BonSortieDTO } from '../../../features/bons-sortie/bon-sortie.service';
import { WsService }      from '../../../features/websocket/ws.service';

import { PdfViewerModalComponent } from '../../../gestionnaire/components/pdf-viewer-modal/pdf-viewer-modal.component';

@Component({
  selector: 'app-agent-securite-bons-sortie-destination',
  standalone: true,
  imports: [CommonModule, PdfViewerModalComponent],
  templateUrl: './agent-securite-bons-sortie-destination.component.html',
  styleUrls: ['./agent-securite-bons-sortie-destination.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AgentSecuriteBonsSortieDestinationComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  bons: BonSortieDTO[] = [];
  tableLoading         = false;

  // ── Recherche locale ──────────────────────────────────────────
  searchQuery  = '';
  filterStatut = '';

  // ── PDF viewer ────────────────────────────────────────────────
  pdfBon: BonSortieDTO | null = null;

  // ── Utilisateur courant ───────────────────────────────────────
  utilisateurId!:  number;
  siteDestId!:     number;
  siteDestNom      = '';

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
    Valide_agent: 'En transit',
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
    if (!user?.id || !user.siteId) return;
    this.utilisateurId = user.id;
    this.siteDestId    = user.siteId;
    this.siteDestNom   = user.siteNom ?? '';

    this.loadBons();

    this.ws.listen('/topic/bons-sortie')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.loadBons());
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT — bons dont la destination === site de l'agent
  // ══════════════════════════════════════════════════════════════

  loadBons(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.bonSortieSvc.getBonsAgentDestination(this.siteDestId)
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
  //  FILTRAGE LOCAL — aligné sur le composant source
  // ══════════════════════════════════════════════════════════════

  get bonsFiltered(): BonSortieDTO[] {
    let result = [...this.bons];
    if (this.searchQuery) {
      const q = this.searchQuery.toLowerCase();
      result = result.filter(b =>
        b.numeroBon?.toLowerCase().includes(q)           ||
        b.numeroCommande?.toLowerCase().includes(q)      ||
        b.numeroRecuperation?.toLowerCase().includes(q)  ||
        b.siteSourceNom?.toLowerCase().includes(q)
      );
    }
    if (this.filterStatut) {
      result = result.filter(b => b.statut === this.filterStatut);
    }
    return result;
  }

  get nbEnTransit(): number {
    return this.bons.filter(b => b.statut === 'Valide_agent').length;
  }

  get nbTotal(): number {
    return this.bons.length;
  }

  onSearch(e: Event): void {
    this.searchQuery = (e.target as HTMLInputElement).value.trim();
    this.cdr.detectChanges();
  }

  clearSearch(): void { this.searchQuery = ''; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  PDF VIEWER
  // ══════════════════════════════════════════════════════════════

  openPdf(b: BonSortieDTO): void  { this.pdfBon = b;    this.cdr.detectChanges(); }
  closePdf(): void                { this.pdfBon = null; this.cdr.detectChanges(); }

  downloadPdf(b: BonSortieDTO, event: Event): void {
    event.stopPropagation();
    if (!b.id) return;
    this.bonSortieSvc.downloadPdf(b.id, b.numeroBon ?? `bon-sortie-${b.id}`);
  }

  // ── Helpers ───────────────────────────────────────────────────
  trackById(_: number, b: BonSortieDTO): number { return b.id!; }
}