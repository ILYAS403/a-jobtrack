export type ApplicationStatus =
  | 'CANDIDATURE_ENVOYEE'
  | 'CANDIDATURE_CONFIRMEE'
  | 'ENTRETIEN'
  | 'REFUS'
  | 'DEMANDE_INFORMATION'
  | 'AUTRE';

export interface ApplicationResponse {
  id: string;
  companyName: string | null;
  jobTitle: string | null;
  applicationDate: string | null;
  latestActivity: string;
  status: ApplicationStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ApplicationRow extends ApplicationResponse {
  initials: string;
  color: string;
}


