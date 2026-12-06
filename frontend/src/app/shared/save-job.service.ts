import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, of } from 'rxjs';
import { CandidateApi } from '../core/api/candidate.api';
import { JobCard } from '../core/api/models';
import { AuthService } from '../core/auth/auth.service';
import { ToastService } from '../core/state/toast.service';

/** Save/unsave a job from any list; anonymous visitors are sent to sign in first. Emits the updated card. */
@Injectable({ providedIn: 'root' })
export class SaveJobService {
  private readonly api = inject(CandidateApi);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toasts = inject(ToastService);

  get enabled(): boolean {
    return this.auth.role() === 'CANDIDATE' || !this.auth.isAuthenticated();
  }

  toggle<T extends Pick<JobCard, 'id' | 'saved'>>(job: T): Observable<T> {
    if (!this.auth.isAuthenticated()) {
      void this.router.navigate(['/login'], { queryParams: { next: this.router.url } });
      return of(job);
    }
    const call = job.saved ? this.api.unsave(job.id) : this.api.save(job.id);
    return call.pipe(
      map(() => {
        this.toasts.show(job.saved ? 'Removed from saved jobs' : 'Saved — find it under Saved jobs');
        return { ...job, saved: !job.saved };
      }),
    );
  }
}
