import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { EmployerApi } from '../../core/api/employer.api';
import { InterviewStatus, InterviewView } from '../../core/api/models';
import { ToastService } from '../../core/state/toast.service';
import { InterviewList } from '../../shared/interview-list';

@Component({
  selector: 'k-employer-interviews',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [InterviewList],
  template: `<h1 class="text-2xl font-bold">Interviews</h1><p class="text-muted">Book interviews from any applicant in a pipeline; candidates get a notification and an .ics invite.</p>
    <k-interview-list [items]="items()" [employer]="true" (status)="setStatus($event)" />`,
})
export class EmployerInterviewsPage implements OnInit {
  private readonly api = inject(EmployerApi);
  private readonly toasts = inject(ToastService);
  protected readonly items = signal<InterviewView[]>([]);

  ngOnInit(): void {
    this.load();
  }

  setStatus(e: { id: number; status: InterviewStatus }): void {
    this.api.setInterviewStatus(e.id, e.status).subscribe(() => (this.toasts.show(`Interview ${e.status.toLowerCase()}`), this.load()));
  }

  private load(): void {
    this.api.interviews().subscribe((i) => this.items.set(i));
  }
}
