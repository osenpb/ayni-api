<p align="center">
  <img src="docs/logo.png" alt="Ayni" width="220">
</p>

# Ayni · Reservation API

REST API behind Ayni, a hotel reservation platform for affiliated hotels across Peru. It handles authentication, availability, bookings, payments and the admin back office.

## Highlights

- **Availability-safe bookings** – room locking and overlap checks over half-open date ranges; unpaid bookings expire automatically.
- **Payments** – Mercado Pago checkout; a booking is confirmed only when the approved payment matches its total.
- **Admin cancellations** – hotels cancel with a mandatory reason, stored on the booking and emailed to the guest.
- **Security** – JWT authentication, role-based access (`SUPERADMIN`, `VISITANTE`, `USER`), password recovery by email. A public read-only demo account can browse the admin panel (guest personal data is masked).
- **Dashboard** – bookings, revenue and occupancy statistics.

## Stack

Java 21 · Spring Boot 3 · Spring Security (JWT) · Spring Data JPA · MySQL · Maven · Docker

## Structure

```
auth/        Clean Architecture: domain, application, infrastructure
core/        Feature modules: reserva, hotel, habitacion, departamento, payment, dashboard…
shared/      Exceptions, helpers and common DTOs
```

## Run it locally

```bash
export DB_URL=jdbc:mysql://localhost:3306/dawiapp DB_USERNAME=root DB_PASSWORD=mysql
export JWT_SECRET=<at least 32 characters>
export SUPERADMIN_EMAIL=<owner email> SUPERADMIN_PASSWORD=<strong password>   # created on first start
export MP_ACCESS_TOKEN=<Mercado Pago test token>   # optional, only for payments
./mvnw spring-boot:run
```

The read-only demo account is `visitante@ayni.demo` (password via `DEMO_VISITANTE_PASSWORD`, disable with `DEMO_VISITANTE_ACTIVO=false`).
Without SMTP configured (`spring.mail.host`), emails are written to the log instead of being sent.
Tests: `./mvnw test`

## Frontend

[f_ayni_sistema_reservas](https://github.com/osenpb/f_ayni_sistema_reservas)

---

© 2026 Ayni · Copyright by Osen
