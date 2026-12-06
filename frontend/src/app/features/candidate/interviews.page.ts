import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { CandidateApi } from '../../core/api/candidate.api';
import { InterviewView } from '../../core/api/models';
import { InterviewList } from '../../shared/interview-list';

@Component({
  selector: 'k-candidate-interviews',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [InterviewList],
  template: `<h1 class="text-2xl font-bold">Interviews</h1><p class="text-muted">Add them to your calendar with one click.</p>
    <k-interview-list [items]="items()" />`,
})
export class CandidateInterviewsPage implements OnInit {
  private readonly api = inject(CandidateApi);
  protected readonly items = signal<InterviewView[]>([]);

  ngOnInit(): void {
    this.api.interviews().subscribe((i) => this.items.set(i));
  }
}
