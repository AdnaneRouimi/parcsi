// src/app/demandeur/components/tickets/tickets.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';
import { TicketService, TicketDTO, PageResponse } from '../../../features/tickets/ticket.service';
import { AuthService } from '../../../core/services/auth.service';
import { WsService } from '../../../features/websocket/ws.service';
import { SiteService, SiteDTO } from '../../../features/sites/site.service';

@Component({
  selector: 'app-tickets',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './tickets.component.html',
  styleUrls: ['./tickets.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MesTicketsComponent implements OnInit, OnDestroy {

  // ── Data ─────────────────────────────────────────────────────
  tickets:      TicketDTO[] = [];
  loading       = true;
  tableLoading  = false;

  sites: SiteDTO[] = [];
  sitesLoading = false;

  // ── Modal état ────────────────────────────────────────────────
  showModal     = false;
  modalMode:    'create' | 'edit' = 'create';
  selectedTicket: TicketDTO | null = null;
  detailTicket:   TicketDTO | null = null;
  deleteTarget:   TicketDTO | null = null;
  deleteLoading = false;

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────
  filterStatut = '';
  filterType   = '';

  // ── Recherche ─────────────────────────────────────────────────
  searchQuery = '';
  private search$ = new Subject<string>();

  // ── Formulaire ────────────────────────────────────────────────
  ticketForm!:  FormGroup;
  submitSuccess = false;
  submitError   = '';
  modalLoading  = false;

  demandeurId!: number;

  private formDestroy$ = new Subject<void>();
  private destroy$     = new Subject<void>();

  // ─────────────────────────────────────────────────────────────
  // Données statiques
  // ─────────────────────────────────────────────────────────────

  readonly types = [
    { value: 'incident',     label: 'Incident',     desc: 'Panne, dysfonctionnement ou problème technique' },
    { value: 'commande',     label: 'Commande',     desc: 'Demande de nouveau matériel ou accessoire'      },
    { value: 'recuperation', label: 'Récupération', desc: 'Retour ou récupération de matériel existant'    },
  ];

  readonly typesRecuperation = [
    {
      value: 'DEPLACEMENT',
      label: 'Déplacement',
      desc: 'Le matériel est transféré vers un autre site',
      icon: '🔄'
    },
    {
      value: 'RETOUR_STOCK',
      label: 'Retour stock',
      desc: 'Le matériel retourne au stock d\'origine (destination automatique)',
      icon: '📦'
    },
  ];

  readonly priorites = [
    { value: 'basse',    label: 'Basse',    color: 'p-basse'    },
    { value: 'moyenne',  label: 'Moyenne',  color: 'p-moyenne'  },
    { value: 'haute',    label: 'Haute',    color: 'p-haute'    },
    { value: 'critique', label: 'Critique', color: 'p-critique' },
  ];

  readonly statutColors: Record<string, string> = {
    ouvert:   's-ouvert',
    accepte:  's-accepte',
    refuse:   's-refuse',
    en_cours: 's-encours',
    traite:   's-traite',
  };

  readonly statutLabels: Record<string, string> = {
    ouvert:   'Ouvert',
    accepte:  'Accepté',
    refuse:   'Refusé',
    en_cours: 'En cours',
    traite:   'Traité',
  };

  constructor(
    private fb:          FormBuilder,
    private ticketSvc:   TicketService,
    private authService: AuthService,
    private siteSvc:     SiteService,
    private cdr:         ChangeDetectorRef,
    private ws:          WsService
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.id) return;
    this.demandeurId = user.id;

    this.buildForm();
    this.loadSites();

    this.search$.pipe(
      debounceTime(350),
      distinctUntilChanged(),
      takeUntil(this.destroy$)
    ).subscribe(q => {
      this.searchQuery = q;
      this.currentPage = 0;
      this.loadTickets();
    });

    this.loadTickets();

    this.ws.listen('/topic/tickets')
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => this.loadTickets());
  }

  ngOnDestroy(): void {
    this.formDestroy$.next();
    this.formDestroy$.complete();
    this.destroy$.next();
    this.destroy$.complete();
  }

  // ═══════════════════════════════════════════════════════════════
  // FORMULAIRE
  // ═══════════════════════════════════════════════════════════════

  private buildForm(ticket?: TicketDTO): void {
    this.formDestroy$.next();

    const type             = ticket?.type ?? '';
    const typeRecuperation = ticket?.typeRecuperation ?? null;

    this.ticketForm = this.fb.group({
      type:             [type,             Validators.required],
      titre:            [ticket?.titre       ?? '', [Validators.required, Validators.minLength(5), Validators.maxLength(100)]],
      description:      [ticket?.description ?? '', [Validators.required, Validators.minLength(10)]],
      priorite:         [ticket?.priorite    ?? '', Validators.required],
      typeRecuperation: [typeRecuperation],        // null pour commande/incident
      siteDestination:  [ticket?.siteDestination ?? null],
    });

    this.applyValidators(type, typeRecuperation);

    // Réagit aux changements de type
    this.ticketForm.get('type')!.valueChanges
      .pipe(takeUntil(this.formDestroy$))
      .subscribe(t => {
        this.ticketForm.get('typeRecuperation')?.setValue(null, { emitEvent: false });
        this.ticketForm.get('siteDestination')?.setValue(null, { emitEvent: false });
        this.applyValidators(t, null);
        this.cdr.detectChanges();
      });

    // Réagit aux changements de typeRecuperation (pour activer/désactiver siteDestination)
    this.ticketForm.get('typeRecuperation')!.valueChanges
      .pipe(takeUntil(this.formDestroy$))
      .subscribe(tr => {
        this.ticketForm.get('siteDestination')?.setValue(null, { emitEvent: false });
        this.applyValidators(this.currentType, tr);
        this.cdr.detectChanges();
      });
  }

  /**
   * Applique les validators selon le type et le typeRecuperation.
   *
   * commande / incident   → siteDestination requis, typeRecuperation ignoré
   * recuperation DEPLACEMENT  → typeRecuperation requis + siteDestination requis
   * recuperation RETOUR_STOCK → typeRecuperation requis, siteDestination libre (null)
   * (aucun type)          → tout optionnel
   */
  private applyValidators(type: string, typeRecuperation: string | null): void {
    const trCtrl   = this.ticketForm.get('typeRecuperation');
    const destCtrl = this.ticketForm.get('siteDestination');
    if (!trCtrl || !destCtrl) return;

    trCtrl.clearValidators();
    destCtrl.clearValidators();

    switch (type) {
      case 'commande':
      case 'incident':
        // typeRecuperation non applicable
        trCtrl.setValue(null, { emitEvent: false });
        destCtrl.setValidators([Validators.required, Validators.minLength(2)]);
        break;

      case 'recuperation':
        trCtrl.setValidators([Validators.required]);
        if (typeRecuperation === 'DEPLACEMENT') {
          destCtrl.setValidators([Validators.required, Validators.minLength(2)]);
        } else {
          // RETOUR_STOCK ou non encore choisi — siteDestination optionnel
          destCtrl.clearValidators();
          destCtrl.setValue(null, { emitEvent: false });
        }
        break;

      default:
        trCtrl.setValue(null, { emitEvent: false });
        destCtrl.setValue(null, { emitEvent: false });
        break;
    }

    trCtrl.updateValueAndValidity({ emitEvent: false });
    destCtrl.updateValueAndValidity({ emitEvent: false });
  }

  // ─────────────────────────────────────────────────────────────
  // Getters formulaire
  // ─────────────────────────────────────────────────────────────

  get currentType(): string {
    return this.ticketForm?.get('type')?.value ?? '';
  }

  get currentTypeRecuperation(): string | null {
    return this.ticketForm?.get('typeRecuperation')?.value ?? null;
  }

  /** Affiche le bloc typeRecuperation uniquement pour les tickets récupération */
  get showTypeRecuperation(): boolean {
    return this.currentType === 'recuperation';
  }

  /** Affiche siteDestination pour commande, incident, et récupération DEPLACEMENT */
  get showSiteDestination(): boolean {
    if (['commande', 'incident'].includes(this.currentType)) return true;
    if (this.currentType === 'recuperation') return this.currentTypeRecuperation === 'DEPLACEMENT';
    return false;
  }

  get siteDestinationLabel(): string {
    switch (this.currentType) {
      case 'commande':     return 'Site de livraison';
      case 'incident':     return 'Site concerné';
      case 'recuperation': return 'Site de destination du transfert';
      default:             return 'Site destination';
    }
  }

  // ─────────────────────────────────────────────────────────────
  // Getters drawer
  // ─────────────────────────────────────────────────────────────

  get drawerShowSiteDestination(): boolean {
    if (!this.detailTicket) return false;
    if (this.detailTicket.type === 'recuperation')
      return this.detailTicket.typeRecuperation === 'DEPLACEMENT'
          && !!this.detailTicket.siteDestination;
    return !!this.detailTicket.siteDestination;
  }

  get drawerSiteDestinationLabel(): string {
    switch (this.detailTicket?.type) {
      case 'commande':     return 'Site de livraison';
      case 'incident':     return 'Site concerné';
      case 'recuperation': return 'Site de destination';
      default:             return 'Site destination';
    }
  }

  // ═══════════════════════════════════════════════════════════════
  // CHARGEMENT
  // ═══════════════════════════════════════════════════════════════

  loadTickets(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.ticketSvc.getTicketsByDemandeur(
      this.demandeurId,
      this.currentPage,
      this.pageSize,
      this.searchQuery,
      this.filterType,
      this.filterStatut
    ).pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<TicketDTO>) => {
          this.tickets       = page.content;
          this.totalElements = page.totalElements;
          this.totalPages    = page.totalPages;
          this.tableLoading  = false;
          this.loading       = false;

          if (this.detailTicket) {
            const updated = this.tickets.find(t => t.id === this.detailTicket!.id);
            if (updated) this.detailTicket = updated;
          }

          this.cdr.detectChanges();
        },
        error: () => {
          this.tableLoading = false;
          this.loading      = false;
          this.cdr.detectChanges();
        }
      });
  }

  loadSites(): void {
    this.sitesLoading = true;
    this.siteSvc.getAll()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (list) => {
          this.sites        = list;
          this.sitesLoading = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.sitesLoading = false;
          this.cdr.detectChanges();
        }
      });
  }

  onSearch(e: Event): void {
    this.search$.next((e.target as HTMLInputElement).value.trim());
  }

  clearSearch(): void {
    this.searchQuery = '';
    this.search$.next('');
    this.cdr.markForCheck();
  }

  // ═══════════════════════════════════════════════════════════════
  // MODALS / DRAWER
  // ═══════════════════════════════════════════════════════════════

  openCreate(): void {
    this.modalMode      = 'create';
    this.selectedTicket = null;
    this.submitSuccess  = false;
    this.submitError    = '';
    this.buildForm();
    this.showModal = true;
    this.cdr.detectChanges();
  }

  openEdit(ticket: TicketDTO): void {
    if (!this.canEdit(ticket)) return;
    this.modalMode      = 'edit';
    this.selectedTicket = ticket;
    this.submitSuccess  = false;
    this.submitError    = '';
    this.buildForm(ticket);
    this.showModal = true;
    this.cdr.detectChanges();
  }

  openEditFromDrawer(ticket: TicketDTO | null): void {
    if (!ticket) return;
    const ref = ticket;
    this.detailTicket = null;
    this.openEdit(ref);
    this.cdr.detectChanges();
  }

  confirmDeleteFromDrawer(ticket: TicketDTO | null): void {
    if (!ticket) return;
    const ref = ticket;
    this.detailTicket = null;
    this.confirmDelete(ref);
    this.cdr.detectChanges();
  }

  closeModal(): void {
    this.showModal      = false;
    this.selectedTicket = null;
    this.submitSuccess  = false;
    this.submitError    = '';
    this.cdr.detectChanges();
  }

  openDetail(ticket: TicketDTO): void {
    this.detailTicket = ticket;
    this.cdr.detectChanges();
  }

  closeDetail(): void {
    this.detailTicket = null;
    this.cdr.detectChanges();
  }

  confirmDelete(ticket: TicketDTO): void {
    if (!this.canEdit(ticket)) return;
    this.deleteTarget = ticket;
    this.cdr.detectChanges();
  }

  cancelDelete(): void {
    this.deleteTarget = null;
    this.cdr.detectChanges();
  }

  // ═══════════════════════════════════════════════════════════════
  // RÈGLES MÉTIER
  // ═══════════════════════════════════════════════════════════════

  canEdit(ticket: TicketDTO): boolean {
    return ticket.statut === 'ouvert';
  }

  selectType(val: string): void {
    this.ticketForm.get('type')?.setValue(val);
    this.cdr.detectChanges();
  }

  selectTypeRecuperation(val: string): void {
    this.ticketForm.get('typeRecuperation')?.setValue(val);
    this.cdr.detectChanges();
  }

  selectPriorite(val: string): void {
    this.ticketForm.get('priorite')?.setValue(val);
    this.cdr.detectChanges();
  }

  // ═══════════════════════════════════════════════════════════════
  // SOUMISSION
  // ═══════════════════════════════════════════════════════════════

  submitTicket(): void {
    if (this.ticketForm.invalid) {
      this.ticketForm.markAllAsTouched();
      this.cdr.detectChanges();
      return;
    }

    this.modalLoading = true;
    this.submitError  = '';
    this.cdr.detectChanges();

    const fv   = this.ticketForm.value;
    const type = (fv.type as string)?.toLowerCase();
    const tr   = fv.typeRecuperation as string | null;

    // siteDestination : présent pour commande/incident ou récupération DEPLACEMENT uniquement
    const siteDestination: string | null =
      type === 'commande' || type === 'incident'
        ? (fv.siteDestination || null)
        : type === 'recuperation' && tr === 'DEPLACEMENT'
          ? (fv.siteDestination || null)
          : null;   // RETOUR_STOCK → null, calculé côté backend

    const payload: TicketDTO = {
      ...fv,
      type,
      priorite:         fv.priorite?.toLowerCase(),
      demandeurId:      this.demandeurId,
      typeRecuperation: type === 'recuperation' ? tr : null,
      siteDestination,
    };

    const obs = this.modalMode === 'create'
      ? this.ticketSvc.creerTicket(payload)
      : this.ticketSvc.modifierTicket(this.selectedTicket!.id!, payload);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: (savedTicket: TicketDTO) => {
        this.modalLoading  = false;
        this.submitSuccess = true;

        if (this.modalMode === 'edit' && this.detailTicket?.id === savedTicket.id) {
          this.detailTicket = savedTicket;
        }

        this.cdr.detectChanges();
        setTimeout(() => {
          this.closeModal();
          this.currentPage = 0;
          this.loadTickets();
        }, 1500);
      },
      error: (err) => {
        this.modalLoading = false;
        this.submitError  = err.error ?? 'Une erreur est survenue.';
        this.cdr.detectChanges();
      }
    });
  }

  // ═══════════════════════════════════════════════════════════════
  // SUPPRESSION
  // ═══════════════════════════════════════════════════════════════

  executeDelete(): void {
    if (!this.deleteTarget?.id) return;
    this.deleteLoading = true;
    this.cdr.detectChanges();

    this.ticketSvc.deleteTicket(this.deleteTarget.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.deleteLoading = false;
          this.deleteTarget  = null;
          this.currentPage   = 0;
          this.loadTickets();
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.deleteLoading = false;
          this.submitError   = err.error ?? 'Suppression impossible.';
          this.cdr.detectChanges();
        }
      });
  }

  // ═══════════════════════════════════════════════════════════════
  // FILTRES
  // ═══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage  = 0;
    this.loadTickets();
  }

  onFilterType(t: string): void {
    this.filterType  = t;
    this.currentPage = 0;
    this.loadTickets();
  }

  // ═══════════════════════════════════════════════════════════════
  // PAGINATION
  // ═══════════════════════════════════════════════════════════════

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadTickets();
  }

  get pages():   number[] { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number   { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  // ═══════════════════════════════════════════════════════════════
  // VALIDATION
  // ═══════════════════════════════════════════════════════════════

  fieldError(field: string): string {
    const c = this.ticketForm.get(field);
    if (!c?.errors || !c.touched) return '';
    if (c.errors['required'])  return 'Champ obligatoire';
    if (c.errors['minlength']) return `Minimum ${c.errors['minlength'].requiredLength} caractères`;
    if (c.errors['maxlength']) return `Maximum ${c.errors['maxlength'].requiredLength} caractères`;
    return '';
  }

  trackById(_: number, t: TicketDTO): number { return t.id!; }
}