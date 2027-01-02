import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApplicationResponse, ApplicationRow } from '../models/application.model';

@Injectable({ providedIn: 'root' })
export class ApplicationService {
  private readonly colors = ['violet', 'green', 'yellow', 'blue'];

  constructor(private readonly http: HttpClient) {}

  getApplications(): Observable<ApplicationRow[]> {
    return this.http.get<ApplicationResponse[]>('/api/applications').pipe(
      map((applications) => this.toApplicationRows(applications)),
    );
  }

  importGmailApplications(): Observable<ApplicationRow[]> {
    return this.http.post<ApplicationResponse[]>('/api/gmail/applications/import', {}).pipe(
      map((applications) => this.toApplicationRows(applications)),
    );
  }

  private toApplicationRows(applications: ApplicationResponse[]): ApplicationRow[] {
    return applications.map((application) => {
      const companyName = application.companyName || 'Entreprise inconnue';
      return {
        ...application,
        companyName,
        jobTitle: application.jobTitle || 'Poste non renseigné',
        initials: this.createInitials(companyName),
        color: this.colorForCompany(companyName),
      };
    });
  }

  private createInitials(companyName: string): string {
    return companyName
      .split(/\s+/)
      .slice(0, 2)
      .map((word) => word.charAt(0))
      .join('')
      .toLocaleUpperCase('fr');
  }

  private colorForCompany(companyName: string): string {
    const colorIndex = [...companyName].reduce((sum, char) => sum + char.charCodeAt(0), 0) % this.colors.length;
    return this.colors[colorIndex];
  }
}
