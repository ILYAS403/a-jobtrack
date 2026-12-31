BEGIN;

DELETE FROM emails
WHERE application_id IN (
    SELECT id
    FROM applications
    WHERE (company_name = 'Doctolib' AND job_title = 'Développeur·se Frontend' AND application_date = DATE '2026-12-18')
       OR (company_name = 'Alan' AND job_title = 'Product Designer' AND application_date = DATE '2026-12-15')
       OR (company_name = 'Back Market' AND job_title = 'Développeur·se Full Stack' AND application_date = DATE '2026-12-12')
       OR (company_name = 'Qonto' AND job_title = 'Software Engineer' AND application_date = DATE '2026-12-09')
       OR (company_name = 'Doctolib' AND job_title = 'Développeur·se Backend' AND application_date = DATE '2026-12-04')
);

DELETE FROM applications
WHERE (company_name = 'Doctolib' AND job_title = 'Développeur·se Frontend' AND application_date = DATE '2026-12-18')
   OR (company_name = 'Alan' AND job_title = 'Product Designer' AND application_date = DATE '2026-12-15')
   OR (company_name = 'Back Market' AND job_title = 'Développeur·se Full Stack' AND application_date = DATE '2026-12-12')
   OR (company_name = 'Qonto' AND job_title = 'Software Engineer' AND application_date = DATE '2026-12-09')
   OR (company_name = 'Doctolib' AND job_title = 'Développeur·se Backend' AND application_date = DATE '2026-12-04');

COMMIT;
