// src/app/prestataire/components/prestataire-commandes/prestataire-commandes.component.ts



import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule }  from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import {
  CommandeService, CommandeDTO, PageResponse
} from '../../../features/commandes/commande.service';
import { AuthService } from '../../../core/services/auth.service';

import { WsService } from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-prestataire-commandes',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './prestataire-commandes.component.html',
  styleUrls: ['./prestataire-commandes.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PrestataireCommandesComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  commandes:   CommandeDTO[] = [];
  tableLoading = false;

  // ── Stats header ─────────────────────────────────────────────
  stats = { commandee: 0, enCours: 0 };

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtre statut ─────────────────────────────────────────────
  filterStatut = '';

  // ── search ─────────────────────────────────────────────
  searchQuery = '';
  private search$ = new Subject<string>();
  get hasActiveFilter(): boolean { return !!this.filterStatut || !!this.searchQuery; }

  // ── Modal "En cours" ─────────────────────────────────────────
  enCoursTarget: CommandeDTO | null = null;
  /** Map ticketSm → loading pour éviter les doubles clics */
  enCoursLoading: Record<number, boolean> = {};

  // ── Drawer détail ─────────────────────────────────────────────
  detailCommande: CommandeDTO | null = null;

  // ── Identité ─────────────────────────────────────────────────
  fournisseurId!: number;
  fournisseurNom  = '';

  // ── Labels ───────────────────────────────────────────────────
  readonly statutColors: Record<string, string> = {
    Commandee: 's-commandee',
    En_cours:  's-encours',
    Livree:    's-livree',
    Annulee:   's-annulee',
  };

  readonly statutLabels: Record<string, string> = {
    Commandee: 'En attente',
    En_cours:  'En cours',
    Livree:    'Livrée',
    Annulee:   'Annulée',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private commandeSvc: CommandeService,
    private authService: AuthService,
    private cdr:         ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.fournisseurId) return;

    this.fournisseurId  = user.fournisseurId;
    this.fournisseurNom = user.fournisseurNom ?? `Fournisseur #${this.fournisseurId}`;

    this.search$
      .pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(query => {
        this.searchQuery = query;
        this.currentPage = 0;
        this.loadCommandes();
      });

    this.loadCommandes();

    this.ws.listen('/topic/commandes')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadCommandes();
    });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT
  // ══════════════════════════════════════════════════════════════

  loadCommandes(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.commandeSvc
      .getCommandesPourFournisseur(
        this.fournisseurId,
        this.currentPage,
        this.pageSize,
        this.searchQuery,
        this.filterStatut
      )
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<CommandeDTO>) => {
          this.commandes     = page.content;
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
    this.stats.commandee = this.commandes.filter(c => c.statut === 'Commandee').length;
    this.stats.enCours   = this.commandes.filter(c => c.statut === 'En_cours').length;
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage  = 0;
    this.loadCommandes();
  }

  onSearchInput(value: string): void {
    this.search$.next(value);
  }

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadCommandes();
  }

  get pages(): number[]  { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number  { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  // ══════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════

  openDetail(c: CommandeDTO): void  { this.detailCommande = c;    this.cdr.detectChanges(); }
  closeDetail(): void               { this.detailCommande = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  ACTION : PASSER EN COURS
  //  ⚠️ Dès que ce correspondant agit, la commande passe globalement à En_cours.
  //     Le backend vérifie que ce fournisseurId a bien des lignes dans la commande.
  // ══════════════════════════════════════════════════════════════

  openEnCoursConfirm(c: CommandeDTO): void {
    this.enCoursTarget = c;
    this.cdr.detectChanges();
  }

  openEnCoursFromDrawer(): void {
    if (!this.detailCommande) return;
    const commande = this.detailCommande; // ← capturer AVANT closeDetail()
    this.closeDetail();
    this.openEnCoursConfirm(commande);    // ← passer la référence capturée
  }

  closeEnCoursConfirm(): void {
    this.enCoursTarget = null;
    this.cdr.detectChanges();
  }

  confirmerEnCours(): void {
    if (!this.enCoursTarget?.id) return;

    const commandeId = this.enCoursTarget.id;
    this.enCoursLoading[commandeId] = true;

    this.commandeSvc.passerEnCours(commandeId, undefined, this.fournisseurId)  // ← id passé
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (updated: CommandeDTO) => {
          const idx = this.commandes.findIndex(c => c.id === commandeId);  // ← chercher par id
          if (idx !== -1) this.commandes[idx] = updated;
          this.commandes = [...this.commandes];
          this.updateStats();
          this.enCoursLoading[commandeId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        },
        error: () => {
          this.enCoursLoading[commandeId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        }
      });
}

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  /**
   * Affiche le bouton "Commencer" uniquement si le statut est Commandee.
   * En_cours → la commande est déjà en préparation (par ce fournisseur ou un autre).
   */
  canPasserEnCours(c: CommandeDTO): boolean {
    return c.statut === 'Commandee';
  }

  /**
   * Une commande est considérée "urgente" si elle date d'au moins 1 jour
   * et est encore en attente (Commandee).
   */
  isUrgent(c: CommandeDTO): boolean {
    if (c.statut !== 'Commandee' || !c.dateCommande) return false;
    const diff = Date.now() - new Date(c.dateCommande).getTime();
    return diff > 24 * 60 * 60 * 1000; // > 24h
  }

  trackBySm(_: number, c: CommandeDTO): number { return c.id ?? c.ticketSm!; }
}