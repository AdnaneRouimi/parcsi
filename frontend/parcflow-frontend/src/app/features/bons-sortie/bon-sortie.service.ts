// src/app/features/bons-sortie/bon-sortie.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

// ── DTO côté Angular (miroir de BonSortieDTO.java) ───────────────
export interface BonSortieDTO {
  id?:                     number;
  numeroBon?:              string;
  statut?:                 StatutBonSortie;
  dateGeneration?:         string;
  dateValidationNiv1?:     string;
  dateValidationNiv2?:     string;
  dateValidationAgent?:    string;

  // Commande
  commandeId?:             number;
  numeroCommande?:         string;
  siteDestinationNom?:     string;

  // Récupération  ← à ajouter
  recuperationId?:         number;
  numeroRecuperation?:     string;
  siteSourceNom?:          string;
  type?:                   'COMMANDE' | 'RECUPERATION';

  // Approbateurs
  approbateursNiv1Noms?:   string[];
  approbateursNiv2Noms?:   string[];
}

export type StatutBonSortie =
  | 'En_attente'
  | 'Valide_niv1'
  | 'Valide_niv2'
  | 'Valide_agent'
  | 'Annule';

@Injectable({ providedIn: 'root' })
export class BonSortieService {

  private readonly API = `${environment.apiUrl}/bons-sortie`;

  constructor(private http: HttpClient) {}

  // ── Lecture ───────────────────────────────────────────────────

  // ── Lecture ───────────────────────────────────────────────────

getBonsEnAttenteNiv1(): Observable<BonSortieDTO[]> {
  return this.http.get<BonSortieDTO[]>(`${this.API}/en-attente-niv1`);
}

getBonsVisiblesNiv2(): Observable<BonSortieDTO[]> {
  return this.http.get<BonSortieDTO[]>(`${this.API}/visibles-niv2`);
}

getBonsAgentSecurite(siteId: number): Observable<BonSortieDTO[]> {
  // Controller : @GetMapping("/agent-securite/{siteId}") → path variable
  return this.http.get<BonSortieDTO[]>(`${this.API}/agent-securite/${siteId}`);
}

getBonsAgentDestination(siteId: number): Observable<BonSortieDTO[]> {
  // Controller : @GetMapping("/agent-destination/{siteId}") → path variable
  return this.http.get<BonSortieDTO[]>(`${this.API}/agent-destination/${siteId}`);
}



    // ── PDF ───────────────────────────────────────────────────────
 
  /**
   * Récupère le PDF en blob pour l'afficher dans un viewer inline.
   * Retourne une URL objet (blob:) à utiliser dans un <iframe> ou <embed>.
   */
  getPdfBlobUrl(bonId: number): Observable<Blob> {
    return this.http.get(`${this.API}/${bonId}/pdf/view`, {
      responseType: 'blob'
    });
  }
 
  /**
   * Télécharge le PDF directement (déclenche le téléchargement navigateur).
   */
  downloadPdf(bonId: number, numeroBon: string): void {
    this.http.get(`${this.API}/${bonId}/pdf`, { responseType: 'blob' })
      .subscribe(blob => {
        const url = URL.createObjectURL(blob);
        const a   = document.createElement('a');
        a.href     = url;
        a.download = `${numeroBon}.pdf`;
        a.click();
        URL.revokeObjectURL(url);
      });
  }

  // ── Validation ────────────────────────────────────────────────

  validerNiv1(bonId: number, utilisateurId: number): Observable<BonSortieDTO> {
    return this.http.post<BonSortieDTO>(
      `${this.API}/${bonId}/valider-niv1`,
      null,
      { params: new HttpParams().set('utilisateurId', utilisateurId) }
    );
  }

  validerNiv2(bonId: number, utilisateurId: number): Observable<BonSortieDTO> {
    return this.http.post<BonSortieDTO>(
      `${this.API}/${bonId}/valider-niv2`,
      null,
      { params: new HttpParams().set('utilisateurId', utilisateurId) }
    );
  }

  validerAgentSecurite(bonId: number, utilisateurId: number): Observable<BonSortieDTO> {
    return this.http.post<BonSortieDTO>(
      `${this.API}/${bonId}/valider-agent`,
      null,
      { params: new HttpParams().set('utilisateurId', utilisateurId) }
    );
  }
}