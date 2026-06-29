// src/app/admin/components/utilisateurs/utilisateurs.component.ts
import {
  Component, OnInit, OnDestroy, ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, takeUntil } from 'rxjs';
import { MessageService } from 'primeng/api';

import { UtilisateurService, UtilisateurDTO, PageResponse } from '../../../features/utilisateurs/utilisateur.service';
import { FournisseurService } from '../../../features/fournisseurs/fournisseur.service';
import { SiteService } from '../../../features/sites/site.service';

import { WsService } from '../../../features/websocket/ws.service';

type ModalMode = 'create' | 'edit' | null;

@Component({
  selector: 'app-utilisateurs',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './utilisateurs.component.html',
  styleUrls: ['./utilisateurs.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class UtilisateursComponent implements OnInit, OnDestroy {

  utilisateurs: UtilisateurDTO[] = [];
  loading        = true;
  tableLoading   = false;

  currentPage    = 0;
  pageSize       = 10;
  totalElements  = 0;
  totalPages     = 0;
  sortBy         = 'id';
  sortDir        = 'asc';

  stats = { total: 0, actifs: 0, inactifs: 0, bloques: 0 };

  searchQuery    = '';
  roleFilter     = '';
  private search$ = new Subject<string>();

  modalMode: ModalMode = null;
  modalLoading  = false;
  selectedUser: UtilisateurDTO | null = null;
  userForm!: FormGroup;

  deleteTarget: UtilisateurDTO | null = null;
  deleteLoading = false;

  fournisseurs: { id: number; nom: string }[] = [];
  sites: { id: number; nom: string }[] = [];

  

  readonly roles = [
    { value: 'Admin',                      label: 'Admin' },
    { value: 'Admin_stock',                label: 'Admin stock' },
    { value: 'Gestionnaire_parc',          label: 'Gestionnaire parc' },
    { value: 'Correspondant_informatique', label: 'Correspondant informatique' },
    { value: 'Prestataire',                label: 'Prestataire' },
    { value: 'Agent_Securite',             label: 'Agent Sécurité' },
    { value: 'Demandeur',                  label: 'Demandeur' },
  ];

  readonly miniRoles = [
  { value: 'Standard',                label: 'Gestionnaire standard' },
  { value: 'Approbateur_departement', label: 'Approbateur département (Niv 1)' },
  { value: 'Approbateur_direction',   label: 'Approbateur direction (Niv 2)' },
];

  readonly roleColors: Record<string, string> = {
    Admin:                      'role-admin',
    Admin_stock:                'role-admin',
    Gestionnaire_parc:          'role-gest',
    Correspondant_informatique: 'role-corr',
    Prestataire:                'role-prest',
    Agent_Securite:             'role-agent',
    Demandeur:                  'role-demandeur',
  };

  private destroy$ = new Subject<void>();

  constructor(
    private svc: UtilisateurService,
    private fournisseurSvc: FournisseurService,
    private siteSvc: SiteService,
    private fb: FormBuilder,
    private messageService: MessageService,
    private cdr: ChangeDetectorRef,
    private ws: WsService
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadStats();
    this.loadUtilisateurs();
    this.loadFournisseurs();
    this.loadSites();

    this.search$.pipe(
      debounceTime(350),
      distinctUntilChanged(),
      takeUntil(this.destroy$)
    ).subscribe(q => {
      this.searchQuery = q;
      this.currentPage = 0;
      this.loadUtilisateurs();
    });

    this.ws.listen('/topic/utilisateurs')
    .pipe(takeUntil(this.destroy$))
    .subscribe(() => {
      this.loadStats();
      this.loadUtilisateurs();
      this.loadFournisseurs();
      this.loadSites();
      });
  }

  ngOnDestroy(): void { this.destroy$.next(); this.destroy$.complete(); }

  // ── Chargement référentiels ────────────────────────────────────

  loadFournisseurs(): void {
    this.fournisseurSvc.getAll().pipe(takeUntil(this.destroy$)).subscribe({
      next: (data: any[]) => {
        this.fournisseurs = data.map(f => ({ id: f.id, nom: f.nom }));
        this.cdr.markForCheck();
      }
    });
  }

  loadSites(): void {
    this.siteSvc.getAll().pipe(takeUntil(this.destroy$)).subscribe({
      next: (data: any[]) => {
        this.sites = data.map(s => ({ id: s.id, nom: s.nom }));
        this.cdr.markForCheck();
      }
    });
  }

  // ── Helpers rôle ──────────────────────────────────────────────

  get isPrestataire(): boolean {
    return this.userForm.get('role')?.value === 'Prestataire';
  }

  get isGestionnaire(): boolean {
    return this.userForm.get('role')?.value === 'Gestionnaire_parc';
  }

  /**
   * Correspondant → sélection de 1..N sites (siteIds[])
   * Plus de typeCorrespondant : direction ou site — le correspondant
   * couvre les deux selon les sites qui lui sont rattachés.
   */
  get isCorrespondant(): boolean {
    return this.userForm.get('role')?.value === 'Correspondant_informatique';
  }


  get isDemandeur(): boolean {
    return this.userForm.get('role')?.value === 'Demandeur';
  }

  get isAgentSecurite(): boolean {
    return this.userForm.get('role')?.value === 'Agent_Securite';
  }


  // ── Form ───────────────────────────────────────────────────────

  private buildForm(user?: UtilisateurDTO): void {
    this.userForm = this.fb.group({
      nom:          [user?.nom    ?? '', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
      prenom:       [user?.prenom ?? '', [Validators.required, Validators.minLength(2), Validators.maxLength(50)]],
      email:        [user?.email  ?? '', [Validators.required, Validators.email, Validators.maxLength(100)]],
      password:     [''],
      role:         [user?.role   ?? '', [Validators.required]],
      statut:       [user?.statut ?? 'INACTIF'],
      // Prestataire
      fournisseurId: [user?.fournisseurId ?? null],
      //  Demandeur — 1 seul site
      siteId:       [user?.siteId ?? null],

      miniRole: [user?.miniRole ?? 'Standard']
    });
  }

  // ── Data loading ───────────────────────────────────────────────

  loadStats(): void {
    this.svc.getStatsUtilisateurs().pipe(takeUntil(this.destroy$)).subscribe({
      next: s => {
        this.stats = { total: s.total, actifs: s.actifs, inactifs: s.inactifs, bloques: s.bloques };
        this.cdr.markForCheck();
      }
    });
  }

  loadUtilisateurs(): void {
  this.tableLoading = true;
  this.cdr.markForCheck();

  this.svc.getUtilisateurs(
    this.currentPage, this.pageSize,
    this.sortBy, this.sortDir,
    this.searchQuery,
    this.roleFilter          
  ).pipe(takeUntil(this.destroy$)).subscribe({
    next: (page: PageResponse<UtilisateurDTO>) => {
      this.utilisateurs  = page.content;        
      this.totalElements = page.totalElements;
      this.totalPages    = page.totalPages;
      this.tableLoading  = false;
      this.loading       = false;
      this.cdr.markForCheck();
    },
    error: () => { this.tableLoading = false; this.loading = false; this.cdr.markForCheck(); }
  });
}

  onSearch(event: Event): void {
    this.search$.next((event.target as HTMLInputElement).value.trim());
  }

  onRoleFilter(role: string): void {
    this.roleFilter  = role;
    this.currentPage = 0;
    this.loadUtilisateurs();
  }

  sort(col: string): void {
    this.sortDir = this.sortBy === col ? (this.sortDir === 'asc' ? 'desc' : 'asc') : 'asc';
    this.sortBy  = col;
    this.loadUtilisateurs();
  }

  get pageEnd(): number { return Math.min((this.currentPage + 1) * this.pageSize, this.totalElements); }
  get pages(): number[] { return Array.from({ length: this.totalPages }, (_, i) => i); }

  goToPage(p: number): void {
    if (p < 0 || p >= this.totalPages) return;
    this.currentPage = p;
    this.loadUtilisateurs();
  }

  openCreate(): void {
    this.modalMode    = 'create';
    this.selectedUser = null;
    this.buildForm();
    this.userForm.get('password')?.setValidators([Validators.required, Validators.minLength(6)]);
    this.userForm.get('password')?.updateValueAndValidity();
  }

  openEdit(user: UtilisateurDTO): void {
    this.modalMode    = 'edit';
    this.selectedUser = user;
    this.buildForm(user);
    this.userForm.get('password')?.clearValidators();
    this.userForm.get('password')?.updateValueAndValidity();
  }

  closeModal(): void { this.modalMode = null; this.selectedUser = null; }

  submitForm(): void {
    if (this.userForm.invalid) { this.userForm.markAllAsTouched(); return; }

    this.modalLoading = true;
    const val = this.userForm.value;

    // Construction du payload aligné avec UtilisateurController.createUtilisateur()
    // qui attend : dto.getFournisseurId(), dto.getSiteId(), dto.getSiteIds()
    const dto: UtilisateurDTO = {
      nom:          val.nom,
      prenom:       val.prenom,
      email:        val.email,
      role:         val.role,
      statut:       val.statut,
      
  
      fournisseurId: this.isPrestataire ? val.fournisseurId : null,
      
      siteId: (this.isDemandeur || this.isCorrespondant || this.isAgentSecurite) ? val.siteId : null,
      // typeCorrespondant intentionnellement absent

      miniRole: this.isGestionnaire ? val.miniRole : 'Standard'
    };

    if (val.password) dto.password = val.password;

    const obs = this.modalMode === 'create'
      ? this.svc.createUtilisateur(dto)
      : this.svc.updateUtilisateur(this.selectedUser!.id!, dto);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.modalLoading = false;
        this.closeModal();
        this.loadStats();
        this.loadUtilisateurs();
        this.messageService.add({
          severity: 'success',
          summary: this.modalMode === 'create' ? 'Utilisateur créé' : 'Utilisateur mis à jour',
          detail: `${dto.prenom} ${dto.nom} a été ${this.modalMode === 'create' ? 'créé' : 'modifié'} avec succès.`,
          life: 4000
        });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.modalLoading = false;
        this.messageService.add({
          severity: 'error', summary: 'Erreur',
          detail: err.error ?? 'Une erreur est survenue.', life: 5000
        });
        this.cdr.markForCheck();
      }
    });
  }

  confirmDelete(user: UtilisateurDTO): void { this.deleteTarget = user; }
  cancelDelete(): void { this.deleteTarget = null; }

  executeDelete(): void {
    if (!this.deleteTarget?.id) return;
    this.deleteLoading = true;

    this.svc.deleteUtilisateur(this.deleteTarget.id).pipe(takeUntil(this.destroy$)).subscribe({
      next: () => {
        this.deleteLoading = false;
        const name = `${this.deleteTarget!.prenom} ${this.deleteTarget!.nom}`;
        this.deleteTarget  = null;
        this.loadStats();
        this.loadUtilisateurs();
        this.messageService.add({ severity: 'success', summary: 'Supprimé', detail: `${name} a été supprimé.`, life: 4000 });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.deleteLoading = false;
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err.error ?? 'Suppression impossible.', life: 5000 });
        this.cdr.markForCheck();
      }
    });
  }

  changerStatut(user: UtilisateurDTO, action: 'activer' | 'desactiver' | 'bloquer'): void {
    const obs = action === 'activer'    ? this.svc.activerCompte(user.id!)
              : action === 'desactiver' ? this.svc.desactiverCompte(user.id!)
              :                           this.svc.bloquerCompte(user.id!);

    obs.pipe(takeUntil(this.destroy$)).subscribe({
      next: (updated: UtilisateurDTO) => {
        const idx = this.utilisateurs.findIndex(u => u.id === updated.id);
        if (idx !== -1) this.utilisateurs[idx] = updated;
        this.loadStats();
        const labels: Record<string, string> = { activer: 'activé', desactiver: 'désactivé', bloquer: 'bloqué' };
        this.messageService.add({
          severity: action === 'bloquer' ? 'warn' : 'success',
          summary: 'Statut mis à jour',
          detail: `${updated.prenom} ${updated.nom} a été ${labels[action]}.`,
          life: 3500
        });
        this.cdr.markForCheck();
      },
      error: (err: any) => {
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err.error ?? 'Action impossible.', life: 5000 });
      }
    });
  }

  getInitials(u: UtilisateurDTO): string {
    return `${u.prenom?.charAt(0) ?? ''}${u.nom?.charAt(0) ?? ''}`.toUpperCase();
  }

  getRoleLabel(role: string): string {
    return this.roles.find(r => r.value === role)?.label ?? role;
  }



  get fieldError() {
    return (field: string) => {
      const c = this.userForm.get(field);
      if (!c?.errors || !c.touched) return '';
      if (c.errors['required'])  return 'Champ obligatoire';
      if (c.errors['email'])     return "Format d'email invalide";
      if (c.errors['minlength']) return `Minimum ${c.errors['minlength'].requiredLength} caractères`;
      if (c.errors['maxlength']) return `Maximum ${c.errors['maxlength'].requiredLength} caractères`;
      return '';
    };
  }

  trackById(_: number, u: UtilisateurDTO): number { return u.id!; }
}