# ExpenseFlow

**Full-Stack AI-Powered Expense Tracking, Budgeting & Family Finance Platform**

ExpenseFlow is a three-tier full-stack personal and household finance application built with **Spring Boot (Java 25)**, **React 18 + Vite + Tailwind CSS**, **MySQL**, and a **Python/Flask scikit-learn ML microservice**. It lets users track daily expenses across custom and preset categories, enforce monthly category budgets with live utilization tracking, collaborate in shared family workspaces via invite codes, export monthly PDF reports, and forecast future spending using an automated multi-model regression competition.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend API** | Java 25, Spring Boot 4.2.1, Spring WebMVC, Spring Data JPA (Hibernate), Spring Security Crypto (BCrypt), `HttpSession`, `RestClient` |
| **Database** | MySQL (`expenseflow_java`), `mysql-connector-j` |
| **Frontend UI** | React 18, Vite 4, React Router DOM 6, Tailwind CSS 3, Axios, Chart.js 4 (`react-chartjs-2`), Lucide React |
| **Reporting** | `jsPDF` + `jspdf-autotable` (client-side monthly PDF reports) |
| **ML Microservice** | Python 3, Flask, Flask-CORS, NumPy, scikit-learn (`LinearRegression`, `HuberRegressor`, `PolynomialFeatures`) |
| **Build & Tooling** | Maven Wrapper (`mvnw` / `mvnw.cmd`), npm, ESLint, PostCSS, Autoprefixer |

---

## Architecture

```mermaid
flowchart LR
    User["User Browser"] --> FE["React + Vite Frontend (:5173)"]
    FE -->|"/api proxy (cookies / HttpSession)"| BE["Spring Boot API (:8080)"]
    BE -->|"Spring Data JPA"| DB[("MySQL (:3306)\nexpenseflow_java")]
    BE -->|"POST /predict"| ML["Flask ML Service (:5001)\nscikit-learn"]
```

- **Dev Proxy & Sessions:** Vite proxies all `/api` requests from `http://localhost:5173` to `http://localhost:8080`. Axios sends `withCredentials: true`, keeping session cookies seamless across routes.
- **Auth Guard:** All non-auth backend routes call `SessionUtil.userId(session)`, returning `401 Unauthorized` if no valid session exists.
- **Startup Seeding:** `DataSeeder` (`CommandLineRunner`) idempotently seeds 8 default categories on startup (`Food`, `Transport`, `Shopping`, `Bills`, `Health`, `Entertainment`, `Education`, `Other`).
- **ML Integration:** `AnalysisController` aggregates monthly spending totals via JPQL and sends historical data to the Flask microservice on port `5001`, which runs model selection and returns predictions, confidence, range, 3-month projections, and insights.

---

## Key Features

### Authentication & Session Management
- User registration with unique email/username validation and **BCrypt** password hashing (`AuthController`).
- Session-based login, logout (session invalidation), and auth status check (`/api/auth/check`).
- Protected React routes (`ProtectedRoute`) that redirect unauthenticated users to `/login`.

### Expense & Category Management
- Full CRUD for expenses: amount (`BigDecimal` precision), date, payment mode (`Cash`, `UPI`, `Card`, `Bank Transfer`), category, and notes.
- 8 preset categories seeded automatically on boot, plus user-defined custom categories with case-insensitive duplicate checking.
- Searchable, responsive Transaction Log with desktop table view and mobile card layout.
- One-click **Export PDF** report for the current month including line items, totals, transaction count, and average spend per transaction (`jsPDF` + `jspdf-autotable`).

### Monthly Budgets & Live Tracking
- Upsert monthly spending limits per category (`/api/budgets`).
- Real-time calculation of amount spent vs. limit using JPQL sum queries.
- Visual status indicators (`Target Normal`, warning highlight above 80%, `Limit Violated` when exceeded) and remaining liquidity readout.

### Analytics & ML Spending Forecasts
- **Dashboard:** Active month vs. previous month spending, top outflow category, dynamic comparison insight, interactive Category Pie Chart, and Monthly Comparison Bar Chart.
- **Analytics Page:** Historical monthly spending trend line chart, 3-month probabilistic forecast chart, estimated low/high range (`±8%`), confidence score (`R²`), and winning model badge.

### Family Shared Workspaces
- Create a family group and receive a unique 8-character uppercase **invite code** (creator assigned `Admin` role).
- Join an existing family with an invite code (`Member` role) — enforces single-family membership per user.
- View all household members (role, email, avatar initial) and a collaborative spending ledger attributed by member (`spent_by`).

---

## How the ML Forecasting Service Works

Located in `ml-service/app.py`, the Flask microservice exposes `POST /predict` on port `5001`:

1. **Baseline Fallback (`< 4` months of history):** Returns the historical mean with `confidence: 0.1`, a `±10%` band, and `model_used: "Baseline"`.
2. **Feature Engineering:** Each month is represented by:
   - Sequential time index `i`
   - Circular month encoding `sin(2π(m - 1)/12)` and `cos(2π(m - 1)/12)` so December and January remain adjacent
   - 3-month rolling momentum (mean of current and prior 2 months)
3. **Sequential Model Competition:** Holds out the last 2 months for validation and evaluates three scikit-learn models by Mean Squared Error (MSE):
   - `huber` — `HuberRegressor(epsilon=1.35, max_iter=1000)` (robust to outlier months)
   - `linear` — `LinearRegression()`
   - `poly` — Degree-2 `PolynomialFeatures` + `LinearRegression()`
4. **Final Fit & Output:** Retrains the lowest-MSE model on all historical points and returns:
   - `prediction` (next month estimate, clamped ≥ 0)
   - `confidence` (R² score clamped to `[0, 1]`)
   - `model_used` (`"huber"`, `"linear"`, `"poly"`, or `"Baseline"`)
   - `range` (`min`: `0.92 × pred`, `max`: `1.08 × pred`)
   - `forecast` (3-month projection stepping by `+2%`)
   - `insight` (dynamic message when projected change exceeds `+25%` or drops below `-15%`)

---

## Project Structure

```text
expenseflow-java/
├── pom.xml                                  # Maven config (Java 25, Spring Boot 4.2.1)
├── mvnw / mvnw.cmd                          # Maven Wrapper scripts
├── src/
│   ├── main/
│   │   ├── java/com/thalha/expenseflow/
│   │   │   ├── ExpenseflowApplication.java  # Spring Boot entry point
│   │   │   ├── config/
│   │   │   │   └── DataSeeder.java          # Seeds 8 default categories on startup
│   │   │   ├── controller/
│   │   │   │   ├── AuthController.java      # Register, login, logout, session check
│   │   │   │   ├── ExpenseController.java   # Expense CRUD
│   │   │   │   ├── CategoryController.java  # Preset & custom categories
│   │   │   │   ├── BudgetController.java    # Monthly budget upsert & spent tracking
│   │   │   │   ├── AnalysisController.java  # Summary, trends, ML proxy (/predict)
│   │   │   │   └── FamilyController.java    # Family groups, invite codes, shared feed
│   │   │   ├── entity/
│   │   │   │   ├── User.java
│   │   │   │   ├── Category.java
│   │   │   │   ├── Expense.java
│   │   │   │   ├── Budget.java
│   │   │   │   ├── Family.java
│   │   │   │   └── FamilyMember.java
│   │   │   ├── repository/                  # Spring Data JPA + custom JPQL queries
│   │   │   └── util/
│   │   │       └── SessionUtil.java         # Session validation helper (401 guard)
│   │   └── resources/
│   │       └── application.properties       # DB URL, username, ${DB_PASSWORD}, JPA config
│   └── test/java/com/thalha/expenseflow/
│       └── ExpenseflowApplicationTests.java
├── frontend/
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js                       # Port 5173 + /api proxy to :8080
│   ├── tailwind.config.js
│   ├── postcss.config.js
│   └── src/
│       ├── main.jsx                         # BrowserRouter + axios withCredentials
│       ├── App.jsx                          # Routes & ProtectedRoute guard
│       ├── index.css                        # Tailwind + custom component utilities
│       ├── components/
│       │   └── Navbar.jsx                   # Responsive nav bar & mobile drawer
│       ├── context/
│       │   ├── AuthContext.jsx              # Global auth state
│       │   └── SnackbarContext.jsx          # Toast notifications
│       ├── services/
│       │   └── reportService.js             # Monthly PDF report generator (jsPDF)
│       └── pages/
│           ├── LandingPage.jsx
│           ├── LoginPage.jsx
│           ├── RegisterPage.jsx
│           ├── Dashboard.jsx
│           ├── ExpenseListPage.jsx
│           ├── AddExpensePage.jsx
│           ├── AnalyticsPage.jsx
│           ├── BudgetPage.jsx
│           └── FamilyPage.jsx
└── ml-service/
    ├── app.py                               # Flask API (:5001) + scikit-learn pipeline
    └── requirements.txt                     # flask, flask-cors, numpy, scikit-learn
```

---

## REST API Reference

All endpoints except `/api/auth/register`, `/api/auth/login`, `/api/auth/logout`, and `/api/auth/check` require an active authenticated session cookie (`401 Unauthorized` otherwise).

### Authentication (`/api/auth`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user (`username`, `email`, `password`) |
| `POST` | `/api/auth/login` | Authenticate user and initialize `HttpSession` |
| `POST` | `/api/auth/logout` | Invalidate the current session |
| `GET` | `/api/auth/check` | Return `{ isAuthenticated, user? }` |

### Expenses (`/api/expenses`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/expenses` | List current user's expenses (newest first) |
| `POST` | `/api/expenses` | Create expense (`amount`, `category_id`, `expense_date`, `payment_mode`, `notes`) |
| `PUT` | `/api/expenses/{id}` | Update an existing expense owned by the user |
| `DELETE` | `/api/expenses/{id}` | Delete an expense owned by the user |

### Categories (`/api/categories`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/categories` | Fetch all preset categories plus the user's custom categories |
| `POST` | `/api/categories` | Add a custom category (`name`, duplicate-checked case-insensitively) |

### Budgets (`/api/budgets`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/budgets?month={1-12}&year={YYYY}` | Fetch budgets with computed `spent` totals |
| `POST` | `/api/budgets` | Create or update a category budget (`category_id`, `amount`, `month`, `year`) |

### Analysis & ML (`/api/analysis`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/analysis/summary` | Current/previous month totals, category breakdown, highest category, insight |
| `GET` | `/api/analysis/trends` | Monthly spending totals grouped by year and month |
| `GET` | `/api/analysis/predict` | Proxies monthly totals to Flask ML service (`:5001/predict`) for forecast |

### Family (`/api/family`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/family/create` | Create a family workspace and generate an 8-char `inviteCode` |
| `POST` | `/api/family/join` | Join an existing family using `{ inviteCode }` |
| `GET` | `/api/family/details` | Get membership status, family info, invite code, and member list |
| `GET` | `/api/family/expenses` | List expenses across all members of the user's family |

### ML Microservice (`http://localhost:5001`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/predict` | Accepts `{ "historical": [{ "year": 2026, "month": 10, "total": 12500 }] }` and returns prediction, confidence, model, range, 3-month forecast, and insight |

---

## Database Schema Overview

Hibernate manages the schema automatically (`spring.jpa.hibernate.ddl-auto=update`) in the `expenseflow_java` MySQL database:

- **`users`**: `id` (PK), `username`, `email` (unique), `password` (BCrypt hash)
- **`category`**: `id` (PK), `name`, `preset` (boolean), `user_id` (`NULL` for system presets)
- **`expense`**: `id` (PK), `amount`, `expense_date`, `payment_mode`, `notes`, `category_id` (FK), `user_id` (FK)
- **`budget`**: `id` (PK), `amount`, `budget_month`, `budget_year`, `category_id` (FK), `user_id` (FK)
- **`family`**: `id` (PK), `name`, `admin_id`, `invite_code`
- **`family_member`**: `id` (PK), `family_id`, `user_id`, `role`, `joined_at`

---

## Getting Started (Local Setup)

### Prerequisites
- **Java JDK 25**
- **Node.js 18+** and **npm**
- **Python 3.9+** and **pip**
- **MySQL 8.0+** running locally on port `3306`

### 1. Clone the Repository
```bash
git clone https://github.com/mohamedthalha-m/expenseflow-java.git
cd expenseflow-java
```

### 2. Create the MySQL Database
```sql
CREATE DATABASE expenseflow_java;
```

### 3. Configure & Run the Spring Boot Backend (`:8080`)

No secrets are hardcoded — set the `DB_PASSWORD` environment variable before starting the backend:

**Windows (PowerShell):**
```powershell
$env:DB_PASSWORD="your_mysql_root_password"
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
export DB_PASSWORD="your_mysql_root_password"
./mvnw spring-boot:run
```

> Configuration lives in `src/main/resources/application.properties`:
> - `spring.datasource.url=jdbc:mysql://localhost:3306/expenseflow_java`
> - `spring.datasource.username=root`
> - `spring.datasource.password=${DB_PASSWORD}`

### 4. Start the Python ML Microservice (`:5001`)

Open a second terminal:

```bash
cd ml-service
python -m venv .venv
```

Activate the virtual environment:
- **Windows (PowerShell):** `.\.venv\Scripts\Activate.ps1`
- **macOS / Linux:** `source .venv/bin/activate`

Install dependencies and launch:
```bash
pip install -r requirements.txt
python app.py
```

### 5. Start the React Frontend (`:5173`)

Open a third terminal:

```bash
cd frontend
npm install
npm run dev
```

Visit **http://localhost:5173** in your browser. Register an account, log in, and start tracking expenses!

---

## Environment Variables

| Variable | Service | Required | Description |
| :--- | :--- | :--- | :--- |
| `DB_PASSWORD` | Spring Boot Backend | Yes | Password for MySQL user `root` (`expenseflow_java`) |

---

## Build & Verification

```bash
# Backend build & tests (requires DB_PASSWORD and running MySQL for contextLoads)
./mvnw test

# Frontend production build
cd frontend
npm run build
```

---

## Roadmap & Future Enhancements

- Add category-level editing/deletion and expense date-range/payment-mode filters in the UI.
- Support shared family budgets and admin member management (remove/leave family).
- Return `username` in `/api/analysis/summary` so the dashboard greeting personalizes automatically.
- Externalize the ML service URL (`http://localhost:5001/predict`) into `application.properties` and add graceful fallback when the ML service is offline.
- Add `Dockerfile` / `docker-compose.yml` for one-command orchestration of MySQL, backend, ML service, and frontend.
- Add automated unit and integration tests for controllers and the Flask `/predict` pipeline.
- Add a favicon asset (`frontend/public/vite.svg`) and GitHub Actions CI workflow.

---

## Author

**Mohamed Thalha M** — [@mohamedthalha-m](https://github.com/mohamedthalha-m)
