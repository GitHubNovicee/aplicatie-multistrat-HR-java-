# Sistem Integrat de Management al Resurselor Umane (HR Multistrat)

Acest proiect reprezintă o aplicație enterprise dezvoltată în Java (utilizând Maven și Spring) și structurată pe baza unei **Arhitecturi Multistrat (Layered Architecture)** și a principiilor **Domain-Driven Design (DDD)**. Versiunea curentă (Sprint 4) păstrează fluxurile de **angajare (recrutare)**, **training** și **vizualizarea angajaților**, persistența prin **JPA / Hibernate / Spring Data JPA** peste H2 in-memory și expune servicii **RESTful** și **REST-RPC** cu mapări declarative Jackson (`@Json*`).

## Arhitectura Sistemului

Aplicația este organizată în pachetul de bază `org.hr` și separă strict responsabilitățile pe patru straturi principale

1. **Stratul de Domeniu (`org.hr.domain`)**: Conține entitățile de business, obiectele de tip valoare (Value Objects), enumerările de stare, excepțiile specifice domeniului și proiecțiile (Views)
2. **Stratul de Servicii de Domeniu (`org.hr.services`)**: Încapsulează logica pură de business, împărțită riguros în servicii de calcul (`*ComputingService`), servicii de validare (`*ValidatingService`) și servicii transversale (audit, notificări, controlul accesului, calendarul sărbătorilor legale din România)
3. **Stratul de Aplicație (`org.hr.application`)**: Orchestrează fluxurile de lucru complexe (Workflows) prin coordonarea repozitoriilor, fabricilor de entități și serviciilor de domeniu
4. **Stratul de Infrastructură (`org.hr.infrastructure`)**: Oferă suportul tehnic pentru persistența datelor (repository-uri Spring Data JPA și repository-ul JPA complet, bonus), crearea instanțelor prin șablonul Factory (`*EntityFactoryBase`) și generarea datelor de test (`HrSampleDataFactoryBase`)

## Module Funcționale (Sub-domenii)

### 1. Organizație și Structură (`domain.organization`)
Gestionează structura internă a companiei, identitatea utilizatorilor și vizualizarea profilului angajaților
* **Entități și Modele**: `Department`, `JobPosition`, `Employee`, `UserAccount`, `Role` și proiecția `EmployeeProfileView`
* **Fluxuri și Operațiuni**: Administrarea ierarhiei organizaționale, validarea datelor angajaților și calculul indicatorilor specifici prin `OrganizationWorkflowServiceImpl`, `EmployeeComputingServiceImpl` și `EmployeeValidatingServiceImpl`

### 2. Recrutare și Selecție (`domain.recruitment`)
Acoperă întregul proces de atragere și angajare a candidaților:
* **Entități și Modele**: `RecruitmentRequest`, `JobOpening`, `Candidate`, `Application`, `Interview`, `InterviewFeedback`, `Offer` și proiecția `ApplicationScoreView`
* **Stări și Recomandări**: `RequestStatus`, `OpeningStatus`, `ApplicationStatus`, `InterviewStatus`, `OfferStatus`, `Recommendation`
* **Fluxuri și Operațiuni**: De la deschiderea unei cereri de recrutare până la programarea interviurilor, calculul scorurilor de aplicare și emiterea ofertei finale prin `RecruitmentWorkflowServiceImpl`

### 3. Formare Profesională și Competențe (`domain.training`)
Urmărește dezvoltarea abilităților tehnice și profesionale:
* **Entități și Modele**: `Competency`, `EmployeeCompetency`, `ProficiencyLevel`, `TrainingNeed`, `Course`, `TrainingSession` (cu subclasa `OnlineTrainingSession`), `Enrollment`, obiectul valoare `CertificateNumber` și `TrainingSessionView`
* **Fluxuri și Operațiuni**: Identificarea nevoilor de training, organizarea sesiunilor de curs, înscrierea angajaților și actualizarea nivelului de competență prin `TrainingWorkflowServiceImpl`

### 4. Componente Comune, Audit și Notificări (`domain.common`, `domain.notification`)
* **Elemente de Bază**: `BaseEntity` (`@MappedSuperclass` cu id, versiune și audit), `AuditEntityListener`, `DateRange`, `ContactInfo`, `HrAuditView`
* **Gestiunea Excepțiilor**: `BusinessValidationException`, `EntityNotFoundException`, `AccessDeniedBusinessException`, `ConcurrentUpdateException`
* **Servicii Transversale**:
    * `AccessControlServiceImpl`: Verificarea permisiunilor și rolurilor
    * `HrAuditingServiceImpl`: Jurnalizarea operațiunilor critice din sistem
    * `NotificationServiceImpl`: Trimiterea și gestionarea notificărilor interne (`Notification`, `NotificationType`) către utilizatori

## Persistența (Sprint 3)

* **Entități JPA**: toate clasele de domeniu extind `BaseEntity` (`@MappedSuperclass`: `id` IDENTITY, `@Version` pentru blocare optimistă, `createdAt`/`updatedAt`). Value Objects: `@Embeddable` (`ContactInfo`, `DateRange`), `@Enumerated(STRING)` pentru stări și roluri, `@Convert` pentru `CertificateNumber` (`CertificateNumberConverter`).
* **Moștenire**: `TrainingSession` (`@Inheritance(SINGLE_TABLE)`, discriminator `delivery_mode` = `ONSITE`) are subclasa `OnlineTrainingSession` (`ONLINE`, cu `platform` și `meetingUrl`).
* **Agregate**: `TrainingSession` -> `Enrollment` și `Interview` -> `InterviewFeedback` (`@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true, fetch = LAZY)`).
* **Repository-uri Spring Data**: `IEntityRepository<T> extends JpaRepository<T, Long>`; interfețele concrete adaugă `findByXxx` și `@Query` (ex. `searchActiveByName`, `findWithParticipant`, `findOnlineByStatus`). `EntityRepositoryJpaBase` este clasa de bază configurată în `AppScanConfig`.
* **(Bonus) Repository JPA complet**: `IRepository` (CRUD) -> `EntityRepositoryJPA` (cu `@Autowired EntityManager`) -> `EmployeeRepositoryJPA` / `IEmployeeJpaRepository` (vizualizarea angajaților cu `join fetch`).
* **Reguli de audit**: `AuditEntityListener` (`@PrePersist`, `@PreUpdate`, `@PreRemove`).
* **Baza de date**: H2 in-memory, schema generată din entități (`application.properties`). Un exemplu de configurare PostgreSQL se află în `docs/persistence.postgres.example.xml`.

## Servicii RESTful & DTO JSON (Sprint 4)

* **Model DTO (`@Json*`)**: entitățile, Value Objects (`ContactInfo`, `DateRange`, `CertificateNumber`) și view-urile sunt adnotate cu `@JsonRootName`, `@JsonIgnoreProperties`, `@JsonProperty`, `@JsonCreator`/`@JsonValue`, `@JsonManagedReference`/`@JsonBackReference` (pe agregatele `TrainingSession -> Enrollment` și `Interview -> InterviewFeedback`) și `@JsonTypeInfo`/`@JsonSubTypes` (polimorfism `ONSITE`/`ONLINE` pe `TrainingSession`).
* **Spring RESTful Resource Controllers (`org.hr.rest`)**: controllere `@RestController` + `@RequestMapping` cu repository-uri `@Autowired` pentru resursele de organizare (`/api/departments`, `/api/job-positions`, `/api/employees`), recrutare (`/api/recruitment/*`), training (`/api/training/*`) și conturi/notificări/audit (`/api/accounts`, `/api/notifications`, `/api/audit`).
* **Spring REST-RPC Workflow Controllers**: expun cazurile de utilizare ale fluxurilor de business (`/api/workflows/organization`, `/api/workflows/recruitment`, `/api/workflows/training`) cu comenzi DTO în `org.hr.rest.dto`.
* **Mapare erori HTTP**: `RestExceptionHandler` (`@RestControllerAdvice`) traduce excepțiile de domeniu în statusuri REST (`400`, `403`, `404`, `405`, `409`).

## Structura Directorului

```text
multistrat/
├── pom.xml                                 # Configurația Maven și dependențele proiectului
├── docs/                                   # Exemplu de configurare PostgreSQL
└── src/
    ├── main/
    │   ├── java/org/hr/
    │   │   ├── HrApplication.java          # Punctul de intrare în aplicație
    │   │   ├── config/                     # Configurații Spring (AppScanConfig)
    │   │   ├── domain/                     # Entități, Value Objects, Enums, Views, Exceptions
    │   │   ├── services/                   # Servicii de calcul, validare, audit, securitate
    │   │   ├── application/                # Servicii de workflow (orchestrare use-cases)
    │   │   ├── infrastructure/             # Repository-uri JPA și Factories pentru entități
    │   │   └── rest/                       # Controllere RESTful, REST-RPC, DTO-uri și RestExceptionHandler
    │   └── resources/
    │       └── application.properties      # Proprietăți de configurare ale aplicației
    └── test/
        └── java/org/hr/                    # Suită completă de teste unitare și de integrare
```

## Șabloane de Proiectare (Design Patterns) Utilizate

* **Repository Pattern**: Abstractizează accesul la date prin interfețe dedicate (`IEntityRepository`, `IEmployeeEntityRepository` etc.) și implementări generice în memorie (`EntityRepositoryJpaBase`)
* **Factory Pattern**: Centralizează logica de instanțiere și inițializare validă a agregatelor complexe (`EmployeeEntityFactoryBase`, `RecruitmentEntityFactoryBase`, `TrainingEntityFactoryBase`)
* **Separation of Concerns (SoC) în Servicii**: Logica de domeniu este împărțită între:
    * *Computing Services* (calculează indicatori, zile libere, scoruri, procente de îndeplinire fără a modifica starea externă)
    * *Validating Services* (aplică reguli de validare complexe și aruncă `BusinessValidationException`)
    * *Workflow Services* (coordonează tranzacțiile, apelează validările, salvează în repozitorii și declanșează notificări sau înregistrări de audit)

## Testare și Calitatea Codului

Proiectul dispune de o suită de teste structurată progresiv (în `src/test/java/org/hr`), susținută de clasa utilitară `HrTestSupport`:

1. **`Test1_ComputingDomainServices`**: Locuri disponibile la training, vechime, expirarea ofertelor, obiectul valoare `CertificateNumber`
2. **`Test2_ValidatingDomainServices`**: Reguli de validare (angajați, interviuri/feedback, înscrieri la training) și excepții de business
3. **`Test3_RecruitmentWorkflowService`**: Fluxul de recrutare cap-coadă (cerere -> anunț -> aplicare -> interviu -> ofertă -> angajare)
4. **`Test5_TrainingWorkflowService`**: Planificarea sesiunilor, înscrierea, rezultatele și certificarea
5. **`Test7_AuditNotificationsAndRepositories`**: Audit, notificări (termene de ofertă), blocare optimistă, arhivarea logică a angajaților
6. **`Test8_JpaRepositories`**: Mapări JPA (`@Embeddable`, `@Enumerated`, `@Convert`), agregate (cascade, orphanRemoval), moștenire, interogări derivate și `@Query`, repository-ul JPA complet (bonus)
7. **`Test9_RestResourceControllers`**: Teste de integrare REST cu `RestTemplate` pentru controllerele de resurse, serializare JSON, polimorfism, blocare optimistă (`409`) și reguli de domeniu (`400`, `404`, `405`)
8. **`Test10_RestWorkflowServices`**: Teste de integrare REST-RPC cap-coadă cu `RestTemplate` pentru fluxurile de organizare, recrutare, training online/certificare, notificări și audit (`403` pe roluri neautorizate)

## Cerințe și Rulare

### Precondiții
* **Java JDK** (versiunea 17 sau superioară recomandată)
* **Apache Maven** 3.8+

### Comenzi Maven

Pentru compilarea proiectului:
```bash
mvn clean compile
```

Pentru rularea întregii suite de teste:
```bash
mvn test
```

Pentru rularea unei singure clase de test (ex. persistența JPA):
```bash
mvn test -Dtest=Test8_JpaRepositories
```

Pentru împachetarea aplicației:
```bash
mvn package
```