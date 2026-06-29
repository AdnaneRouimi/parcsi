// src/app/correspondant-site/components/correspondant-stats/correspondant-stats.component.ts

import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule }  from '@angular/common';
import { RouterModule }  from '@angular/router';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Subject, takeUntil, forkJoin } from 'rxjs';

import {
  CommandeService, CommandeDTO, PageResponse as CommandePageResponse
} from '../../../features/commandes/commande.service';
import {
  RecuperationService, RecuperationDTO, PageResponse as RecupPageResponse
} from '../../../features/recuperations/recuperation.service';
import { AuthService } from '../../../core/services/auth.service';
import { environment } from '../../../../environments/environment';

// ── Interfaces locales ────────────────────────────────────────────────────────

export interface MaterielStatsLocal {
  total:        number;
  fonctionnel:  number;
  enMaintenance: number;
  reforme:      number;
}

export interface PageResponse<T> {
  content:       T[];
  totalElements: number;
  totalPages:    number;
  number:        number;
  size:          number;
}

export interface MaterielDTO {
  id:             number;
  modeleNom?:     string;
  typeNom?:       string;
  statut:         string;
  siteNom?:       string;
  serielId?:      string;
  utilisateurNom?:    string;
  utilisateurPrenom?: string;
}

export interface CommandeKpi {
  total: number; commandee: number; enCours: number; livree: number; annulee: number;
}

export interface RecupKpi {
  total: number; initiee: number; enCours: number; aExpedier: number;
  expedier: number; receptionnee: number; annulee: number;
}

export type ActivePanel = 'materiels' | 'commandes' | 'recuperations';

@Component({
  selector: 'app-correspondant-stats',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './correspondant-stats.component.html',
  styleUrls: ['./correspondant-stats.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantStatsComponent implements OnInit, OnDestroy {

  activePanel: ActivePanel = 'materiels';

  // ── Identité ──────────────────────────────────────────────────────────────
  siteId!:  number;
  siteNom   = '';

  // ── Loading ───────────────────────────────────────────────────────────────
  loadingMateriels    = true;
  loadingCommandes    = true;
  loadingRecups       = true;

  // ══ MATÉRIELS ════════════════════════════════════════════════════════════
  materielKpi: MaterielStatsLocal = { total: 0, fonctionnel: 0, enMaintenance: 0, reforme: 0 };
  recentMateriels: MaterielDTO[]  = [];

  get materielStatutData(): { label: string; count: number; color: string; barClass: string }[] {
    return [
      { label: 'Fonctionnels',    count: this.materielKpi.fonctionnel,    color: '#22c55e', barClass: 'bar-green'  },
      { label: 'En maintenance',  count: this.materielKpi.enMaintenance,  color: '#f59e0b', barClass: 'bar-amber'  },
      { label: 'Réformés',        count: this.materielKpi.reforme,        color: '#94a3b8', barClass: 'bar-slate'  },
    ];
  }

  get tauxFonctionnel(): number {
    if (!this.materielKpi.total) return 0;
    return Math.round(this.materielKpi.fonctionnel / this.materielKpi.total * 100);
  }

  materielDonutDash(index: number): string {
    const total = this.materielKpi.total;
    if (!total) return '0 276';
    const vals = [this.materielKpi.fonctionnel, this.materielKpi.enMaintenance, this.materielKpi.reforme];
    if (index >= vals.length) return '0 276';
    const arc = (vals[index] / total) * 276;
    return `${arc} ${276 - arc}`;
  }

  materielDonutOffset(upTo: number): number {
    const total = this.materielKpi.total;
    if (!total) return 0;
    const vals = [this.materielKpi.fonctionnel, this.materielKpi.enMaintenance, this.materielKpi.reforme];
    return -(vals.slice(0, upTo).reduce((s, v) => s + v, 0) / total * 276);
  }

  // ══ COMMANDES ════════════════════════════════════════════════════════════
  commandeKpi: CommandeKpi = { total: 0, commandee: 0, enCours: 0, livree: 0, annulee: 0 };
  recentCommandes: CommandeDTO[] = [];

  get commandeTotal(): number {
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

  readonly commandeStatutData: { label: string; key: keyof CommandeKpi; dotClass: string; barClass: string }[] = [
    { label: 'Commandées',  key: 'commandee', dotClass: 'dot-slate',       barClass: 'bar-slate'  },
    { label: 'En cours',    key: 'enCours',   dotClass: 'dot-purple-soft', barClass: 'bar-purple' },
    { label: 'Livrées',     key: 'livree',    dotClass: 'dot-green',       barClass: 'bar-green'  },
    { label: 'Annulées',    key: 'annulee',   dotClass: 'dot-red',         barClass: 'bar-red'    },
    ];

  get tauxLivraison(): number {
    if (!this.commandeTotal) return 0;
    return Math.round(this.commandeKpi.livree / this.commandeTotal * 100);
  }

  // ══ RÉCUPÉRATIONS ════════════════════════════════════════════════════════
  recupKpi: RecupKpi = { total: 0, initiee: 0, enCours: 0, aExpedier: 0, expedier: 0, receptionnee: 0, annulee: 0 };
  recupParType: { label: string; count: number; pct: number }[] = [];

  get recupActiveTotal(): number {
    return this.recupKpi.initiee + this.recupKpi.enCours + this.recupKpi.aExpedier + this.recupKpi.expedier;
  }

  readonly recupStatutData: { label: string; key: keyof RecupKpi; dotClass: string; barClass: string; color: string }[] = [
    { label: 'Initiées',      key: 'initiee',      dotClass: 'dot-slate',  barClass: 'bar-slate',  color: '#94a3b8' },
    { label: 'En cours',      key: 'enCours',      dotClass: 'dot-orange', barClass: 'bar-orange', color: '#f97316' },
    { label: 'À expédier',    key: 'aExpedier',    dotClass: 'dot-amber',  barClass: 'bar-amber',  color: '#f59e0b' },
    { label: 'Expédiées',     key: 'expedier',     dotClass: 'dot-blue',   barClass: 'bar-blue',   color: '#2563eb' },
    { label: 'Réceptionnées', key: 'receptionnee', dotClass: 'dot-green',  barClass: 'bar-green',  color: '#22c55e' },
    { label: 'Annulées',      key: 'annulee',      dotClass: 'dot-red',    barClass: 'bar-red',    color: '#ef4444' },
    ];

  recupDonutDash(index: number): string {
    if (!this.recupKpi.total) return '0 276';
    const vals = [
      this.recupKpi.initiee, this.recupKpi.enCours,
      this.recupKpi.aExpedier, this.recupKpi.expedier,
      this.recupKpi.receptionnee, this.recupKpi.annulee
    ];
    if (index >= vals.length) return '0 276';
    const arc = (vals[index] / this.recupKpi.total) * 276;
    return `${arc} ${276 - arc}`;
  }

  recupDonutOffset(upTo: number): number {
    if (!this.recupKpi.total) return 0;
    const vals = [
      this.recupKpi.initiee, this.recupKpi.enCours,
      this.recupKpi.aExpedier, this.recupKpi.expedier,
      this.recupKpi.receptionnee, this.recupKpi.annulee
    ];
    return -(vals.slice(0, upTo).reduce((s, v) => s + v, 0) / this.recupKpi.total * 276);
  }

  // ── Panel nav ─────────────────────────────────────────────────────────────
  get panels() {
    return [
      {
        id: 'materiels' as ActivePanel,
        label: 'Matériels',
        value: this.materielKpi.total,
        loading: this.loadingMateriels,
        accent: 'var(--purple-500, #7c3aed)',
        sub: `${this.materielKpi.fonctionnel} fonctionnels`,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <rect x="2" y="3" width="20" height="14" rx="2"/>
                 <line x1="8" y1="21" x2="16" y2="21"/>
                 <line x1="12" y1="17" x2="12" y2="21"/>
               </svg>`,
      },
      {
        id: 'commandes' as ActivePanel,
        label: 'Commandes',
        value: this.commandeKpi.total,
        loading: this.loadingCommandes,
        accent: '#2563eb',
        sub: `${this.commandeKpi.enCours} en cours`,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <path d="M6 2L3 6v14a2 2 0 002 2h14a2 2 0 002-2V6l-3-4z"/>
                 <line x1="3" y1="6" x2="21" y2="6"/>
                 <path d="M16 10a4 4 0 01-8 0"/>
               </svg>`,
      },
      {
        id: 'recuperations' as ActivePanel,
        label: 'Récupérations',
        value: this.recupKpi.total,
        loading: this.loadingRecups,
        accent: '#f97316',
        sub: `${this.recupActiveTotal} actives`,
        icon: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                 <polyline points="1 4 1 10 7 10"/>
                 <path d="M3.51 15a9 9 0 1 0 .49-3.67"/>
               </svg>`,
      },
    ];
  }

  private readonly MATERIELS_API = `${environment.apiUrl}/materiels`;
  private destroy$ = new Subject<void>();

  constructor(
    private commandeSvc:    CommandeService,
    private recuperationSvc: RecuperationService,
    private authService:    AuthService,
    private http:           HttpClient,
    private cdr:            ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    const user = this.authService.getCurrentUser();
    if (!user?.siteId) return;
    this.siteId  = user.siteId;
    this.siteNom = user.siteNom ?? `Site #${this.siteId}`;

    this.loadMateriels();
    this.loadCommandes();
    this.loadRecuperations();
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  selectPanel(p: ActivePanel): void {
    this.activePanel = p;
    this.cdr.markForCheck();
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  CHARGEMENT MATÉRIELS
  // ══════════════════════════════════════════════════════════════════════════

  private loadMateriels(): void {
    this.loadingMateriels = true;

    const base = `${this.MATERIELS_API}/site/${this.siteId}`;
    const total$      = this.http.get<PageResponse<MaterielDTO>>(base,
      { params: new HttpParams().set('page', 0).set('size', 5) });
    const fonc$       = this.http.get<PageResponse<MaterielDTO>>(base,
      { params: new HttpParams().set('page', 0).set('size', 1).set('statut', 'FONCTIONNEL') });
    const maint$      = this.http.get<PageResponse<MaterielDTO>>(base,
      { params: new HttpParams().set('page', 0).set('size', 1).set('statut', 'EN_MAINTENANCE') });
    const reforme$    = this.http.get<PageResponse<MaterielDTO>>(base,
      { params: new HttpParams().set('page', 0).set('size', 1).set('statut', 'REFORME') });

    forkJoin({ total: total$, fonc: fonc$, maint: maint$, reforme: reforme$ })
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: ({ total, fonc, maint, reforme }) => {
          this.materielKpi = {
            total:        total.totalElements,
            fonctionnel:  fonc.totalElements,
            enMaintenance: maint.totalElements,
            reforme:      reforme.totalElements,
          };
          this.recentMateriels  = total.content;
          this.loadingMateriels = false;
          this.cdr.markForCheck();
        },
        error: () => { this.loadingMateriels = false; this.cdr.markForCheck(); }
      });
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  CHARGEMENT COMMANDES
  // ══════════════════════════════════════════════════════════════════════════

  private loadCommandes(): void {
    this.loadingCommandes = true;

    // Stats globales via le service existant
    this.commandeSvc.getStats()
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: s => {
          this.commandeKpi      = { total: s.total, commandee: s.commandee, enCours: s.enCours, livree: s.livree, annulee: s.annulee };
          this.loadingCommandes = false;
          this.cdr.markForCheck();
        },
        error: () => { this.loadingCommandes = false; this.cdr.markForCheck(); }
      });

    // 5 commandes récentes pour le site
    this.commandeSvc
      .getCommandesPourSite(this.siteId, 0, 5, '', '')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: CommandePageResponse<CommandeDTO>) => {
          this.recentCommandes = page.content;
          this.cdr.markForCheck();
        },
        error: () => {}
      });
  }

  // ══════════════════════════════════════════════════════════════════════════
  //  CHARGEMENT RÉCUPÉRATIONS
  // ══════════════════════════════════════════════════════════════════════════

  private loadRecuperations(): void {
    this.loadingRecups = true;

    // Toutes les récupérations du site (source) — page 0 taille 100 pour calculer les stats
    this.recuperationSvc
      .getRecuperationsPourSite(this.siteId, 0, 100, '', '')
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: RecupPageResponse<RecuperationDTO>) => {
          const all = page.content;
          const count = (s: string) => all.filter(r => r.statut === s).length;

          this.recupKpi = {
            total:       page.totalElements,
            initiee:     count('Initiee'),
            enCours:     count('En_cours'),
            aExpedier:   count('A_expedier'),
            expedier:    count('Expedier'),
            receptionnee: count('Receptionnee'),
            annulee:     count('Annulee'),
          };

          // Répartition par type
          const deplacement  = all.filter(r => r.typeRecuperation === 'DEPLACEMENT').length;
          const retourStock  = all.filter(r => r.typeRecuperation === 'RETOUR_STOCK').length;
          const total        = deplacement + retourStock || 1;
          this.recupParType  = [
            { label: 'Déplacement',  count: deplacement, pct: Math.round(deplacement / total * 100) },
            { label: 'Retour stock', count: retourStock,  pct: Math.round(retourStock  / total * 100) },
          ];

          this.loadingRecups = false;
          this.cdr.markForCheck();
        },
        error: () => { this.loadingRecups = false; this.cdr.markForCheck(); }
      });
  }

  // ── Helpers template ─────────────────────────────────────────────────────
  readonly statutColorsMat: Record<string, string> = {
    FONCTIONNEL:    's-fonctionnel',
    EN_MAINTENANCE: 's-maintenance',
    REFORME:        's-reforme',
  };

  readonly statutLabelsMat: Record<string, string | undefined> = {
    FONCTIONNEL:    'Fonctionnel',
    EN_MAINTENANCE: 'En maintenance',
    REFORME:        'Réformé',
  };

  readonly commandeStatutColors: Record<string, string> = {
    Commandee:  's-commandee',
    En_cours:   's-encours',
    A_expedier: 's-aexpedier',
    Expedier:   's-expedier',
    Livree:     's-livree',
    Annulee:    's-annulee',
  };

  readonly commandeStatutLabels: Record<string, string> = {
    Commandee:  'En attente',
    En_cours:   'En cours',
    A_expedier: 'À expédier',
    Expedier:   'Expédiée',
    Livree:     'Livrée',
    Annulee:    'Annulée',
  };

  readonly recupStatutColors: Record<string, string> = {
    Initiee:      's-initiee',
    En_cours:     's-encours',
    A_expedier:   's-aexpedier',
    Expedier:     's-expedier',
    Receptionnee: 's-receptionnee',
    Annulee:      's-annulee',
  };

  readonly recupStatutLabels: Record<string, string> = {
    Initiee:      'Initiée',
    En_cours:     'En cours',
    A_expedier:   'À expédier',
    Expedier:     'Expédiée',
    Receptionnee: 'Réceptionnée',
    Annulee:      'Annulée',
  };

  getInitiales(m: MaterielDTO): string {
    return (m.modeleNom ?? 'M').charAt(0).toUpperCase();
  }

  trackById(_: number, item: { id: number }): number { return item.id; }
}