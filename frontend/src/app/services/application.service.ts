import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApplicationResponse, ApplicationRow } from '../models/application.model';

@Injectable({ providedIn: 'root' })
export class ApplicationService {
  constructor(private readonly http: HttpClient) {}

  getApplications(): Observable<ApplicationRow[]> {
    return this.http.get<ApplicationResponse[]>('/api/applications').pipe(
      map((applications) =>
        applications.map((application) => {
          const companyName = application.companyName || 'Entreprise inconnue';
          const initials = companyName
            .split(/\s+/)
            .slice(0, 2)
            .map((word) => word.charAt(0))
            .join('')
            .toLocaleUpperCase('fr');
          const colors = ['violet', 'green', 'yellow', 'blue'];
          const colorIndex = [...companyName].reduce((sum, char) => sum + char.charCodeAt(0), 0) % colors.length;
          return {
            ...application,
            companyName,
            jobTitle: application.jobTitle || 'Poste non renseigné',
            initials,
            color: colors[colorIndex],
          };
        }),
      ),
    );
  }

  importGmailApplications(): Observable<ApplicationRow[]> {
    return this.http.post<ApplicationResponse[]>('/api/gmail/applications/import', {}).pipe(
      map((applications) => applications.map((application) => {
      const companyName = application.companyName || 'Entreprise inconnue';
      const initials = companyName
        .split(/\s+/)
        .slice(0, 2)
        .map((word) => word.charAt(0))
        .join('')
        .toLocaleUpperCase('fr');
      const colors = ['violet', 'green', 'yellow', 'blue'];
      const colorIndex = [...companyName].reduce((sum, char) => sum + char.charCodeAt(0), 0) % colors.length;
      return {
        ...application,
        companyName,
        jobTitle: application.jobTitle || 'Poste non renseigné',
        initials,
        color: colors[colorIndex],
      };
      })),
    );
  }
}
