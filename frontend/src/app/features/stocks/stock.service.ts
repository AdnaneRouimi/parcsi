// src/app/features/stocks/stock.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface StockDTO {
  id?: number;
  modeleId: number;
  modeleNom?: string;
  typeNom?: string;
  serielIds?: string[];
  qte: number;
  /** Quantité réservée par des commandes en cours — champ persisté en base */
  qteReservee?: number;
  /** Quantité disponible = qte - qteReservee — champ persisté en base */
  qteDisponible?: number;
  sourceId?: number;
  sourceNom?: string;
  fournisseurId?: number;
  fournisseurNom?: string;
  dateCreation?: string;
  dateModification?: string;
}

export interface StockStatsDTO {
  totalStocks: number;
  totalQuantite: number;
  totalReservee: number;
  totalDisponible: number;
  stocksParSite: number;
  stocksParFournisseur: number;
  stocksCritiques: number;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface ResetAllResponse {
  message: string;
  stocksReinitialisés: number;
}

@Injectable({ providedIn: 'root' })
export class StockService {
  private readonly API = `${environment.apiUrl}/stocks`;

  constructor(private http: HttpClient) {}

  // ── CRUD ──────────────────────────────────────────────────────

  getStocks(page = 0, size = 10, sortBy = 'id', direction = 'asc'): Observable<PageResponse<StockDTO>> {
    const params = new HttpParams()
      .set('page', page).set('size', size)
      .set('sortBy', sortBy).set('direction', direction);
    return this.http.get<PageResponse<StockDTO>>(this.API, { params });
  }

  getAllSiteStocks(page = 0, size = 10, siteId?: number, search = ''): Observable<PageResponse<StockDTO>> {
  let params = new HttpParams().set('page', page).set('size', size);
  if (siteId != null) params = params.set('siteId', siteId);
  if (search.trim()) params = params.set('search', search.trim());
  return this.http.get<PageResponse<StockDTO>>(`${this.API}/par-site`, { params });
}

  // Tous les stocks de fournisseurs (sans filtre) OU filtrés par fournisseurId
  getAllFournisseurStocks(page = 0, size = 10, fournisseurId?: number, search = ''): Observable<PageResponse<StockDTO>> {
  let params = new HttpParams().set('page', page).set('size', size);
  if (fournisseurId != null) params = params.set('fournisseurId', fournisseurId);
  if (search.trim()) params = params.set('search', search.trim());
  return this.http.get<PageResponse<StockDTO>>(`${this.API}/par-fournisseur`, { params });
}

  getStockById(id: number): Observable<StockDTO> {
    return this.http.get<StockDTO>(`${this.API}/${id}`);
  }

  getStocksByModele(modeleId: number, page = 0, size = 10): Observable<PageResponse<StockDTO>> {
    return this.http.get<PageResponse<StockDTO>>(`${this.API}/par-modele/${modeleId}`, {
      params: new HttpParams().set('page', page).set('size', size)
    });
  }

  getStocksBySite(siteId: number, page = 0, size = 10): Observable<PageResponse<StockDTO>> {
  const params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('siteId', siteId);
  return this.http.get<PageResponse<StockDTO>>(`${this.API}/par-site`, { params });
}

getStocksByFournisseur(fournisseurId: number, page = 0, size = 10): Observable<PageResponse<StockDTO>> {
  const params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('fournisseurId', fournisseurId);
  return this.http.get<PageResponse<StockDTO>>(`${this.API}/par-fournisseur`, { params });
}


  createStock(dto: StockDTO): Observable<StockDTO> {
    return this.http.post<StockDTO>(this.API, dto);
  }

  updateStock(id: number, dto: StockDTO): Observable<StockDTO> {
    return this.http.put<StockDTO>(`${this.API}/${id}`, dto);
  }

  deleteStock(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/${id}`);
  }

  // ── QUANTITÉ ──────────────────────────────────────────────────

  ajouterQuantite(id: number, delta: number): Observable<StockDTO> {
    return this.http.patch<StockDTO>(`${this.API}/${id}/ajouter`, null, {
      params: new HttpParams().set('delta', delta)
    });
  }

  retirerQuantite(id: number, delta: number, materielIds: number[]): Observable<StockDTO> {
    return this.http.patch<StockDTO>(
        `${this.API}/${id}/retirer`,
        materielIds,
        { params: new HttpParams().set('delta', delta) }
    );
  }

  // ── RÉINITIALISATION ──────────────────────────────────────────

  /**
   * Remet qteReservee = 0 et qteDisponible = qte pour UN stock.
   * À utiliser si le stock affiche encore une réservation alors que
   * les commandes associées ont été supprimées manuellement en base.
   * POST /api/stocks/{id}/reset
   */
  resetStock(id: number): Observable<StockDTO> {
    return this.http.post<StockDTO>(`${this.API}/${id}/reset`, null);
  }

  /**
   * Remet qteReservee = 0 et qteDisponible = qte pour TOUS les stocks.
   * ⚠️ Opération admin — à utiliser uniquement en cas d'incohérence globale.
   * POST /api/stocks/reset-all
   */
  resetTousLesStocks(): Observable<ResetAllResponse> {
    return this.http.post<ResetAllResponse>(`${this.API}/reset-all`, null);
  }


  getTopModeles(limit = 5): Observable<{ nom: string; total: number; disponible: number }[]> {
  return this.http.get<{ nom: string; total: number; disponible: number }[]>(
    `${this.API}/stats/top-modeles`,
    { params: new HttpParams().set('limit', limit) }
  );
}


  getStats(): Observable<StockStatsDTO> {
  return this.http.get<StockStatsDTO>(`${this.API}/stats`);
}
}