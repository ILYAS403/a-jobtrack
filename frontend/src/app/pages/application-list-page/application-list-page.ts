import { DatePipe, registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { Component, computed, OnInit, signal } from '@angular/core';
import { ApplicationService } from '../../services/application.service';
import { ApplicationRow, ApplicationStatus } from '../../models/application.model';

registerLocaleData(localeFr);

@Component({
  imports: [DatePipe], //
  selector: 'app-application-list-page',
  styleUrl: './application-list-page.css',
  templateUrl: './application-list-page.html',
})
export class ApplicationListPage implements OnInit {

  protected  search = signal('');
  protected readonly selectedStatus = signal('ALL');
  protected readonly currentPage = signal(1);
  protected readonly pageSize = 5;
  protected readonly applications = signal<ApplicationRow[]>([]);
  protected readonly loading = signal(true);
  protected readonly loadError = signal(false);
  protected readonly gmailConnected = signal(false);
  protected readonly gmailImportLoading = signal(false);
  protected readonly gmailImportError = signal(false);
  protected readonly gmailImportErrorMessage = signal('');
  protected readonly gmailImportComplete = signal(false);

  constructor(private readonly applicationService: ApplicationService) {}

  ngOnInit(): void { //
    this.gmailConnected.set(new URLSearchParams(window.location.search).get('gmail') === 'connected');
    this.applicationService.getApplications().subscribe({
      next: (applications) => {
        this.applications.set(applications);
        this.loading.set(false);
      },
      error: () => {
        this.loadError.set(true);
        this.loading.set(false);
      },
    });
  }

  protected connectGmail(): void {
    window.location.assign('http://localhost:8080/oauth2/authorization/google');
  }

  protected importGmailApplications(): void {
    this.gmailImportLoading.set(true);
    this.gmailImportError.set(false);
    this.gmailImportErrorMessage.set('');
    this.gmailImportComplete.set(false);
    this.applicationService.importGmailApplications().subscribe({
      next: (applications) => {
        this.applications.set(applications);
        this.gmailImportLoading.set(false);
        this.gmailImportComplete.set(true);
      },
      error: (error) => {
        this.gmailImportError.set(true);
        const detail = error?.error?.detail ?? error?.error?.message ?? (typeof error?.error === 'string' ? error.error : undefined);
        this.gmailImportErrorMessage.set(
          typeof detail === 'string' ? detail : `Import impossible (HTTP ${error.status}). Vérifie la connexion Gmail et l’API Gmail dans Google Cloud.`,
        );
        this.gmailImportLoading.set(false);
      },
    });
  }

  protected readonly filteredApplications = computed(() => {
    const query = this.search().trim().toLocaleLowerCase('fr');
    const status = this.selectedStatus();
    return this.applications().filter((application) => {
      const matchesQuery =
        !query ||
        (application.companyName ?? '').toLocaleLowerCase('fr').includes(query) ||
        (application.jobTitle ?? '').toLocaleLowerCase('fr').includes(query);
      const matchesStatus = status === 'ALL' || application.status === status;
      return matchesQuery && matchesStatus;
    });
  });

  protected readonly responseCount = computed(
    () => this.applications().filter((application) => application.status !== 'AUTRE' && application.status !== 'CANDIDATURE_ENVOYEE').length,
  );
  protected readonly interviewCount = computed(
    () => this.applications().filter((application) => application.status === 'ENTRETIEN').length,
  );
  protected readonly refusalCount = computed(
    () => this.applications().filter((application) => application.status === 'REFUS').length,
  );

  protected readonly totalPages = computed(() =>
    Math.max(1, Math.ceil(this.filteredApplications().length / this.pageSize)),
  );
  protected readonly pageApplications = computed(() => {
    const start = (this.currentPage() - 1) * this.pageSize;
    return this.filteredApplications().slice(start, start + this.pageSize);
  });
  protected readonly displayStart = computed(() =>
    this.filteredApplications().length === 0 ? 0 : (this.currentPage() - 1) * this.pageSize + 1,
  );
  protected readonly displayEnd = computed(() =>
    Math.min(this.currentPage() * this.pageSize, this.filteredApplications().length),
  );

  protected updateSearch(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
    this.currentPage.set(1);
  }

  protected updateStatus(event: Event): void {
    this.selectedStatus.set((event.target as HTMLSelectElement).value);
    this.currentPage.set(1);
  }

  protected previousPage(): void {
    this.currentPage.update((page) => Math.max(1, page - 1));
  }

  protected nextPage(): void {
    this.currentPage.update((page) => Math.min(this.totalPages(), page + 1));
  }

  protected statusLabel(status: ApplicationStatus): string {
    const labels: Record<ApplicationStatus, string> = {
      CANDIDATURE_ENVOYEE: 'Envoyée',
      CANDIDATURE_CONFIRMEE: 'Reçue',
      ENTRETIEN: 'Entretien',
      REFUS: 'Refus',
      DEMANDE_INFORMATION: 'À compléter',
      AUTRE: 'En attente',
    };
    return labels[status];
  }
}
