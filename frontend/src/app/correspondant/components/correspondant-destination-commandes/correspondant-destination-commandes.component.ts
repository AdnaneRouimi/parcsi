// src/app/correspondant-direction/components/correspondant-direction-commandes/correspondant-direction-commandes.component.ts

import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import {
  CommandeService, CommandeDTO, PageResponse
} from '../../../features/commandes/commande.service';
import { MaterielService } from '../../../features/materiels/materiel.service';
import { AuthService } from '../../../core/services/auth.service';

import { WsService } from '../../../features/websocket/ws.service';

// ── Interfaces locales ────────────────────────────────────────────

/** État d'un champ de saisie de serielId */
interface SerielField {
  value:       string;
  status:      'idle' | 'checking' | 'valid' | 'invalid';
  errorMsg:    string;
  modeleInfo:  string;   // nom du modèle retrouvé — confirmation visuelle
}

@Component({
  selector: 'app-correspondant-destination-commandes',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './correspondant-destination-commandes.component.html',
  styleUrls: ['./correspondant-destination-commandes.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantDestinationCommandesComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  commandes:   CommandeDTO[] = [];
  tableLoading = false;

  // ── Stats ─────────────────────────────────────────────────────
  stats = { commandee: 0, enCours: 0, livree: 0, annulee: 0, total: 0 };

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

  // ── Modal confirmation livraison ──────────────────────────────
  livraisonTarget:  CommandeDTO | null = null;
  livraisonLoading  = false;
  livraisonError    = '';

  // ── Drawer détail ─────────────────────────────────────────────
  detailCommande: CommandeDTO | null = null;

  // ── Formulaire saisie sériels manquants ───────────────────────
  //    Affiché APRÈS confirmerLivraison() si des instances n'ont
  //    pas de serielId assigné dans les lignes de la commande.
  serielFormVisible    = false;
  serielFormCommandeId: number | null = null;
  serielFields:         SerielField[] = [];
  serielFormError       = '';
  serielFormSubmitting  = false;
  serielNbManquants     = 0;   // nombre de champs à afficher (= total instances sans serielId)

  // ── Identité ──────────────────────────────────────────────────
  utilisateurId!: number;
  siteId!:  number;
  siteNom   = '';

  // ── Labels ────────────────────────────────────────────────────
  readonly statutColors: Record<string, string> = {
    Commandee: 's-commandee',
    En_cours:  's-encours',
    A_expedier: 's-aexpedier',  
    Expedier:   's-expedier',
    Livree:    's-livree',
    Annulee:   's-annulee',
  };

  readonly statutLabels: Record<string, string> = {
    Commandee: 'Commandée',
    En_cours:  'En cours',
    A_expedier: 'À expédier',  
    Expedier:   'Expédiée',
    Livree:    'Livrée',
    Annulee:   'Annulée',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private commandeSvc:  CommandeService,
    private materielSvc:  MaterielService,
    private authService:  AuthService,
    private cdr:          ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.id || !user?.siteId) return;
    this.utilisateurId = user.id;
    this.siteId        = user.siteId;
    this.siteNom       = user.siteNom ?? `Site #${user.siteId}`;

    this.search$
      .pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(query => {
        this.searchQuery = query;
        this.currentPage = 0;
        this.loadCommandes();
      });

    this.loadCommandes(); 
    this.loadStats();  
    
    this.ws.listen('/topic/commandes')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadCommandes(); 
      this.loadStats(); 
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
      .getCommandesPourSiteDestination(
        this.siteId,
        this.currentPage,
        this.pageSize,
        this.searchQuery,
        this.filterStatut
      )
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page) => {
          this.commandes     = page.content;
          this.totalElements = page.totalElements;
          this.totalPages    = page.totalPages;
          this.tableLoading  = false;
          this.cdr.detectChanges();
        },
        error: () => { this.tableLoading = false; this.cdr.detectChanges(); }
      });
  }

  loadStats(): void {
    this.commandeSvc.getStats()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: s => {
          this.stats = {
            commandee: s.commandee,
            enCours:   s.enCours,
            livree:    s.livree,
            annulee:   s.annulee,
            total:     s.total,
          };
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
    this.filterStatut = s;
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

  // ══════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════

  openDetail(c: CommandeDTO): void  { this.detailCommande = c;    this.cdr.detectChanges(); }
  openLivraisonFromDrawer(c: CommandeDTO): void {
  this.openLivraisonConfirm(c);
  this.closeDetail();
}
  closeDetail(): void               { this.detailCommande = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  MODAL CONFIRMATION LIVRAISON
  // ══════════════════════════════════════════════════════════════

  openLivraisonConfirm(c: CommandeDTO): void {
    this.livraisonTarget = c;
    this.livraisonError  = '';
    this.cdr.detectChanges();
  }

  closeLivraisonConfirm(): void {
    this.livraisonTarget = null;
    this.livraisonError  = '';
    this.cdr.detectChanges();
  }

  confirmerLivraison(): void {
  if (!this.livraisonTarget?.id) return;

  const nbManquants = this.compterSerielsManquants(this.livraisonTarget);

  // S'il y a des sériels manquants, ouvrir le formulaire AVANT d'appeler l'API
  if (nbManquants > 0) {
    this.ouvrirFormulaireSeriel(this.livraisonTarget.id, nbManquants);
    this.closeLivraisonConfirm();
    return;
  }

  // Aucun sériel manquant — confirmer directement
  this.envoyerLivraison([]);
}



private envoyerLivraison(serielIds: string[]): void {
  const commandeId = this.serielFormCommandeId ?? this.livraisonTarget?.id;
  if (!commandeId) return;

  this.livraisonLoading = true;
  this.cdr.detectChanges();

  this.commandeSvc.confirmerLivraison(commandeId, this.utilisateurId, serielIds.length ? serielIds : undefined)
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (updated: CommandeDTO) => {
        const idx = this.commandes.findIndex(c => c.id === updated.id);
        if (idx !== -1) this.commandes[idx] = updated;
        this.commandes = [...this.commandes];

        this.livraisonLoading    = false;
        this.livraisonTarget     = null;
        this.serielFormVisible   = false;
        this.serielFormCommandeId = null;
        this.serielFields        = [];
        this.serielFormSubmitting = false;
        this.loadStats();
        this.loadCommandes();
        this.cdr.detectChanges();
      },
      error: (err: any) => {
        this.livraisonLoading    = false;
        this.serielFormSubmitting = false;
        // Afficher l'erreur dans le bon modal selon lequel est ouvert
        if (this.serielFormVisible) {
          this.serielFormError = err.error ?? 'Erreur lors de la confirmation.';
        } else {
          this.livraisonError = err.error ?? 'Impossible de confirmer la livraison.';
        }
        this.cdr.detectChanges();
      }
    });
}

  // ══════════════════════════════════════════════════════════════
  //  FORMULAIRE SAISIE SÉRIELS MANQUANTS
  //  Ouvert automatiquement après confirmerLivraison() si des
  //  instances n'ont pas de serielId assigné.
  // ══════════════════════════════════════════════════════════════

  /**
   * Calcule le nombre total d'instances sans serielId dans la commande.
   * Chaque ligne peut avoir serielIds.length < qte si le gestionnaire
   * n'a pas tout précisé lors de la création.
   */
  private compterSerielsManquants(commande: CommandeDTO): number {
    return commande.lignes.reduce((total, ligne) => {
      const assignes  = ligne.serielIds?.length ?? 0;
      const manquants = Math.max(0, ligne.qte - assignes);
      return total + manquants;
    }, 0);
  }

  /**
   * Initialise et affiche le formulaire avec autant de champs
   * que d'instances sans serielId.
   */
  private ouvrirFormulaireSeriel(commandeId: number, nbManquants: number): void {
    this.serielFormCommandeId = commandeId;
    this.serielNbManquants    = nbManquants;
    this.serielFormError      = '';
    this.serielFormSubmitting  = false;
    this.serielFields = Array.from({ length: nbManquants }, (): SerielField => ({
      value:      '',
      status:     'idle',
      errorMsg:   '',
      modeleInfo: '',
    }));
    this.serielFormVisible = true;
    this.cdr.detectChanges();
  }

  fermerFormulaireSeriel(): void {
    this.serielFormVisible    = false;
    this.serielFormCommandeId = null;
    this.serielFields         = [];
    this.serielFormError      = '';
    this.cdr.detectChanges();
  }

  /**
   * Appelé à chaque frappe dans un champ — remet le statut à idle.
   */
  onSerielInput(index: number): void {
    const f      = this.serielFields[index];
    f.status     = 'idle';
    f.errorMsg   = '';
    f.modeleInfo = '';
    this.cdr.detectChanges();
  }

  /**
   * Appelé au blur (perte de focus) — valide le serielId via l'API.
   * Vérifie aussi les doublons dans les autres champs du formulaire.
   */
  validerChampSeriel(index: number): void {
    const f   = this.serielFields[index];
    const val = f.value.trim();

    if (!val) {
      f.status   = 'idle';
      f.errorMsg = '';
      this.cdr.detectChanges();
      return;
    }

    // Vérification doublon dans les autres champs
    const doublon = this.serielFields.some(
      (other, i) => i !== index && other.value.trim() === val
    );
    if (doublon) {
      f.status   = 'invalid';
      f.errorMsg = 'Ce numéro de série est déjà saisi dans ce formulaire';
      this.cdr.detectChanges();
      return;
    }

    // Appel API de vérification
    f.status = 'checking';
    this.cdr.detectChanges();

    this.materielSvc.verifierSerielId(val)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (mat: any) => {
          f.status     = 'valid';
          f.errorMsg   = '';
          f.modeleInfo = mat.modeleNom ?? '';
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          f.status     = 'invalid';
          f.errorMsg   = err.error ?? 'Numéro de série introuvable ou indisponible';
          f.modeleInfo = '';
          this.cdr.detectChanges();
        }
      });
  }

  /** Tous les champs remplis et validés */
  get serielFormAllValid(): boolean {
    return this.serielFields.length > 0
      && this.serielFields.every(f => f.status === 'valid');
  }

  onSearchInput(value: string): void {
    this.search$.next(value);
  }

  get hasActiveFilter(): boolean { return !!this.filterStatut || !!this.searchQuery; }

  /**
   * Soumet la liste des serielIds au backend via
   * POST /api/commandes/{id}/saisir-seriels
   */
  soumettreSerielForm(): void {
  if (!this.serielFormAllValid || !this.serielFormCommandeId) return;

  const serielIds = this.serielFields.map(f => f.value.trim());
  this.serielFormSubmitting = true;
  this.serielFormError      = '';
  this.cdr.detectChanges();

  this.envoyerLivraison(serielIds);
}

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  canConfirmerLivraison(c: CommandeDTO): boolean {
    return c.statut === 'En_cours' || c.statut === 'Expedier';
  }

  trackBySm(_: number, c: CommandeDTO): number { return c.ticketSm!; }
}