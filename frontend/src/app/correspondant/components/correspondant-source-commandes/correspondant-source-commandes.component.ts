// src/app/correspondant-site/components/correspondant-site-commandes/correspondant-site-commandes.component.ts


import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule }  from '@angular/common';
import { FormsModule }   from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import {
  CommandeService, CommandeDTO, PageResponse
} from '../../../features/commandes/commande.service';
import { AuthService } from '../../../core/services/auth.service';

import { WsService } from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-commandes-site',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './correspondant-source-commandes.component.html',
  styleUrls: ['./correspondant-source-commandes.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantSourceCommandesComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  commandes:    CommandeDTO[] = [];
  tableLoading  = false;

  // ── Stats header ─────────────────────────────────────────────
  stats = { commandee: 0, enCours: 0 };

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres (délégués au backend) ─────────────────────────────
  filterStatut  = '';
  searchQuery   = '';

  /** Subject interne pour debouncer la saisie dans l'input search */
  private search$ = new Subject<string>();

  // ── Modal "En cours" ─────────────────────────────────────────
  enCoursTarget: CommandeDTO | null = null;
  enCoursLoading: Record<number, boolean> = {};

  // ── Drawer détail ─────────────────────────────────────────────
  detailCommande: CommandeDTO | null = null;

  // ── Identité ─────────────────────────────────────────────────
  siteId!:  number;
  siteNom   = '';

  // ── Labels ───────────────────────────────────────────────────
  readonly statutColors: Record<string, string> = {
    Commandee: 's-commandee',
    En_cours:  's-encours',
    A_expedier: 's-aexpedier',   
    Expedier:   's-expedier', 
    Livree:    's-livree',
    Annulee:   's-annulee',
  };

  readonly statutLabels: Record<string, string> = {
    Commandee: 'En attente',
    En_cours:  'En cours',
    A_expedier: 'À expédier',   
    Expedier:   'Expédiée',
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
    if (!user?.siteId) return;

    this.siteId  = user.siteId;
    this.siteNom = user.siteNom ?? `Site #${this.siteId}`;

    // Debounce sur la recherche : attend 350 ms sans frappe avant d'appeler le backend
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
  //  CHARGEMENT — search + statut passés au backend
  // ══════════════════════════════════════════════════════════════

  loadCommandes(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.commandeSvc
      .getCommandesPourSite(
        this.siteId,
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

  /**
   * Stats calculées sur la page courante.
   * Uniquement pertinentes quand aucun filtre statut n'est actif.
   */
  private updateStats(): void {
    if (this.filterStatut) return;
    this.stats.commandee = this.commandes.filter(c => c.statut === 'Commandee').length;
    this.stats.enCours   = this.commandes.filter(c => c.statut === 'En_cours').length;
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════

  /** Appelé par [(ngModel)] sur l'input — passe par le Subject pour debounce */
  onSearchInput(value: string): void {
    this.search$.next(value);
  }

  /** Appelé par les boutons de filtre statut */
  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage  = 0;
    this.loadCommandes();
  }

  /** Réinitialise search + statut */
  clearFilters(): void {
    this.filterStatut = '';
    this.searchQuery  = '';
    this.currentPage  = 0;
    this.loadCommandes();
  }

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadCommandes();
  }

  get pages(): number[]  { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number  { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }
  get hasActiveFilter(): boolean { return !!this.filterStatut || !!this.searchQuery; }

  // ══════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════

  openDetail(c: CommandeDTO): void  { this.detailCommande = c;    this.cdr.detectChanges(); }
  closeDetail(): void               { this.detailCommande = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  ACTION : PASSER EN COURS
  // ══════════════════════════════════════════════════════════════

  openEnCoursFromDrawer(c: CommandeDTO): void {
    this.openEnCoursConfirm(c);
    this.closeDetail();
    this.cdr.detectChanges();
  }

  openEnCoursConfirm(c: CommandeDTO): void {
    this.enCoursTarget = c;
    this.cdr.detectChanges();
  }

  closeEnCoursConfirm(): void {
    this.enCoursTarget = null;
    this.cdr.detectChanges();
  }

  confirmerEnCours(): void {
    if (!this.enCoursTarget?.id) return;

    const commandeId = this.enCoursTarget.id;
    this.enCoursLoading[commandeId] = true;


    console.log('[passerEnCours] commandeId:', commandeId);
    console.log('[passerEnCours] siteId:', this.siteId);
    console.log('[passerEnCours] enCoursTarget:', this.enCoursTarget);

    this.commandeSvc.passerEnCours(commandeId, this.siteId, undefined)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (updated: CommandeDTO) => {
          const idx = this.commandes.findIndex(c => c.id === commandeId);
          if (idx !== -1) this.commandes[idx] = updated;
          this.commandes = [...this.commandes];
          this.updateStats();
          this.enCoursLoading[commandeId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('[passerEnCours] erreur:', err.error);
          this.enCoursLoading[commandeId] = false;
          this.enCoursTarget = null;
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  canPasserEnCours(c: CommandeDTO): boolean { return c.statut === 'Commandee'; }

  isUrgent(c: CommandeDTO): boolean {
    if (c.statut !== 'Commandee' || !c.dateCommande) return false;
    return Date.now() - new Date(c.dateCommande).getTime() > 24 * 60 * 60 * 1000;
  }

  trackBySm(_: number, c: CommandeDTO): number { return c.id ?? c.ticketSm!; }
}