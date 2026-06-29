// src/app/app.routes.ts
import { Routes } from '@angular/router';
import { AuthGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'auth/login', pathMatch: 'full' },

  // ── AUTH ──────────────────────────────────────────────────────
  {
    path: 'auth',
    children: [
      {
        path: 'login',
        loadComponent: () =>
          import('./features/auth/login/login.component').then(m => m.LoginComponent)
      },
      { path: '', redirectTo: 'login', pathMatch: 'full' }
    ]
  },

  // ── ADMIN ─────────────────────────────────────────────────────
  {
    path: 'admin',
    canActivate: [AuthGuard],
    data: { roles: ['Admin'] },
    loadComponent: () =>
      import('./admin/components/admin-layout/admin-layout.component')
        .then(m => m.AdminLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      { path: 'stats',        loadComponent: () => import('./admin/components/stats/stats.component').then(m => m.GestionnaireStatsComponent) },
      { path: 'utilisateurs', loadComponent: () => import('./admin/components/utilisateurs/utilisateurs.component').then(m => m.UtilisateursComponent) },
      { path: 'referentiels', loadComponent: () => import('./admin/components/referentiels/referentiels.component').then(m => m.ReferentielsComponent) },
      { path: 'catalogues',   loadComponent: () => import('./admin/components/catalogues/catalogues.component').then(m => m.CataloguesComponent) },
      { path: 'stocks',       loadComponent: () => import('./admin/components/stocks/stocks.component').then(m => m.StocksComponent) },
    ]
  },

  // ── ADMIN STOCK ───────────────────────────────────────────────
  {
    path: 'admin-stock',
    canActivate: [AuthGuard],
    data: { roles: ['Admin_stock'] },
    loadComponent: () =>
      import('./admin-stock/components/admin-stock-layout/admin-stock-layout.component')
        .then(m => m.AdminStockLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      { path: 'stats',        loadComponent: () => import('./admin/components/stats/stats.component').then(m => m.GestionnaireStatsComponent) },
      { path: 'referentiels', loadComponent: () => import('./admin/components/referentiels/referentiels.component').then(m => m.ReferentielsComponent) },
      { path: 'catalogues',   loadComponent: () => import('./admin/components/catalogues/catalogues.component').then(m => m.CataloguesComponent) },
      { path: 'stocks',       loadComponent: () => import('./admin/components/stocks/stocks.component').then(m => m.StocksComponent) },
    ]
  },

  // ── DEMANDEUR ─────────────────────────────────────────────────
  {
    path: 'demandeur',
    canActivate: [AuthGuard],
    data: { roles: ['Demandeur'] },
    loadComponent: () =>
      import('./demandeur/components/demandeur-layout/demandeur-layout.component')
        .then(m => m.DemandeurLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      { path: 'stats', loadComponent: () =>
          import('./demandeur/components/stats/demandeur-stats.component')
            .then(m => m.DemandeurStatsComponent) },
      { path: 'tickets', loadComponent: () =>
          import('./demandeur/components/tickets/tickets.component')
            .then(m => m.MesTicketsComponent) }
    ]
  },

  // ── GESTIONNAIRE ──────────────────────────────────────────────
  {
    path: 'gestionnaire',
    canActivate: [AuthGuard],
    data: { roles: ['Gestionnaire_parc'] },
    loadComponent: () =>
      import('./gestionnaire/components/gestionnaire-layout/gestionnaire-layout.component')
        .then(m => m.GestionnaireLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      { path: 'stats',     loadComponent: () => import('./gestionnaire/components/stats/gestionnaire-stats.component').then(m => m.GestionnaireStatsComponent) },
      { path: 'tickets',   loadComponent: () => import('./gestionnaire/components/tickets/tickets-gestionnaire.component').then(m => m.TicketsGestionnaireComponent) },
      { path: 'commandes', loadComponent: () => import('./gestionnaire/components/commandes/commandes.component').then(m => m.CommandesComponent) },
      {path: 'recuperations', loadComponent: () => import('./gestionnaire/components/recuperations/recuperations.component').then(m => m.RecuperationsComponent)},
      {path: 'materiels', loadComponent: () => import('./gestionnaire/components/materiels/materiels-gestionnaire.component').then(m => m.MaterielsGestionnaireComponent)},
      {
        path: 'bons-sortie/niv1',
        canActivate: [AuthGuard],
        data: {
          roles: ['Gestionnaire_parc'],
          miniRoles: ['Approbateur_departement']   
        },
        loadComponent: () => import('./gestionnaire/components/bons-sortie/bons-sortie-niv1/bons-sortie-niv1.component')
          .then(m => m.BonsSortieNiv1Component)
      },
      {
        path: 'bons-sortie/niv2',
        canActivate: [AuthGuard],
        data: {
          roles: ['Gestionnaire_parc'],
          miniRoles: ['Approbateur_direction']    
        },
        loadComponent: () => import('./gestionnaire/components/bons-sortie/bons-sortie-niv2/bons-sortie-niv2.component')
          .then(m => m.BonsSortieNiv2Component)
      }

    ]
  },

  // ── CORRESPONDANT ─────────────────────────────────────────────

  {
    path: 'correspondant',
    canActivate: [AuthGuard],
    data: { roles: ['Correspondant_informatique'] },
    loadComponent: () =>
      import('./correspondant/components/correspondant-layout/correspondant-layout.component')
        .then(m => m.CorrespondantLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      {
        path: 'stats',
        loadComponent: () =>
          import('./correspondant/components/correspondant-stats/correspondant-stats.component')
            .then(m => m.CorrespondantStatsComponent)
      },
      {
        path: 'commandes-preparer',
        loadComponent: () =>
          import('./correspondant/components/correspondant-source-commandes/correspondant-source-commandes.component')
            .then(m => m.CorrespondantSourceCommandesComponent)
      },
      {
        path: 'commandes-recevoir',
        loadComponent: () =>
          import('./correspondant/components/correspondant-destination-commandes/correspondant-destination-commandes.component')
            .then(m => m.CorrespondantDestinationCommandesComponent)
      },
      {path: 'materiels',loadComponent: () =>import('./correspondant/components/correspondant-materiels/correspondant-materiels.component').then(m => m.CorrespondantMaterielsComponent)
      },
      {
      path: 'recuperations-preparer',
        loadComponent: () =>
          import('./correspondant/components/correspondant-source-recuperations/correspondant-source-recuperations.component')
            .then(m => m.CorrespondantSourceRecuperationsComponent)
      },
      {
      path: 'recuperations-recevoir',
        loadComponent: () =>
          import('./correspondant/components/correspondant-destination-recuperations/correspondant-destination-recuperations.component')
            .then(m => m.CorrespondantDestinationRecuperationsComponent)
      },
      
    ]
  },

  // ── PRESTATAIRE ───────────────────────────────────────────────
  {
    path: 'prestataire',
    canActivate: [AuthGuard],
    data: { roles: ['Prestataire'] },
    loadComponent: () =>
      import('./prestataire/components/prestataire-layout/prestataire-layout.component')
        .then(m => m.PrestataireLayoutComponent),
    children: [
      { path: '', redirectTo: 'commandes', pathMatch: 'full' },
      { path: 'commandes', loadComponent: () => import('./prestataire/components/prestataire-commandes/prestataire-commandes.component').then(m => m.PrestataireCommandesComponent) },
      {
      path: 'recuperations-recevoir',
        loadComponent: () =>
          import('./prestataire/components/prestataire-destination-recuperations/prestataire-destination-recuperations.component')
            .then(m => m.PrestataireDestinationRecuperationsComponent)
      },
    ]
  },


  // ── AGENT SÉCURITÉ ────────────────────────────────────────────
  {
    path: 'agent-securite',
    canActivate: [AuthGuard],
    data: { roles: ['Agent_Securite'] },
    loadComponent: () =>
      import('./agent-securite/components/agent-securite-layout/agent-securite-layout.component')
        .then(m => m.AgentSecuriteLayoutComponent),
    children: [
      { path: '', redirectTo: 'stats', pathMatch: 'full' },
      {
        path: 'stats',
        loadComponent: () =>
          import('./agent-securite/components/agent-securite-stats/agent-securite-stats.component')
            .then(m => m.AgentSecuriteStatsComponent)
      },
      {
        path: 'bons-sortie-source',
        loadComponent: () =>
          import('./agent-securite/components/agent-securite-bons-sortie-source/agent-securite-bons-sortie-source.component')
            .then(m => m.AgentSecuriteBonsSortieSourceComponent)
      },
      {
        path: 'bons-sortie-destination',
        loadComponent: () =>
          import('./agent-securite/components/agent-securite-bons-sortie-destination/agent-securite-bons-sortie-destination.component')
            .then(m => m.AgentSecuriteBonsSortieDestinationComponent)
      }
    ]
  },

  { path: '**', redirectTo: 'auth/login' }
];