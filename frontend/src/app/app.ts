import { Component } from '@angular/core';
import { ApplicationListPage } from './pages/application-list-page/application-list-page';

@Component({
  imports: [ApplicationListPage],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class AppComponent {}
