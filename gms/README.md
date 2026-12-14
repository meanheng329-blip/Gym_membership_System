# Gym Membership System (GMS)

Desktop gym management app — Java Swing + FlatLaf + MigLayout + Ikonli, MySQL over JDBC, DAO/POJO architecture.

## Requirements

- JDK 17 or newer
- MySQL 8.x
- IntelliJ IDEA

## Dependencies (manual JARs)

Download these and add them via **File → Project Structure → Libraries → + → Java**:

| Library | JAR |
|---|---|
| FlatLaf | `flatlaf-3.4.jar` |
| MigLayout | `miglayout-swing-11.3.jar`, `miglayout-core-11.3.jar` |
| Ikonli | `ikonli-swing-12.3.1.jar`, `ikonli-core-12.3.1.jar`, `ikonli-fontawesome5-pack-12.3.1.jar` |
| MySQL driver | `mysql-connector-j-8.4.0.jar` |

In IntelliJ, mark `src` as the **Sources Root** (right-click → Mark Directory as → Sources Root).

## Database setup

1. Run `schema.sql` in MySQL Workbench, or from a terminal:
   `mysql -u root -p < schema.sql`
   It creates the `gms` database, all nine tables, and seeds three plans, one member,
   two trainers and two classes.
2. Run `com.gms.util.PasswordUtil` (it has a `main`) and paste the two printed hashes over
   `REPLACE_ME_ADMIN` and `REPLACE_ME_MEMBER` in the `user_account` insert at the bottom of
   `schema.sql`, then run that insert.

## Configure the connection

Edit `src/com/gms/db/DBConnection.java`:

```java
private static final String URL =
    "jdbc:mysql://localhost:3306/gms?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
private static final String USER = "root";
private static final String PASSWORD = "your_password";
```

## Run

Run `com.gms.Main`. Default logins:

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN — full access |
| `dara` | `member123` | MEMBER — self-service portal |

Create STAFF or TRAINER accounts with `UserAccountDAO.create(...)`.

## Roles

| Feature | Admin | Staff | Trainer | Member |
|---|---|---|---|---|
| Members list | yes | yes | yes | — |
| Add/edit member | yes | yes | — | — |
| Delete member | yes | — | — | — |
| Memberships & renewal | yes | yes | view | — |
| Payments | yes | yes | — | — |
| Mark refunded | yes | — | — | — |
| Classes | yes | yes | view | — |
| Trainers | yes | — | — | — |
| Attendance | yes | yes | yes | — |
| Own profile portal | — | — | — | yes |

## Architecture notes

- **No SQL in UI code** — every query lives in a DAO, all via `PreparedStatement`.
- **One shared connection** — `DBConnection.get()` returns a validated singleton, reopening if dropped.
- **Expiry** — `DashboardDAO.expireOverdueMemberships()` runs on every dashboard load: memberships past
  `end_date` flip to EXPIRED, and members with no remaining active membership follow.
- **Renewal** — transactional: the old membership closes and the new one starts the day after it ended
  (or today if it already lapsed), so there is no gap or overlap.
- **Booking** — capacity is checked inside a `SELECT ... FOR UPDATE` transaction, so a class cannot be
  overbooked by two concurrent staff.
- **Threading** — every table load runs on a `SwingWorker`, so the UI never blocks on the database.
- **Dates** — `yyyy-MM-dd` for dates, `yyyy-MM-dd HH:mm` for class schedules.

## Package layout

```
com.gms
├── model       Member, Plan, Membership, Payment, Trainer, GymClass, Booking, Attendance, UserAccount
├── dao         one DAO per entity + DashboardDAO for aggregates
├── db          DBConnection
├── session     Session singleton (logged-in user + role checks)
├── util        PasswordUtil (SHA-256 + per-user salt)
├── ui
│   ├── auth        LoginFrame
│   ├── dashboard   MainDashboardFrame, MemberPortalFrame
│   ├── member      MemberListPanel, MemberFormPanel
│   ├── membership  MembershipPanel, MembershipFormPanel
│   ├── payment     PaymentPanel, PaymentFormPanel
│   ├── trainer     TrainerPanel
│   ├── gymclass    ClassSchedulePanel
│   ├── attendance  AttendancePanel
│   └── components  StatCard, StatusBadge, SidebarButton, CapacityCell
│   Theme.java, UiUtils.java
└── Main.java
```

## Troubleshooting

- **`No suitable driver`** — the MySQL JAR is not on the classpath.
- **`Public Key Retrieval is not allowed`** — keep `allowPublicKeyRetrieval=true` in the JDBC URL.
- **Login always fails** — the seeded `REPLACE_ME` hashes were not replaced.
- **Icons missing** — the FontAwesome pack JAR is needed alongside `ikonli-swing` and `ikonli-core`.
- **Blank window / layout errors** — both MigLayout JARs (swing *and* core) must be present.

## Possible next steps

- A "My classes" booking tab in the member portal (`BookingDAO.findByMember` is already there for it).
- CSV export on the payments table for reporting.
- A dark-mode toggle using `FlatDarkLaf.setup()`.
