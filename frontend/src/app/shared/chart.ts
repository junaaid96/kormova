import { ChangeDetectionStrategy, Component, ElementRef, effect, input, OnDestroy, viewChild } from '@angular/core';
import {
  ArcElement, BarController, BarElement, CategoryScale, Chart, ChartConfiguration, DoughnutController, Filler, Legend, LinearScale,
  LineController, LineElement, PointElement, Tooltip,
} from 'chart.js';

Chart.register(
  BarController, BarElement, LineController, LineElement, PointElement, DoughnutController, ArcElement, CategoryScale, LinearScale,
  Tooltip, Legend, Filler,
);

export const PALETTE = ['#059669', '#7c3aed', '#0ea5e9', '#f59e0b', '#ef4444', '#14b8a6', '#ec4899', '#64748b', '#84cc16', '#6366f1'];

/** Thin Chart.js wrapper: re-renders when the config input changes, follows the light/dark theme. */
@Component({
  selector: 'k-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { class: 'block relative' },
  template: `<canvas #canvas [attr.aria-label]="label()" role="img"></canvas>`,
})
export class ChartView implements OnDestroy {
  readonly config = input.required<ChartConfiguration>();
  readonly label = input('Chart');
  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private chart?: Chart;

  constructor() {
    effect(() => {
      const cfg = this.config();
      const dark = document.documentElement.classList.contains('dark');
      Chart.defaults.color = dark ? '#8fa29a' : '#5f6b66';
      Chart.defaults.borderColor = dark ? '#24302c' : '#e1e6de';
      Chart.defaults.font.family = 'Manrope Variable, sans-serif';
      this.chart?.destroy();
      this.chart = new Chart(this.canvas().nativeElement, {
        ...cfg,
        options: { responsive: true, maintainAspectRatio: false, ...(cfg.options ?? {}) },
      } as ChartConfiguration);
    });
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }
}

export function lineConfig(labels: string[], data: number[], name: string, color = PALETTE[0]): ChartConfiguration {
  return {
    type: 'line',
    data: { labels, datasets: [{ label: name, data, borderColor: color, backgroundColor: color + '22', fill: true, tension: 0.3, cubicInterpolationMode: 'monotone', pointRadius: 0 }] },
    options: { plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } }, x: { grid: { display: false } } } },
  };
}

export function barConfig(labels: string[], data: number[], name: string, horizontal = false): ChartConfiguration {
  return {
    type: 'bar',
    data: { labels, datasets: [{ label: name, data, backgroundColor: labels.map((_, i) => PALETTE[i % PALETTE.length]), borderRadius: 6 }] },
    options: {
      indexAxis: horizontal ? 'y' : 'x',
      plugins: { legend: { display: false } },
      scales: { x: { grid: { display: false } }, y: { beginAtZero: true, ticks: { precision: 0 } } },
    },
  };
}

export function doughnutConfig(labels: string[], data: number[]): ChartConfiguration {
  const config: ChartConfiguration<'doughnut'> = {
    type: 'doughnut',
    data: { labels, datasets: [{ data, backgroundColor: PALETTE, borderWidth: 0 }] },
    options: { cutout: '68%', plugins: { legend: { position: 'right' } } },
  };
  return config as unknown as ChartConfiguration;
}
