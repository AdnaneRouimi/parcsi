// src/app/correspondant/components/correspondant-materiels/correspondant-materiels.component.ts

import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { environment } from '../../../../environments/environment';

import { WsService } from '../../../features/websocket/ws.service';

export interface MaterielDTO {
  id: number;
  serielId?: string;
  modeleId?: number;
  modeleNom?: string;
  typeNom?: string;
  statut: string;
  stockId?: number;
  siteId?: number;
  siteNom?: string;
  utilisateurId?: number;
  utilisateurNom?: string;
  utilisateurPrenom?: string;
  ligneCommandeId?: number;
  dateCreation?: string;
  dateMiseEnService?: string;
  dateReforme?: string;
}

export interface UtilisateurDTO {
  id?: number;
  nom: string;
  prenom: string;
  email: string;
  siteId?: number;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Component({
  selector: 'app-correspondant-materiels',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './correspondant-materiels.component.html',
  styleUrls: ['./correspondant-materiels.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CorrespondantMaterielsComponent implements OnInit, OnDestroy {

  // ── Data ─────────────────────────────────────────────────────
  materiels: MaterielDTO[] = [];
  tableLoading = false;

  // ── Stats ────────────────────────────────────────────────────
  stats = { fonctionnel: 0, enMaintenance: 0, reforme: 0, total: 0 };

  // ── Pagination ───────────────────────────────────────────────
  currentPage   = 0;
  pageSize      = 12;
  totalElements = 0;
  totalPages    = 0;

  // ── Filtres ──────────────────────────────────────────────────
  filterStatut = '';

  // ── Recherche (déléguée au backend) ──────────────────────────
  searchQuery = '';
  private search$ = new Subject<string>();

  // ── Identité du correspondant ─────────────────────────────────
  siteId!: number;
  siteNom  = '';

  // ── Drawer détail ─────────────────────────────────────────────
  detailMateriel: MaterielDTO | null = null;

  // ── Modal saisir N° série ─────────────────────────────────────
  serielTarget:  MaterielDTO | null = null;
  serielInput    = '';
  serielLoading  = false;
  serielError    = '';

  // ── Modal changer statut ──────────────────────────────────────
  statutTarget:  MaterielDTO | null = null;
  statutChoisi   = '';
  statutLoading  = false;
  statutError    = '';

  // ── Modal affectation ─────────────────────────────────────────
  affectTarget:          MaterielDTO | null = null;
  affectLoading          = false;
  affectError            = '';
  affectUserId:          number | null = null;
  demandeursDisponibles: UtilisateurDTO[] = [];
  loadingDemandeurs      = false;

  readonly statutsDisponibles = [
    { value: 'EN_MAINTENANCE', label: 'En maintenance' },
    { value: 'FONCTIONNEL',    label: 'Fonctionnel'    },
    { value: 'REFORME',        label: 'Réformé'        },
  ];

  readonly statutColors: Partial<Record<string, string>> = {
    FONCTIONNEL:    's-fonctionnel',
    EN_MAINTENANCE: 's-maintenance',
    REFORME:        's-reforme',
  };

  readonly statutLabels: Partial<Record<string, string>> = {
    FONCTIONNEL:    'Fonctionnel',
    EN_MAINTENANCE: 'En maintenance',
    REFORME:        'Réformé',
  };

  private readonly MATERIELS_API    = `${environment.apiUrl}/materiels`;
  private readonly UTILISATEURS_API = `${environment.apiUrl}/utilisateurs`;
  private destroy$ = new Subject<void>();

  constructor(
    private http:        HttpClient,
    private authService: AuthService,
    private cdr:         ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
  const user = this.authService.getCurrentUser();
  if (!user?.id || !user?.siteId) return;
  this.siteId  = user.siteId;
  this.siteNom = user.siteNom ?? `Site #${user.siteId}`;

  this.search$.pipe(
    debounceTime(350),
    distinctUntilChanged(),
    takeUntil(this.destroy$)
  ).subscribe(q => {
    this.searchQuery = q;
    this.currentPage = 0;
    this.loadMateriels();
  });

  this.loadMateriels();
  this.loadStats();

  this.ws.listen('/topic/materiels')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadMateriels();
      this.loadStats();
    });
  
  
}

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT MATÉRIELS
  //  GET /api/materiels/site/{siteId}?page=&size=&statut=&search=
  //  Tout le filtrage (statut, recherche) est délégué au backend.
  // ══════════════════════════════════════════════════════════════

  loadMateriels(): void {
  this.tableLoading = true;
  this.cdr.markForCheck();

  let params = new HttpParams()
    .set('page', this.currentPage)
    .set('size', this.pageSize);

  if (this.filterStatut)       params = params.set('statut', this.filterStatut);
  if (this.searchQuery.trim()) params = params.set('search', this.searchQuery.trim());

  this.http.get<PageResponse<MaterielDTO>>(
    `${this.MATERIELS_API}/site/${this.siteId}`, { params }
  ).pipe(takeUntil(this.destroy$)).subscribe({
    next: page => {
      this.materiels     = page.content;
      this.totalElements = page.totalElements;
      this.totalPages    = page.totalPages;
      this.tableLoading  = false;
      this.cdr.detectChanges();
    },
    error: () => { this.tableLoading = false; this.cdr.detectChanges(); }
  });
}

  private loadStats(): void {
  // Total sans filtre
  this.http.get<PageResponse<MaterielDTO>>(
    `${this.MATERIELS_API}/site/${this.siteId}`,
    { params: new HttpParams().set('page', 0).set('size', 1) }
  ).pipe(takeUntil(this.destroy$)).subscribe(p => {
    this.stats.total = p.totalElements;
    this.cdr.detectChanges();
  });

  // Par statut — typage explicite pour éviter 'keyof typeof this'
  const statuts: Array<{ key: string; prop: 'fonctionnel' | 'enMaintenance' | 'reforme' }> = [
    { key: 'FONCTIONNEL',    prop: 'fonctionnel'   },
    { key: 'EN_MAINTENANCE', prop: 'enMaintenance' },
    { key: 'REFORME',        prop: 'reforme'       },
  ];

  statuts.forEach(({ key, prop }) => {
    this.http.get<PageResponse<MaterielDTO>>(
      `${this.MATERIELS_API}/site/${this.siteId}`,
      { params: new HttpParams().set('page', 0).set('size', 1).set('statut', key) }
    ).pipe(takeUntil(this.destroy$)).subscribe(p => {
      this.stats[prop] = p.totalElements;  // ← typage direct, plus de cast Record
      this.cdr.detectChanges();
    });
  });
}

  

  // ══════════════════════════════════════════════════════════════
  //  FILTRES, RECHERCHE & PAGINATION
  // ══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
  this.filterStatut = s;
  this.currentPage  = 0;
  this.loadMateriels();
}

  onSearch(): void {
  this.search$.next(this.searchQuery);
}

  clearSearch(): void {
  this.searchQuery = '';
  this.search$.next('');
  this.cdr.markForCheck();
}

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadMateriels();
  }

  get pages(): number[] { return Array.from({ length: this.totalPages }, (_, i) => i); }
  get pageEnd(): number { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }

  // ══════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════

  openDetail(m: MaterielDTO): void  { this.detailMateriel = m;    this.cdr.detectChanges(); }
  openAffectFromDrawer(m: MaterielDTO): void {
    this.openAffectModal(m);
    this.closeDetail();
  }
  closeDetail(): void               { this.detailMateriel = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  SAISIR N° SÉRIE
  //  PATCH /api/materiels/{id}/seriel-id?serielId=...
  //  → rechargement backend après succès
  // ══════════════════════════════════════════════════════════════


  openSerielModal(m: MaterielDTO): void {
    this.serielTarget = m;
    this.serielInput  = '';
    this.serielError  = '';
    this.cdr.detectChanges();
  }

  closeSerielModal(): void { this.serielTarget = null; this.cdr.detectChanges(); }

  submitSerielId(): void {
    if (!this.serielTarget || !this.serielInput.trim()) return;
    this.serielLoading = true;
    this.serielError   = '';
    this.cdr.detectChanges();

    this.http.patch<MaterielDTO>(
      `${this.MATERIELS_API}/${this.serielTarget.id}/seriel-id`,
      null,
      { params: new HttpParams().set('serielId', this.serielInput.trim()) }
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.serielLoading = false;
        this.serielTarget  = null;
        this.loadMateriels(); // rechargement backend
      },
      error: err => {
        this.serielLoading = false;
        this.serielError   = err.error ?? 'Erreur lors de la mise à jour.';
        this.cdr.detectChanges();
      }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  CHANGER STATUT
  //  PATCH /api/materiels/{id}/statut?statut=...
  //  → rechargement backend après succès
  // ══════════════════════════════════════════════════════════════

  openStatutModal(m: MaterielDTO): void {
    this.statutTarget = m;
    this.statutChoisi = m.statut;
    this.statutError  = '';
    this.cdr.detectChanges();
  }

  closeStatutModal(): void { this.statutTarget = null; this.cdr.detectChanges(); }

  submitStatut(): void {
    if (!this.statutTarget || !this.statutChoisi) return;
    this.statutLoading = true;
    this.statutError   = '';
    this.cdr.detectChanges();

    this.http.patch<MaterielDTO>(
      `${this.MATERIELS_API}/${this.statutTarget.id}/statut`,
      null,
      { params: { statut: this.statutChoisi } }
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.statutLoading = false;
        this.statutTarget  = null;
        this.loadMateriels(); // rechargement backend → stats aussi à jour
      },
      error: err => {
        this.statutLoading = false;
        this.statutError   = err.error ?? 'Erreur lors du changement de statut.';
        this.cdr.detectChanges();
      }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  AFFECTER UN UTILISATEUR
  //  GET  /api/utilisateurs/site/{siteId}/demandeurs?page=0&size=50
  //       → backend filtre role=Demandeur ET site — 0 filtre front
  //  PATCH /api/materiels/{id}/utilisateur?utilisateurId=...
  //       → rechargement backend après succès
  // ══════════════════════════════════════════════════════════════

  openAffectModal(m: MaterielDTO): void {
    this.affectTarget          = m;
    this.affectUserId          = null;
    this.affectError           = '';
    this.demandeursDisponibles = [];
    this.loadingDemandeurs     = true;
    this.cdr.detectChanges();

    const params = new HttpParams().set('page', 0).set('size', 50);

    this.http.get<PageResponse<UtilisateurDTO>>(
      `${this.UTILISATEURS_API}/site/${this.siteId}/demandeurs`, { params }
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: page => {
        this.demandeursDisponibles = page.content;
        this.loadingDemandeurs     = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.loadingDemandeurs = false;
        this.affectError       = 'Impossible de charger les utilisateurs.';
        this.cdr.detectChanges();
      }
    });
  }

  closeAffectModal(): void {
    this.affectTarget          = null;
    this.demandeursDisponibles = [];
    this.cdr.detectChanges();
  }

  submitAffect(): void {
    if (!this.affectTarget || !this.affectUserId) return;
    this.affectLoading = true;
    this.affectError   = '';
    this.cdr.detectChanges();

    this.http.patch<MaterielDTO>(
      `${this.MATERIELS_API}/${this.affectTarget.id}/utilisateur`,
      null,
      { params: { utilisateurId: this.affectUserId } }
    ).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.affectLoading         = false;
        this.affectTarget          = null;
        this.demandeursDisponibles = [];
        this.loadMateriels(); // rechargement backend
      },
      error: err => {
        this.affectLoading = false;
        this.affectError   = err.error ?? 'Erreur lors de l\'affectation.';
        this.cdr.detectChanges();
      }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  getInitiales(m: MaterielDTO): string {
    return (m.modeleNom ?? 'M').charAt(0).toUpperCase();
  }

  trackById(_: number, m: MaterielDTO): number { return m.id; }
}