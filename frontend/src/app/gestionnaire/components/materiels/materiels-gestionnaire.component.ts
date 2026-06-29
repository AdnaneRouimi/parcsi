import {
  Component, OnInit, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subject, takeUntil, debounceTime, distinctUntilChanged } from 'rxjs';
import { MaterielService, MaterielDTO, PageResponse } from '../../../features/materiels/materiel.service';
import { UtilisateurService, UtilisateurDTO } from '../../../features/utilisateurs/utilisateur.service';
import { SiteService, SiteDTO } from '../../../features/sites/site.service';

import { WsService } from '../../../features/websocket/ws.service';


@Component({
  selector: 'app-gestionnaire-materiels',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './materiels-gestionnaire.component.html',
  styleUrls: ['./materiels-gestionnaire.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MaterielsGestionnaireComponent implements OnInit, OnDestroy {

  materiels: MaterielDTO[] = [];
  tableLoading = false;

  stats = { total: 0, fonctionnel: 0, enMaintenance: 0, reforme: 0 };

  currentPage   = 0;
  pageSize      = 10;
  totalElements = 0;
  totalPages    = 0;

  filterStatut  = '';
  filterSiteId: number | null = null;   // ← NOUVEAU
  searchQuery   = '';

  // Liste des sites pour le filtre
  allSites: SiteDTO[] = [];             // ← NOUVEAU

  private search$ = new Subject<string>();

  detailMateriel: MaterielDTO | null = null;

  statutTarget:  MaterielDTO | null = null;
  statutChoisi   = '';
  statutLoading  = false;
  statutError    = '';

  deplaceTarget: MaterielDTO | null = null;
  deplaceLoading = false;
  deplaceError   = '';
  siteDestId: number | null = null;

  // ── Affectation — liste des demandeurs du site ────────────────
  affectTarget:   MaterielDTO | null = null;
  affectLoading   = false;
  affectError     = '';
  affectUserId:   number | null = null;
  demandeursDisponibles: UtilisateurDTO[] = [];   // ← NOUVEAU
  loadingDemandeurs = false;                       // ← NOUVEAU

  serielTarget:  MaterielDTO | null = null;
  serielInput    = '';
  serielLoading  = false;
  serielError    = '';

  deleteTarget: MaterielDTO | null = null;

  readonly statutsDisponibles = [
    { value: 'FONCTIONNEL',    label: 'Fonctionnel' },
    { value: 'EN_MAINTENANCE', label: 'En maintenance' },
    { value: 'REFORME',        label: 'Réformé' },
  ];

  readonly statutColors: { [key: string]: string | undefined } = {
    FONCTIONNEL:    's-fonctionnel',
    EN_MAINTENANCE: 's-maintenance',
    REFORME:        's-reforme',
  };

  readonly statutLabels: { [key: string]: string | undefined } = {
    FONCTIONNEL:    'Fonctionnel',
    EN_MAINTENANCE: 'En maintenance',
    REFORME:        'Réformé',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private materielService: MaterielService,
    private utilisateurService: UtilisateurService,   // ← NOUVEAU
    private siteSvc: SiteService,                     // ← NOUVEAU
    private cdr: ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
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
  this.loadAllSites();

  this.ws.listen('/topic/materiels')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadMateriels();
      this.loadStats();
      this.loadAllSites();
    });
}

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ── Chargement des sites pour le select filtre ────────────────
  private loadAllSites(): void {
    this.siteSvc.getAll().pipe(takeUntil(this.destroy$)).subscribe({
      next: sites => { this.allSites = sites; this.cdr.detectChanges(); }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  CHARGEMENT
  // ══════════════════════════════════════════════════════════════

  loadMateriels(): void {
  this.tableLoading = true;
  this.cdr.markForCheck();

  let request$;

  if (this.filterSiteId) {
    request$ = this.materielService.getBySite(
      this.filterSiteId,
      this.currentPage,
      this.pageSize,
      this.filterStatut || undefined,
      this.searchQuery   // ← ajout
    );
  } else if (this.filterStatut) {
    request$ = this.materielService.getByStatutGestionnaire(
      this.filterStatut,
      this.currentPage,
      this.pageSize,
      this.searchQuery   // ← ajout
    );
  } else {
    request$ = this.materielService.getAllGestionnaire(
      this.currentPage,
      this.pageSize,
      this.searchQuery   // ← ajout
    );
  }

  request$.pipe(takeUntil(this.destroy$)).subscribe({
    next: (page: PageResponse<MaterielDTO>) => {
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
    this.materielService.getAllGestionnaire(0, 1)
      .pipe(takeUntil(this.destroy$))
      .subscribe((p: PageResponse<MaterielDTO>) => {
        this.stats.total = p.totalElements;
        this.cdr.detectChanges();
      });

    type StatKey = keyof typeof this.stats;
    const statuts: Array<{ key: string; prop: StatKey }> = [
      { key: 'FONCTIONNEL',    prop: 'fonctionnel'   },
      { key: 'EN_MAINTENANCE', prop: 'enMaintenance' },
      { key: 'REFORME',        prop: 'reforme'       },
    ];

    statuts.forEach(({ key, prop }) => {
      this.materielService.getByStatutGestionnaire(key, 0, 1)
        .pipe(takeUntil(this.destroy$))
        .subscribe((p: PageResponse<MaterielDTO>) => {
          (this.stats as Record<StatKey, number>)[prop] = p.totalElements;
          this.cdr.detectChanges();
        });
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  FILTRES & PAGINATION
  // ══════════════════════════════════════════════════════════════

  onFilterStatut(s: string): void {
  this.filterStatut = s;
  this.currentPage  = 0;
  this.loadMateriels();
}

onFilterSite(event: Event): void {
  const val = (event.target as HTMLSelectElement).value;
  this.filterSiteId = val ? +val : null;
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

  get pages(): number[] {
    const total = Math.min(this.totalPages, 7);
    const half  = Math.floor(total / 2);
    let start   = Math.max(0, this.currentPage - half);
    const end   = Math.min(this.totalPages, start + total);
    start       = Math.max(0, end - total);
    return Array.from({ length: end - start }, (_, i) => start + i);
  }

  get pageEnd(): number { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }


  // ══════════════════════════════════════════════════════════════
  //  DRAWER DÉTAIL
  // ══════════════════════════════════════════════════════════════

  openDetail(m: MaterielDTO): void  { this.detailMateriel = m;    this.cdr.detectChanges(); }
  closeDetail(): void               { this.detailMateriel = null; this.cdr.detectChanges(); }

  // ══════════════════════════════════════════════════════════════
  //  SAISIR SERIEL ID
  // ══════════════════════════════════════════════════════════════

  openSerielModal(m: MaterielDTO): void {
    this.serielTarget = m; this.serielInput = ''; this.serielError = '';
    this.cdr.detectChanges();
  }
  closeSerielModal(): void { this.serielTarget = null; this.cdr.detectChanges(); }

  submitSerielId(): void {
    if (!this.serielTarget || !this.serielInput.trim()) return;
    this.serielLoading = true; this.serielError = '';
    this.cdr.detectChanges();
    this.materielService.saisirSerielId(this.serielTarget.id, this.serielInput.trim())
      .pipe(takeUntil(this.destroy$)).subscribe({
        next: (updated: MaterielDTO) => {
          this.patchLocal(updated);
          this.serielLoading = false; this.serielTarget = null;
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          this.serielLoading = false;
          this.serielError = err.error ?? 'Erreur lors de la mise à jour.';
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  CHANGER STATUT
  // ══════════════════════════════════════════════════════════════

  openStatutModal(m: MaterielDTO): void {
    this.statutTarget = m; this.statutChoisi = m.statut; this.statutError = '';
    this.cdr.detectChanges();
  }
  closeStatutModal(): void { this.statutTarget = null; this.cdr.detectChanges(); }

  submitStatut(): void {
    if (!this.statutTarget || !this.statutChoisi) return;
    this.statutLoading = true; this.statutError = '';
    this.cdr.detectChanges();
    this.materielService.changerStatut(this.statutTarget.id, this.statutChoisi)
      .pipe(takeUntil(this.destroy$)).subscribe({
        next: (updated: MaterielDTO) => {
          this.patchLocal(updated); this.loadStats();
          this.statutLoading = false; this.statutTarget = null;
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          this.statutLoading = false;
          this.statutError = err.error ?? 'Erreur lors du changement de statut.';
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  DÉPLACER VERS UN SITE
  // ══════════════════════════════════════════════════════════════

  openDeplaceModal(m: MaterielDTO): void {
    this.deplaceTarget = m; this.siteDestId = null; this.deplaceError = '';
    this.cdr.detectChanges();
  }
  closeDeplaceModal(): void { this.deplaceTarget = null; this.cdr.detectChanges(); }

  submitDeplace(): void {
    if (!this.deplaceTarget || !this.siteDestId) return;
    this.deplaceLoading = true; this.deplaceError = '';
    this.cdr.detectChanges();
    this.materielService['http']?.patch(
      `${this.materielService['base']}/${this.deplaceTarget.id}/site`,
      null, { params: { siteId: this.siteDestId } }
    )?.pipe(takeUntil(this.destroy$))?.subscribe({
      next: (updated: any) => {
        this.patchLocal(updated);
        this.deplaceLoading = false; this.deplaceTarget = null;
        this.cdr.detectChanges();
      },
      error: (err: any) => {
        this.deplaceLoading = false;
        this.deplaceError = err.error ?? 'Erreur lors du déplacement.';
        this.cdr.detectChanges();
      }
    });
  }

  // ══════════════════════════════════════════════════════════════
  //  AFFECTER À UN UTILISATEUR — avec liste des demandeurs du site
  // ══════════════════════════════════════════════════════════════

  openAffectModal(m: MaterielDTO): void {
    this.affectTarget  = m;
    this.affectUserId  = null;
    this.affectError   = '';
    this.demandeursDisponibles = [];
    this.cdr.detectChanges();

    // Charger les demandeurs du même site que le matériel
    if (!m.siteId) {
      this.affectError = 'Ce matériel n\'est associé à aucun site. Déplacez-le d\'abord.';
      this.cdr.detectChanges();
      return;
    }

    this.loadingDemandeurs = true;
    this.cdr.detectChanges();

    // Récupérer tous les demandeurs puis filtrer par siteId
    this.utilisateurService.getParRole('Demandeur', 0, 200)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<UtilisateurDTO>) => {
          // Filtrer côté front par siteId du matériel
          this.demandeursDisponibles = page.content.filter(u => u.siteId === m.siteId);
          this.loadingDemandeurs = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.loadingDemandeurs = false;
          this.affectError = 'Impossible de charger les utilisateurs.';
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

    this.materielService.affecterUtilisateur(this.affectTarget.id, this.affectUserId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (updated: MaterielDTO) => {
          this.patchLocal(updated);
          this.affectLoading         = false;
          this.affectTarget          = null;
          this.demandeursDisponibles = [];
          this.cdr.detectChanges();
        },
        error: (err: any) => {
          this.affectLoading = false;
          this.affectError   = err.error ?? 'Erreur lors de l\'affectation.';
          this.cdr.detectChanges();
        }
      });
  }

  

  // ══════════════════════════════════════════════════════════════
  //  SUPPRESSION
  // ══════════════════════════════════════════════════════════════

  openDeleteModal(m: MaterielDTO): void  { this.deleteTarget = m;    this.cdr.detectChanges(); }
  closeDeleteModal(): void               { this.deleteTarget = null; this.cdr.detectChanges(); }

  confirmDelete(): void {
    if (!this.deleteTarget) return;
    const m = this.deleteTarget;
    this.closeDeleteModal();

    this.materielService.supprimerMateriel(m.id)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: () => {
          this.materiels     = this.materiels.filter(x => x.id !== m.id);
          this.totalElements = Math.max(0, this.totalElements - 1);
          if (this.detailMateriel?.id === m.id) this.detailMateriel = null;
          this.loadStats();
          this.cdr.detectChanges();
        }
      });
  }

  // ══════════════════════════════════════════════════════════════
  //  HELPERS
  // ══════════════════════════════════════════════════════════════

  private patchLocal(updated: MaterielDTO): void {
    const idx = this.materiels.findIndex(m => m.id === updated.id);
    if (idx !== -1) this.materiels[idx] = updated;
    this.materiels = [...this.materiels];
    if (this.detailMateriel?.id === updated.id) this.detailMateriel = updated;
  }

  getInitiales(m: MaterielDTO): string { return (m.modeleNom ?? 'M').charAt(0).toUpperCase(); }
  trackById(_: number, m: MaterielDTO): number { return m.id; }
}