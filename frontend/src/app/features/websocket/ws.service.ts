import { Injectable } from '@angular/core';
import { Subject } from 'rxjs';
import { Client } from '@stomp/stompjs';


import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class WsService {
  private client!: Client;
  private subjects = new Map<string, Subject<void>>();
  private connected = false;

  connect(): void {
    this.client = new Client({
      //  URL correcte selon l'environnement
      brokerURL: environment.wsUrl,
      reconnectDelay: 5000,
      debug: (str) => console.log('[WS]', str), //  logs utiles en dev
      onConnect: () => {
        this.connected = true;
        console.log(' WebSocket connecté');
        this.subjects.forEach((subject, topic) => {
          this.client.subscribe(topic, () => subject.next());
        });
      },
      onDisconnect: () => {
        this.connected = false;
        console.log(' WebSocket déconnecté');
      },
      onStompError: (frame) => {
        console.error(' STOMP error:', frame);
      }
    });
    this.client.activate();
  }

  listen(topic: string) {
    if (!this.subjects.has(topic)) {
      this.subjects.set(topic, new Subject<void>());
      if (this.connected) {
        this.client.subscribe(topic, () => this.subjects.get(topic)?.next());
      }
    }
    return this.subjects.get(topic)!.asObservable();
  }

  disconnect(): void {
    this.client?.deactivate();
    this.connected = false;
  }
}