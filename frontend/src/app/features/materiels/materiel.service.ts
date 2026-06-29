// materiel.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';



export interface MaterielDTO {
  id: number;
  serielId?: string;
  modeleId?: number;
  modeleNom?: string;
  typeNom?: string;
  statut: string;
  stockId?: number;
  siteId?: number;
  siteNom?: string;
  utilisateurId?: number;
  utilisateurNom?: string;
  utilisateurPrenom?: string;
  ligneCommandeId?: number;
  dateCreation?: string;
  dateMiseEnService?: string;
  dateReforme?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}


@Injectable({ providedIn: 'root' })
export class MaterielService {
  private base = `${environment.apiUrl}/materiels`;

  constructor(private http: HttpClient) {}

  // ── Vue gestionnaire (filtrage EN_STOCK + EN_RESERVE fait en base) ──

  /** Tous les matériels actifs : FONCTIONNEL + EN_MAINTENANCE + REFORME */
  getAllGestionnaire(page = 0, size = 10, search = ''): Observable<PageResponse<MaterielDTO>> {
  const params = new HttpParams()
    .set('page', page).set('size', size).set('search', search);
  return this.http.get<PageResponse<MaterielDTO>>(`${this.base}/gestionnaire`, { params });
}
/**
 * Matériels EN_STOCK + EN_RESERVE d'un stock — vue admin drawer.
 * Filtrage effectué en base (WHERE statut IN ('EN_STOCK','EN_RESERVE')).
 */
  getByStockAdminView(stockId: number, page = 0, size = 10): Observable<any> {
  return this.http.get(`${this.base}/stock/${stockId}/stock-view`, {
    params: new HttpParams()
      .set('page', page)
      .set('size', size)
  });
}

  /** Matériels actifs filtrés par statut (FONCTIONNEL | EN_MAINTENANCE | REFORME) */
  getByStatutGestionnaire(statut: string, page = 0, size = 10, search = ''): Observable<PageResponse<MaterielDTO>> {
  const params = new HttpParams()
    .set('page', page).set('size', size).set('search', search);
  return this.http.get<PageResponse<MaterielDTO>>(`${this.base}/gestionnaire/statut/${statut}`, { params });
}

  getBySite(siteId: number, page = 0, size = 12, statut?: string, search = ''): Observable<PageResponse<MaterielDTO>> {
  let params = new HttpParams()
    .set('page', page).set('size', size).set('search', search);
  if (statut) params = params.set('statut', statut);
  return this.http.get<PageResponse<MaterielDTO>>(`${this.base}/site/${siteId}`, { params });
}

  // ── Autres vues (stock, commandes, admin) ──

  getByStock(stockId: number, page = 0, size = 10): Observable<any> {
    return this.http.get(`${this.base}/stock/${stockId}`, {
      params: new HttpParams()
        .set('page', page)
        .set('size', size)
    });
  }

  getEnStockByStock(stockId: number, page = 0, size = 10): Observable<any> {
    return this.http.get(`${this.base}/stock/${stockId}/en-stock`, {
      params: new HttpParams()
        .set('page', page)
        .set('size', size)
    });
  }

  saisirSerielId(id: number, serielId: string): Observable<any> {
    return this.http.patch(`${this.base}/${id}/seriel-id`, null, {
      params: new HttpParams().set('serielId', serielId)
    });
  }

  verifierSerielId(serielId: string): Observable<any> {
    return this.http.get(`${this.base}/recherche`, {
      params: new HttpParams().set('serielId', serielId)
    });
  }

  affecterUtilisateur(id: number, utilisateurId: number): Observable<any> {
    return this.http.patch(`${this.base}/${id}/utilisateur`, null, {
      params: new HttpParams().set('utilisateurId', utilisateurId)
    });
  }

  changerStatut(id: number, statut: string): Observable<any> {
    return this.http.patch(`${this.base}/${id}/statut`, null, {
      params: { statut }
    });
  }

  supprimerMateriel(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}