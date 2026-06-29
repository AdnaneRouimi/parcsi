// src/app/gestionnaire/components/tickets/tickets-gestionnaire.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';
import { TicketService, TicketDTO, PageResponse } from '../../../features/tickets/ticket.service';
import { AuthService } from '../../../core/services/auth.service';

import { WsService } from '../../../features/websocket/ws.service';

@Component({
  selector: 'app-tickets-gestionnaire',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './tickets-gestionnaire.component.html',
  styleUrls: ['./tickets-gestionnaire.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TicketsGestionnaireComponent implements OnInit, OnDestroy {

  // ── Data ──────────────────────────────────────────────────────
  tickets:     TicketDTO[] = [];
  tableLoading = true;

  // ── Pagination ────────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ───────────────────────────────────────────────────
  filterStatut = '';
  filterType   = '';

  // ── Recherche ─────────────────────────────────────────────────
  searchQuery     = '';
  private search$ = new Subject<string>();

  // ── Drawer détail ─────────────────────────────────────────────
  detailTicket: TicketDTO | null = null;

  // ── Accepter ──────────────────────────────────────────────────
  acceptLoading = false;

  // ── Modal refus ───────────────────────────────────────────────
  refusTarget:  TicketDTO | null = null;
  refusLoading  = false;
  refusError    = '';
  refusForm!:   FormGroup;

  gestionnaireId!: number;

  // ── Lookup tables (utilisées dans le HTML) ────────────────────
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

  readonly typeLabels: Record<string, string> = {
    incident: 'Incident',
    commande: 'Commande',
    recuperation: 'Récupération'
  };

  readonly prioriteLabels: Record<string, string> = {
    basse:    'Basse',
    moyenne:  'Moyenne',
    haute:    'Haute',
    critique: 'Critique',
  };

  readonly prioriteColors: Record<string, string> = {
    basse:    'pd-basse',
    moyenne:  'pd-moyenne',
    haute:    'pd-haute',
    critique: 'pd-critique',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private fb: FormBuilder,
    private ticketSvc: TicketService,
    private authService: AuthService,
    private cdr: ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (user?.id) this.gestionnaireId = user.id;

    this.buildRefusForm();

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
    .subscribe(() => {
      this.loadTickets();
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  // ── Form refus ────────────────────────────────────────────────

  private buildRefusForm(): void {
    this.refusForm = this.fb.group({
      commentaire: ['', [Validators.required, Validators.minLength(5)]]
    });
  }

  // ── Chargement ───────────────────────────────────────────────

  loadTickets(): void {
    this.tableLoading = true;
    this.cdr.markForCheck();

    this.ticketSvc.getTickets(
      this.currentPage,
      this.pageSize,
      'dateCreation',
      'desc',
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
          this.cdr.detectChanges();
        },
        error: () => {
          this.tableLoading = false;
          this.cdr.detectChanges();
        }
      });
  }

  // ── Recherche ─────────────────────────────────────────────────

  onSearch(e: Event): void {
    this.search$.next((e.target as HTMLInputElement).value.trim());
  }

  clearSearch(): void {
    this.searchQuery = '';
    this.search$.next('');
    this.cdr.markForCheck();
  }

  // ── Filtres ───────────────────────────────────────────────────

  onFilterType(t: string): void {
    this.filterType  = t;
    this.currentPage = 0;
    this.loadTickets();
  }

  onFilterStatut(s: string): void {
    this.filterStatut = s;
    this.currentPage  = 0;
    this.loadTickets();
  }

  // ── Pagination ────────────────────────────────────────────────

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadTickets();
  }

  get pages():   number[] { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number   { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  // ── Drawer ────────────────────────────────────────────────────

  openDetail(ticket: TicketDTO): void {
    this.detailTicket = ticket;
    this.cdr.detectChanges();
  }

  closeDetail(): void {
    this.detailTicket = null;
    this.cdr.detectChanges();
  }

  // ── Règle métier : action possible si ticket ouvert + commande ──

  canAct(ticket: TicketDTO | null): boolean {
    if (!ticket) return false;
    return ticket.statut === 'ouvert'
      && ['commande', 'recuperation'].includes(ticket.type);
  }

  // ── Accepter depuis le drawer ──────────────────────────────────

  accepterFromDrawer(ticket: TicketDTO | null): void {
    if (!ticket?.id || !this.gestionnaireId) return;
    this.acceptLoading = true;
    this.cdr.detectChanges();

    this.ticketSvc.accepterParGestionnaire(ticket.id, this.gestionnaireId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.acceptLoading = false;
          this.closeDetail();
          this.loadTickets();
        },
        error: () => {
          this.acceptLoading = false;
          this.cdr.detectChanges();
        }
      });
  }

  // ── Refus depuis le drawer ────────────────────────────────────

  openRefusFromDrawer(ticket: TicketDTO | null): void {
    if (!ticket) return;
    this.refusTarget = ticket;
    this.refusError  = '';
    this.buildRefusForm();
    this.closeDetail();
    this.cdr.detectChanges();
  }

  cancelRefus(): void {
    this.refusTarget = null;
    this.refusError  = '';
    this.cdr.detectChanges();
  }

  submitRefus(): void {
    if (this.refusForm.invalid) {
      this.refusForm.markAllAsTouched();
      this.cdr.detectChanges();
      return;
    }
    if (!this.refusTarget?.id || !this.gestionnaireId) return;

    this.refusLoading = true;
    this.refusError   = '';
    this.cdr.detectChanges();

    this.ticketSvc.refuser(
      this.refusTarget.id,
      this.gestionnaireId,
      this.refusForm.value.commentaire
    ).pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.refusLoading = false;
          this.refusTarget  = null;
          this.loadTickets();
        },
        error: (err) => {
          this.refusLoading = false;
          this.refusError   = err.error ?? 'Une erreur est survenue.';
          this.cdr.detectChanges();
        }
      });
  }

  // ── Validation refus form ────────────────────────────────────

  fieldError(field: string): string {
    const c = this.refusForm.get(field);
    if (!c?.errors || !c.touched) return '';
    if (c.errors['required'])  return 'Champ obligatoire';
    if (c.errors['minlength']) return `Minimum ${c.errors['minlength'].requiredLength} caractères`;
    return '';
  }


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
      case 'recuperation': return 'Site de transfert';
      default:             return 'Site destination';
    }
  }

  trackById(_: number, t: TicketDTO): number { return t.id!; }
}