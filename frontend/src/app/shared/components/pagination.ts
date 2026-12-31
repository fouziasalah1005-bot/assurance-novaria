import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-pagination',
  template: `
    @if (total() > 1) {
      <nav class="rangee" aria-label="Pagination">
        <button class="bouton compact" [disabled]="page() === 0" (click)="aller.emit(page() - 1)">Précédent</button>
        <span class="petit doux">Page {{ page() + 1 }} sur {{ total() }}</span>
        <button class="bouton compact" [disabled]="page() + 1 >= total()" (click)="aller.emit(page() + 1)">Suivant</button>
      </nav>
    }
  `,
})
export class Pagination {
  readonly page = input.required<number>();
  readonly total = input.required<number>();
  readonly aller = output<number>();
}
