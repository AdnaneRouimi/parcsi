// src/app/admin/components/stats/stats.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { Subject, takeUntil } from 'rxjs';
import { UtilisateurService, StatsUtilisateurs } from '../../../features/utilisateurs/utilisateur.service';
import { StockService, StockStatsDTO }               from '../../../features/stocks/stock.service';
import { CommandeService, CommandeStats }          from '../../../features/commandes/commande.service';

export type ActivePanel = 'users' | 'stocks' | 'commandes';

@Component({
  selector: 'app-stats',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './stats.component.html',
  styleUrls: ['./stats.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GestionnaireStatsComponent implements OnInit, OnDestroy {

  activePanel: ActivePanel = 'users';

  // ── Loading states ────────────────────────────────────────────
  loadingUsers     = true;
  loadingStocks    = true;
  loadingCommandes = true;

  // ══ USERS ═════════════════════════════════════════════════════
  statutData:  { label: string; count: number; color: string }[] = [];
  roleData:    { label: string; count: number; color: string }[] = [];
  recentUsers: any[] = [];

  userKpi = { total: 0, actifs: 0, inactifs: 0, bloques: 0 };

  get totalUsers() { return this.statutData.reduce((s, x) => s + x.count, 0); }
  get maxRole()    { return this.roleData.length ? Math.max(...this.roleData.map(r => r.count)) : 1; }

  donutDash(index: number): string {
    if (!this.totalUsers || index >= this.statutData.length) return '0 276';
    const arc = (this.statutData[index].count / this.totalUsers) * 276;
    return `${arc} ${276 - arc}`;
  }
  donutOffset(index: number): number {
    if (!this.totalUsers || index >= this.statutData.length) return 0;
    return -(this.statutData.slice(0, index + 1).reduce((s, x) => s + x.count, 0) / this.totalUsers * 276);
  }
  donutOffset2(): number {
    if (!this.totalUsers || this.statutData.length < 2) return 0;
    return -((this.statutData[0].count + this.statutData[1].count) / this.totalUsers * 276);
  }

  // ══ STOCKS ════════════════════════════════════════════════════
  stockKpi = { total: 0, sites: 0, fournisseurs: 0, alertes: 0 };
  topModeles: { nom: string; total: number }[] = [];

  // ══ COMMANDES ════════════════════════════════════════════════
  commandeKpi = { total: 0, commandee: 0, enCours: 0, livree: 0, annulee: 0 };

  get commandeTotal() {
    return this.commandeKpi.commandee + this.commandeKpi.enCours
         + this.commandeKpi.livree    + this.commandeKpi.annulee;
  }

  commandeDonutDash(index: number): string {
    const vals = [
      this.commandeKpi.commandee,
      this.commandeKpi.enCours,
      this.commandeKpi.livree,
      this.commandeKpi.annulee
    ];
    if (!this.commandeTotal || index >= vals.length) return '0 276';
    const arc = (vals[index] / this.commandeTotal) * 276;
    return `${arc} ${276 - arc}`;
  }
  commandeDonutOffset(upTo: number): number {
    const vals = [
      this.commandeKpi.commandee,
      this.commandeKpi.enCours,
      this.commandeKpi.livree,
      this.commandeKpi.annulee
    ];
    if (!this.commandeTotal) return 0;
    return -(vals.slice(0, upTo).reduce((s, v) => s + v, 0) / this.commandeTotal * 276);
  }

  // ── Panel nav data ────────────────────────────────────────────
  get panels() {
    return [
      {
        id: 'users' as ActivePanel,
        label: 'Utilisateurs',
        value: this.userKpi.total,
        loading: this.loadingUsers,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
                 <circle cx="9" cy="7" r="4"/>
                 <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
                 <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
               </svg>`,
        accent: 'var(--purple-500)',
        sub: `${this.userKpi.actifs} actifs`
      },
      {
        id: 'stocks' as ActivePanel,
        label: 'Stocks',
        value: this.stockKpi.total,
        loading: this.loadingStocks,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <rect x="2" y="3" width="20" height="14" rx="2"/>
                 <line x1="8" y1="21" x2="16" y2="21"/>
                 <line x1="12" y1="17" x2="12" y2="21"/>
               </svg>`,
        accent: 'var(--gold-700)',
        sub: `${this.stockKpi.alertes} alertes`
      },
      {
        id: 'commandes' as ActivePanel,
        label: 'Commandes',
        value: this.commandeKpi.total,
        loading: this.loadingCommandes,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <path d="M6 2L3 6v14a2 2 0 002 2h14a2 2 0 002-2V6l-3-4z"/>
                 <line x1="3" y1="6" x2="21" y2="6"/>
                 <path d="M16 10a4 4 0 01-8 0"/>
               </svg>`,
        accent: '#2563eb',
        sub: `${this.commandeKpi.enCours} en cours`
      }
    ];
  }

  private readonly roleColors: Record<string, string> = {
    Admin:                      '#C9952A',
    Gestionnaire_parc:          '#7c3aed',
    Correspondant_informatique: '#2563eb',
    Prestataire:                '#0891b2',
    Agent_Securite:             '#65a30d'
  };
  private readonly roleLabelsFr: Record<string, string> = {
    Admin:                      'Admin',
    Gestionnaire_parc:          'Gestionnaire parc',
    Correspondant_informatique: 'Correspondant info.',
    Prestataire:                'Prestataire',
    Agent_Securite:             'Agent Sécurité'
  };

  private destroy$ = new Subject<void>();

  constructor(
    private utilisateurService: UtilisateurService,
    private stockService:       StockService,
    private commandeService:    CommandeService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.loadUsers();
    this.loadStocks();
    this.loadCommandes();
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  selectPanel(p: ActivePanel): void {
    this.activePanel = p;
    this.cdr.markForCheck();
  }

  private loadUsers(): void {
    this.utilisateurService.getStatsUtilisateurs()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (stats: StatsUtilisateurs) => {
          this.userKpi = { total: stats.total, actifs: stats.actifs, inactifs: stats.inactifs, bloques: stats.bloques };
          this.statutData = [
            { label: 'Actif',   count: stats.actifs,   color: 'green' },
            { label: 'Inactif', count: stats.inactifs, color: 'amber' },
            { label: 'Bloqué',  count: stats.bloques,  color: 'red'   },
          ];
          this.roleData   = stats.parRole.map(r => ({
            label: this.roleLabelsFr[r.role] ?? r.role,
            count: r.count,
            color: this.roleColors[r.role] ?? '#888'
          }));
          this.recentUsers    = stats.recentUsers ?? [];
          this.loadingUsers   = false;
          this.cdr.markForCheck();
        },
        error: () => { this.loadingUsers = false; this.cdr.markForCheck(); }
      });
  }

  private loadStocks(): void {
  this.stockService.getStats()
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (s: StockStatsDTO) => {
        this.stockKpi = {
          total:        s.totalStocks,
          sites:        s.stocksParSite,
          fournisseurs: s.stocksParFournisseur,
          alertes:      s.stocksCritiques
        };
        this.loadingStocks = false;
        this.cdr.markForCheck();
      },
      error: () => { this.loadingStocks = false; this.cdr.markForCheck(); }
    });
 
  this.stockService.getTopModeles()
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (data) => {
        this.topModeles = data;
        this.cdr.markForCheck();
      },
      error: () => { this.topModeles = []; }
    });
}

  private loadCommandes(): void {
    this.commandeService.getStats()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (s: CommandeStats) => {
          this.commandeKpi       = { total: s.total, commandee: s.commandee, enCours: s.enCours, livree: s.livree, annulee: s.annulee };
          this.loadingCommandes  = false;
          this.cdr.markForCheck();
        },
        error: () => { this.loadingCommandes = false; this.cdr.markForCheck(); }
      });
  }
}