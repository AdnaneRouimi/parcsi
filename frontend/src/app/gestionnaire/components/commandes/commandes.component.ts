// src/app/gestionnaire/components/commandes/commandes.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormsModule, FormBuilder, FormGroup, FormArray, Validators } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import { CommandeService, CommandeDTO, LigneCommandeDTO, MaterielInstanceDTO, PageResponse } from '../../../features/commandes/commande.service';
import { TicketService, TicketDTO }          from '../../../features/tickets/ticket.service';
import { AuthService }                        from '../../../core/services/auth.service';
import { ModeleService, ModeleDTO }           from '../../../features/modeles/modele.service';
import { SiteService, SiteDTO }               from '../../../features/sites/site.service';
import { FournisseurService, FournisseurDTO } from '../../../features/fournisseurs/fournisseur.service';

import { WsService } from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-commandes',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './commandes.component.html',
  styleUrls: ['./commandes.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CommandesComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  allCommandes: CommandeDTO[] = [];
  commandes:    CommandeDTO[] = [];
  tableLoading  = false;
  loading       = true;

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────
  filterStatut = '';

  // ── recherche ───────────────────────────────────────────────────
  searchQuery = '';
  private search$ = new Subject<string>();

  // ── Listes source par ligne ───────────────────────────────────
  sitesDispoParLigne:        SiteDTO[][]        = [[]];
  fournisseursDispoParLigne: FournisseurDTO[][]  = [[]];
  dispoLoading: boolean[] = [false];

  // ── Instances matériels disponibles par ligne ─────────────────
  /** Instances EN_STOCK disponibles à choisir pour chaque ligne */
  instancesParLigne: (MaterielInstanceDTO[] | undefined)[] = [[]];
  instancesSelectionnees: (number[] | undefined)[] = [[]];
  instancesLoading: boolean[] = [false];

  // ── Liste de tous les sites (pour siteDestination) ────────────
  sites: SiteDTO[] = [];

  // ── Modal création ────────────────────────────────────────────
  showModal     = false;
  modalLoading  = false;
  submitSuccess = false;
  submitError   = '';

  // ── Mode ticket ───────────────────────────────────────────────
  modeSmax = false;

  // ── Alerte commandes actives ──────────────────────────────────
  commandesActivesTicket: CommandeDTO[] = [];
  showTicketAlerte = false;
  alerteLoading    = false;

  // ── Détail / Annulation ───────────────────────────────────────
  detailCommande: CommandeDTO | null = null;
  annulTarget:    CommandeDTO | null = null;
  annulLoading    = false;
  annulMotif      = '';

  // ── Formulaire ────────────────────────────────────────────────
  commandeForm!: FormGroup;

  // ── Listes pour selects ───────────────────────────────────────
  ticketsAcceptes: TicketDTO[]     = [];
  modeles:         ModeleDTO[]     = [];
  fournisseurs:    FournisseurDTO[] = [];

  gestionnaireId!: number;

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

  readonly sourceTypes = [
    { value: 'site',        label: 'Stock site intermédiaire' },
    { value: 'fournisseur', label: 'Fournisseur externe' },
  ];

  private destroy$ = new Subject<void>();

  constructor(
    private fb:             FormBuilder,
    private commandeSvc:    CommandeService,
    private ticketSvc:      TicketService,
    private modeleSvc:      ModeleService,
    private siteSvc:        SiteService,
    private fournisseurSvc: FournisseurService,
    private authService:    AuthService,
    private cdr:            ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
  const user = this.authService.getCurrentUser();
  if (!user?.id) return;
  this.gestionnaireId = user.id;

  this.search$.pipe(
    debounceTime(350),
    distinctUntilChanged(),
    takeUntil(this.destroy$)
  ).subscribe(q => {
    this.searchQuery = q;
    this.currentPage = 0;
    this.loadCommandes();
  });

  this.loadCommandes();
  this.loadTicketsAcceptes();
  this.loadModeles();
  this.loadSites();
  this.loadFournisseurs();

  this.ws.listen('/topic/commandes')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadCommandes();
      this.loadTicketsAcceptes();
      this.loadModeles();
      this.loadSites();
      this.loadFournisseurs();
    });
}

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  FORMULAIRE
  // ══════════════════════════════════════════════════════════════

  private buildForm(): void {
    this.commandeForm = this.fb.group({
      ticketSm:            [null],
      numeroTicketExterne: [''],
      siteDestinationId:   [null],   // Site destination global de la commande
      lignes:              this.fb.array([this.buildLigne()])
    });
  }

  buildLigne(): FormGroup {
    return this.fb.group({
      modeleId:      [null, Validators.required],
      qte:           [1,    [Validators.required, Validators.min(1)]],
      sourceType:    ['fournisseur', Validators.required],
      siteId:        [null],
      fournisseurId: [null],
    });
  }

  get lignes(): FormArray { return this.commandeForm.get('lignes') as FormArray; }

  addLigne(): void {
    this.lignes.push(this.buildLigne());
    this.sitesDispoParLigne.push([]);
    this.fournisseursDispoParLigne.push([]);
    this.dispoLoading.push(false);
    this.instancesParLigne.push([]);           // [] et non undefined
    this.instancesSelectionnees.push([]);
    this.instancesLoading.push(false);
    this.cdr.detectChanges();
  }

  removeLigne(i: number): void {
    if (this.lignes.length > 1) {
      this.lignes.removeAt(i);
      this.sitesDispoParLigne.splice(i, 1);
      this.fournisseursDispoParLigne.splice(i, 1);
      this.dispoLoading.splice(i, 1);
      this.instancesParLigne.splice(i, 1);
      this.instancesSelectionnees.splice(i, 1);
      this.instancesLoading.splice(i, 1);
      this.cdr.detectChanges();
    }
  }

  onSourceTypeChange(i: number): void {
    this.lignes.at(i).patchValue({ siteId: null, fournisseurId: null });
    this.instancesParLigne[i] = [];
    this.instancesSelectionnees[i] = [];
    this.loadDispoForLigne(i);
    this.cdr.detectChanges();
  }

  // ── Chargement sources disponibles (site/fournisseur) ─────────
  loadDispoForLigne(i: number): void {
    const ligne    = this.lignes.at(i);
    const modeleId = ligne.get('modeleId')?.value;
    const qte      = ligne.get('qte')?.value;
    const source   = ligne.get('sourceType')?.value;
    if (!modeleId || !qte || qte < 1) return;

    this.dispoLoading[i] = true;
    // Réinitialiser les instances quand la source change
    this.instancesParLigne[i] = [];
    this.instancesSelectionnees[i] = [];
    this.cdr.detectChanges();

    if (source === 'site') {
      this.siteSvc.getSitesDispo(modeleId, qte).pipe(takeUntil(this.destroy$)).subscribe({
        next: list => {
          this.sitesDispoParLigne[i] = list;
          ligne.patchValue({ siteId: null });
          this.dispoLoading[i] = false;
          this.cdr.detectChanges();
        },
        error: () => { this.dispoLoading[i] = false; this.cdr.detectChanges(); }
      });
    } else {
      this.fournisseurSvc.getFournisseursDispo(modeleId, qte).pipe(takeUntil(this.destroy$)).subscribe({
        next: list => {
          this.fournisseursDispoParLigne[i] = list;
          ligne.patchValue({ fournisseurId: null });
          this.dispoLoading[i] = false;
          this.cdr.detectChanges();
        },
        error: () => { this.dispoLoading[i] = false; this.cdr.detectChanges(); }
      });
    }
  }

  // ── Chargement instances disponibles pour sélection ───────────
  /**
   * Appelé quand l'utilisateur choisit un site/fournisseur sur une ligne.
   * Charge les instances Materiel EN_STOCK pour ce modèle + source.
   */
  loadInstancesForLigne(i: number): void {
    const ligne         = this.lignes.at(i);
    const modeleId      = ligne.get('modeleId')?.value;
    const sourceType    = ligne.get('sourceType')?.value;
    const siteId        = ligne.get('siteId')?.value;
    const fournisseurId = ligne.get('fournisseurId')?.value;
 
    this.instancesParLigne[i]      = [];
    this.instancesSelectionnees[i] = [];
 
    if (!modeleId) return;
    if (sourceType === 'site'        && !siteId)        return;
    if (sourceType === 'fournisseur' && !fournisseurId) return;
 
    this.instancesLoading[i] = true;
    this.cdr.detectChanges();
 
    this.commandeSvc.getInstancesDisponibles(
      modeleId,
      sourceType === 'site'        ? siteId        : undefined,
      sourceType === 'fournisseur' ? fournisseurId : undefined
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: instances => {
        this.instancesParLigne[i] = instances;
        this.instancesLoading[i]  = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.instancesParLigne[i] = [];
        this.instancesLoading[i]  = false;
        this.cdr.detectChanges();
      }
    });
  }

  // ── Gestion de la sélection d'instances ──────────────────────

  isInstanceSelectionnee(ligneIdx: number, instanceId: number): boolean {
    return (this.instancesSelectionnees[ligneIdx] ?? []).includes(instanceId);
  }
 
  toggleInstance(ligneIdx: number, instanceId: number): void {
    const qteMax  = this.lignes.at(ligneIdx).get('qte')?.value ?? 0;
    const selected = this.instancesSelectionnees[ligneIdx] ?? [];
 
    if (selected.includes(instanceId)) {
      this.instancesSelectionnees[ligneIdx] = selected.filter(id => id !== instanceId);
    } else {
      if (selected.length >= qteMax) return;
      this.instancesSelectionnees[ligneIdx] = [...selected, instanceId];
    }
    this.cdr.detectChanges();
  }
 
  nbInstancesSelectionnees(i: number): number {
    return (this.instancesSelectionnees[i] ?? []).length;
  }
 
  maxSelectionnable(i: number): number {
    return this.lignes.at(i).get('qte')?.value ?? 0;
  }
 
  clearInstancesForLigne(i: number): void {
    this.instancesSelectionnees[i] = [];
    this.cdr.detectChanges();
  }

  // ── Libellé de l'instance dans la liste ──────────────────────
  instanceLabel(inst: MaterielInstanceDTO): string {
    if (inst.serielId) return inst.serielId;
    return `Instance #${inst.id} (sans n° série)`;
  }

  // ══════════════════════════════════════════════════════════════
  //  ALERTE TICKET
  // ══════════════════════════════════════════════════════════════

  onTicketChange(): void {
    const ticketId = this.commandeForm.get('ticketSm')?.value;
    this.commandesActivesTicket = [];
    this.showTicketAlerte       = false;

    if (!ticketId) { this.cdr.detectChanges(); return; }

    this.alerteLoading = true;
    this.cdr.detectChanges();

    this.commandeSvc.getCommandesActivesParTicket(ticketId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: actives => {
          this.alerteLoading          = false;
          this.commandesActivesTicket = actives;
          this.showTicketAlerte       = actives.length > 0;
          this.cdr.detectChanges();
        },
        error: () => { this.alerteLoading = false; this.cdr.detectChanges(); }
      });
  }

  confirmerMalgresAlerte(): void { this.showTicketAlerte = false; this.cdr.detectChanges(); }

  annulerAlerte(): void {
    this.commandeForm.patchValue({ ticketSm: null });
    this.commandesActivesTicket = [];
    this.showTicketAlerte       = false;
    this.cdr.detectChanges();
  }

  toggleModeSmax(value: boolean): void {
    this.modeSmax = value;
    this.commandeForm.patchValue({ ticketSm: null, numeroTicketExterne: '' });
    this.commandesActivesTicket = [];
    this.showTicketAlerte       = false;
    this.cdr.detectChanges();
  }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENTS
  // ══════════════════════════════════════════════════════════════

  loadCommandes(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();
    this.commandeSvc.getCommandes(
      this.currentPage, this.pageSize,
      'dateCommande', 'desc',
      this.searchQuery, this.filterStatut
    )
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (page: PageResponse<CommandeDTO>) => {
        this.allCommandes  = page.content;
        this.totalElements = page.totalElements;
        this.totalPages    = page.totalPages;
        this.applyFilters();
        this.tableLoading  = false;
        this.loading       = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.tableLoading = false;
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  loadTicketsAcceptes(): void {
    this.ticketSvc.getTicketsAcceptesParGestionnaire(this.gestionnaireId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: list => { this.ticketsAcceptes = list; this.cdr.detectChanges(); } });
  }

  loadModeles(): void {
    this.modeleSvc.getModeles(0, 500, '', undefined)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: page => { this.modeles = page.content; this.cdr.detectChanges(); } });
  }

  loadSites(): void {
    this.siteSvc.getSites(0, 200)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: page => { this.sites = page.content; this.cdr.detectChanges(); } });
  }

  loadFournisseurs(): void {
    this.fournisseurSvc.getFournisseurs(0, 200)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: page => { this.fournisseurs = page.content; this.cdr.detectChanges(); } });
  }

  applyFilters(): void {
    let result = [...this.allCommandes];
    if (this.filterStatut) result = result.filter(c => c.statut === this.filterStatut);
    this.commandes = result;
    this.cdr.detectChanges();
  }

  // ══════════════════════════════════════════════════════════════
  //  MODAL
  // ══════════════════════════════════════════════════════════════

  openCreate(): void {
    this.modeSmax                  = false;
    this.buildForm();
    this.sitesDispoParLigne        = [[]];
    this.fournisseursDispoParLigne = [[]];
    this.dispoLoading              = [false];
    this.instancesParLigne         = [[]];
    this.instancesSelectionnees    = [[]];
    this.instancesLoading          = [false];
    this.submitSuccess             = false;
    this.submitError               = '';
    this.commandesActivesTicket    = [];
    this.showTicketAlerte          = false;
    this.showModal                 = true;
    this.cdr.detectChanges();
  }

  closeModal(): void {
    this.modeSmax               = false;
    this.showModal              = false;
    this.submitSuccess          = false;
    this.submitError            = '';
    this.commandesActivesTicket = [];
    this.showTicketAlerte       = false;
    this.cdr.detectChanges();
  }

  openDetail(c: CommandeDTO): void  { this.detailCommande = c;    this.cdr.detectChanges(); }
  closeDetail(): void               { this.detailCommande = null; this.cdr.detectChanges(); }
  openAnnul(c: CommandeDTO): void   { this.annulTarget = c; this.annulMotif = ''; this.cdr.detectChanges(); }
  closeAnnul(): void                { this.annulTarget = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  CRÉATION
  // ══════════════════════════════════════════════════════════════

  submitCommande(): void {
    const val = this.commandeForm.value;

    if (!this.modeSmax && !val.ticketSm) {
      this.submitError = 'Veuillez sélectionner un ticket.';
      this.cdr.detectChanges(); return;
    }
    if (this.modeSmax && !val.numeroTicketExterne?.trim()) {
      this.submitError = 'Veuillez saisir un numéro de ticket SMAX.';
      this.cdr.detectChanges(); return;
    }
    if (this.commandeForm.invalid) {
      this.commandeForm.markAllAsTouched(); this.cdr.detectChanges(); return;
    }
    if (this.showTicketAlerte) {
      this.submitError = 'Veuillez confirmer ou annuler la sélection du ticket.';
      this.cdr.detectChanges(); return;
    }

    for (let i = 0; i < val.lignes.length; i++) {
      const l = val.lignes[i];
      if (l.sourceType === 'site' && !l.siteId) {
        this.submitError = `Ligne ${i + 1} : veuillez choisir un site source.`;
        this.cdr.detectChanges(); return;
      }
      if (l.sourceType === 'fournisseur' && !l.fournisseurId) {
        this.submitError = `Ligne ${i + 1} : veuillez choisir un fournisseur.`;
        this.cdr.detectChanges(); return;
      }
      const nbSelected = this.instancesSelectionnees[i]?.length ?? 0;
      if (nbSelected > l.qte) {
        this.submitError = `Ligne ${i + 1} : vous avez sélectionné ${nbSelected} instances pour une quantité de ${l.qte}.`;
        this.cdr.detectChanges(); return;
      }
    }

    this.modalLoading = true;
    this.submitError  = '';
    this.cdr.detectChanges();

    const payload: CommandeDTO = {
      ...(this.modeSmax
        ? { numeroTicketExterne: val.numeroTicketExterne.trim() }
        : { ticketSm: val.ticketSm }),
      gestionnaireId:    this.gestionnaireId,
      siteDestinationId: val.siteDestinationId ?? undefined,
      lignes: val.lignes.map((l: any, i: number) => {
        const selectedIds = this.instancesSelectionnees[i] ?? [];
        return {
          modeleId:      l.modeleId,
          qte:           l.qte,
          sourceType:    l.sourceType,
          siteId:        l.sourceType === 'site'        ? l.siteId        : undefined,
          fournisseurId: l.sourceType === 'fournisseur' ? l.fournisseurId : undefined,
          materielIds:   selectedIds.length > 0 ? selectedIds : undefined,
        } as LigneCommandeDTO;
      })
    };

    this.commandeSvc.creerCommande(payload).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.modalLoading = false;
        this.submitSuccess = true;
        this.cdr.detectChanges();
        setTimeout(() => { this.closeModal(); this.loadCommandes(); this.loadTicketsAcceptes(); }, 1500);
      },
      error: err => {
        this.modalLoading = false;
        this.submitError  = err.error ?? 'Une erreur est survenue.';
        this.cdr.detectChanges();
      }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  ANNULATION
  // ══════════════════════════════════════════════════════════════

  executeAnnul(): void {
    if (!this.annulTarget?.id) return;
    this.annulLoading = true;
    this.cdr.detectChanges();

    this.commandeSvc.annuler(this.annulTarget.id, this.gestionnaireId, this.annulMotif || 'Annulation manuelle')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.annulLoading = false;
          this.annulTarget  = null;
          this.loadCommandes();
          this.loadTicketsAcceptes();
          this.cdr.detectChanges();
        },
        error: err => {
          this.annulLoading = false;
          this.submitError  = err.error ?? 'Annulation impossible.';
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage = 0;
    this.loadCommandes();
  }

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadCommandes();
  }

  get pages(): number[]  { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number  { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  canAnnuler(c: CommandeDTO): boolean {
    return c.statut === 'Commandee'
        || c.statut === 'En_cours'
        || c.statut === 'A_expedier'
        || c.statut === 'Expedier';
  }

  openAnnulFromDrawer(commande: CommandeDTO | null): void {
    if (!commande) return;
    const ref = commande;
    this.closeDetail();
    this.openAnnul(ref);
  }

  onSearch(e: Event): void {
    this.search$.next((e.target as HTMLInputElement).value.trim());
  }

  clearSearch(): void {
    this.searchQuery = '';
    this.search$.next('');
    this.cdr.markForCheck();
  }

  // ══════════════════════════════════════════════════════════════
  //  VALIDATION HELPERS
  // ══════════════════════════════════════════════════════════════

  fieldError(path: string): string {
    const ctrl = this.commandeForm.get(path);
    if (!ctrl?.errors || !ctrl.touched) return '';
    if (ctrl.errors['required']) return 'Champ obligatoire';
    if (ctrl.errors['min'])      return `Minimum ${ctrl.errors['min'].min}`;
    return '';
  }

  ligneFieldError(i: number, field: string): string {
    const ctrl = this.lignes.at(i).get(field);
    if (!ctrl?.errors || !ctrl.touched) return '';
    if (ctrl.errors['required']) return 'Champ obligatoire';
    if (ctrl.errors['min'])      return `Minimum ${ctrl.errors['min'].min}`;
    return '';
  }

  trackByIdx(i: number): number { return i; }
  trackById(_: number, c: CommandeDTO): number { return c.id!; }
  trackByInstanceId(_: number, inst: MaterielInstanceDTO): number { return inst.id; }
}