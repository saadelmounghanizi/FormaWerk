# Final package verification

Verified on 16 December 2026 on the prepared Windows host, using FormaWerk_GitHub_Submission as the running application.

- The approved modern frontend, backend and SQL match FormaWerk_Modern_UI byte for byte. Both previous versions retained their recorded source/document hashes.
- Maven package passed with 12 Java tests and no failures. npm ci and the Vite production build passed.
- Six API regression groups passed, including four collections, finish persistence, shared sales/manager records, dealership isolation and authorized assistant actions.
- Six Chrome browser regression groups passed, including all five roles, swatches, quotation/order confirmation, invoices, assistant and mobile layout.
- A separate UI rehearsal completed Reserved, In production, Quality check, Rework, Quality check, Ready to ship, Shipped, Installed and Settled. It verified the final invoice and captured the screenshots used in the new presentation.
- Light/dark preference survived reload. Chinese at 390px width had no horizontal page overflow. Four collection photographs loaded, and no uncaught page errors appeared in the rehearsal.
- Nacos deposit refresh to 32.5% reached quotation calculation, the UI and assistant. The test restored the original 30% default.
- The new presentation contains 25 editable slides with speaker notes, actual modern screenshots, editable diagrams and real code excerpts. Every slide was rendered and visually reviewed. The seven-page recording script was rendered and every page inspected.
- Package checks excluded dependency directories, build outputs, runtime logs and actual environment files. The safe .env.example contains placeholders. Source/document text was checked for configured local secrets and common key/token signatures.

Installation currently reports six dependency advisories (one moderate, five high) and a Vue I18n v10 maintenance notice. Vite reports a large bundle. No dependency upgrades were made. No clean second-machine setup, load/performance test or independent crash-recovery test is claimed. H2 is volatile. A previous open-ended Gemini check timed out; final quick actions and greetings passed. No external payment or carrier service was tested because neither is implemented.

All required files remain in the submission folder. Generated local test/build files were moved out after verification. No GitHub upload was performed.
