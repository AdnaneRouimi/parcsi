// src/app/app.config.server.ts
// Ce fichier est requis par Angular SSR.
// Si vous n'utilisez pas le SSR (Server-Side Rendering),
// vous pouvez désactiver SSR dans angular.json :
//   "server": supprimez la section "server" sous "architect"
// OU gardez ce fichier minimal :

import { mergeApplicationConfig, ApplicationConfig } from '@angular/core';
import { provideServerRendering } from '@angular/ssr';
import { appConfig } from './app.config';

const serverConfig: ApplicationConfig = {
  providers: [
    provideServerRendering()
  ]
};

export const config = mergeApplicationConfig(appConfig, serverConfig);