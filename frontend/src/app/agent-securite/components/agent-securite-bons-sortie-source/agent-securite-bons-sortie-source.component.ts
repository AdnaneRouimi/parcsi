// src/app/agent-securite/components/agent-securite-bons-sortie/agent-securite-bons-sortie-source.component.ts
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
  selector: 'app-agent-securite-bons-sortie-source',
  standalone: true,
  imports: [CommonModule, PdfViewerModalComponent],
  templateUrl: './agent-securite-bons-sortie-source.component.html',
  styleUrls: ['./agent-securite-bons-sortie-source.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AgentSecuriteBonsSortieSourceComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  bons: BonSortieDTO[]  = [];
  tableLoading          = false;

  // ── Recherche locale ──────────────────────────────────────────
  searchQuery  = '';
  filterStatut = '';

  // ── Confirmation validation sortie ───────────────────────────
  confirmBon:     BonSortieDTO | null = null;
  confirmLoading  = false;
  confirmError    = '';
  confirmSuccess  = false;

  // ── PDF viewer ────────────────────────────────────────────────
  pdfBon: BonSortieDTO | null = null;

  // ── Utilisateur courant ───────────────────────────────────────
  utilisateurId!: number;
  siteSourceId!:  number;
  siteSourceNom   = '';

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
    Valide_agent: 'Sorti confirmé',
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
    console.log('USER COMPLET:', JSON.stringify(this.authService.getCurrentUser()));

    if (!user?.id) {
        console.error('Utilisateur non connecté');
        return;
    }
    if (!user.siteId) {
        console.error('siteId manquant pour cet agent — vérifier le backend');
        return;
    }
    this.utilisateurId = user.id;
    this.siteSourceId  = user.siteId;
    this.siteSourceNom = user.siteNom ?? '';
    

    this.loadBons();

    // Rechargement temps-réel via WebSocket
    this.ws.listen('/topic/bons-sortie')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.loadBons());
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT — getBonsAgentSecurite(siteId) filtre les bons
  //  dont le site source correspond au site de l'agent connecté
  // ══════════════════════════════════════════════════════════════

  loadBons(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.bonSortieSvc.getBonsAgentSecurite(this.siteSourceId)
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
      b.numeroBon?.toLowerCase().includes(q)           ||
      b.numeroCommande?.toLowerCase().includes(q)      ||
      b.numeroRecuperation?.toLowerCase().includes(q)  ||
      b.siteDestinationNom?.toLowerCase().includes(q)
    );
    }
    if (this.filterStatut) {
      result = result.filter(b => b.statut === this.filterStatut);
    }
    return result;
  }

  get nbEnAttente(): number {
    return this.bons.filter(b => b.statut === 'Valide_niv2').length;
  }

  get nbSortisAujourdhui(): number {
    const today = new Date().toDateString();
    return this.bons.filter(b =>
      b.statut === 'Valide_agent' &&
      b.dateValidationAgent &&
      new Date(b.dateValidationAgent).toDateString() === today
    ).length;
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

  // ══════════════════════════════════════════════════════════════
  //  CONFIRMATION DE SORTIE — validerAgentSecurite()
  // ══════════════════════════════════════════════════════════════

  /** L'agent peut confirmer uniquement si le bon est validé Niv.2 */
  canConfirmerSortie(b: BonSortieDTO): boolean {
    return b.statut === 'Valide_niv2';
  }

  dejaConfirme(b: BonSortieDTO): boolean {
    return b.statut === 'Valide_agent';
  }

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

  executeConfirmerSortie(): void {
    if (!this.confirmBon?.id) return;
    this.confirmLoading = true;
    this.confirmError   = '';
    this.cdr.detectChanges();

    this.bonSortieSvc.validerAgentSecurite(this.confirmBon.id, this.utilisateurId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.confirmLoading = false;
          this.confirmSuccess = true;
          this.cdr.detectChanges();
          setTimeout(() => { this.closeConfirm(); this.loadBons(); }, 1800);
        },
        error: (err: any) => {
          this.confirmLoading = false;
          this.confirmError   = err.error ?? 'Une erreur est survenue.';
          this.cdr.detectChanges();
        }
      });
  }

  // ── Helpers ───────────────────────────────────────────────────
  trackById(_: number, b: BonSortieDTO): number { return b.id!; }
}