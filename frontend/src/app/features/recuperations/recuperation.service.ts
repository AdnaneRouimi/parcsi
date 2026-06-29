// src/app/features/recuperations/recuperation.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

// ── Enums ────────────────────────────────────────────────────────────────────

export type TypeRecuperation = 'DEPLACEMENT' | 'RETOUR_STOCK';

export type StatutRecuperation =
  | 'Initiee'
  | 'En_cours'
  | 'A_expedier'
  | 'Expedier'
  | 'Receptionnee'
  | 'Annulee';

// ── DTOs ─────────────────────────────────────────────────────────────────────

export interface LigneRecuperationDTO {
  id?: number;

  /**
   * Seul champ obligatoire à la création.
   * Toutes les autres infos sont déduites du matériel trouvé via ce serielId.
   */
  serielId: string;

  // Enrichis automatiquement par le backend (lecture seule)
  materielId?: number;

  modeleId?: number;
  modeleNom?: string;
  typeNom?: string;

  /** Site source déduit de materiel.getSite() — non stocké en base. */
  siteSourceId?: number;
  siteSourceNom?: string;

  /** Propriétaire actuel du matériel (utilisateur affecté). */
  proprietaireId?: number;
  proprietaireNom?: string;
  proprietairePrenom?: string;
}

export interface RecuperationDTO {
  id?: number;
  numeroRecuperation?: string;

  typeRecuperation?: TypeRecuperation;

  // Ticket source
  ticketSm?: number;
  ticketNumero?: string;
  ticketTitre?: string;
  numeroTicketExterne?: string;
  modeSmax?: boolean;

  // Gestionnaire
  gestionnaireId: number;
  gestionnaireNom?: string;
  gestionnairePrenom?: string;

  // Correspondant réception
  correspondantReceptionId?: number;
  correspondantReceptionNom?: string;
  correspondantReceptionPrenom?: string;

  /**
   * Obligatoire uniquement pour DEPLACEMENT.
   * Pour RETOUR_STOCK, la destination est calculée automatiquement
   * depuis le stock d'origine de chaque matériel — ce champ reste null.
   */
  siteDestinationId?: number;
  siteDestinationNom?: string;

  statut?: StatutRecuperation;
  dateRecuperation?: string;
  dateReception?: string;

  lignes: LigneRecuperationDTO[];
}

export interface MaterielInstanceDTO {
  id: number;
  serielId?: string;
  statut: string;
  modeleNom?: string;
  siteNom?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface RecuperationStats {
  total:         number;
  initiee:       number;
  enCours:       number;
  aExpedie:      number;
  expedier:      number;
  receptionnee:  number;
  annulee:       number;
}

// ── Service ──────────────────────────────────────────────────────────────────

@Injectable({ providedIn: 'root' })
export class RecuperationService {

  private readonly API = `${environment.apiUrl}/recuperations`;

  constructor(private http: HttpClient) {}

  // ── LECTURE ───────────────────────────────────────────────────────────────

  getRecuperations(
    page      = 0,
    size      = 10,
    sortBy    = 'dateRecuperation',
    direction = 'desc',
    search    = '',
    statut    = ''
  ): Observable<PageResponse<RecuperationDTO>> {
    const params = new HttpParams()
      .set('page',      page)
      .set('size',      size)
      .set('sortBy',    sortBy)
      .set('direction', direction)
      .set('search',    search)
      .set('statut',    statut);
    return this.http.get<PageResponse<RecuperationDTO>>(this.API, { params });
  }

  getRecuperationById(id: number): Observable<RecuperationDTO> {
    return this.http.get<RecuperationDTO>(`${this.API}/${id}`);
  }

  getRecuperationsByGestionnaire(
    gestionnaireId: number,
    page   = 0,
    size   = 10,
    search = '',
    statut = ''
  ): Observable<PageResponse<RecuperationDTO>> {
    const params = new HttpParams()
      .set('page',   page)
      .set('size',   size)
      .set('search', search)
      .set('statut', statut);
    return this.http.get<PageResponse<RecuperationDTO>>(
      `${this.API}/gestionnaire/${gestionnaireId}`, { params }
    );
  }

  /**
   * Récupérations dont au moins un matériel provient du site (vue correspondant source).
   */
  getRecuperationsPourSite(
    siteId: number,
    page   = 0,
    size   = 10,
    search = '',
    statut = ''
  ): Observable<PageResponse<RecuperationDTO>> {
    const params = new HttpParams()
      .set('page',   page)
      .set('size',   size)
      .set('search', search)
      .set('statut', statut);
    return this.http.get<PageResponse<RecuperationDTO>>(
      `${this.API}/site/${siteId}`, { params }
    );
  }

  /**
   * Récupérations à destination d'un site (DEPLACEMENT uniquement — vue correspondant destination).
   */
  getRecuperationsPourSiteDestination(
    siteId: number,
    page   = 0,
    size   = 10,
    statut = ''
  ): Observable<PageResponse<RecuperationDTO>> {
    const params = new HttpParams()
      .set('page',   page)
      .set('size',   size)
      .set('statut', statut);
    return this.http.get<PageResponse<RecuperationDTO>>(
      `${this.API}/site-destination/${siteId}`,  
      { params }
    );
  }

  getRecuperationsPourFournisseur(
    fournisseurId: number, page: number, size: number, statut: string
  ): Observable<PageResponse<RecuperationDTO>> {
    let params = new HttpParams()
      .set('page', page).set('size', size).set('statut', statut ?? '');
    return this.http.get<PageResponse<RecuperationDTO>>(
      `${this.API}/fournisseur/${fournisseurId}`, { params }
    );
  }

  getRecuperationsByTicket(ticketId: number): Observable<RecuperationDTO[]> {
    return this.http.get<RecuperationDTO[]>(`${this.API}/ticket/${ticketId}`);
  }

  // ── INSTANCES DISPONIBLES ────────────────────────────────────────────────

  /**
   * Matériels FONCTIONNEL d'un site pour un modèle donné,
   * non encore engagés dans une récupération active.
   */
  getInstancesDisponibles(
    modeleId: number,
    siteId:   number
  ): Observable<MaterielInstanceDTO[]> {
    const params = new HttpParams()
      .set('modeleId', modeleId)
      .set('siteId',   siteId);
    return this.http.get<MaterielInstanceDTO[]>(
      `${this.API}/instances-disponibles`, { params }
    );
  }

  // ── CRUD ─────────────────────────────────────────────────────────────────

  creerRecuperation(dto: RecuperationDTO): Observable<RecuperationDTO> {
    return this.http.post<RecuperationDTO>(this.API, dto);
  }

  supprimerRecuperation(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/${id}`);
  }

  // ── ACTIONS MÉTIER ────────────────────────────────────────────────────────

  /**
   * Passer la récupération en cours.
   * siteId : site du correspondant qui déclenche l'action (filtre les lignes qui lui appartiennent).
   */
  passerEnCours(recuperationId: number, siteId: number): Observable<RecuperationDTO> {
    const params = new HttpParams().set('siteId', siteId);
    return this.http.put<RecuperationDTO>(          // ← post → put
      `${this.API}/${recuperationId}/en-cours`, null, { params }
    );
  }

  /**
   * Confirmer la réception des matériels.
   * utilisateurId : correspondant informatique qui valide la réception.
   * serielIdsSupplementaires : numéros de série additionnels saisis à la réception (optionnel).
   */
  confirmerReception(
    recuperationId: number,
    utilisateurId: number,
    serielIdsSupplementaires?: string[]
  ): Observable<RecuperationDTO> {
    const params = new HttpParams().set('utilisateurId', utilisateurId);
    return this.http.put<RecuperationDTO>(          // ← post → put
      `${this.API}/${recuperationId}/reception`,    // ← receptionner → reception
      serielIdsSupplementaires ?? null,
      { params }
    );
  }

  /**
   * Annuler une récupération.
   * Réservé aux gestionnaires de parc.
   */
  annulerRecuperation(
    recuperationId: number,
    gestionnaireId: number,
    motif          = 'Annulation manuelle'
    ): Observable<RecuperationDTO> {
    const params = new HttpParams()
        .set('gestionnaireId', gestionnaireId)
        .set('motif',          motif);
    return this.http.put<RecuperationDTO>(          // ← POST → PUT
        `${this.API}/${recuperationId}/annuler`, null, { params }
    );
    }

  // ── STATISTIQUES ──────────────────────────────────────────────────────────

  getStats(): Observable<RecuperationStats> {
    return this.http.get<RecuperationStats>(`${this.API}/stats`);
  }
}