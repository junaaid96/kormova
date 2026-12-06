import { Pipe, PipeTransform } from '@angular/core';
import { initials, label, money, relativeTime, salaryRange } from './format';

@Pipe({ name: 'money' })
export class MoneyPipe implements PipeTransform {
  transform(value: number | null | undefined, currency = 'USD'): string {
    return money(value, currency);
  }
}

@Pipe({ name: 'salary' })
export class SalaryPipe implements PipeTransform {
  transform(min?: number | null, max?: number | null, currency = 'USD'): string {
    return salaryRange(min, max, currency);
  }
}

@Pipe({ name: 'ago' })
export class AgoPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return relativeTime(value);
  }
}

@Pipe({ name: 'initials' })
export class InitialsPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return initials(value);
  }
}

@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return label(value);
  }
}
