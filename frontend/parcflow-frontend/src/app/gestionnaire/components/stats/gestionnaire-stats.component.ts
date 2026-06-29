// src/app/gestionnaire/components/gestionnaire-stats/gestionnaire-stats.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subject, forkJoin, takeUntil } from 'rxjs';

import { TicketService, TicketDTO, PageResponse } from '../../../features/tickets/ticket.service';
import { CommandeService, CommandeDTO }           from '../../../features/commandes/commande.service';
import { AuthService }                            from '../../../core/services/auth.service';

export type GStatTab = 'tickets' | 'commandes';

@Component({
  selector: 'app-gestionnaire-stats',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './gestionnaire-stats.component.html',
  styleUrls: ['./gestionnaire-stats.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GestionnaireStatsComponent implements OnInit, OnDestroy {

  activeTab: GStatTab = 'tickets';
  gestionnaireId!: number;
  loading = true;

  // ── TICKETS ──────────────────────────────────────────────────
  tickets: TicketDTO[] = [];

  ticketKpi = { total: 0, enCours: 0, traite: 0, refuse: 0 };

  get ticketsByStatut() {
    return [
      { label: 'En cours',  count: this.ticketKpi.enCours, color: 'purple', dot: '#a78bfa' },
      { label: 'Traités',   count: this.ticketKpi.traite,  color: 'green',  dot: '#22c55e' },
      { label: 'Refusés',   count: this.ticketKpi.refuse,  color: 'red',    dot: '#ef4444' },
    ];
  }

  get ticketsByPriorite() {
    const map: Record<string, number> = { basse: 0, moyenne: 0, haute: 0, critique: 0 };
    this.tickets.forEach(t => { if (t.priorite) map[t.priorite]++; });
    return [
      { label: 'Critique', count: map['critique'], color: '#ef4444' },
      { label: 'Haute',    count: map['haute'],    color: '#fb923c' },
      { label: 'Moyenne',  count: map['moyenne'],  color: '#facc15' },
      { label: 'Basse',    count: map['basse'],    color: '#4ade80' },
    ];
  }

  get maxPriorite() {
    return Math.max(...this.ticketsByPriorite.map(p => p.count), 1);
  }

  get recentTickets() { return this.tickets.slice(0, 5); }

  // Donut tickets (en_cours / traite / refuse)
  get ticketDonutTotal() { return this.ticketKpi.enCours + this.ticketKpi.traite + this.ticketKpi.refuse; }

  ticketDonutDash(index: number): string {
    const vals = [this.ticketKpi.enCours, this.ticketKpi.traite, this.ticketKpi.refuse];
    if (!this.ticketDonutTotal || index >= vals.length) return '0 276';
    const arc = (vals[index] / this.ticketDonutTotal) * 276;
    return `${arc} ${276 - arc}`;
  }

  ticketDonutOffset(upTo: number): number {
    const vals = [this.ticketKpi.enCours, this.ticketKpi.traite, this.ticketKpi.refuse];
    if (!this.ticketDonutTotal) return 0;
    return -(vals.slice(0, upTo).reduce((s, v) => s + v, 0) / this.ticketDonutTotal * 276);
  }

  // ── COMMANDES ────────────────────────────────────────────────
  commandes: CommandeDTO[] = [];

  commandeKpi = { total: 0, commandee: 0, enCours: 0, livree: 0, annulee: 0 };

  get commandeTotal() {
    return this.commandeKpi.commandee + this.commandeKpi.enCours
         + this.commandeKpi.livree    + this.commandeKpi.annulee;
  }

  get taux() {
    return this.commandeTotal
      ? Math.round((this.commandeKpi.livree / this.commandeTotal) * 100)
      : 0;
  }

  get recentCommandes() { return this.commandes.slice(0, 5); }

  get commandesByStatut() {
    return [
      { label: 'Commandées', count: this.commandeKpi.commandee, color: 'slate',  dot: '#94a3b8' },
      { label: 'En cours',   count: this.commandeKpi.enCours,   color: 'purple', dot: '#a78bfa' },
      { label: 'Livrées',    count: this.commandeKpi.livree,    color: 'green',  dot: '#22c55e' },
      { label: 'Annulées',   count: this.commandeKpi.annulee,   color: 'red',    dot: '#ef4444' },
    ];
  }

  commandeDonutDash(index: number): string {
    const vals = [this.commandeKpi.commandee, this.commandeKpi.enCours,
                  this.commandeKpi.livree,    this.commandeKpi.annulee];
    if (!this.commandeTotal || index >= vals.length) return '0 276';
    const arc = (vals[index] / this.commandeTotal) * 276;
    return `${arc} ${276 - arc}`;
  }
  commandeDonutOffset(upTo: number): number {
    const vals = [this.commandeKpi.commandee, this.commandeKpi.enCours,
                  this.commandeKpi.livree,    this.commandeKpi.annulee];
    if (!this.commandeTotal) return 0;
    return -(vals.slice(0, upTo).reduce((s, v) => s + v, 0) / this.commandeTotal * 276);
  }

  // ── Labels ───────────────────────────────────────────────────
  readonly statutLabels: Record<string, string> = {
    ouvert:   'Ouvert', accepte: 'Accepté', refuse: 'Refusé',
    en_cours: 'En cours', traite: 'Traité',
  };
  readonly statutColors: Record<string, string> = {
    ouvert:   's-ouvert',  accepte: 's-accepte', refuse: 's-refuse',
    en_cours: 's-encours', traite:  's-traite',
  };
  readonly commandeStatutLabels: Record<string, string> = {
    Commandee: 'Commandée', En_cours: 'En cours', Livree: 'Livrée', Annulee: 'Annulée',
  };
  readonly commandeStatutColors: Record<string, string> = {
    Commandee: 'cs-commandee', En_cours: 'cs-encours',
    Livree:    'cs-livree',    Annulee:  'cs-annulee',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private ticketSvc:   TicketService,
    private commandeSvc: CommandeService,
    private authService: AuthService,
    private cdr:         ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.id) return;
    this.gestionnaireId = user.id;
    this.loadAll();
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  selectTab(tab: GStatTab): void { this.activeTab = tab; this.cdr.markForCheck(); }

  private loadAll(): void {
    forkJoin({
      tickets:   this.ticketSvc.getTicketsByGestionnaire(this.gestionnaireId, 0, 200),
      commandes: this.commandeSvc.getCommandesByGestionnaire(this.gestionnaireId, 0, 200),
    })
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: ({ tickets, commandes }) => {
        // Tickets
        this.tickets = tickets.content;
        const t = tickets.content;
        this.ticketKpi = {
          total:    t.length,
          enCours:  t.filter(x => x.statut === 'en_cours').length,
          traite:   t.filter(x => x.statut === 'traite').length,
          refuse:   t.filter(x => x.statut === 'refuse').length,
        };

        // Commandes
        this.commandes = commandes.content;
        const c = commandes.content;
        this.commandeKpi = {
          total:     c.length,
          commandee: c.filter(x => x.statut === 'Commandee').length,
          enCours:   c.filter(x => x.statut === 'En_cours').length,
          livree:    c.filter(x => x.statut === 'Livree').length,
          annulee:   c.filter(x => x.statut === 'Annulee').length,
        };

        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => { this.loading = false; this.cdr.detectChanges(); }
    });
  }

  trackById(_: number, item: any): number { return item.id ?? item.ticketSm; }
}