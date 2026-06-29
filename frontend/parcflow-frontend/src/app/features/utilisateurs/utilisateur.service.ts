// src/app/features/utilisateurs/utilisateur.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface UtilisateurDTO {
  id?: number;
  nom: string;
  prenom: string;
  email: string;
  password?: string;
  role: 'Admin' | 'Admin_stock' | 'Gestionnaire_parc' | 'Correspondant_informatique' | 'Prestataire' | 'Agent_Securite' | 'Demandeur';
  statut?: 'ACTIF' | 'INACTIF' | 'BLOQUE';

  // Prestataire
  fournisseurId?: number | null;
  fournisseurNom?: string | null;

  // Demandeur — site unique
  siteId?: number | null;
  siteNom?: string | null;

  // Correspondant — sites multiples
  siteIds?: number[] | null;
  siteNoms?: string[] | null;

  miniRole?: 'Standard' | 'Approbateur_departement' | 'Approbateur_direction';

  dateCreation?: string;
  dateModification?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface StatsUtilisateurs {
  total: number;
  actifs: number;
  inactifs: number;
  bloques: number;
  parRole: { role: string; count: number }[];
  recentUsers: UtilisateurDTO[];
}

@Injectable({ providedIn: 'root' })
export class UtilisateurService {
  private readonly API = `${environment.apiUrl}/utilisateurs`;

  constructor(private http: HttpClient) {}

  // ── CRUD ──────────────────────────────────────────────────────

  getUtilisateurs(page = 0, size = 10, sortBy = 'id', direction = 'asc', search = '', role = ''): Observable<PageResponse<UtilisateurDTO>> {
  let params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('sortBy', sortBy)
    .set('direction', direction);
  if (search) params = params.set('search', search);
  if (role)   params = params.set('role', role);       
  return this.http.get<PageResponse<UtilisateurDTO>>(this.API, { params });
}

  getUtilisateurById(id: number): Observable<UtilisateurDTO> {
    return this.http.get<UtilisateurDTO>(`${this.API}/${id}`);
  }

  createUtilisateur(dto: UtilisateurDTO): Observable<UtilisateurDTO> {
    return this.http.post<UtilisateurDTO>(this.API, dto);
  }

  updateUtilisateur(id: number, dto: UtilisateurDTO): Observable<UtilisateurDTO> {
    return this.http.put<UtilisateurDTO>(`${this.API}/${id}`, dto);
  }

  deleteUtilisateur(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/${id}`);
  }

  // ── STATUTS ───────────────────────────────────────────────────

  activerCompte(id: number): Observable<UtilisateurDTO> {
    return this.http.patch<UtilisateurDTO>(`${this.API}/${id}/activer`, {});
  }

  desactiverCompte(id: number): Observable<UtilisateurDTO> {
    return this.http.patch<UtilisateurDTO>(`${this.API}/${id}/desactiver`, {});
  }

  bloquerCompte(id: number): Observable<UtilisateurDTO> {
    return this.http.patch<UtilisateurDTO>(`${this.API}/${id}/bloquer`, {});
  }

  // ── RECHERCHE ─────────────────────────────────────────────────

  rechercherParNom(nom: string): Observable<UtilisateurDTO[]> {
    return this.http.get<UtilisateurDTO[]>(`${this.API}/recherche/nom`, { params: { nom } });
  }

  getParRole(role: string, page = 0, size = 10): Observable<PageResponse<UtilisateurDTO>> {
    return this.http.get<PageResponse<UtilisateurDTO>>(`${this.API}/recherche/role`, {
      params: { role, page, size }
    });
  }

  getAgentsSecuriteBySite(siteId: number): Observable<UtilisateurDTO[]> {
    return this.http.get<UtilisateurDTO[]>(`${this.API}/site/${siteId}/agents-securite`);
  }

  checkEmailExists(email: string): Observable<boolean> {
    return this.http.get<boolean>(`${this.API}/email-exists`, { params: { email } });
  }

  // ── STATS ─────────────────────────────────────────────────────

  getStatsUtilisateurs(): Observable<StatsUtilisateurs> {
    return this.http.get<StatsUtilisateurs>(`${this.API}/stats`);
  }
}