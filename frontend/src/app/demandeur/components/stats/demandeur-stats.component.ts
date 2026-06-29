// src/app/demandeur/components/stats/demandeur-stats.component.ts
import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';

import { TicketService, TicketDTO } from '../../../features/tickets/ticket.service';
import { AuthService }              from '../../../core/services/auth.service';

interface StatutInfo {
  label:  string;
  count:  number;
  color:  string;
  bgVar:  string;
}

@Component({
  selector: 'app-demandeur-stats',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './demandeur-stats.component.html',
  styleUrls: ['./demandeur-stats.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DemandeurStatsComponent implements OnInit, OnDestroy {

  loading    = true;
  demandeurId!: number;

  // ── KPI ────────────────────────────────────────────────────────
  kpi = {
    total:     0,
    ouverts:   0,
    acceptes:  0,
    enCours:   0,
    traites:   0,
    refuses:   0,
    commandes: 0,
    incidents: 0,
  };

  // ── Données pour les barres / donut ────────────────────────────
  statutData: StatutInfo[] = [];
  typeData:   { label: string; count: number; color: string }[] = [];

  // ── Derniers tickets ──────────────────────────────────────────
  recentTickets: TicketDTO[] = [];

  private destroy$ = new Subject<void>();

  constructor(
    private ticketSvc:   TicketService,
    private authService: AuthService,
    private cdr:         ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.id) return;
    this.demandeurId = user.id;
    this.loadStats();
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ════════════════════════════════════════════════════════════════
  //  CHARGEMENT — on charge tous les tickets du demandeur (max 500)
  //  et on calcule les stats localement
  // ════════════════════════════════════════════════════════════════

  private loadStats(): void {
    this.ticketSvc.getTicketsByDemandeur(this.demandeurId, 0, 500)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: page => {
          const tickets = page.content;
          this.computeKpi(tickets);
          this.recentTickets = tickets.slice(0, 5);
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: () => { this.loading = false; this.cdr.detectChanges(); }
      });
  }

  private computeKpi(tickets: TicketDTO[]): void {
    const count = (fn: (t: TicketDTO) => boolean) => tickets.filter(fn).length;

    this.kpi = {
      total:     tickets.length,
      ouverts:   count(t => t.statut === 'ouvert'),
      acceptes:  count(t => t.statut === 'accepte'),
      enCours:   count(t => t.statut === 'en_cours'),
      traites:   count(t => t.statut === 'traite'),
      refuses:   count(t => t.statut === 'refuse'),
      commandes: count(t => t.type   === 'commande'),
      incidents: count(t => t.type   === 'incident'),
    };

    this.statutData = [
      { label: 'Ouverts',  count: this.kpi.ouverts,  color: 'amber',  bgVar: '#f59e0b' },
      { label: 'Acceptés', count: this.kpi.acceptes, color: 'blue',   bgVar: '#2563eb' },
      { label: 'En cours', count: this.kpi.enCours,  color: 'purple', bgVar: '#7c3aed' },
      { label: 'Traités',  count: this.kpi.traites,  color: 'green',  bgVar: '#22c55e' },
      { label: 'Refusés',  count: this.kpi.refuses,  color: 'red',    bgVar: '#ef4444' },
    ];

    this.typeData = [
      { label: 'Commandes', count: this.kpi.commandes, color: '#C9952A' },
      { label: 'Incidents', count: this.kpi.incidents, color: '#2563eb' },
    ];
  }

  // ════════════════════════════════════════════════════════════════
  //  HELPERS donut
  // ════════════════════════════════════════════════════════════════

  /** arc SVG pour un segment du donut (circonférence = 276) */
  donutDash(index: number): string {
    if (!this.kpi.total || index >= this.statutData.length) return '0 276';
    const arc = (this.statutData[index].count / this.kpi.total) * 276;
    return `${arc} ${276 - arc}`;
  }

  /** décalage cumulatif pour positionner le segment */
  donutOffset(upTo: number): number {
    if (!this.kpi.total) return 0;
    const sum = this.statutData.slice(0, upTo).reduce((s, x) => s + x.count, 0);
    return -(sum / this.kpi.total * 276);
  }

  /** pourcentage pour l'affichage */
  pct(count: number): number {
    return this.kpi.total ? Math.round(count / this.kpi.total * 100) : 0;
  }

  get maxType(): number {
    return this.typeData.length ? Math.max(...this.typeData.map(t => t.count), 1) : 1;
  }

  // ── label statut français ────────────────────────────────────
  readonly statutLabels: Record<string, string> = {
    ouvert:   'Ouvert',
    accepte:  'Accepté',
    en_cours: 'En cours',
    traite:   'Traité',
    refuse:   'Refusé',
  };

  readonly prioriteColors: Record<string, string> = {
    basse:    'prio-basse',
    moyenne:  'prio-moyenne',
    haute:    'prio-haute',
    critique: 'prio-critique',
  };

  readonly statutBadge: Record<string, string> = {
    ouvert:   'badge-ouvert',
    accepte:  'badge-accepte',
    en_cours: 'badge-encours',
    traite:   'badge-traite',
    refuse:   'badge-refuse',
  };

  trackById(_: number, t: TicketDTO): number { return t.id!; }
}