import { DOCUMENT } from '@angular/common';
import { Injectable, inject } from '@angular/core';
import { Meta, Title } from '@angular/platform-browser';

/** Per-page title, description, Open Graph tags and JSON-LD structured data (e.g. schema.org JobPosting). */
@Injectable({ providedIn: 'root' })
export class SeoService {
  private readonly title = inject(Title);
  private readonly meta = inject(Meta);
  private readonly doc = inject(DOCUMENT);

  set(title: string, description?: string, jsonLd?: object): void {
    const full = title ? `${title} · Kormova` : 'Kormova — find work that fits you';
    this.title.setTitle(full);
    this.meta.updateTag({ property: 'og:title', content: full });
    if (description) {
      this.meta.updateTag({ name: 'description', content: description });
      this.meta.updateTag({ property: 'og:description', content: description });
    }
    this.setJsonLd(jsonLd);
  }

  private setJsonLd(data?: object): void {
    this.doc.getElementById('kormova-jsonld')?.remove();
    if (!data) return;
    const script = this.doc.createElement('script');
    script.id = 'kormova-jsonld';
    script.type = 'application/ld+json';
    script.text = JSON.stringify(data);
    this.doc.head.appendChild(script);
  }
}
