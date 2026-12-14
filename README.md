# Social Network Application (JavaFX & PostgreSQL)

A desktop social network management application built in **Java** with **JavaFX**, **PostgreSQL**, **Gradle**, and **JUnit 5 / Mockito**. Developed as part of the *Advanced Programming Methods (MAP)* course, the project demonstrates layered MVC architecture, reactive UI data binding, design patterns, Java Streams analytics, and unit testing.

---

## Screenshots

### Main Dashboard (Users, Friends & Friend Requests)
![Main Dashboard](docs/images/main-view.png)

### Analytical Reports — Friend Suggestions (R3)
![Friend Suggestions](docs/images/friend-suggestions.png)

### Analytical Reports — Network Statistics (R4)
![Network Statistics](docs/images/reports-statistics.png)

---

## Features

* **User Management (CRUD & Pagination):**
  * View registered users in a paginated `TableView` (`Previous` / `Next` navigation).
  * Add, edit, and delete users via modal dialogs (`EditUserView.fxml`) with typed validation and confirmation pop-ups (`MessageAlert`).
* **Friendships & Friend Requests:**
  * Send friend requests to other users with business-rule validation (prevents self-requests, duplicate `PENDING` requests in either direction, and requests between existing friends).
  * View incoming friend requests (`PENDING`, `APPROVED`, `REJECTED`), accept or reject pending requests, and remove active friendships.
  * Cascading database deletes (`ON DELETE CASCADE`) keep friendships and requests consistent when a user is removed.
* **Analytical Reports (`ReportsView.fxml`):**
  * **R1 — Activity History:** Chronological timeline of newly formed friendships and sent/received friend requests within a user-selected date interval (`DatePicker`).
  * **R2 — Top N Users:** Ranking of the top $N$ users (`Spinner`) by total friend count, with alphabetical tie-breaking.
  * **R3 — Friend Suggestions:** Mutual-friend recommendations (friends-of-friends not yet connected) sorted descending by mutual friend count.
  * **R4 — Network Statistics:** Visual breakdown of friend requests by status (`PieChart`) and new friendships created per month (`BarChart`).
* **Custom Lagoona Blue UI Theme:**
  * Styled with custom JavaFX stylesheets (`style.css` and `reports.css`) featuring an ocean-teal, aqua, golden-yellow, and coral-pink color palette.

---
## Screenshots

### Main Dashboard (Users, Friends & Friend Requests)
![Main Dashboard](docs/images/main-view.png)

### Analytical Reports — Friend Suggestions (R3)
![Friend Suggestions](docs/images/friend-suggestions.png)

### Analytical Reports — Network Statistics (R4)
![Network Statistics](docs/images/reports-statistics.png)

## Architecture & Design Patterns

The application follows a clean, layered architecture:

```text
src/
├── main/
│   ├── java/
│   │   ├── app/              # StartApplication (JavaFX entry point)
│   │   ├── domain/           # Entities (User, Friendship, FriendRequest), Validators, Exceptions
│   │   │   └── reports/      # Immutable Java records (ActivityEntry, UserStat, FriendSuggestion, NetworkStats)
│   │   ├── Repository/       # Generic Repository interface, PostgreSQL DB repositories, RepositoryFactory
│   │   ├── Service/          # UserService, FriendshipService, FriendRequestService, ReportService
│   │   ├── ui/controller/    # MainController, EditUserController, ReportsController, MessageAlert
│   │   ├── util/paging/      # Page & Pageable abstractions
│   │   └── utils/observer/   # Observer, Observable, EntityChangeEvent
│   └── resources/            # FXML layouts (MainView, EditUserView, ReportsView) & CSS themes
└── test/
    └── java/
        └── Service/          # JUnit 5 + Mockito unit tests (FriendRequestServiceTest)
```

### Key Design Patterns Used
* **MVC & Reactive Data Binding:** `TableView` controls are bound to `ObservableList` models via `CellValueFactory`, separating raw data from presentation.
* **Observer Pattern:** Services implement `Observable<EntityChangeEvent>` and notify `MainController` (`Observer<EntityChangeEvent>`) whenever entities are created, updated, or deleted, triggering automatic UI refreshes.
* **Factory Pattern:** `RepositoryFactory` instantiates PostgreSQL-backed repositories configured via `config.properties`.
* **Java Streams & Records:** `ReportService` computes all reports using functional stream pipelines (`groupingBy`, `flatMap`, `sorted`, `limit`, `collect`) and returns immutable Java `record` DTOs.

---

## Prerequisites & Setup

* **Java JDK 21+** (with JavaFX support)
* **PostgreSQL 14+**
* **Gradle** (via included `./gradlew` wrapper)

### 1. Database Configuration
Create a PostgreSQL database (e.g., `social_network`) with the required tables (`users`, `friendships`, `friend_requests`) and configure `src/config.properties` locally:

```properties
db.url=jdbc:postgresql://localhost:5432/social_network
db.username=postgres
db.password=your_password
page.size=5
```

### 2. Running the Application
```bash
./gradlew run
```

### 3. Running Unit Tests
Unit tests for `FriendRequestService` use **JUnit 5** and **Mockito** without requiring a live database connection:
```bash
./gradlew test
```

### 4. Generating Javadoc
To generate the HTML API documentation in IntelliJ IDEA:
1. Navigate to **Tools → Generate JavaDoc...**
2. Select the project scope and output directory, then click **Generate**.
