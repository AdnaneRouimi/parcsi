// features/auth/auth.models.ts

// ══════════════════════════════════════════════════════════════
//  ENUMS — valeurs exactes du backend Java
//  Role.java        : Admin, Gestionnaire_parc, Correspondant_informatique
//  TypeCorrespondant: direction, site, fournisseur
//  CompteStatut.java: ACTIF, INACTIF, BLOQUE
// ══════════════════════════════════════════════════════════════

export type Role =
  | 'Admin'
  | 'Gestionnaire_parc' // User
  | 'Correspondant_informatique' //technicien
  | 'Prestataire'//Prestataire
  | 'Agent_Securite'
  | 'Demandeur'
  | string;    
  

export type MiniRole =
  | 'Standard'
  | 'Approbateur_departement'
  | 'Approbateur_direction'
  | string;

export type TypeCorrespondant =
  | 'direction'
  | 'site'
  | null;

export type CompteStatut =
  | 'ACTIF'
  | 'INACTIF'
  | 'BLOQUE'
  | string;

// ══════════════════════════════════════════════════════════════
//  UtilisateurDTO — champs exacts sérialisés par fromEntity()
//
//  Notes Jackson :
//    password     → @JsonProperty(WRITE_ONLY) : jamais envoyé par le backend
//    fournisseurNom, siteNom → @JsonProperty(READ_ONLY) : lecture seule
// ══════════════════════════════════════════════════════════════

export interface UtilisateurDTO {
  id?:              number;
  nom:              string;
  prenom:           string;
  email:            string;
  password?:        string;        // WRITE_ONLY côté Java — jamais reçu du backend
  role:             Role;
  statut?:          CompteStatut;
  miniRole?:        MiniRole;

  // Lien site (rempli si typeCorrespondant === 'site')
  siteId?:          number | null;
  siteNom?:         string | null; // READ_ONLY

  
  fournisseurId?:   number | null;
  fournisseurNom?:  string | null; // READ_ONLY

  dateCreation?:     string;       // LocalDateTime sérialisé en ISO string
  dateModification?: string;
}

// Alias conservé pour la compatibilité avec le reste du code
export type User = UtilisateurDTO;

// ══════════════════════════════════════════════════════════════
//  AUTH — requêtes / réponses
// ══════════════════════════════════════════════════════════════

export interface LoginRequest {
  email:    string;
  password: string;
}

/**
 * Correspond exactement au Map<String, Object> retourné par AuthController.login() :
 *   response.put("token",     token);
 *   response.put("type",      "Bearer");
 *   response.put("user",      user);      ← UtilisateurDTO complet (siteId, siteNom, etc.)
 *   response.put("expiresIn", 86400000);
 */
export interface LoginResponse {
  token:     string;
  type:      string;        // "Bearer"
  user:      UtilisateurDTO;
  expiresIn: number;        // ms — 86400000 = 24h
}

export interface RefreshTokenResponse {
  token: string;
  type:  string;
}

export interface ValidateTokenResponse {
  valid:  boolean;
  email?: string;
}