# LibraFlow — Paylanmış Kitabxana İdarəetmə Sistemi

LibraFlow istifadəçiləri, kitab kataloqunu, kitab götürmə və qaytarma proseslərini idarə edən mikroservis əsaslı layihədir. Backend Java 21 və Spring Boot ilə hazırlanıb. Servislər REST, Kafka və RabbitMQ vasitəsilə əlaqə saxlayır. Məlumat saxlayan servislərin öz PostgreSQL bazaları var.

## Layihənin imkanları

- İstifadəçi qeydiyyatı, giriş və JWT əsaslı autentifikasiya
- Kitab kataloqu, axtarış, səhifələmə və nüsxələrin idarə edilməsi
- Asinxron kitab götürmə prosesi, qaytarma və istifadəçi tarixçəsi
- Kitab rezervasiyaları və götürmə müddətləri
- Admin üçün istifadəçi siyahısı, statistika və dövriyyə hesabatları
- Kafka ilə servis hadisələri, Saga və Outbox nümunələri
- RabbitMQ vasitəsilə bildiriş növbəsi və dead-letter queue
- Docker Compose ilə tam lokal mühit
- Prometheus, Grafana və Zipkin ilə monitorinq və tracing

## Arxitektura

```mermaid
flowchart LR
    Client[İstifadəçi] --> Gateway[API Gateway :8080]
    Gateway --> User[User Service :8081]
    Gateway --> Book[Book Service :8082]
    Gateway --> Borrow[Borrowing Service :8083]
    Gateway --> Notice[Notification Service :8084]

    User --> UserDB[(user_db)]
    Book --> BookDB[(book_db)]
    Borrow --> BorrowDB[(borrowing_db)]
    Notice --> NoticeDB[(notification_db)]

    Borrow -->|Borclanma əmri| Kafka[(Kafka)]
    Kafka -->|Əmr| Book
    Book -->|Nəticə hadisəsi| Kafka
    Kafka -->|BookBorrowed / BookReturned| Notice
    Notice --> NoticeDB
    Notice -->|Email işi| EmailExchange{RabbitMQ email exchange}
    EmailExchange --> EmailQueue[(Email queue)]
    EmailQueue --> EmailSvc[Email Service :8085]
    EmailSvc -->|SMTP| SMTP[Email provayderi]

    Gateway --> Redis[(Redis: rate limit)]
```

### Servislər və lokal portlar

| Servis və ya alət | Port | Təyinat |
|---|---:|---|
| Frontend | `5173` | React kitabxana interfeysi |
| API Gateway | `8080` | API giriş nöqtəsi, marşrutlaşdırma və IP üzrə sorğu limiti |
| User Service | `8081` | Qeydiyyat, giriş, profil və istifadəçi idarəetməsi |
| Book Service | `8082` | Kitab kataloqu və nüsxə ehtiyatı |
| Borrowing Service | `8083` | Kitab götürmə, qaytarma, rezervasiya və hesabatlar |
| Notification Service | `8084` | Bildiriş qeydləri və email işlərinin növbəyə verilməsi |
| Email Service | `8085` | RabbitMQ consumer və SMTP e-poçt göndərişi |
| Kafka broker | `29092` | Host-dan Kafka bağlantısı |
| Kafka UI | `8086` | Kafka topic və mesajlarını yoxlamaq |
| RabbitMQ | `5672` | Mesaj brokeri |
| RabbitMQ Management | `15672` | Exchange və queue-ları idarə etmək |
| Zipkin | `9411` | Paylanmış sorğuları izləmək |
| Prometheus | `9090` | Metrikləri yoxlamaq |
| Grafana | `3000` | Metrik dashboard-ları |

## Texnologiyalar

- **Backend:** Java 21, Spring Boot, Spring Cloud Gateway, Spring Security
- **Frontend:** React, TypeScript, Vite, Tailwind CSS
- **Məlumat bazaları:** PostgreSQL, Spring Data JPA, Flyway
- **Mesajlaşma:** Apache Kafka və RabbitMQ
- **Rate limit:** Redis
- **Davamlılıq:** Resilience4j Circuit Breaker və Retry
- **Monitorinq:** Spring Boot Actuator, Micrometer, Prometheus, Grafana, Zipkin
- **İşə salma:** Docker və Docker Compose

## Kitab götürmə prosesi

Kitab götürmə bir neçə servisin məlumat bazasına toxunduğu üçün sinxron, tək DB transaction-ı deyil. Borrowing Service prosesi Kafka və **Saga** yanaşması ilə mərhələlərə bölür:

1. İstifadəçi `POST /api/borrowings` sorğusu göndərir. Sorğuda JWT və təkrar göndərməyə qarşı `Idempotency-Key` olmalıdır.
2. Borrowing Service istifadəçinin aktivliyini User Service-dən REST ilə yoxlayır, Saga-nı və Kafka mesajını öz bazasında saxlayır.
3. Outbox dispatcher mesajı Kafka-ya göndərir. API dərhal `202 Accepted` və `requestId` qaytarır.
4. Book Service əmri qəbul edir və kitabın mövcud nüsxəsini ayırmağa çalışır. Nüsxə varsa `BookReserved`, yoxdursa `BookReservationFailed` hadisəsi yaradır.
5. Borrowing Service hadisəni emal edib Saga-nı uğurlu və ya rədd edilmiş vəziyyətə keçirir. Uğurlu borclanma 14 günlük müddətlə qeydə alınır.
6. Notification Service `BookBorrowed` və ya `BookReturned` hadisəsini Kafka-dan oxuyur, bildirişi saxlayır və email işini RabbitMQ-ya göndərir. Email Service işi götürüb SMTP ilə məktub göndərir.

Outbox biznes məlumatını və göndəriləcək hadisəni eyni verilənlər bazası transaction-ında saxlayır. Kafka mesajı yenidən çatdıra bildiyindən `Idempotency-Key` və işlənmiş hadisə ID-ləri eyni əməliyyatın təkrar icrasının qarşısını almağa kömək edir.

## Kafka və hadisələr

Kafka kitab götürmə prosesində əmrləri və nəticələri servislər arasında daşıyır. Book Service kitab nüsxəsini ayırır və nəticəni Kafka-ya yazır. Borrowing Service nəticəyə əsasən borclanmanı tamamlayır və ya sorğunu rədd edir.

```mermaid
flowchart LR
    Borrow[Borrowing Service] -->|BookBorrowRequested| Commands[(Kafka commands)]
    Commands --> Book[Book Service]
    Book -->|BookReserved / BookReservationFailed| Results[(Kafka book events)]
    Results --> Borrow
    Borrow -->|BookBorrowed / BookReturned| Events[(Kafka borrowing events)]
    Events --> Notice[Notification Service]
    Notice -->|Email işi| Rabbit[(RabbitMQ)]
    Rabbit --> Email[Email Service]
```

Layihədə istifadə olunan topic-lər

| Topic | Təyinat |
|---|---|
| `library.borrowing.commands.v1` | Borrowing Service-dən Book Service-ə göndərilən əmrlər |
| `library.book.events.v1` | Kitab nüsxəsinin ayrılma nəticəsi |
| `library.borrowing.events.v1` | Kitab götürülməsi və qaytarılması hadisələri |

Topic-lərin konfiqurasiyası `book-service/src/main/resources/application.yml` və `borrowing-service/src/main/resources/application.yml` fayllarındadır. Book və Borrowing servislərinin Kafka listener-lərində emal xətaları üçün retry və `.DLT` topic-lərinə yönləndirmə konfiqurasiyası var.

## RabbitMQ və bildirişlər

Notification Service `library.borrowing.events.v1` Kafka topic-ini consumer kimi oxuyur, bildiriş qeydini `notification_db`-də saxlayır və email işini RabbitMQ exchange-ə göndərir. Email Service həmin növbənin consumer-idir və SMTP vasitəsilə məktubu göndərir.

- Email exchange: `libraflow.email.v1` (routing key: `email.send`)
- Email queue: `libraflow.email.v1.queue`
- Email dead-letter exchange/queue: `libraflow.email.dlx.v1` / `libraflow.email.dlq.v1`

Email Service göndərişi ümumilikdə üç dəfə sınayır. Cəhdlər uğursuz olsa, mesaj DLQ-ya yönləndirilir. SMTP parametrləri `.env` faylındakı `SMTP_*` dəyişənləri ilə verilir. `.env.example`-də nümunə dəyərlər var. Onları real provayder məlumatları ilə əvəz edin. Bildiriş API-sindəki qeyd email işi növbəyə veriləndə `QUEUED` statusu alır. Bu status SMTP çatdırılmasını təsdiqləmir.

## Xətalara davamlılıq

### Circuit Breaker və REST çağırışları

Borrowing Service Resilience4j ilə User Service-ə istifadəçi yoxlamasını, Book Service-ə isə birbaşa nüsxə ayırma və geri qaytarma çağırışlarını qoruyur. Xəta nisbəti həddi keçdikdə Circuit Breaker çağırışları müvəqqəti dayandırır və servis əlçatmazlığı xətası qaytarır.

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Open: Xəta həddi aşılır
    Open --> HalfOpen: 10 saniyə gözləmə
    HalfOpen --> Closed: Sınaq çağırışları uğurludur
    HalfOpen --> Open: Xəta həddi aşılır
```

- Son 10 çağırış üzrə xəta nisbəti izlənir. Ən azı 5 çağırışdan sonra nisbət 50%-ə çatarsa, breaker açılır.
- 10 saniyədən sonra ən çox 3 sınaq çağırışına icazə verilir. Nəticələrə görə breaker bağlanır və ya yenidən açılır.
- Kitabın və ya istifadəçinin tapılmaması kimi biznes xətaları breaker-in xəta hesabına daxil edilmir.
- User Service yoxlamasında müvəqqəti əlçatmazlıq üçün maksimum 3 cəhd və 300 ms gözləmə konfiqurasiya edilib. REST bağlantısı üçün standart vaxt limiti 1 saniyə, oxuma üçün 3 saniyədir.

Parametrlər `borrowing-service/src/main/resources/application.yml` faylındadır. Circuit Breaker-in REST çağırışlarına tətbiqi Kafka üzərindən gedən kitab ayırma addımını əhatə etmir.

Məsələn, User Service cavab vermədikdə Borrowing Service vaxt limitindən sonra çağırışı uğursuz sayır. Xəta həddi keçilərsə, breaker açılır və növbəti çağırışları müvəqqəti rədd edir. Gözləmə müddətindən sonra sınaq çağırışları servisin bərpa olunub-olunmadığını müəyyənləşdirir.

### Outbox, təkrar emal və Saga

- **Outbox** hadisəni biznes dəyişikliyi ilə eyni DB transaction-ında saxlayır. Book və Borrowing servislərində dispatcher göndərilməmiş hadisələri standart olaraq 1 saniyəlik fasilə ilə yoxlayır və Kafka-ya göndərməyə çalışır.
- **Idempotency** eyni `Idempotency-Key` ilə təkrar sorğunun və artıq işlənmiş hadisənin təkrar emalının qarşısını almağa kömək edir. İşlənmiş hadisə ID-ləri Book və Borrowing servislərində saxlanır.
- **Saga** kitab ayırma nəticəsini gözləyir. Borclanma qeydi tamamlana bilməzsə, uyğun kompensasiya yolu ayrılmış nüsxənin geri buraxılmasını tələb edə bilər.
- **Kafka retry və DLT** Book və Borrowing listener-lərində təkrar edilə bilən emal xətaları üçün 1 saniyə fasilə ilə 3 əlavə cəhd edir. Cəhdlər bitəndə mesaj `<topic>.DLT` ünvanına göndərilir. Bəzi xətalar dərhal DLT-yə yönləndirilə bilər.

### Email göndərişinin davamlılığı

Email Service SMTP xətasında eyni işi ümumilikdə 3 dəfə sınayır. İlk cəhddən sonra gözləmə 1 saniyə, növbəti cəhddən əvvəl 2 saniyədir. Uğursuz iş `libraflow.email.dlq.v1` növbəsinə düşür. Səbəb aradan qaldırıldıqdan sonra mesajı yenidən göndərmək üçün operator müdaxiləsi tələb olunur.

SMTP göndərişi ilə mesajın təsdiqi atomik deyil. Göndərişdən dərhal sonra bağlantı kəsilərsə, təkrar çatdırılma eyni məktubun ikinci dəfə göndərilməsinə səbəb ola bilər.

### Sorğu limiti və lokal mühit

API Gateway Redis ilə IP üzrə sorğu limitini tətbiq edir. Hazırkı limit saniyədə 10 sorğu, qısa müddətli tutum isə 20 sorğudur. Lokal Kafka bir broker və replication factor 1 ilə işləyir. Broker dayanarsa, həmin brokerdəki məlumat üçün əlavə replika yoxdur.

## Məlumatların saxlanması

Məlumat bazası olan servislər məlumatlarını ayrı saxlayır.

- User Service → `user_db`
- Book Service → `book_db`
- Borrowing Service → `borrowing_db`
- Notification Service → `notification_db`

Servislər bir-birinin PostgreSQL bazasına birbaşa qoşulmur; REST və ya hadisələr vasitəsilə əlaqə saxlayırlar. Flyway migration-ları cədvəl strukturunu versiyalara uyğun yeniləyir. Docker Compose adlandırılmış volume-lardan istifadə etdiyinə görə `docker compose down` məlumatları saxlayır.

## Tələblər

- Docker Desktop və Docker Compose v2
- `.env` faylında lokal inkişaf üçün credential-lar
- Maven-i kompüterdə işlətmək üçün JDK 21 və Maven 3.9+
- Frontend-i Docker olmadan işlətmək üçün Node.js və npm

## Bütün sistemi işə salmaq

Repo-nun əsas qovluğunda `.env.example` faylını `.env` adı ilə kopyalayın:

```powershell
Copy-Item .env.example .env
```

`.env` faylındakı `replace-...` dəyərlərini lokal mühitiniz üçün dəyişin. `JWT_SECRET` ən azı 32 UTF-8 bayt olmalıdır. PowerShell-də təsadüfi secret yaratmaq nümunəsi:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

İlkin ADMIN hesabı yaratmaq üçün `.env` faylında aşağıdakı dəyişənləri təyin edin. Şifrə ən azı 12 simvol olmalıdır:

```dotenv
APP_BOOTSTRAP_ADMIN_EMAIL=admin@example.com
APP_BOOTSTRAP_ADMIN_PASSWORD=your-private-password
APP_BOOTSTRAP_ADMIN_NAME=Library Administrator
```

Bootstrap yalnız user bazasında ADMIN hesabı olmadıqda işləyir. Bazada artıq ADMIN varsa, bu dəyişənlər həmin hesabın şifrəsini dəyişmir. İlkin ADMIN hesabı yaradıldıqdan sonra bootstrap dəyişənlərini `.env` faylından silə bilərsiniz.

Bütün konteynerləri build edib başladın:

```powershell
docker compose up --build -d
docker compose ps
```

İlk build Java asılılıqlarını və Docker image-lərini endirdiyinə görə bir neçə dəqiqə çəkə bilər. Log-lara baxmaq üçün:

```powershell
docker compose logs -f api-gateway user-service book-service borrowing-service notification-service email-service
```

Sistemi dayandırıb məlumatları saxlamaq üçün:

```powershell
docker compose down
```

Verilənlər bazası, Kafka, RabbitMQ və digər volume məlumatlarını da silmək istədikdə `docker compose down -v` işlədin. Bu əmr volume-lardakı məlumatları daimi olaraq silir.

## API nümunələri

Bütün nümunələr API Gateway (`http://localhost:8080`) üzərindən göndərilir.

### Qeydiyyat və giriş

Qeydiyyat endpoint-i:

```http
POST /api/auth/register
Content-Type: application/json

{
  "fullName": "Ayla Mammadova",
  "email": "ayla@example.com",
  "password": "change-this-password"
}
```

Giriş üçün `POST /api/auth/login` endpoint-indən istifadə edin. Cavabda `accessToken` qaytarılır. Profili `GET /api/users/me` endpoint-indən `Authorization: Bearer <token>` başlığı ilə almaq olar.

### Kitab əlavə etmək və axtarmaq

```http
POST /api/books
Content-Type: application/json

{
  "isbn": "9780132350884",
  "title": "Clean Code",
  "author": "Robert C. Martin",
  "publisher": "Prentice Hall",
  "publishedYear": 2008,
  "category": "Software",
  "totalCopies": 3,
  "availableCopies": 3
}
```

Kitab axtarışı: `GET /api/books?query=Clean&page=0&size=20`.

### Kitab götürmək

`POST /api/borrowings` endpoint-inə JWT və unikal `Idempotency-Key` başlığı göndərin:

```http
POST /api/borrowings
Authorization: Bearer <token>
Idempotency-Key: <unique-value>
Content-Type: application/json

{ "bookId": "<book-uuid>" }
```

`202 Accepted` cavabında qaytarılan `requestId` dəyərinin vəziyyətini `GET /api/borrowings/requests/{requestId}` ilə yoxlayın. Götürülmüş kitabı `POST /api/borrowings/{borrowingId}/return` vasitəsilə qaytarın.

## Əsas endpoint-lər

| Əməliyyat | Endpoint |
|---|---|
| Kitab siyahısı/axtarış | `GET /api/books?query=&page=&size=` |
| Kitab statistikası | `GET /api/books/stats` |
| Mənim götürdüyüm kitablar | `GET /api/borrowings/me?page=&size=` |
| Admin üçün borclanma siyahısı | `GET /api/borrowings?page=&size=` |
| Borclanma statistikası | `GET /api/borrowings/stats` |
| Rezervasiya yaratmaq | `POST /api/reservations` |
| Mənim rezervasiyalarım | `GET /api/reservations/me` |
| Bildiriş siyahısı | `GET /api/notifications/me?page=&size=&unreadOnly=` |
| Oxunmamış bildirişlərin sayı | `GET /api/notifications/unread-count` |
| Dövriyyə hesabatı | `GET /api/reports/circulation?from=YYYY-MM-DD&to=YYYY-MM-DD` |

Hansı endpoint-lərin autentifikasiya və admin rolu tələb etməsini controller-lərin təhlükəsizlik konfiqurasiyası müəyyən edir. Özünü qeydiyyatdan keçirən hesab `USER` rolunu alır. İstifadəçilərin idarə edilməsi, ümumi borclanma siyahısı, hesabatlar və admin rezervasiya əməliyyatları `ADMIN` rolu tələb edir.

## Monitorinq alətləri

| Alət | Ünvan |
|---|---|
| Frontend | [http://localhost:5173](http://localhost:5173) |
| Kafka UI | [http://localhost:8086](http://localhost:8086) |
| RabbitMQ Management | [http://localhost:15672](http://localhost:15672) |
| Zipkin | [http://localhost:9411](http://localhost:9411) |
| Prometheus | [http://localhost:9090](http://localhost:9090) |
| Grafana | [http://localhost:3000](http://localhost:3000) |

Hər servis `/actuator/health` və `/actuator/prometheus` endpoint-lərini təqdim edir. Prometheus beş backend servisindən hər 15 saniyədə metrik toplayır. Micrometer tracing məlumatlarını Zipkin-ə göndərir.

## Testlər və build

Bütün Maven modullarının testləri:

```powershell
mvn -B test
```

Testləri işlətmədən backend JAR-larını yaratmaq:

```powershell
mvn -B -DskipTests package
```

Frontend build-ini lokalda işlətmək:

```powershell
cd frontend
npm install
npm run build
```

Frontend development serverini başlatmaq:

```powershell
npm run dev
```

## Repo strukturu

```text
api-gateway/          Gateway və rate limit
user-service/         Giriş, istifadəçi hesabları və JWT
book-service/         Kataloq və kitab nüsxələri
borrowing-service/    Borclanma, qaytarma, rezervasiya, Saga və Outbox
notification-service/ Kafka consumer, RabbitMQ producer və bildiriş API-si
email-service/        RabbitMQ consumer və SMTP e-poçt göndərişi
frontend/             React + TypeScript interfeysi
infra/                Prometheus və Grafana konfiqurasiyası
docker-compose.yml    Lokal sistemin ümumi konfiqurasiyası
```

## Mövcud məhdudiyyətlər

- SMTP provayderinin əlçatanlığı və konfiqurasiyası email göndərişinə təsir edir; uğursuz mesajlar email DLQ-da qalır.
- Kitab və borclanma məlumatları filiallar üzrə ayrıca inventar modelinə malik deyil; hesabatlar bütün kitabxana şəbəkəsi üzrə hazırlanır.
- Docker Compose-dəki Kafka bir broker və replication factor 1 ilə qurulmuş inkişaf mühitidir.
- REST API üçün Swagger/OpenAPI UI konfiqurasiya edilməyib.

Compose konfiqurasiyası lokal inkişaf və tədris üçündür. Production mühitində secret idarəetməsi, TLS, şəbəkə məhdudiyyətləri, çox brokerli Kafka və real e-poçt provider-i tələb olunur.
