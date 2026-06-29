// src/app/features/sites/site.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface SiteDTO {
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
export class SiteService {

  private readonly url = `${environment.apiUrl}/sites`;

  constructor(private http: HttpClient) {}

  // Retourne tous les sites (sans pagination) — utilisé pour les listes déroulantes
  getAll(): Observable<SiteDTO[]> {
    const params = new HttpParams()
      .set('page', '0')
      .set('size', '1000')
      .set('sortBy', 'nom')
      .set('direction', 'asc');

    return this.http.get<PageResponse<SiteDTO>>(this.url, { params }).pipe(
      map(page => page.content)
    );
  }

  // Retourne une page de sites — utilisé pour la liste paginée
  getSites(page = 0, size = 10, sortBy = 'id', direction = 'asc', search = ''): Observable<PageResponse<SiteDTO>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sortBy', sortBy)
      .set('direction', direction);

      if (search) params = params.set('search', search);

    return this.http.get<PageResponse<SiteDTO>>(this.url, { params });
  }

  getSiteById(id: number): Observable<SiteDTO> {
    return this.http.get<SiteDTO>(`${this.url}/${id}`);
  }

  createSite(dto: Partial<SiteDTO>): Observable<SiteDTO> {
    return this.http.post<SiteDTO>(this.url, dto);
  }

  updateSite(id: number, dto: Partial<SiteDTO>): Observable<SiteDTO> {
    return this.http.put<SiteDTO>(`${this.url}/${id}`, dto);
  }

  deleteSite(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  rechercherParNom(nom: string): Observable<SiteDTO[]> {
    const params = new HttpParams().set('nom', nom);
    return this.http.get<SiteDTO[]>(`${this.url}/recherche`, { params });
  }

  countCorrespondants(id: number): Observable<{ count: number; peutSupprimer: boolean; message: string }> {
    return this.http.get<{ count: number; peutSupprimer: boolean; message: string }>(
      `${this.url}/${id}/correspondants-count`
    );
  }


  getSitesDispo(modeleId: number, qte: number): Observable<SiteDTO[]> {
  const params = new HttpParams().set('modeleId', modeleId).set('qte', qte);
  return this.http.get<SiteDTO[]>(`${environment.apiUrl}/stocks/sites-disponibles`, { params });
  }

  

}
