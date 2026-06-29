import { Component, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ToastModule } from 'primeng/toast';
import { WsService } from './features/websocket/ws.service'; 

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ToastModule],
  template: `
    <p-toast position="top-right" />
    <router-outlet />
  `
})
export class AppComponent implements OnInit {
  constructor(private ws: WsService) {}

  ngOnInit(): void {
    this.ws.connect(); // une seule connexion WebSocket pour toute l'app
  }
}