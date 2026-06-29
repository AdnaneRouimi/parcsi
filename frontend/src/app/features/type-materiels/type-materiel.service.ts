// src/app/admin/features/referentiels/type-materiel.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface TypeMaterielDTO {
  id?: number;
  nom: string;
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
export class TypeMaterielService {

  private readonly TYPES_URL = `${environment.apiUrl}/types-materiel`;

  constructor(private http: HttpClient) {}

  getTypes(page = 0, size = 10, search = '', sortBy = 'nom', direction = 'asc'): Observable<PageResponse<TypeMaterielDTO>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('sortBy', sortBy)
      .set('direction', direction);

    if (search.trim()) params = params.set('search', search.trim());

    return this.http.get<PageResponse<TypeMaterielDTO>>(this.TYPES_URL, { params });
  }

  createType(dto: Partial<TypeMaterielDTO>): Observable<TypeMaterielDTO> {
    return this.http.post<TypeMaterielDTO>(this.TYPES_URL, dto);
  }

  updateType(id: number, dto: Partial<TypeMaterielDTO>): Observable<TypeMaterielDTO> {
    return this.http.put<TypeMaterielDTO>(`${this.TYPES_URL}/${id}`, dto);
  }

  deleteType(id: number): Observable<void> {
    return this.http.delete<void>(`${this.TYPES_URL}/${id}`);
  }

  getTypeModelesCount(id: number): Observable<{ count: number; peutSupprimer: boolean; message: string }> {
    return this.http.get<any>(`${this.TYPES_URL}/${id}/modeles-count`);
  }
}