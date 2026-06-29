// src/app/agent-securite/components/agent-securite-stats/agent-securite-stats.component.ts
import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';

import { BonSortieService, BonSortieDTO } from '../../../features/bons-sortie/bon-sortie.service';
import { AuthService }                    from '../../../core/services/auth.service';

interface StatutInfo {
  label: string;
  count: number;
  bgVar: string;
}

@Component({
  selector: 'app-agent-securite-stats',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './agent-securite-stats.component.html',
  styleUrls:   ['./agent-securite-stats.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class AgentSecuriteStatsComponent implements OnInit, OnDestroy {

  loading = true;
  siteId!: number;

  // ── KPI ─────────────────────────────────────────────────────────
  kpi = {
    total:          0,   // bons reçus (Valide_niv2 + Valide_agent du site)
    enAttente:      0,   // Valide_niv2  → à valider par l'agent
    valides:        0,   // Valide_agent → déjà validés par l'agent
    commandesUniq:  0,   // nb commandes distinctes
    sitesDistincts: 0,   // nb sites sources distincts
  };

  // ── Données graphes ──────────────────────────────────────────────
  statutData: StatutInfo[] = [];

  // ── Timeline mensuelle (12 derniers mois) ───────────────────────
  monthlyData: { label: string; count: number }[] = [];

  private destroy$ = new Subject<void>();

  constructor(
    private bonSortieSvc: BonSortieService,
    private authService:  AuthService,
    private cdr:          ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.siteId) return;
    this.siteId = user.siteId;
    this.loadStats();
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ════════════════════════════════════════════════════════════════
  //  CHARGEMENT — bons visibles pour l'agent (Valide_niv2)
  //  + bons destination (Valide_niv2 + Valide_agent)
  // ════════════════════════════════════════════════════════════════
  private loadStats(): void {
    this.bonSortieSvc.getBonsAgentSecurite(this.siteId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: bons => {
          this.computeKpi(bons);
          this.computeMonthly(bons);
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: () => { this.loading = false; this.cdr.detectChanges(); }
      });
  }

  private computeKpi(bons: BonSortieDTO[]): void {
    const enAttente = bons.filter(b => b.statut === 'Valide_niv2').length;
    const valides   = bons.filter(b => b.statut === 'Valide_agent').length;

    // Supprimer sitesDistincts (données non disponibles dans le DTO)
    const commandesIds = new Set(bons.map(b => b.commandeId).filter(Boolean));

    this.kpi = {
        total:         bons.length,
        enAttente,
        valides,
        commandesUniq: commandesIds.size,
        sitesDistincts: 0,   // non disponible sans champ commande
    };

    this.statutData = [
        { label: 'En attente de validation', count: enAttente, bgVar: '#f59e0b' },
        { label: 'Validés par l\'agent',     count: valides,   bgVar: '#22c55e' },
    ];
    }

  private computeMonthly(bons: BonSortieDTO[]): void {
    const now   = new Date();
    const MONTHS = ['Jan','Fév','Mar','Avr','Mai','Juin','Juil','Aoû','Sep','Oct','Nov','Déc'];

    // 6 derniers mois
    this.monthlyData = Array.from({ length: 6 }, (_, i) => {
      const d     = new Date(now.getFullYear(), now.getMonth() - (5 - i), 1);
      const label = MONTHS[d.getMonth()] + ' ' + String(d.getFullYear()).slice(2);
      const count = bons.filter(b => {
        const ref = b.dateGeneration ?? b.dateValidationNiv2 ?? '';
        if (!ref) return false;
        const bd = new Date(ref);
        return bd.getFullYear() === d.getFullYear() && bd.getMonth() === d.getMonth();
      }).length;
      return { label, count };
    });
  }

  // ════════════════════════════════════════════════════════════════
  //  HELPERS
  // ════════════════════════════════════════════════════════════════

  pct(count: number): number {
    return this.kpi.total ? Math.round(count / this.kpi.total * 100) : 0;
  }

  get maxMonthly(): number {
    return this.monthlyData.length
      ? Math.max(...this.monthlyData.map(m => m.count), 1)
      : 1;
  }

  /** arc SVG pour le donut (circonférence = 276) */
  donutDash(index: number): string {
    if (!this.kpi.total || index >= this.statutData.length) return '0 276';
    const arc = (this.statutData[index].count / this.kpi.total) * 276;
    return `${arc} ${276 - arc}`;
  }

  donutOffset(upTo: number): number {
    if (!this.kpi.total) return 0;
    const sum = this.statutData.slice(0, upTo).reduce((s, x) => s + x.count, 0);
    return -(sum / this.kpi.total * 276);
  }
}