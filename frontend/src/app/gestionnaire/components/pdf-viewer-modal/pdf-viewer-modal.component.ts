// src/app/gestionnaire/components/pdf-viewer-modal/pdf-viewer-modal.component.ts
import {
  Component, Input, Output, EventEmitter,
  OnChanges, SimpleChanges, OnDestroy,
  ChangeDetectionStrategy, ChangeDetectorRef
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';

import { BonSortieService } from '../../../features/bons-sortie/bon-sortie.service';

/**
 * Modal de visualisation PDF pour un bon de sortie.
 *
 * Usage :
 * <app-pdf-viewer-modal
 *   [bonId]="selectedBon.id"
 *   [numeroBon]="selectedBon.numeroBon"
 *   (closed)="closePdfViewer()">
 * </app-pdf-viewer-modal>
 */
@Component({
  selector: 'app-pdf-viewer-modal',
  standalone: true,
  imports: [CommonModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
<!-- ════════════════════════════════════════════════════════════
     BACKDROP
════════════════════════════════════════════════════════════ -->
<div class="pv-backdrop" (click)="onBackdropClick($event)">
  <div class="pv-modal" (click)="$event.stopPropagation()">

    <!-- ── Barre de titre ─────────────────────────────────── -->
    <div class="pv-header">
      <div class="pv-header-left">
        <div class="pv-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
            <polyline points="14 2 14 8 20 8"/>
          </svg>
        </div>
        <div class="pv-title-group">
          <span class="pv-title">Bon de Sortie</span>
          <span class="pv-subtitle">{{ numeroBon }}</span>
        </div>
      </div>

      <div class="pv-header-actions">
        <!-- Télécharger -->
        <button class="pv-action-btn pv-download-btn"
                title="Télécharger le PDF"
                (click)="download()"
                [disabled]="loading">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="15" height="15">
            <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
            <polyline points="7 10 12 15 17 10"/>
            <line x1="12" y1="15" x2="12" y2="3"/>
          </svg>
          Télécharger
        </button>

        <!-- Fermer -->
        <button class="pv-close-btn" title="Fermer" (click)="close()">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16">
            <line x1="18" y1="6" x2="6" y2="18"/>
            <line x1="6" y1="6" x2="18" y2="18"/>
          </svg>
        </button>
      </div>
    </div>

    <!-- ── Corps ─────────────────────────────────────────── -->
    <div class="pv-body">

      <!-- Loading skeleton -->
      <div class="pv-loading" *ngIf="loading">
        <div class="pv-spinner"></div>
        <span>Chargement du document...</span>
      </div>

      <!-- Erreur -->
      <div class="pv-error" *ngIf="error && !loading">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" width="40" height="40">
          <circle cx="12" cy="12" r="10"/>
          <line x1="12" y1="8" x2="12" y2="12"/>
          <line x1="12" y1="16" x2="12.01" y2="16"/>
        </svg>
        <span>{{ error }}</span>
        <button class="pv-retry-btn" (click)="loadPdf()">Réessayer</button>
      </div>

      <!-- iframe PDF -->
      <iframe
        *ngIf="pdfUrl && !loading && !error"
        class="pv-iframe"
        [src]="pdfUrl"
        frameborder="0"
        title="Bon de sortie PDF">
      </iframe>

    </div>
  </div>
</div>
  `,
  styles: [`
/* ══════════════════════════════════════════════════════════
   BACKDROP + MODAL
══════════════════════════════════════════════════════════ */
.pv-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.7);
  backdrop-filter: blur(4px);
  z-index: 1100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  animation: pv-fade-in 0.18s ease;
}

@keyframes pv-fade-in {
  from { opacity: 0; }
  to   { opacity: 1; }
}

.pv-modal {
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 25px 60px rgba(0,0,0,0.35);
  display: flex;
  flex-direction: column;
  width: min(92vw, 900px);
  height: min(92vh, 780px);
  overflow: hidden;
  animation: pv-slide-up 0.22s cubic-bezier(.16,1,.3,1);
}

@keyframes pv-slide-up {
  from { transform: translateY(20px); opacity: 0; }
  to   { transform: translateY(0);    opacity: 1; }
}

/* ── Header ─────────────────────────────────────────────── */
.pv-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid #E2E8F0;
  background: #F8FAFC;
  flex-shrink: 0;
}

.pv-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pv-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: #EFF6FF;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #2563EB;
  flex-shrink: 0;
}

.pv-icon svg { width: 17px; height: 17px; }

.pv-title-group {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.pv-title {
  font-size: 13px;
  font-weight: 700;
  color: #0F172A;
  line-height: 1.2;
}

.pv-subtitle {
  font-size: 11px;
  color: #64748B;
  font-family: 'Courier New', monospace;
}

.pv-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pv-action-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  border: 1px solid transparent;
  transition: all 0.15s;
}

.pv-download-btn {
  background: #2563EB;
  color: #fff;
  border-color: #2563EB;
}

.pv-download-btn:hover:not(:disabled) {
  background: #1D4ED8;
}

.pv-download-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.pv-close-btn {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  border: 1px solid #E2E8F0;
  background: #fff;
  color: #64748B;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.pv-close-btn:hover {
  background: #FEF2F2;
  border-color: #FECACA;
  color: #DC2626;
}

/* ── Body ────────────────────────────────────────────────── */
.pv-body {
  flex: 1;
  overflow: hidden;
  position: relative;
  background: #f1f5f9;
}

.pv-iframe {
  width: 100%;
  height: 100%;
  border: none;
  display: block;
}

/* ── Loading ─────────────────────────────────────────────── */
.pv-loading {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  background: #F8FAFC;
  color: #64748B;
  font-size: 13px;
}

.pv-spinner {
  width: 36px;
  height: 36px;
  border: 3px solid #E2E8F0;
  border-top-color: #2563EB;
  border-radius: 50%;
  animation: pv-spin 0.7s linear infinite;
}

@keyframes pv-spin {
  to { transform: rotate(360deg); }
}

/* ── Error ───────────────────────────────────────────────── */
.pv-error {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #94A3B8;
  font-size: 13px;
  text-align: center;
  padding: 24px;
}

.pv-retry-btn {
  margin-top: 4px;
  padding: 7px 16px;
  border-radius: 6px;
  background: #2563EB;
  color: #fff;
  border: none;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
}

.pv-retry-btn:hover { background: #1D4ED8; }
  `]
})
export class PdfViewerModalComponent implements OnChanges, OnDestroy {

  @Input() bonId!: number;
  @Input() numeroBon = '';
  @Output() closed = new EventEmitter<void>();

  pdfUrl:  SafeResourceUrl | null = null;
  loading  = false;
  error    = '';

  private blobUrl: string | null = null;

  constructor(
    private bonSortieSvc: BonSortieService,
    private sanitizer:    DomSanitizer,
    private cdr:          ChangeDetectorRef
  ) {}

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bonId'] && this.bonId) {
      this.loadPdf();
    }
  }

  ngOnDestroy(): void {
    this.revokeBlobUrl();
  }

  // ── Chargement ────────────────────────────────────────────────

  loadPdf(): void {
    this.loading = true;
    this.error   = '';
    this.pdfUrl  = null;
    this.revokeBlobUrl();
    this.cdr.detectChanges();

    this.bonSortieSvc.getPdfBlobUrl(this.bonId).subscribe({
      next: (blob: Blob) => {
        this.blobUrl = URL.createObjectURL(blob);
        this.pdfUrl  = this.sanitizer.bypassSecurityTrustResourceUrl(this.blobUrl);
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.error   = 'Impossible de charger le PDF. Vérifiez votre connexion ou réessayez.';
        this.loading = false;
        this.cdr.detectChanges();
      }
    });
  }

  // ── Actions ───────────────────────────────────────────────────

  download(): void {
    if (!this.bonId) return;
    this.bonSortieSvc.downloadPdf(this.bonId, this.numeroBon || `bon-sortie-${this.bonId}`);
  }

  close(): void {
    this.closed.emit();
  }

  onBackdropClick(e: MouseEvent): void {
    if ((e.target as HTMLElement).classList.contains('pv-backdrop')) {
      this.close();
    }
  }

  // ── Cleanup ───────────────────────────────────────────────────

  private revokeBlobUrl(): void {
    if (this.blobUrl) {
      URL.revokeObjectURL(this.blobUrl);
      this.blobUrl = null;
    }
  }
}