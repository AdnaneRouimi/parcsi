// src/app/features/commandes/commande.service.ts
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export interface MaterielInstanceDTO {
  id: number;
  serielId?: string;
  statut: string;
  modeleNom?: string;
  siteNom?: string;
  stockId?: number;
}

export interface LigneCommandeDTO {
  id?: number;
  modeleId: number;
  modeleNom?: string;
  typeNom?: string;
  qte: number;
  sourceType: 'site' | 'fournisseur';
  siteId?: number;
  siteNom?: string;
  fournisseurId?: number;
  fournisseurNom?: string;
  serielIds?: string[];
  materielIds?: number[];
}

export interface CommandeDTO {
  id?: number;
  numeroCommande?: string;

  ticketSm?: number;
  ticketNumero?: string;
  ticketTitre?: string;
  numeroTicketExterne?: string;
  modeSmax?: boolean;

  gestionnaireId: number;
  gestionnaireNom?: string;
  gestionnairePrenom?: string;

  correspondantReceptionId?: number;
  correspondantReceptionNom?: string;
  correspondantReceptionPrenom?: string;

  siteDestinationId?: number;
  siteDestinationNom?: string;

  statut?: 'Commandee' | 'En_cours' | 'A_expedier' | 'Expedier' | 'Livree' | 'Annulee';
  dateCommande?: string;
  dateReception?: string;
  lignes: LigneCommandeDTO[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface CommandeStats {
  total:     number;
  commandee: number;
  enCours:   number;
  aExpedie:   number;   
  expedier:   number;   
  livree:    number;
  annulee:   number;
}

@Injectable({ providedIn: 'root' })
export class CommandeService {

  private readonly API = `${environment.apiUrl}/commandes`;

  constructor(private http: HttpClient) {}

  // ── CRUD ──────────────────────────────────────────────────────

  getCommandes(
  page = 0, size = 10,
  sortBy = 'dateCommande', direction = 'desc',
  search = '', statut = ''
): Observable<PageResponse<CommandeDTO>> {
  const params = new HttpParams()
    .set('page', page)
    .set('size', size)
    .set('sortBy', sortBy)
    .set('direction', direction)
    .set('search', search)
    .set('statut', statut);
  return this.http.get<PageResponse<CommandeDTO>>(this.API, { params });
}

  getCommandeById(id: number): Observable<CommandeDTO> {
    return this.http.get<CommandeDTO>(`${this.API}/${id}`);
  }

  creerCommande(dto: CommandeDTO): Observable<CommandeDTO> {
    return this.http.post<CommandeDTO>(this.API, dto);
  }

  supprimerCommande(id: number): Observable<void> {
    return this.http.delete<void>(`${this.API}/${id}`);
  }

  // ── PAR STATUT / GESTIONNAIRE ─────────────────────────────────

  getCommandesByStatut(statut: string, page = 0, size = 10): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/statut/${statut}`, { params });
  }

  getCommandesByGestionnaire(gestionnaireId: number, page = 0, size = 10, search = '', statut = ''): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams()
      .set('page', page).set('size', size)
      .set('search', search).set('statut', statut);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/gestionnaire/${gestionnaireId}`, { params });
  }

  // ── VUES SITE DESTINATION ─────────────────────────────────────
  // search + statut ajoutés ; signature étendue sans casser l'existant
  // (anciens appels sans search/statut continuent de fonctionner grâce aux valeurs par défaut)

  getCommandesPourSiteDestination(
    siteId: number,
    page   = 0,
    size   = 10,
    search = '',
    statut = ''
  ): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams()
      .set('page', page).set('size', size)
      .set('search', search).set('statut', statut);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/destination/${siteId}`, { params });
  }

  
  getCommandesPourSiteDestinationEtStatut(siteId: number, statut: string, page = 0, size = 10): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/destination/${siteId}/statut/${statut}`, { params });
  }

  // ── PAR TICKET ────────────────────────────────────────────────

  getCommandesByTicket(ticketId: number): Observable<CommandeDTO[]> {
    return this.http.get<CommandeDTO[]>(`${this.API}/ticket/${ticketId}`);
  }

  getCommandesActivesParTicket(ticketId: number): Observable<CommandeDTO[]> {
    return this.http.get<CommandeDTO[]>(`${this.API}/ticket/${ticketId}/actives`);
  }

  // ── VUES CORRESPONDANT SITE ───────────────────────────────────
  // search + statut ajoutés ; getCommandesPourSiteEtStatut() conservée
  // pour ne pas casser les composants qui l'utilisent encore.

  getCommandesPourSite(
    siteId: number,
    page   = 0,
    size   = 10,
    search = '',
    statut = ''
  ): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams()
      .set('page', page).set('size', size)
      .set('search', search).set('statut', statut);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/site/${siteId}`, { params });
  }

  
  getCommandesPourSiteEtStatut(siteId: number, statut: string, page = 0, size = 10): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/site/${siteId}/statut/${statut}`, { params });
  }

  // ── VUES CORRESPONDANT FOURNISSEUR ────────────────────────────
  // search + statut ajoutés ; getCommandesPourFournisseurEtStatut() conservée.

  getCommandesPourFournisseur(
    fournisseurId: number,
    page   = 0,
    size   = 10,
    search = '',
    statut = ''
  ): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams()
      .set('page', page).set('size', size)
      .set('search', search).set('statut', statut);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/fournisseur/${fournisseurId}`, { params });
  }

  
  getCommandesPourFournisseurEtStatut(fournisseurId: number, statut: string, page = 0, size = 10): Observable<PageResponse<CommandeDTO>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<CommandeDTO>>(`${this.API}/fournisseur/${fournisseurId}/statut/${statut}`, { params });
  }

  // ── INSTANCES DISPONIBLES ─────────────────────────────────────

  getInstancesDisponibles(modeleId: number, siteId?: number, fournisseurId?: number): Observable<MaterielInstanceDTO[]> {
    let params = new HttpParams().set('modeleId', modeleId);
    if (siteId        != null) params = params.set('siteId',        siteId);
    if (fournisseurId != null) params = params.set('fournisseurId', fournisseurId);
    return this.http.get<MaterielInstanceDTO[]>(`${this.API}/instances-disponibles`, { params });
  }

  // ── ACTIONS MÉTIER ────────────────────────────────────────────

  passerEnCours(commandeId: number, siteId?: number, fournisseurId?: number): Observable<CommandeDTO> {
    let params = new HttpParams();
    if (siteId        != null) params = params.set('siteId',        siteId);
    if (fournisseurId != null) params = params.set('fournisseurId', fournisseurId);
    return this.http.post<CommandeDTO>(`${this.API}/${commandeId}/en-cours`, null, { params });
  }

  confirmerLivraison(commandeId: number, utilisateurId: number, serielIds?: string[]): Observable<CommandeDTO> {
    const params = new HttpParams().set('utilisateurId', utilisateurId);
    return this.http.post<CommandeDTO>(
      `${this.API}/${commandeId}/livrer`,
      serielIds ?? null,
      { params }
    );
  }

  /**
   * Saisie des N° de série manquants après confirmation de livraison.
   */
  saisirSerielsApresLivraison(commandeId: number, serielIds: string[]): Observable<any[]> {
    return this.http.post<any[]>(`${this.API}/${commandeId}/saisir-seriels`, serielIds);
  }

  annuler(commandeId: number, gestionnaireId: number, motif = 'Annulation manuelle'): Observable<CommandeDTO> {
    const params = new HttpParams()
      .set('gestionnaireId', gestionnaireId)
      .set('motif', motif);
    return this.http.post<CommandeDTO>(`${this.API}/${commandeId}/annuler`, null, { params });
  }

  // ── STATISTIQUES ──────────────────────────────────────────────

  getStats(): Observable<CommandeStats> {
    return this.http.get<CommandeStats>(`${this.API}/stats`);
  }
}