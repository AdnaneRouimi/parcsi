// src/app/features/tickets/ticket.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface TicketDTO {
  id?: number;
  numeroTicket?: string;
  demandeurId: number;
  demandeurNom?: string;
  demandeurPrenom?: string;
  type: 'commande' | 'incident' | 'recuperation';
  titre: string;
  description: string;
  priorite: 'basse' | 'moyenne' | 'haute' | 'critique';
  statut?: 'ouvert' | 'accepte' | 'refuse' | 'en_cours' | 'traite';
  correspondantId?: number;
  correspondantNom?: string;
  correspondantPrenom?: string;
  gestionnaireId?: number;
  gestionnaireNom?: string;
  gestionnairePrenom?: string;
  commentaireCorrespondant?: string;
  /** Uniquement pour type === 'recuperation' */
  typeRecuperation?: 'DEPLACEMENT' | 'RETOUR_STOCK' | null;
  /** Requis pour commande, incident, et recuperation DEPLACEMENT. Null pour RETOUR_STOCK. */
  siteDestination?: string | null;
  dateCreation?: string;
  dateTraitement?: string;
  dateCloture?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface TicketStats {
  total: number;
  ouverts: number;
  acceptes: number;
  enCours: number;
  traites: number;
  refuses: number;
  commandes: number;
  incidents: number;
  recuperations: number;
}

@Injectable({ providedIn: 'root' })
export class TicketService {

  private readonly API = `${environment.apiUrl}/tickets`;

  constructor(private http: HttpClient) {}

  // ── CRUD ──────────────────────────────────────────────────────

  getTickets(
    page      = 0,
    size      = 10,
    sortBy    = 'dateCreation',
    direction = 'desc',
    search    = '',
    type      = '',
    statut    = ''
  ): Observable<PageResponse<TicketDTO>> {
    let params = new HttpParams()
      .set('page',      page)
      .set('size',      size)
      .set('sortBy',    sortBy)
      .set('direction', direction);
    if (search) params = params.set('search', search);
    if (type)   params = params.set('type',   type);
    if (statut) params = params.set('statut', statut);
    return this.http.get<PageResponse<TicketDTO>>(this.API, { params });
  }

  getTicketById(id: number): Observable<TicketDTO> {
    return this.http.get<TicketDTO>(`${this.API}/${id}`);
  }

  creerTicket(dto: TicketDTO): Observable<TicketDTO> {
    return this.http.post<TicketDTO>(this.API, dto);
  }

  modifierTicket(id: number, dto: Partial<TicketDTO>): Observable<TicketDTO> {
    return this.http.put<TicketDTO>(`${this.API}/${id}`, dto);
  }

  deleteTicket(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/${id}`);
  }

  // ── VUES PAR ACTEUR ───────────────────────────────────────────

  getTicketsByDemandeur(
    demandeurId: number,
    page   = 0,
    size   = 10,
    search = '',
    type   = '',
    statut = ''
  ): Observable<PageResponse<TicketDTO>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) params = params.set('search', search);
    if (type)   params = params.set('type',   type);
    if (statut) params = params.set('statut', statut);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/demandeur/${demandeurId}`, { params });
  }

  getTicketsIncidentOuverts(page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/incidents-ouverts`, { params });
  }

  getTicketsCommandeOuverts(page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/commandes-ouvertes`, { params });
  }

  getTicketsCommandeOuvertsList(): Observable<TicketDTO[]> {
    return this.http.get<TicketDTO[]>(`${this.API}/commandes-ouvertes/liste`);
  }

  getTicketsRecuperationOuverts(page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/recuperations-ouvertes`, { params });
  }

  getTicketsRecuperationOuvertsList(): Observable<TicketDTO[]> {
    return this.http.get<TicketDTO[]>(`${this.API}/recuperations-ouvertes/liste`);
  }

  getTicketsAcceptesParGestionnaire(gestionnaireId: number): Observable<TicketDTO[]> {
    return this.http.get<TicketDTO[]>(`${this.API}/acceptes-gestionnaire/${gestionnaireId}`);
  }

  getTicketsByCorrespondant(correspondantId: number, page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/correspondant/${correspondantId}`, { params });
  }

  getTicketsByGestionnaire(gestionnaireId: number, page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/gestionnaire/${gestionnaireId}`, { params });
  }

  getTicketsByStatut(statut: string, page = 0, size = 10): Observable<PageResponse<TicketDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<TicketDTO>>(`${this.API}/statut/${statut}`, { params });
  }

  // ── ACTIONS MÉTIER ────────────────────────────────────────────

  accepterParCorrespondant(ticketId: number, correspondantId: number, commentaire?: string): Observable<TicketDTO> {
    let params = new HttpParams().set('correspondantId', correspondantId);
    if (commentaire) params = params.set('commentaire', commentaire);
    return this.http.post<TicketDTO>(`${this.API}/${ticketId}/accepter-correspondant`, null, { params });
  }

  accepterParGestionnaire(ticketId: number, gestionnaireId: number): Observable<TicketDTO> {
    const params = new HttpParams().set('gestionnaireId', gestionnaireId);
    return this.http.post<TicketDTO>(`${this.API}/${ticketId}/accepter-gestionnaire`, null, { params });
  }

  assignerGestionnaireIncident(ticketId: number, gestionnaireId: number): Observable<TicketDTO> {
    const params = new HttpParams().set('gestionnaireId', gestionnaireId);
    return this.http.post<TicketDTO>(`${this.API}/${ticketId}/assigner-gestionnaire`, null, { params });
  }

  refuser(ticketId: number, acteurId: number, commentaire: string): Observable<TicketDTO> {
    const params = new HttpParams()
      .set('acteurId',    acteurId)
      .set('commentaire', commentaire);
    return this.http.post<TicketDTO>(`${this.API}/${ticketId}/refuser`, null, { params });
  }

  passerEnCours(id: number): Observable<TicketDTO> {
    return this.http.post<TicketDTO>(`${this.API}/${id}/en-cours`, null);
  }

  marquerTraite(id: number): Observable<TicketDTO> {
    return this.http.post<TicketDTO>(`${this.API}/${id}/traiter`, null);
  }

  // ── STATISTIQUES ──────────────────────────────────────────────

  getStats(): Observable<TicketStats> {
    return this.http.get<TicketStats>(`${this.API}/stats`);
  }
}