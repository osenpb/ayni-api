<p align="center">
  <img src="docs/logo.png" alt="Ayni" width="220">
</p>

<h1 align="center">Ayni · Reservation API</h1>

<p align="center">
  The engine behind <a href="https://github.com/osenpb/ayni-web">Ayni</a>, a hotel reservation platform for affiliated hotels across Peru.
</p>

![Admin dashboard powered by the API](docs/screenshots/admin-dashboard.jpg)

## What it guarantees

- **No double bookings** – room locking and overlap checks over half-open date ranges.
- **No rooms held forever** – bookings left unpaid expire automatically (30 minutes by default).
- **Confirmed means paid** – a booking is confirmed only when the approved Mercado Pago payment matches its total.
- **Accountable cancellations** – hotels must give a reason, which is stored on the booking and emailed to the guest.
- **Guest privacy** – a public read-only demo account can browse the admin panel with personal data masked.

![Reservation management with masked guest data](docs/screenshots/admin-reservas.jpg)

<sub>Screenshots use fictitious demo data.</sub>

## What it covers

| Area | Capabilities |
| --- | --- |
| Accounts | Sign-up, JWT sign-in, password recovery by email, `SUPERADMIN` / `VISITANTE` / `USER` roles |
| Catalog | Destinations, hotels, room types and rooms |
| Booking | Availability, creating, changing and cancelling reservations |
| Payments | Mercado Pago checkout and webhook |
| Back office | Bookings, revenue and hotel statistics, user management, contact messages |

The web app lives in [ayni-web](https://github.com/osenpb/ayni-web).

## Run it locally

You need Java 21 and MySQL 8. Every variable is listed in [`.env.example`](.env.example); export the ones you want to change (the file is not loaded automatically).

```bash
export DB_URL="jdbc:mysql://localhost:3306/dawiapp" DB_USERNAME=root DB_PASSWORD=mysql
export JWT_SECRET=<at least 32 characters>
export SUPERADMIN_EMAIL=<owner email> SUPERADMIN_PASSWORD=<strong password>   # created on first start
export MP_ACCESS_TOKEN=<Mercado Pago test token>   # optional, only for payments
./mvnw spring-boot:run                             # http://localhost:8080
```

Sample destinations, hotels and rooms are loaded on startup.

- The read-only demo account is `visitante@ayni.demo` (password via `DEMO_VISITANTE_PASSWORD`, disable with `DEMO_VISITANTE_ACTIVO=false`).
- Without SMTP configured (`spring.mail.host`), emails are written to the log instead of being sent.
- Tests: `./mvnw test`

## Stack

Java 21 · Spring Boot 3 · Spring Security (JWT) · Spring Data JPA · MySQL · Maven · Docker

```
auth/        Clean Architecture: domain, application, infrastructure
core/        Feature modules: reserva, hotel, habitacion, departamento, payment, dashboard…
shared/      Exceptions, helpers and common DTOs
```

---

© 2026 Ayni · Copyright by Osen
