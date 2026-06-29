// src/app/admin/features/referentiels/modele.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface ModeleDTO {
  id?: number;
  nom: string;
  typeId: number;
  typeNom?: string;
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

@Injectable({ providedIn: 'root' })
export class ModeleService {

  private readonly MODELES_URL = `${environment.apiUrl}/modeles`;

  constructor(private http: HttpClient) {}

  getModeles(page = 0, size = 10, search = '', typeId?: number, sortBy = 'nom', direction = 'asc'): Observable<PageResponse<ModeleDTO>> {
  let params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('sortBy', sortBy)
    .set('direction', direction);

  if (search.trim()) params = params.set('search', search.trim());
  if (typeId)        params = params.set('typeId', typeId);

  return this.http.get<PageResponse<ModeleDTO>>(this.MODELES_URL, { params });
}

  createModele(dto: Partial<ModeleDTO>): Observable<ModeleDTO> {
    return this.http.post<ModeleDTO>(this.MODELES_URL, dto);
  }

  updateModele(id: number, dto: Partial<ModeleDTO>): Observable<ModeleDTO> {
    return this.http.put<ModeleDTO>(`${this.MODELES_URL}/${id}`, dto);
  }

  deleteModele(id: number): Observable<void> {
    return this.http.delete<void>(`${this.MODELES_URL}/${id}`);
  }

  getModeleStocksCount(id: number): Observable<{ count: number; peutSupprimer: boolean; message: string }> {
    return this.http.get<any>(`${this.MODELES_URL}/${id}/stocks-count`);
  }
}