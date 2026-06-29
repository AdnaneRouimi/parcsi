// src/app/gestionnaire/components/recuperations/recuperations.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ReactiveFormsModule, FormsModule,
  FormBuilder, FormGroup, FormArray, Validators
} from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';

import {
  RecuperationService,
  RecuperationDTO,
  LigneRecuperationDTO,
  StatutRecuperation,
  TypeRecuperation,
  PageResponse
} from '../../../features/recuperations/recuperation.service';

import { TicketService, TicketDTO }   from '../../../features/tickets/ticket.service';
import { AuthService }                from '../../../core/services/auth.service';
import { SiteService, SiteDTO }       from '../../../features/sites/site.service';
import { WsService }                  from '../../../features/websocket/ws.service';

// ── DTO minimal pour le matériel disponible ──────────────────────
export interface MaterielInstanceDTO {
  id:       number;
  serielId?: string;
  statut:   string;
  modeleNom?: string;
  siteNom?:   string;
}

@Component({
  selector: 'app-recuperations',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: './recuperations.component.html',
  styleUrls: ['./recuperations.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RecuperationsComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  recuperations: RecuperationDTO[] = [];
  tableLoading  = false;
  loading       = true;

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────
  filterStatut = '';

  // ── Recherche ─────────────────────────────────────────────────
  searchQuery = '';
  private search$ = new Subject<string>();

  // ── Modal création ────────────────────────────────────────────
  showModal     = false;
  modalLoading  = false;
  submitSuccess = false;
  submitError   = '';

  // ── Mode ticket ───────────────────────────────────────────────
  modeSmax = false;

  // ── Détail / Annulation ───────────────────────────────────────
  detailRecuperation: RecuperationDTO | null = null;
  annulTarget:        RecuperationDTO | null = null;
  annulLoading  = false;
  annulMotif    = '';

  // ── Formulaire ────────────────────────────────────────────────
  recuperationForm!: FormGroup;

  // ── Instances disponibles ─────────────────────────────────────
  /** Instances EN STOCK/FONCTIONNEL sur le site source, par ligne */
  instancesParLigne:     (MaterielInstanceDTO[] | undefined)[] = [[]];
  instancesSelectionnees: (string[] | undefined)[] = [[]];  // serielIds
  instancesLoading:       boolean[] = [false];

  // ── Listes pour selects ───────────────────────────────────────
  ticketsAcceptes: TicketDTO[] = [];
  sites:           SiteDTO[]   = [];

  gestionnaireId!: number;

  // ── Types de récupération ─────────────────────────────────────
  readonly typeOptions: { value: TypeRecuperation; label: string; desc: string; icon: string }[] = [
    {
        value: 'DEPLACEMENT',
        label: 'Déplacement',
        desc:  'Transfert inter-sites — le matériel reste Fonctionnel',
        icon:  'M5 12h14M12 5l7 7-7 7'
    },
    {
        value: 'RETOUR_STOCK',
        label: 'Retour stock',
        desc:  'Retour vers le stock d\'origine du matériel',
        icon:  'M3 12l9-9 9 9M4 10v10a1 1 0 001 1h5m4 0h5a1 1 0 001-1V10'
    }
    ];

    readonly typeColors: Record<string, string> = {
    DEPLACEMENT:   't-deplacement',
    RETOUR_STOCK:  't-retour-stock',
    };

    readonly typeLabels: Record<string, string> = {
    DEPLACEMENT:   'Déplacement',
    RETOUR_STOCK:  'Retour stock',
    };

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



  private destroy$ = new Subject<void>();

  constructor(
    private fb:             FormBuilder,
    private recuperationSvc: RecuperationService,
    private ticketSvc:      TicketService,
    private siteSvc:        SiteService,
    private authService:    AuthService,
    private cdr:            ChangeDetectorRef,
    private ws:             WsService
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
      this.loadRecuperations();
    });

    this.loadRecuperations();
    this.loadTicketsAcceptes();
    this.loadSites();

    this.ws.listen('/topic/recuperations')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        this.loadRecuperations();
      });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  FORMULAIRE
  // ══════════════════════════════════════════════════════════════

  private buildForm(): void {
    this.recuperationForm = this.fb.group({
      typeRecuperation:    ['DEPLACEMENT', Validators.required],
      ticketSm:            [null],
      numeroTicketExterne: [''],
      siteDestinationId:   [null],   // requis seulement pour DEPLACEMENT
      lignes:              this.fb.array([this.buildLigne()])
    });

    // Écoute les changements de type pour la validation siteDestination
    this.recuperationForm.get('typeRecuperation')!.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        this.onTypeChange();
        this.cdr.detectChanges();
      });
  }

  buildLigne(): FormGroup {
    return this.fb.group({
      serielId:   ['', Validators.required],
      // champs enrichis (lecture seule — retournés par le backend mais pas envoyés)
      modeleNom:  [{ value: '', disabled: true }],
      siteNom:    [{ value: '', disabled: true }],
    });
  }

  get lignes(): FormArray { return this.recuperationForm.get('lignes') as FormArray; }

  get typeRecuperation(): TypeRecuperation {
    return this.recuperationForm.get('typeRecuperation')?.value ?? 'DEPLACEMENT';
  }

  get isDeplacement(): boolean { return this.typeRecuperation === 'DEPLACEMENT'; }

  onTypeChange(): void {
    const siteDestCtrl = this.recuperationForm.get('siteDestinationId');
    if (!this.isDeplacement) {
      siteDestCtrl?.setValue(null);
    }
    // Vider les instances sélectionnées (le stock-dest change)
    this.instancesSelectionnees = this.instancesSelectionnees.map(() => []);
    this.cdr.detectChanges();
  }

  addLigne(): void {
    this.lignes.push(this.buildLigne());
    this.instancesParLigne.push([]);
    this.instancesSelectionnees.push([]);
    this.instancesLoading.push(false);
    this.cdr.detectChanges();
  }

  removeLigne(i: number): void {
    if (this.lignes.length > 1) {
      this.lignes.removeAt(i);
      this.instancesParLigne.splice(i, 1);
      this.instancesSelectionnees.splice(i, 1);
      this.instancesLoading.splice(i, 1);
      this.cdr.detectChanges();
    }
  }

  // ── Chargement des instances disponibles pour un site source ──
  loadInstancesPourSite(siteId: number, ligneIdx: number): void {
    const modeleId = null; // pas de filtre modèle dans récupération — on liste tout le FONCTIONNEL du site
    this.instancesParLigne[ligneIdx] = [];
    this.instancesSelectionnees[ligneIdx] = [];
    this.instancesLoading[ligneIdx] = true;
    this.cdr.detectChanges();

    this.recuperationSvc.getInstancesDisponibles(modeleId!, siteId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: instances => {
          this.instancesParLigne[ligneIdx] = instances as unknown as MaterielInstanceDTO[];
          this.instancesLoading[ligneIdx] = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.instancesParLigne[ligneIdx] = [];
          this.instancesLoading[ligneIdx]  = false;
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENTS
  // ══════════════════════════════════════════════════════════════

  loadRecuperations(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.recuperationSvc.getRecuperationsByGestionnaire(
      this.gestionnaireId,
      this.currentPage, this.pageSize,
      this.searchQuery, this.filterStatut
    )
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (page: PageResponse<RecuperationDTO>) => {
        this.recuperations = page.content;
        this.totalElements = page.totalElements;
        this.totalPages    = page.totalPages;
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

  loadSites(): void {
    this.siteSvc.getSites(0, 200)
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: page => { this.sites = page.content; this.cdr.detectChanges(); } });
  }

  // ══════════════════════════════════════════════════════════════
  //  MODAL
  // ══════════════════════════════════════════════════════════════

  openCreate(): void {
    this.modeSmax = false;
    this.buildForm();
    this.instancesParLigne      = [[]];
    this.instancesSelectionnees = [[]];
    this.instancesLoading       = [false];
    this.submitSuccess          = false;
    this.submitError            = '';
    this.showModal              = true;
    this.cdr.detectChanges();
  }

  closeModal(): void {
    this.modeSmax      = false;
    this.showModal     = false;
    this.submitSuccess = false;
    this.submitError   = '';
    this.cdr.detectChanges();
  }

  openDetail(r: RecuperationDTO): void  { this.detailRecuperation = r;    this.cdr.detectChanges(); }
  closeDetail(): void                   { this.detailRecuperation = null; this.cdr.detectChanges(); }
  openAnnul(r: RecuperationDTO): void   { this.annulTarget = r; this.annulMotif = ''; this.cdr.detectChanges(); }
  closeAnnul(): void                    { this.annulTarget = null; this.cdr.detectChanges(); }

  openAnnulFromDrawer(r: RecuperationDTO | null): void {
    if (!r) return;
    const ref = r;
    this.closeDetail();
    this.openAnnul(ref);
  }

  toggleModeSmax(value: boolean): void {
    this.modeSmax = value;
    this.recuperationForm.patchValue({ ticketSm: null, numeroTicketExterne: '' });
    this.cdr.detectChanges();
  }

  // ══════════════════════════════════════════════════════════════
  //  CRÉATION
  // ══════════════════════════════════════════════════════════════

  submitRecuperation(): void {
    const val = this.recuperationForm.value;

    if (!this.modeSmax && !val.ticketSm) {
      this.submitError = 'Veuillez sélectionner un ticket.';
      this.cdr.detectChanges(); return;
    }
    if (this.modeSmax && !val.numeroTicketExterne?.trim()) {
      this.submitError = 'Veuillez saisir un numéro de ticket SMAX.';
      this.cdr.detectChanges(); return;
    }
    if (this.isDeplacement && !val.siteDestinationId) {
      this.submitError = 'Un déplacement nécessite un site destination.';
      this.cdr.detectChanges(); return;
    }
    if (this.recuperationForm.invalid) {
      this.recuperationForm.markAllAsTouched(); this.cdr.detectChanges(); return;
    }
    if (!val.lignes?.length) {
      this.submitError = 'Ajoutez au moins une ligne (matériel).';
      this.cdr.detectChanges(); return;
    }
    for (let i = 0; i < val.lignes.length; i++) {
      if (!val.lignes[i].serielId?.trim()) {
        this.submitError = `Ligne ${i + 1} : le numéro de série est obligatoire.`;
        this.cdr.detectChanges(); return;
      }
    }

    this.modalLoading = true;
    this.submitError  = '';
    this.cdr.detectChanges();

    const payload: RecuperationDTO = {
      typeRecuperation: val.typeRecuperation as TypeRecuperation,
      gestionnaireId:   this.gestionnaireId,
      siteDestinationId: this.isDeplacement ? val.siteDestinationId : undefined,
      ...(this.modeSmax
        ? { numeroTicketExterne: val.numeroTicketExterne.trim() }
        : { ticketSm: val.ticketSm }),
      lignes: val.lignes.map((l: any): LigneRecuperationDTO => ({
        serielId: l.serielId.trim()
      }))
    };

    this.recuperationSvc.creerRecuperation(payload)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.modalLoading  = false;
          this.submitSuccess = true;
          this.cdr.detectChanges();
          setTimeout(() => { this.closeModal(); this.loadRecuperations(); }, 1500);
        },
        error: err => {
          this.modalLoading = false;
          this.submitError  = err.error?.message ?? err.error ?? 'Une erreur est survenue.';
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

    this.recuperationSvc.annulerRecuperation(
      this.annulTarget.id,
      this.gestionnaireId,
      this.annulMotif || 'Annulation manuelle'
    )
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: () => {
        this.annulLoading = false;
        this.annulTarget  = null;
        this.loadRecuperations();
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

  canAnnuler(r: RecuperationDTO): boolean {
    return r.statut !== 'Receptionnee' && r.statut !== 'Annulee';
  }

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  onSearch(e: Event): void {
    this.search$.next((e.target as HTMLInputElement).value.trim());
  }

  clearSearch(): void {
    this.searchQuery = '';
    this.search$.next('');
    this.cdr.markForCheck();
  }

  ligneFieldError(i: number, field: string): string {
    const ctrl = this.lignes.at(i).get(field);
    if (!ctrl?.errors || !ctrl.touched) return '';
    if (ctrl.errors['required']) return 'Champ obligatoire';
    return '';
  }

  trackById(_: number, r: RecuperationDTO): number { return r.id!; }
  trackByIdx(i: number): number { return i; }

  /** Nom complet du gestionnaire */
  gestionnaireLabel(r: RecuperationDTO): string {
    return [r.gestionnairePrenom, r.gestionnaireNom].filter(Boolean).join(' ');
  }

  /** Nombre de lignes d'une récupération */
  nbLignes(r: RecuperationDTO): number {
    return r.lignes?.length ?? 0;
  }

  /** Résumé court des matériels récupérés */
  resumeLignes(r: RecuperationDTO): string {
    if (!r.lignes?.length) return 'Aucun matériel';
    const modeles = [...new Set(r.lignes.map(l => l.modeleNom).filter(Boolean))];
    if (modeles.length === 0) return `${r.lignes.length} matériel(s)`;
    if (modeles.length === 1) return `${r.lignes.length}× ${modeles[0]}`;
    return `${r.lignes.length} matériels (${modeles.length} modèles)`;
  }
}