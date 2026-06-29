// src/app/features/fournisseurs/fournisseur.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface FournisseurDTO {
  id: number;
  nom: string;
  dateCreation?: string;
  dateModification?: string;
}

interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

@Injectable({ providedIn: 'root' })
export class FournisseurService {

  private readonly url = `${environment.apiUrl}/fournisseurs`;

  constructor(private http: HttpClient) {}

  // Retourne tous les fournisseurs (sans pagination) — utilisé pour les listes déroulantes
  getAll(): Observable<FournisseurDTO[]> {
    const params = new HttpParams()
      .set('page', '0')
      .set('size', '1000')
      .set('sortBy', 'nom')
      .set('direction', 'asc');

    return this.http.get<PageResponse<FournisseurDTO>>(this.url, { params }).pipe(
      map(page => page.content)
    );
  }

  // Retourne une page de fournisseurs — utilisé pour la liste paginée
  getFournisseurs(page = 0, size = 10, sortBy = 'id', direction = 'asc', search = ''): Observable<PageResponse<FournisseurDTO>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sortBy', sortBy)
      .set('direction', direction);

      if (search) params = params.set('search', search);

    return this.http.get<PageResponse<FournisseurDTO>>(this.url, { params });
  }

  getFournisseurById(id: number): Observable<FournisseurDTO> {
    return this.http.get<FournisseurDTO>(`${this.url}/${id}`);
  }

  createFournisseur(dto: Partial<FournisseurDTO>): Observable<FournisseurDTO> {
    return this.http.post<FournisseurDTO>(this.url, dto);
  }

  updateFournisseur(id: number, dto: Partial<FournisseurDTO>): Observable<FournisseurDTO> {
    return this.http.put<FournisseurDTO>(`${this.url}/${id}`, dto);
  }

  deleteFournisseur(id: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${this.url}/${id}`);
  }

  rechercherParNom(nom: string): Observable<FournisseurDTO[]> {
    const params = new HttpParams().set('nom', nom);
    return this.http.get<FournisseurDTO[]>(`${this.url}/recherche`, { params });
  }

  countPrestataires(id: number): Observable<{ count: number; message: string }> {
    return this.http.get<{ count: number; message: string }>(
      `${this.url}/${id}/prestataires-count`
    );
  }

  getFournisseursDispo(modeleId: number, qte: number): Observable<FournisseurDTO[]> {
  const params = new HttpParams().set('modeleId', modeleId).set('qte', qte);
  return this.http.get<FournisseurDTO[]>(`${environment.apiUrl}/stocks/fournisseurs-disponibles`, { params });
  }


}