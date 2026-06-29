// src/app/admin/components/referentiels/referentiels.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, takeUntil, Observable  } from 'rxjs';
import { MessageService } from 'primeng/api';


import { FournisseurService, FournisseurDTO } from '../../../features/fournisseurs/fournisseur.service';
import { SiteService, SiteDTO } from '../../../features/sites/site.service';

import { WsService } from '../../../features/websocket/ws.service';

type ActiveTab  = 'fournisseurs' | 'sites';
type ModalMode  = 'create' | 'edit' | null;
type ModalTarget = 'fournisseur' | 'site' | null;

interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

@Component({
  selector: 'app-referentiels',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './referentiels.component.html',
  styleUrls: ['./referentiels.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ReferentielsComponent implements OnInit, OnDestroy {

  activeTab: ActiveTab = 'sites';

  // ── Fournisseurs ──────────────────────────────────────────────
  fournisseurs: FournisseurDTO[]  = [];
  fTotalElements = 0;
  fTotalPages    = 0;
  fCurrentPage   = 0;
  fPageSize      = 10;
  fSortBy        = 'id';
  fSortDir       = 'asc';
  fTableLoading  = false;
  fSearchQuery   = '';
  private fSearch$ = new Subject<string>();

  // ── Sites ─────────────────────────────────────────────────────
  sites: SiteDTO[]  = [];
  sTotalElements = 0;
  sTotalPages    = 0;
  sCurrentPage   = 0;
  sPageSize      = 10;
  sSortBy        = 'id';
  sSortDir       = 'asc';
  sTableLoading  = false;
  sSearchQuery   = '';
  private sSearch$ = new Subject<string>();

  // ── Modal ─────────────────────────────────────────────────────
  modalMode:   ModalMode   = null;
  modalTarget: ModalTarget = null;
  modalLoading = false;
  selectedFournisseur: FournisseurDTO | null = null;
  selectedSite: SiteDTO | null = null;
  itemForm!: FormGroup;

  // ── Delete ────────────────────────────────────────────────────
  deleteTarget: { id: number; nom: string; type: 'fournisseur' | 'site' } | null = null;
  deleteLoading    = false;
  deleteWarning: string | null = null;  // message d'avertissement prestataires
  deleteWarningCount = 0;

  private destroy$ = new Subject<void>();

  constructor(
    private fournisseurSvc: FournisseurService,
    private siteSvc: SiteService,
    private fb: FormBuilder,
    private messageService: MessageService,
    private cdr: ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadFournisseurs();
    this.loadSites();

    this.fSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(q => { this.fSearchQuery = q; this.fCurrentPage = 0; this.loadFournisseurs(); });

    this.sSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(q => { this.sSearchQuery = q; this.sCurrentPage = 0; this.loadSites(); });

    this.ws.listen('/topic/referentiels')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadFournisseurs();
      this.loadSites();
    });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ── Tabs ──────────────────────────────────────────────────────
  switchTab(tab: ActiveTab): void {
  if (this.activeTab === 'fournisseurs' && tab === 'sites') {
    this.fSearchQuery = '';
    this.fCurrentPage = 0;
    this.fSearch$.next('');
  } else if (this.activeTab === 'sites' && tab === 'fournisseurs') {
    this.sSearchQuery = '';
    this.sCurrentPage = 0;
    this.sSearch$.next('');
  }
  this.activeTab = tab;
}

  // ── Form ──────────────────────────────────────────────────────
  private buildForm(nom = ''): void {
    this.itemForm = this.fb.group({
      nom: [nom, [Validators.required, Validators.minLength(2), Validators.maxLength(50)]]
    });
  }

  get fieldError() {
    return (field: string) => {
      const c = this.itemForm.get(field);
      if (!c?.errors || !c.touched) return '';
      if (c.errors['required'])  return 'Champ obligatoire';
      if (c.errors['minlength']) return `Minimum ${c.errors['minlength'].requiredLength} caractères`;
      if (c.errors['maxlength']) return `Maximum ${c.errors['maxlength'].requiredLength} caractères`;
      return '';
    };
  }

  // ── Fournisseurs data ─────────────────────────────────────────
  loadFournisseurs(): void {
    this.fTableLoading = true;
    this.cdr.markForCheck();

    this.fournisseurSvc.getFournisseurs(this.fCurrentPage, this.fPageSize, this.fSortBy, this.fSortDir, this.fSearchQuery)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<FournisseurDTO>) => {
          this.fournisseurs   = page.content; 
          this.fTotalElements  = page.totalElements;
          this.fTotalPages     = page.totalPages;
          this.fTableLoading   = false;
          this.cdr.markForCheck();
        },
        error: () => { this.fTableLoading = false; this.cdr.markForCheck(); }
      });
  }

  onFSearch(e: Event): void { this.fSearch$.next((e.target as HTMLInputElement).value.trim()); }

  fSort(col: string): void {
    this.fSortBy  = col === this.fSortBy && this.fSortDir === 'asc' ? this.fSortBy : col;
    this.fSortDir = col === this.fSortBy && this.fSortDir === 'asc' ? 'desc' : 'asc';
    if (col !== this.fSortBy) { this.fSortBy = col; this.fSortDir = 'asc'; }
    this.loadFournisseurs();
  }

  sortF(col: string): void {
    if (this.fSortBy === col) { this.fSortDir = this.fSortDir === 'asc' ? 'desc' : 'asc'; }
    else { this.fSortBy = col; this.fSortDir = 'asc'; }
    this.loadFournisseurs();
  }

  get fPages(): number[] { return Array.from({ length: this.fTotalPages }, (_, i) => i); }
  get fPageEnd(): number { return Math.min((this.fCurrentPage + 1) * this.fPageSize, this.fTotalElements); }

  goToFPage(p: number): void {
    if (p < 0 || p >= this.fTotalPages) return;
    this.fCurrentPage = p; this.loadFournisseurs();
  }

  // ── Sites data ────────────────────────────────────────────────
  loadSites(): void {
    this.sTableLoading = true;
    this.cdr.markForCheck();

    this.siteSvc.getSites(this.sCurrentPage, this.sPageSize, this.sSortBy, this.sSortDir, this.sSearchQuery)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<SiteDTO>) => {
          this.sites = page.content;
          this.sTotalElements = page.totalElements;
          this.sTotalPages    = page.totalPages;
          this.sTableLoading  = false;
          this.cdr.markForCheck();
        },
        error: () => { this.sTableLoading = false; this.cdr.markForCheck(); }
      });
  }

  onSSearch(e: Event): void { this.sSearch$.next((e.target as HTMLInputElement).value.trim()); }

  sortS(col: string): void {
    if (this.sSortBy === col) { this.sSortDir = this.sSortDir === 'asc' ? 'desc' : 'asc'; }
    else { this.sSortBy = col; this.sSortDir = 'asc'; }
    this.loadSites();
  }

  get sPages(): number[] { return Array.from({ length: this.sTotalPages }, (_, i) => i); }
  get sPageEnd(): number { return Math.min((this.sCurrentPage + 1) * this.sPageSize, this.sTotalElements); }

  goToSPage(p: number): void {
    if (p < 0 || p >= this.sTotalPages) return;
    this.sCurrentPage = p; this.loadSites();
  }

  // ── Modal open ────────────────────────────────────────────────
  openCreateFournisseur(): void {
    this.modalMode   = 'create';
    this.modalTarget = 'fournisseur';
    this.selectedFournisseur = null;
    this.buildForm();
  }

  openEditFournisseur(f: FournisseurDTO): void {
    this.modalMode   = 'edit';
    this.modalTarget = 'fournisseur';
    this.selectedFournisseur = f;
    this.buildForm(f.nom);
  }

  openCreateSite(): void {
    this.modalMode   = 'create';
    this.modalTarget = 'site';
    this.selectedSite = null;
    this.buildForm();
  }

  openEditSite(s: SiteDTO): void {
    this.modalMode   = 'edit';
    this.modalTarget = 'site';
    this.selectedSite = s;
    this.buildForm(s.nom);
  }

  closeModal(): void {
    this.modalMode   = null;
    this.modalTarget = null;
    this.selectedFournisseur = null;
    this.selectedSite = null;
  }

  // ── Submit ────────────────────────────────────────────────────
  submitForm(): void {
    if (this.itemForm.invalid) { this.itemForm.markAllAsTouched(); return; }

    this.modalLoading = true;
    const nom = this.itemForm.value.nom;

    if (this.modalTarget === 'fournisseur') {
      const obs = this.modalMode === 'create'
        ? this.fournisseurSvc.createFournisseur({ nom })
        : this.fournisseurSvc.updateFournisseur(this.selectedFournisseur!.id, { nom });

      obs.pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.modalLoading = false;
          this.closeModal();
          this.loadFournisseurs();
          this.messageService.add({
            severity: 'success',
            summary: this.modalMode === 'create' ? 'Fournisseur créé' : 'Fournisseur modifié',
            detail: `"${nom}" a été ${this.modalMode === 'create' ? 'créé' : 'modifié'} avec succès.`,
            life: 4000
          });
          this.cdr.markForCheck();
        },
        error: (err: any) => {
          this.modalLoading = false;
          this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err.error ?? 'Une erreur est survenue.', life: 5000 });
          this.cdr.markForCheck();
        }
      });
    } else {
      const obs = this.modalMode === 'create'
        ? this.siteSvc.createSite({ nom })
        : this.siteSvc.updateSite(this.selectedSite!.id, { nom });

      obs.pipe(takeUntil(this.destroy$)).subscribe({
        next: () => {
          this.modalLoading = false;
          this.closeModal();
          this.loadSites();
          this.messageService.add({
            severity: 'success',
            summary: this.modalMode === 'create' ? 'Site créé' : 'Site modifié',
            detail: `"${nom}" a été ${this.modalMode === 'create' ? 'créé' : 'modifié'} avec succès.`,
            life: 4000
          });
          this.cdr.markForCheck();
        },
        error: (err: any) => {
          this.modalLoading = false;
          this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err.error ?? 'Une erreur est survenue.', life: 5000 });
          this.cdr.markForCheck();
        }
      });
    }
  }

  // ── Delete fournisseur ────────────────────────────────────────
  // Vérifie d'abord les prestataires liés → affiche avertissement si besoin
  confirmDeleteFournisseur(f: FournisseurDTO): void {
    this.deleteWarning      = null;
    this.deleteWarningCount = 0;

    this.fournisseurSvc.countPrestataires(f.id).pipe(takeUntil(this.destroy$)).subscribe({
      next: (res) => {
        this.deleteTarget = { id: f.id, nom: f.nom, type: 'fournisseur' };
        if (res.count > 0) {
          this.deleteWarning      = res.message;
          this.deleteWarningCount = res.count;
        }
        this.cdr.markForCheck();
      },
      error: () => {
        // En cas d'erreur on ouvre quand même la confirmation
        this.deleteTarget = { id: f.id, nom: f.nom, type: 'fournisseur' };
        this.cdr.markForCheck();
      }
    });
  }

  // ── Delete site ───────────────────────────────────────────────
  // Site : blocage si correspondants liés
  confirmDeleteSite(s: SiteDTO): void {
    this.deleteWarning      = null;
    this.deleteWarningCount = 0;

    this.siteSvc.countCorrespondants(s.id).pipe(takeUntil(this.destroy$)).subscribe({
      next: (res) => {
        if (!res.peutSupprimer) {
          // Blocage — on affiche le message sans modal de confirmation
          this.messageService.add({ severity: 'warn', summary: 'Suppression impossible', detail: res.message, life: 6000 });
        } else {
          this.deleteTarget = { id: s.id, nom: s.nom, type: 'site' };
        }
        this.cdr.markForCheck();
      },
      error: () => {
        this.deleteTarget = { id: s.id, nom: s.nom, type: 'site' };
        this.cdr.markForCheck();
      }
    });
  }

  cancelDelete(): void {
    this.deleteTarget       = null;
    this.deleteWarning      = null;
    this.deleteWarningCount = 0;
  }

  executeDelete(): void {
    if (!this.deleteTarget) return;
    this.deleteLoading = true;

    const { id, nom, type } = this.deleteTarget;

    const obs: Observable<any> = type === 'fournisseur'
      ? this.fournisseurSvc.deleteFournisseur(id)
      : this.siteSvc.deleteSite(id);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: (res: any) => {
        this.deleteLoading = false;
        this.cancelDelete();
        if (type === 'fournisseur') this.loadFournisseurs();
        else                        this.loadSites();

        const detail = res?.message ?? `"${nom}" a été supprimé.`;
        this.messageService.add({ severity: 'success', summary: 'Supprimé', detail, life: 4000 });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.deleteLoading = false;
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err.error ?? 'Suppression impossible.', life: 5000 });
        this.cdr.markForCheck();
      }
    });
  }

  // ── Helpers ───────────────────────────────────────────────────
  get modalTitle(): string {
    const action = this.modalMode === 'create' ? 'Nouveau' : 'Modifier';
    const entity = this.modalTarget === 'fournisseur' ? 'fournisseur' : 'site';
    return `${action} ${entity}`;
  }

  get modalSubtitle(): string | null {
    if (this.modalMode !== 'edit') return null;
    return this.modalTarget === 'fournisseur'
      ? (this.selectedFournisseur?.nom ?? '')
      : (this.selectedSite?.nom ?? '');
  }

  get modalPlaceholder(): string {
    return this.modalTarget === 'fournisseur' ? 'Ex: Dell Technologies' : 'Ex: Siège Casablanca';
  }

  trackById(_: number, item: any): number { return item.id; }
}