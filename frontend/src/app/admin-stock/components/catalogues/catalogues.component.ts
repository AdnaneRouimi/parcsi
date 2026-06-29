// src/app/admin/components/catalogues/catalogues.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, takeUntil, Observable } from 'rxjs';
import { MessageService } from 'primeng/api';

import { TypeMaterielService, TypeMaterielDTO, PageResponse } from '../../../features/type-materiels/type-materiel.service';
import { ModeleService, ModeleDTO } from '../../../features/modeles/modele.service';

import { WsService } from '../../../features/websocket/ws.service';

type ActiveTab   = 'types' | 'modeles';
type ModalMode   = 'create' | 'edit' | null;
type ModalTarget = 'type' | 'modele' | null;

@Component({
  selector: 'app-catalogue',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './catalogues.component.html',
  styleUrls: ['./catalogues.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CataloguesComponent implements OnInit, OnDestroy {

  activeTab: ActiveTab = 'modeles';

  // ── Types Matériel ────────────────────────────────────────────
  types: TypeMaterielDTO[] = [];
  tTotalElements = 0;
  tTotalPages    = 0;
  tCurrentPage   = 0;
  tPageSize      = 10;
  tSortBy        = 'nom';
  tSortDir       = 'asc';
  tTableLoading  = false;
  tSearchQuery   = '';
  private tSearch$ = new Subject<string>();

  // ── Modèles ───────────────────────────────────────────────────
  modeles: ModeleDTO[] = [];
  mTotalElements = 0;
  mTotalPages    = 0;
  mCurrentPage   = 0;
  mPageSize      = 10;
  mSortBy        = 'nom';
  mSortDir       = 'asc';
  mTableLoading  = false;
  mSearchQuery   = '';
  mFilterTypeId: number | null = null;
  private mSearch$ = new Subject<string>();

  // Tous les types pour le select du formulaire modèle
  allTypes: TypeMaterielDTO[] = [];

  // ── Modal ─────────────────────────────────────────────────────
  modalMode:   ModalMode   = null;
  modalTarget: ModalTarget = null;
  modalLoading = false;
  selectedType:   TypeMaterielDTO | null = null;
  selectedModele: ModeleDTO | null = null;
  typeForm!:   FormGroup;
  modeleForm!: FormGroup;

  // ── Delete ────────────────────────────────────────────────────
  deleteTarget: { id: number; nom: string; target: 'type' | 'modele' } | null = null;
  deleteLoading     = false;
  deleteBlocked     = false;   // true → bouton supprimer désactivé
  deleteWarningMsg  = '';      // message affiché dans la modale

  private destroy$ = new Subject<void>();

  constructor(
    private typeSvc:   TypeMaterielService,
    private modeleSvc: ModeleService,
    private fb:        FormBuilder,
    private messageService: MessageService,
    private cdr: ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    this.buildForms();
    this.loadTypes();
    this.loadModeles();
    this.loadAllTypes();

    this.tSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(q => { this.tSearchQuery = q; this.tCurrentPage = 0; this.loadTypes(); });

    this.mSearch$.pipe(debounceTime(350), distinctUntilChanged(), takeUntil(this.destroy$))
      .subscribe(q => { this.mSearchQuery = q; this.mCurrentPage = 0; this.loadModeles(); });


    this.ws.listen('/topic/catalogues')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadTypes();
      this.loadModeles();
      this.loadAllTypes();
    });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ── Tabs ──────────────────────────────────────────────────────
  switchTab(tab: ActiveTab): void {
  if (this.activeTab === 'types' && tab === 'modeles') {
    this.tSearchQuery = '';
    this.tCurrentPage = 0;
    this.tSearch$.next('');
  } else if (this.activeTab === 'modeles' && tab === 'types') {
    this.mSearchQuery  = '';
    this.mCurrentPage  = 0;
    this.mFilterTypeId = null;
    this.mSearch$.next('');
  }
  this.activeTab = tab;
}

  // ── Forms ─────────────────────────────────────────────────────
  private buildForms(): void {
    this.typeForm = this.fb.group({
      nom: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]]
    });

    this.modeleForm = this.fb.group({
      nom:    ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
      typeId: [null, Validators.required]
    });
  }

  fieldError(form: FormGroup) {
    return (field: string) => {
      const c = form.get(field);
      if (!c?.errors || !c.touched) return '';
      if (c.errors['required'])  return 'Champ obligatoire';
      if (c.errors['minlength']) return `Minimum ${c.errors['minlength'].requiredLength} caractères`;
      if (c.errors['maxlength']) return `Maximum ${c.errors['maxlength'].requiredLength} caractères`;
      return '';
    };
  }

  get typeFieldError()   { return this.fieldError(this.typeForm); }
  get modeleFieldError() { return this.fieldError(this.modeleForm); }

  // ── Types data ────────────────────────────────────────────────
  loadTypes(): void {
    this.tTableLoading = true;
    this.cdr.markForCheck();

    this.typeSvc.getTypes(this.tCurrentPage, this.tPageSize, this.tSearchQuery)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (page: PageResponse<TypeMaterielDTO>) => {
          this.types         = page.content;
          this.tTotalElements = page.totalElements;
          this.tTotalPages    = page.totalPages;
          this.tTableLoading  = false;
          this.cdr.markForCheck();
        },
        error: () => { this.tTableLoading = false; this.cdr.markForCheck(); }
      });
  }

  loadAllTypes(): void {
    this.typeSvc.getTypes(0, 500, '')
      .pipe(takeUntil(this.destroy$))
      .subscribe({ next: p => { this.allTypes = p.content; this.cdr.markForCheck(); } });
  }

  onTSearch(e: Event): void { this.tSearch$.next((e.target as HTMLInputElement).value.trim()); }

  sortT(col: string): void {
    if (this.tSortBy === col) { this.tSortDir = this.tSortDir === 'asc' ? 'desc' : 'asc'; }
    else { this.tSortBy = col; this.tSortDir = 'asc'; }
    this.loadTypes();
  }

  get tPages():  number[] { return Array.from({ length: this.tTotalPages }, (_, i) => i); }
  get tPageEnd(): number  { return Math.min((this.tCurrentPage + 1) * this.tPageSize, this.tTotalElements); }

  goToTPage(p: number): void {
    if (p < 0 || p >= this.tTotalPages) return;
    this.tCurrentPage = p; this.loadTypes();
  }

  // ── Modèles data ──────────────────────────────────────────────
  loadModeles(): void {
  this.mTableLoading = true;
  this.cdr.markForCheck();

  this.modeleSvc.getModeles(
    this.mCurrentPage,
    this.mPageSize,
    this.mSearchQuery,
    this.mFilterTypeId ?? undefined,
    this.mSortBy,      
    this.mSortDir      
  )
    .pipe(takeUntil(this.destroy$))
    .subscribe({
      next: (page: PageResponse<ModeleDTO>) => {
        this.modeles        = page.content;
        this.mTotalElements = page.totalElements;
        this.mTotalPages    = page.totalPages;
        this.mTableLoading  = false;
        this.cdr.markForCheck();
      },
      error: () => { this.mTableLoading = false; this.cdr.markForCheck(); }
    });
}

  onMSearch(e: Event): void { this.mSearch$.next((e.target as HTMLInputElement).value.trim()); }

  onMFilterType(e: Event): void {
  const val = (e.target as HTMLSelectElement).value;
  this.mFilterTypeId = val ? +val : null;
  this.mCurrentPage  = 0;
  console.log('Filter typeId:', this.mFilterTypeId); // ← vérifier
  this.loadModeles();
}

  sortM(col: string): void {
    if (this.mSortBy === col) { this.mSortDir = this.mSortDir === 'asc' ? 'desc' : 'asc'; }
    else { this.mSortBy = col; this.mSortDir = 'asc'; }
    this.loadModeles();
  }

  get mPages():  number[] { return Array.from({ length: this.mTotalPages }, (_, i) => i); }
  get mPageEnd(): number  { return Math.min((this.mCurrentPage + 1) * this.mPageSize, this.mTotalElements); }

  goToMPage(p: number): void {
    if (p < 0 || p >= this.mTotalPages) return;
    this.mCurrentPage = p; this.loadModeles();
  }

  // ── Modal Types ───────────────────────────────────────────────
  openCreateType(): void {
    this.modalMode   = 'create';
    this.modalTarget = 'type';
    this.selectedType = null;
    this.typeForm.reset();
  }

  openEditType(t: TypeMaterielDTO): void {
    this.modalMode   = 'edit';
    this.modalTarget = 'type';
    this.selectedType = t;
    this.typeForm.patchValue({ nom: t.nom });
  }

  // ── Modal Modèles ─────────────────────────────────────────────
  openCreateModele(): void {
    this.modalMode   = 'create';
    this.modalTarget = 'modele';
    this.selectedModele = null;
    this.modeleForm.reset();
  }

  openEditModele(m: ModeleDTO): void {
    this.modalMode   = 'edit';
    this.modalTarget = 'modele';
    this.selectedModele = m;
    this.modeleForm.patchValue({ nom: m.nom, typeId: m.typeId });
  }

  closeModal(): void {
    this.modalMode   = null;
    this.modalTarget = null;
    this.selectedType   = null;
    this.selectedModele = null;
  }

  // ── Submit ────────────────────────────────────────────────────
  submitType(): void {
    if (this.typeForm.invalid) { this.typeForm.markAllAsTouched(); return; }
    this.modalLoading = true;
    const nom = this.typeForm.value.nom.trim();

    const obs = this.modalMode === 'create'
      ? this.typeSvc.createType({ nom })
      : this.typeSvc.updateType(this.selectedType!.id!, { nom });

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.modalLoading = false;
        this.closeModal();
        this.loadTypes();
        this.loadAllTypes();
        this.messageService.add({
          severity: 'success',
          summary: this.modalMode === 'create' ? 'Type créé' : 'Type modifié',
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

  submitModele(): void {
    if (this.modeleForm.invalid) { this.modeleForm.markAllAsTouched(); return; }
    this.modalLoading = true;
    const { nom, typeId } = this.modeleForm.value;
    const dto = { nom: nom.trim(), typeId: +typeId };

    const obs = this.modalMode === 'create'
      ? this.modeleSvc.createModele(dto)
      : this.modeleSvc.updateModele(this.selectedModele!.id!, dto);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.modalLoading = false;
        this.closeModal();
        this.loadModeles();
        this.messageService.add({
          severity: 'success',
          summary: this.modalMode === 'create' ? 'Modèle créé' : 'Modèle modifié',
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

  // ── Delete Type ───────────────────────────────────────────────
  // Bloqué si des modèles sont liés
  confirmDeleteType(t: TypeMaterielDTO): void {
    this.deleteWarningMsg = '';
    this.deleteBlocked    = false;

    this.typeSvc.getTypeModelesCount(t.id!).pipe(takeUntil(this.destroy$)).subscribe({
      next: (res) => {
        this.deleteTarget = { id: t.id!, nom: t.nom, target: 'type' };
        if (!res.peutSupprimer) {
          this.deleteBlocked    = true;
          this.deleteWarningMsg = res.message;
        } else {
          this.deleteBlocked    = false;
          this.deleteWarningMsg = '';
        }
        this.cdr.markForCheck();
      },
      error: () => {
        this.deleteTarget = { id: t.id!, nom: t.nom, target: 'type' };
        this.cdr.markForCheck();
      }
    });
  }

  // ── Delete Modèle ─────────────────────────────────────────────
  // Bloqué si des stocks sont liés
  confirmDeleteModele(m: ModeleDTO): void {
    this.deleteWarningMsg = '';
    this.deleteBlocked    = false;

    this.modeleSvc.getModeleStocksCount(m.id!).pipe(takeUntil(this.destroy$)).subscribe({
      next: (res) => {
        this.deleteTarget = { id: m.id!, nom: m.nom, target: 'modele' };
        if (!res.peutSupprimer) {
          this.deleteBlocked    = true;
          this.deleteWarningMsg = res.message;
        }
        this.cdr.markForCheck();
      },
      error: () => {
        this.deleteTarget = { id: m.id!, nom: m.nom, target: 'modele' };
        this.cdr.markForCheck();
      }
    });
  }

  cancelDelete(): void {
    this.deleteTarget     = null;
    this.deleteBlocked    = false;
    this.deleteWarningMsg = '';
  }

  executeDelete(): void {
    if (!this.deleteTarget || this.deleteBlocked) return;
    this.deleteLoading = true;

    const { id, nom, target } = this.deleteTarget;
    const obs: Observable<any> = target === 'type'
      ? this.typeSvc.deleteType(id)
      : this.modeleSvc.deleteModele(id);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.deleteLoading = false;
        this.cancelDelete();
        if (target === 'type') { this.loadTypes(); this.loadAllTypes(); }
        else                     this.loadModeles();
        this.messageService.add({ severity: 'success', summary: 'Supprimé', detail: `"${nom}" a été supprimé.`, life: 4000 });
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
  getTypeNom(typeId: number | null | undefined): string {
    if (!typeId) return '—';
    return this.allTypes.find(t => t.id === typeId)?.nom ?? '—';
  }


  get deleteEntityLabel(): string {
    return this.deleteTarget?.target === 'type' ? 'le type de matériel' : 'le modèle';
  }

  trackById(_: number, item: any): number { return item.id; }
}