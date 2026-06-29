// src/app/admin/components/stocks/stocks.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ReactiveFormsModule, FormBuilder, FormGroup, FormArray,
  FormControl, Validators
} from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, takeUntil, Observable } from 'rxjs';
import { MessageService } from 'primeng/api';

import { HttpClient } from '@angular/common/http';
import { StockService, StockDTO, PageResponse } from '../../../features/stocks/stock.service';
import { SiteService, SiteDTO } from '../../../features/sites/site.service';
import { FournisseurService, FournisseurDTO } from '../../../features/fournisseurs/fournisseur.service';
import { ModeleService, ModeleDTO } from '../../../features/modeles/modele.service';
import { MaterielService } from '../../../features/materiels/materiel.service';
import { environment } from '../../../../environments/environment';

import { WsService } from '../../../features/websocket/ws.service';

export interface MaterielDTO {
  id: number;
  serielId?: string;
  modeleNom?: string;
  typeNom?: string;
  statut: string;
  stockId?: number;
  siteNom?: string;
  utilisateurNom?: string;
  utilisateurPrenom?: string;
  ligneCommandeId?: number;
  dateCreation?: string;
  dateMiseEnService?: string;
  stockFournisseurNom?: string; 
}

type ModalMode  = 'create' | 'edit' | null;
type AdjustMode = 'ajouter' | 'retirer' | null;
type ActiveTab  = 'sites' | 'fournisseurs';

@Component({
  selector: 'app-stocks',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './stocks.component.html',
  styleUrls: ['./stocks.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class StocksComponent implements OnInit, OnDestroy {

  activeTab: ActiveTab = 'sites';
  readonly Math = Math;

  // ── Stocks Sites ───────────────────────────────────────────────
  siteStocks: StockDTO[] = [];
  sTableLoading  = true;
  sCurrentPage   = 0;
  sPageSize      = 10;
  sTotalElements = 0;
  sTotalPages    = 0;
  sSortBy        = 'id';
  sSortDir       = 'asc';
  private sSearch$ = new Subject<string>();

  // ── Stocks Fournisseurs ────────────────────────────────────────
  fournisseurStocks: StockDTO[] = [];
  fTableLoading  = true;
  fCurrentPage   = 0;
  fPageSize      = 10;
  fTotalElements = 0;
  fTotalPages    = 0;
  fSortBy        = 'id';
  fSortDir       = 'asc';
  private fSearch$ = new Subject<string>();

  // ── Listes pour les selects ────────────────────────────────────
  allSites:        SiteDTO[]        = [];
  allFournisseurs: FournisseurDTO[] = [];
  allModeles:      ModeleDTO[]      = [];

  // ── Modal CRUD ─────────────────────────────────────────────────
  modalMode: ModalMode = null;
  modalLoading = false;
  selectedStock: StockDTO | null = null;
  stockForm!: FormGroup;

  // ── Modal Ajustement ───────────────────────────────────────────
  adjustMode: AdjustMode = null;
  adjustStock: StockDTO | null = null;
  adjustForm!: FormGroup;
  adjustLoading = false;

  // ── Suppression ────────────────────────────────────────────────
  deleteTarget: StockDTO | null = null;
  deleteLoading = false;

  // ── Flags de validation serielIds ─────────────────────────────
  serielSubmitAttempted  = false;
  adjustSubmitAttempted  = false;

  // ── Drawer matériels ───────────────────────────────────────────
  drawerStock:     StockDTO | null = null;
  drawerMateriels: MaterielDTO[]   = [];
  drawerLoading    = false;
  drawerPage       = 0;
  drawerPageSize   = 10;
  drawerTotal      = 0;
  drawerTotalPages = 0;

  // ── Sélection matériels pour retrait ──────────────────────────
  selectedMaterielIdsForRetrait: Set<number> = new Set();
  materielsDisponiblesForRetrait: MaterielDTO[] = [];
  loadingMaterielsRetrait = false;

  // ── Edition serielId dans le drawer ───────────────────────────
  editingSerielId:    number | null = null;
  editingSerielValue: string        = '';

  // ── Filtrage ──────────────────────────────────────────────────
  sFilterSiteId:        number | null = null;
  fFilterFournisseurId: number | null = null;

  sSearchQuery = '';
  fSearchQuery = '';

  private destroy$ = new Subject<void>();

  constructor(
    private svc:            StockService,
    private siteSvc:        SiteService,
    private fournisseurSvc: FournisseurService,
    private modeleSvc:      ModeleService,
    private materielSvc:    MaterielService,
    private fb:             FormBuilder,
    private messageService: MessageService,
    private cdr:            ChangeDetectorRef,
    private http:           HttpClient,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.buildAdjustForm();
    this.loadSiteStocks();
    this.loadFournisseurStocks();
    this.loadAllSites();
    this.loadAllFournisseurs();
    this.loadAllModeles();

    this.sSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(() => { this.sCurrentPage = 0; this.loadSiteStocks(); });

    this.fSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(() => { this.fCurrentPage = 0; this.loadFournisseurStocks(); });

    this.ws.listen('/topic/stocks')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadSiteStocks();
      this.loadFournisseurStocks();
      this.loadAllSites();
      this.loadAllFournisseurs();
      this.loadAllModeles();
    });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  switchTab(tab: ActiveTab): void { this.activeTab = tab; }

  // ── Chargement listes référentiels ────────────────────────────
  loadAllSites(): void {
    this.siteSvc.getAll().pipe(takeUntil(this.destroy$)).subscribe({
      next: data => { this.allSites = data; this.cdr.markForCheck(); }
    });
  }

  loadAllFournisseurs(): void {
    this.fournisseurSvc.getAll().pipe(takeUntil(this.destroy$)).subscribe({
      next: data => { this.allFournisseurs = data; this.cdr.markForCheck(); }
    });
  }

  loadAllModeles(): void {
    this.modeleSvc.getModeles(0, 500, '').pipe(takeUntil(this.destroy$)).subscribe({
      next: page => { this.allModeles = page.content; this.cdr.markForCheck(); }
    });
  }

  // ── Forms ──────────────────────────────────────────────────────
  private buildForm(stock?: StockDTO): void {
    this.stockForm = this.fb.group({
      modeleId:      [stock?.modeleId      ?? null, [Validators.required]],
      qte:           [stock?.qte           ?? 0,    [Validators.required, Validators.min(0)]],
      sourceId:      [stock?.sourceId      ?? null],
      fournisseurId: [stock?.fournisseurId ?? null],
      // FormArray pour les numéros de série — évite le re-render complet
      // et donc le saut de focus entre les inputs
      serielIds:     this.fb.array([])
    });
  }

  private buildAdjustForm(): void {
    this.adjustForm = this.fb.group({
      delta:     [1, [Validators.required, Validators.min(1)]],
      // FormArray pour les serielIds à ajouter
      serielIds: this.fb.array([])
    });
  }

  // ── Accesseurs FormArray ──────────────────────────────────────

  /** FormArray des serielIds dans la modal création/edit */
  get serielIdsArray(): FormArray {
    return this.stockForm.get('serielIds') as FormArray;
  }

  /** FormArray des serielIds dans la modal ajustement */
  get adjustSerielIdsArray(): FormArray {
    return this.adjustForm.get('serielIds') as FormArray;
  }

  /** Contrôles typés pour le template */
  get serielIdsControls(): FormControl[] {
    return this.serielIdsArray.controls as FormControl[];
  }

  get adjustSerielIdsControls(): FormControl[] {
    return this.adjustSerielIdsArray.controls as FormControl[];
  }

  // ── Synchronisation taille du FormArray avec la quantité ──────

  private syncSerielIdsArray(arr: FormArray, targetLength: number): void {
    // Ajouter les contrôles manquants
    while (arr.length < targetLength) {
      arr.push(this.fb.control('', [Validators.required, Validators.minLength(1)]));
    }
    // Supprimer les contrôles en trop (depuis la fin)
    while (arr.length > targetLength) {
      arr.removeAt(arr.length - 1);
    }
  }

  // ── Gestion changement de quantité ────────────────────────────

  onQteChange(event: Event): void {
    if (this.modalMode !== 'create') return;
    const qte = Math.max(0, parseInt((event.target as HTMLInputElement).value, 10) || 0);
    this.syncSerielIdsArray(this.serielIdsArray, qte);
    // Réinitialiser les erreurs si la qte change
    this.serielSubmitAttempted = false;
    this.cdr.markForCheck();
  }

  onAdjustDeltaChange(event: Event): void {
    if (this.adjustMode !== 'ajouter') return;
    const delta = Math.max(1, parseInt((event.target as HTMLInputElement).value, 10) || 1);
    this.syncSerielIdsArray(this.adjustSerielIdsArray, delta);
    // Réinitialiser les erreurs si le delta change
    this.adjustSubmitAttempted = false;
    this.cdr.markForCheck();
  }

  // ── Validation ────────────────────────────────────────────────

  get fieldError() {
    return (field: string) => {
      const c = this.stockForm.get(field);
      if (!c?.errors || !c.touched) return '';
      if (c.errors['required']) return 'Champ obligatoire';
      if (c.errors['min'])      return 'Valeur minimale : ' + c.errors['min'].min;
      return '';
    };
  }

  hasEmptySerielIds(): boolean {
    return this.serielIdsControls.some(ctrl => !ctrl.value?.trim());
  }

  hasEmptyAdjustSerielIds(): boolean {
    return this.adjustSerielIdsControls.some(ctrl => !ctrl.value?.trim());
  }

  // ── Helpers template : erreur inline par contrôle ─────────────

  isSerielIdEmpty(ctrl: FormControl): boolean {
    return this.serielSubmitAttempted && !ctrl.value?.trim();
  }

  isAdjustSerielIdEmpty(ctrl: FormControl): boolean {
    return this.adjustSubmitAttempted && !ctrl.value?.trim();
  }

  // ── Chargement stocks ─────────────────────────────────────────
  loadSiteStocks(): void {
  this.sTableLoading = true;
  this.cdr.markForCheck();
  this.svc.getAllSiteStocks(this.sCurrentPage, this.sPageSize, this.sFilterSiteId ?? undefined, this.sSearchQuery)
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (page: PageResponse<StockDTO>) => {
        this.siteStocks     = page.content;
        this.sTotalElements = page.totalElements;
        this.sTotalPages    = page.totalPages;
        this.sTableLoading  = false;
        this.cdr.markForCheck();
      },
      error: () => { this.sTableLoading = false; this.cdr.markForCheck(); }
    });
}

loadFournisseurStocks(): void {
  this.fTableLoading = true;
  this.cdr.markForCheck();
  this.svc.getAllFournisseurStocks(this.fCurrentPage, this.fPageSize, this.fFilterFournisseurId ?? undefined, this.fSearchQuery)
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (page: PageResponse<StockDTO>) => {
        this.fournisseurStocks = page.content;
        this.fTotalElements    = page.totalElements;
        this.fTotalPages       = page.totalPages;
        this.fTableLoading     = false;
        this.cdr.markForCheck();
      },
      error: () => { this.fTableLoading = false; this.cdr.markForCheck(); }
    });
}

  // ── Search ─────────────────────────────────────────────────────
  onSSearch(event: Event): void {
  this.sSearchQuery = (event.target as HTMLInputElement).value.trim();
  this.sSearch$.next(this.sSearchQuery);
  }
  onFSearch(event: Event): void {
    this.fSearchQuery = (event.target as HTMLInputElement).value.trim();
    this.fSearch$.next(this.fSearchQuery);
  }

  onSFilterSite(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    this.sFilterSiteId = val ? +val : null;
    this.sCurrentPage  = 0;
    this.loadSiteStocks();
  }

  onFFilterFournisseur(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    this.fFilterFournisseurId = val ? +val : null;
    this.fCurrentPage         = 0;
    this.loadFournisseurStocks();
  }

  // ── Sort & Pagination sites ────────────────────────────────────
  sortS(col: string): void {
    this.sSortDir = this.sSortBy === col ? (this.sSortDir === 'asc' ? 'desc' : 'asc') : 'asc';
    this.sSortBy  = col;
    this.loadSiteStocks();
  }
  get sPages():   number[] { return Array.from({ length: this.sTotalPages }, (_, i) => i); }
  get sPageEnd(): number   { return Math.min((this.sCurrentPage + 1) * this.sPageSize, this.sTotalElements); }
  goToSPage(p: number): void {
    if (p < 0 || p >= this.sTotalPages) return;
    this.sCurrentPage = p; this.loadSiteStocks();
  }

  // ── Sort & Pagination fournisseurs ─────────────────────────────
  sortF(col: string): void {
    this.fSortDir = this.fSortBy === col ? (this.fSortDir === 'asc' ? 'desc' : 'asc') : 'asc';
    this.fSortBy  = col;
    this.loadFournisseurStocks();
  }
  get fPages():   number[] { return Array.from({ length: this.fTotalPages }, (_, i) => i); }
  get fPageEnd(): number   { return Math.min((this.fCurrentPage + 1) * this.fPageSize, this.fTotalElements); }
  goToFPage(p: number): void {
    if (p < 0 || p >= this.fTotalPages) return;
    this.fCurrentPage = p; this.loadFournisseurStocks();
  }

  // ── Modal CRUD ─────────────────────────────────────────────────
  openCreate(): void {
    this.modalMode             = 'create';
    this.selectedStock         = null;
    this.serielSubmitAttempted = false;
    this.buildForm();
    if (this.activeTab === 'sites') {
      this.stockForm.get('fournisseurId')?.setValue(null);
    } else {
      this.stockForm.get('sourceId')?.setValue(null);
    }
  }

  openEdit(stock: StockDTO): void {
    this.modalMode     = 'edit';
    this.selectedStock = stock;
    this.buildForm(stock);
    // Pas de serielIds en mode edit
  }

  closeModal(): void {
    this.modalMode             = null;
    this.selectedStock         = null;
    this.serielSubmitAttempted = false;
  }

  submitForm(): void {
    if (this.stockForm.invalid) { this.stockForm.markAllAsTouched(); return; }

    const val = this.stockForm.value;

    if (!val.sourceId && !val.fournisseurId) {
      this.messageService.add({
        severity: 'warn', summary: 'Validation',
        detail: 'Renseignez un site source ou un fournisseur.', life: 4000
      });
      return;
    }

    // En création, valider que tous les serielIds sont renseignés
    if (this.modalMode === 'create' && this.serielIdsArray.length > 0) {
      this.serielSubmitAttempted = true;
      this.cdr.markForCheck();
      if (this.hasEmptySerielIds()) {
        this.messageService.add({
          severity: 'warn',
          summary: 'Numéros de série manquants',
          detail: `Veuillez renseigner les ${this.serielIdsArray.length} numéro(s) de série avant de créer le stock.`,
          life: 5000
        });
        return;
      }
    }

    this.modalLoading = true;

    const serielIds: string[] | undefined = this.modalMode === 'create' && this.serielIdsArray.length > 0
      ? this.serielIdsControls.map(c => c.value.trim())
      : undefined;

    const payload: StockDTO = { ...val, serielIds };
    // Retirer la clé serielIds du payload si non définie (mode edit)
    if (!serielIds) delete (payload as any).serielIds;

    const obs: Observable<StockDTO> = this.modalMode === 'create'
      ? this.svc.createStock(payload)
      : this.svc.updateStock(this.selectedStock!.id!, payload);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.modalLoading = false;
        this.closeModal();
        this.loadSiteStocks();
        this.loadFournisseurStocks();
        this.messageService.add({
          severity: 'success',
          summary: this.modalMode === 'create' ? 'Stock créé' : 'Stock mis à jour',
          life: 4000
        });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.modalLoading = false;
        this.messageService.add({
          severity: 'error', summary: 'Erreur',
          detail: err.error ?? 'Erreur serveur.', life: 5000
        });
        this.cdr.markForCheck();
      }
    });
  }

  // ── Drawer matériels ───────────────────────────────────────────
  openDrawer(stock: StockDTO): void {
    this.drawerStock     = stock;
    this.drawerPage      = 0;
    this.drawerMateriels = [];
    this.drawerLoading   = true;
    this.cdr.markForCheck();
    this.loadDrawerPage();
  }

  closeDrawer(): void { this.drawerStock = null; this.drawerMateriels = []; }

  loadDrawerPage(): void {
  if (!this.drawerStock?.id) return;
  this.drawerLoading = true;

  // ← getByStock  remplacé par  getByStockAdminView
  this.materielSvc.getByStockAdminView(this.drawerStock.id, this.drawerPage, this.drawerPageSize)
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: page => {
        this.drawerMateriels  = page.content;
        this.drawerTotal      = page.totalElements;
        this.drawerTotalPages = page.totalPages;
        this.drawerLoading    = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        console.error('Erreur drawer:', err);
        this.drawerLoading = false;
        this.cdr.markForCheck();
      }
    });
}

  goToDrawerPage(p: number): void {
    if (p < 0 || p >= this.drawerTotalPages) return;
    this.drawerPage = p;
    this.loadDrawerPage();
  }

  get drawerPages(): number[] { return Array.from({ length: this.drawerTotalPages }, (_, i) => i); }

  // ── Ajustement ─────────────────────────────────────────────────
  openAdjust(stock: StockDTO, mode: AdjustMode): void {
    this.adjustStock           = stock;
    this.adjustMode            = mode;
    this.adjustSubmitAttempted = false;
    this.selectedMaterielIdsForRetrait = new Set();
    this.adjustForm.reset({ delta: 1 });
    const arr = this.adjustSerielIdsArray;
    while (arr.length > 0) arr.removeAt(0);
    if (mode === 'ajouter') {
        arr.push(this.fb.control('', [Validators.required]));
    }
    if (mode === 'retirer' && stock.id) {
        this.loadingMaterielsRetrait = true;
        this.cdr.markForCheck();
        this.materielSvc.getEnStockByStock(stock.id, 0, 200)
            .pipe(takeUntil(this.destroy$))
            .subscribe({
                next: page => {
                    this.materielsDisponiblesForRetrait = page.content;
                    this.loadingMaterielsRetrait = false;
                    this.cdr.markForCheck();
                },
                error: () => { this.loadingMaterielsRetrait = false; this.cdr.markForCheck(); }
            });
    }
  }

  toggleMaterielRetrait(id: number): void {
    if (this.selectedMaterielIdsForRetrait.has(id)) {
        this.selectedMaterielIdsForRetrait.delete(id);
    } else {
        this.selectedMaterielIdsForRetrait.add(id);
    }
    // Synchroniser le delta avec la sélection
    this.adjustForm.get('delta')?.setValue(this.selectedMaterielIdsForRetrait.size || 1);
    this.cdr.markForCheck();
  }

  isMaterielSelectedForRetrait(id: number): boolean {
      return this.selectedMaterielIdsForRetrait.has(id);
  }

  closeAdjust(): void {
    this.adjustStock           = null;
    this.adjustMode            = null;
    this.adjustSubmitAttempted = false;
    // Vider le FormArray
    const arr = this.adjustSerielIdsArray;
    while (arr.length > 0) arr.removeAt(0);
  }

  submitAdjust(): void {
      if (this.adjustForm.invalid || !this.adjustStock?.id) return;

      // Validation mode retirer
      if (this.adjustMode === 'retirer') {
          if (this.selectedMaterielIdsForRetrait.size === 0) {
              this.messageService.add({
                  severity: 'warn', summary: 'Sélection requise',
                  detail: 'Veuillez sélectionner au moins un matériel à retirer.', life: 4000
              });
              return;
          }
      }

      // Validation mode ajouter (inchangé)
      if (this.adjustMode === 'ajouter' && this.adjustSerielIdsArray.length > 0) {
          this.adjustSubmitAttempted = true;
          this.cdr.markForCheck();
          if (this.hasEmptyAdjustSerielIds()) {
              this.messageService.add({
                  severity: 'warn', summary: 'Numéros de série manquants',
                  detail: `Veuillez renseigner les ${this.adjustSerielIdsArray.length} numéro(s) de série avant d'ajouter.`,
                  life: 5000
              });
              return;
          }
      }

      this.adjustLoading = true;
      const delta = this.adjustForm.value.delta;

      let obs: Observable<StockDTO>;
      if (this.adjustMode === 'ajouter') {
          const serielIds = this.adjustSerielIdsControls.map(c => c.value.trim());
          obs = this.http.patch<StockDTO>(
              `${environment.apiUrl}/stocks/${this.adjustStock.id}/ajouter`,
              serielIds,
              { params: { delta } }
          );
      } else {
          const ids = Array.from(this.selectedMaterielIdsForRetrait);
          obs = this.svc.retirerQuantite(this.adjustStock.id, ids.length, ids);
      }

      obs.pipe(takeUntil(this.destroy$)).subscribe({
          next: () => {
              this.adjustLoading = false;
              this.closeAdjust();
              this.loadSiteStocks();
              this.loadFournisseurStocks();
              this.messageService.add({ severity: 'success', summary: 'Quantité mise à jour', life: 3500 });
              this.cdr.markForCheck();
          },
          error: (err: any) => {
              this.adjustLoading = false;
              this.messageService.add({
                  severity: 'error', summary: 'Erreur',
                  detail: err.error ?? 'Erreur serveur.', life: 5000
              });
              this.cdr.markForCheck();
          }
      });
  }

  // ── Edition serielId dans le drawer ───────────────────────────
  startEditSerielId(m: MaterielDTO): void {
    this.editingSerielId    = m.id;
    this.editingSerielValue = m.serielId ?? '';
  }

  cancelEditSerielId(): void {
    this.editingSerielId    = null;
    this.editingSerielValue = '';
  }

  saveSerielId(m: MaterielDTO): void {
    if (!this.editingSerielValue.trim()) return;
    this.materielSvc.saisirSerielId(m.id, this.editingSerielValue.trim())
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: updated => {
          m.serielId           = updated.serielId;
          this.editingSerielId = null;
          this.messageService.add({ severity: 'success', summary: 'N° série mis à jour', life: 3000 });
          this.cdr.markForCheck();
        },
        error: (err: any) => {
          this.messageService.add({
            severity: 'error', summary: 'Erreur',
            detail: err.error ?? 'SerialId déjà utilisé ou invalide.', life: 4000
          });
        }
      });
  }

  // ── Suppression ────────────────────────────────────────────────
  confirmDelete(stock: StockDTO): void { this.deleteTarget = stock; }
  cancelDelete(): void                 { this.deleteTarget = null; }

  executeDelete(): void {
    if (!this.deleteTarget?.id) return;
    this.deleteLoading = true;
    this.svc.deleteStock(this.deleteTarget.id).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.deleteLoading = false;
        const nom = this.deleteTarget!.modeleNom ?? `ID ${this.deleteTarget!.id}`;
        this.deleteTarget = null;
        this.loadSiteStocks();
        this.loadFournisseurStocks();
        this.messageService.add({
          severity: 'success', summary: 'Supprimé',
          detail: `Stock "${nom}" supprimé.`, life: 4000
        });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.deleteLoading = false;
        this.messageService.add({
          severity: 'error', summary: 'Erreur',
          detail: err.error ?? 'Suppression impossible.', life: 5000
        });
        this.cdr.markForCheck();
      }
    });
  }

  // ── Helpers ────────────────────────────────────────────────────
  get createBtnLabel(): string {
    return this.activeTab === 'sites' ? 'Créer stock site' : 'Créer stock fournisseur';
  }

  get isSiteModal(): boolean {
    if (this.modalMode === 'edit' && this.selectedStock) return !!this.selectedStock.sourceId;
    return this.activeTab === 'sites';
  }

  getQteClass(s: StockDTO): string {
    const dispo = s.qteDisponible ?? s.qte;
    if (dispo === 0)  return 'qte-zero';
    if (dispo <= 5)   return 'qte-alerte';
    if (dispo <= 20)  return 'qte-moyen';
    return 'qte-ok';
  }

  trackById(_: number, s: StockDTO): number { return s.id!; }
}