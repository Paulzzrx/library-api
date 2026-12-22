# Library API

[![CI](https://github.com/Paulzzrx/library-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Paulzzrx/library-api/actions/workflows/ci.yml)

A REST API for a small library: register **books** and **members**, **borrow** and **return** books,
list **active** and **overdue** loans and calculate a **late fee** on return.

Built with Java 21 and Spring Boot 3 using a classic, easy-to-read layered structure
(controller → service → repository).

## Features

- CRUD for books (title, author, unique ISBN, year, total / available copies)
- CRUD for members (name, unique email)
- Borrow a book and return it
- List all, active and overdue loans
- Late fee calculated when a book is returned
- Request validation with Bean Validation and clear JSON error messages
- Interactive documentation with Swagger UI
- H2 in-memory database with sample data, so it runs with zero setup

## Business rules

| Rule | Where |
| --- | --- |
| A book can only be borrowed if it has an available copy | `LoanService.borrow` |
| A member can have at most **3 active loans** | `LoanService.borrow` |
| The due date is the loan date **+ 14 days** | `LoanService.borrow` |
| Late fee is **R$ 1.00 per day** after the due date (zero if on time) | `LoanService.calculateLateFee` |
| A loan cannot be returned twice | `LoanService.returnBook` |
| A loan is **overdue** when it is not returned and today is after the due date | `Loan.isOverdue` |
| ISBN and email must be unique | `BookService`, `MemberService` |
| `totalCopies` cannot be set below the number of copies on loan | `BookService.update` |
| Books and members with loan history cannot be deleted | `BookService.delete`, `MemberService.delete` |

## Tech stack

- Java 21
- Spring Boot 3.5 (Web, Data JPA, Validation)
- H2 (default) / PostgreSQL (optional profile)
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito, AssertJ, MockMvc
- Maven (wrapper included) and GitHub Actions

## How to run

Requirements: **JDK 21** (for example [Eclipse Temurin](https://adoptium.net/)). Maven is not needed, the wrapper downloads it.

```bash
./mvnw spring-boot:run          # Linux / macOS / Git Bash
mvnw.cmd spring-boot:run        # Windows cmd / PowerShell
```

The API starts on `http://localhost:8080`. To use another port:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

| What | URL |
| --- | --- |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| H2 console | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:librarydb`, user `sa`, empty password) |

Sample data from `src/main/resources/data.sql` is loaded on startup: 4 books, 3 members,
1 active loan and 1 overdue loan.

### Optional: PostgreSQL

```bash
export DB_URL=jdbc:postgresql://localhost:5432/library
export DB_USERNAME=postgres
export DB_PASSWORD=your-password
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

The settings are in `application-postgres.properties`. Credentials come only from environment variables.

## Endpoints

| Method | Path | Description | Success |
| --- | --- | --- | --- |
| GET | `/api/books` | List books | 200 |
| GET | `/api/books/{id}` | Get a book | 200 |
| POST | `/api/books` | Create a book | 201 |
| PUT | `/api/books/{id}` | Update a book | 200 |
| DELETE | `/api/books/{id}` | Delete a book | 204 |
| GET | `/api/members` | List members | 200 |
| GET | `/api/members/{id}` | Get a member | 200 |
| POST | `/api/members` | Create a member | 201 |
| PUT | `/api/members/{id}` | Update a member | 200 |
| DELETE | `/api/members/{id}` | Delete a member | 204 |
| GET | `/api/loans` | List all loans | 200 |
| GET | `/api/loans/active` | Loans not returned yet | 200 |
| GET | `/api/loans/overdue` | Active loans past the due date | 200 |
| GET | `/api/loans/{id}` | Get a loan | 200 |
| POST | `/api/loans` | Borrow a book | 201 |
| POST | `/api/loans/{id}/return` | Return a book (shows the late fee) | 200 |

Error status codes: **400** invalid input, **404** not found, **409** business rule broken
(duplicate ISBN/email, no copies, loan limit, already returned).

Error body example:

```json
{
  "timestamp": "2026-12-17T10:15:30",
  "status": 409,
  "error": "Conflict",
  "message": "Member already has 3 active loans",
  "details": []
}
```

## Example requests

```bash
# Create a book
curl -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Refactoring","author":"Martin Fowler","isbn":"9780134757599","year":2018,"totalCopies":2}'

# Create a member
curl -X POST http://localhost:8080/api/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Diego Alves","email":"diego.alves@example.com"}'

# Borrow a book
curl -X POST http://localhost:8080/api/loans \
  -H "Content-Type: application/json" \
  -d '{"bookId":5,"memberId":4}'

# List overdue loans
curl http://localhost:8080/api/loans/overdue

# Return the seeded overdue loan (shows lateFee)
curl -X POST http://localhost:8080/api/loans/2/return
```

## Folder structure

```
src/main/java/io/github/paulzzrx/libraryapi
├── LibraryApiApplication.java   # entry point (main method)
├── config/        # Clock bean (lets tests fix "today")
├── controller/    # REST endpoints (HTTP in / JSON out)
├── dto/           # request/response records
├── exception/     # custom exceptions + GlobalExceptionHandler
├── model/         # JPA entities: Book, Member, Loan
├── repository/    # Spring Data JPA interfaces
└── service/       # business rules
src/main/resources
├── application.properties           # H2 config (default)
├── application-postgres.properties  # optional PostgreSQL profile
└── data.sql                         # sample data
src/test/java/...  # unit, web-layer and integration tests
```

## Tests

```bash
./mvnw test      # run the tests
./mvnw verify    # full build, same as CI
```

- `LoanServiceTest` – unit tests (JUnit 5 + Mockito) for every loan rule, using a fixed `Clock`
- `BookServiceTest` – ISBN uniqueness and copy counting
- `BookControllerTest` – `@WebMvcTest` + MockMvc: status codes 201, 400, 404 and 409
- `LoanFlowIntegrationTest` – `@SpringBootTest` with H2: borrow, return, late fee, conflicts

## What I learned

- How Spring Boot wires classes together with dependency injection (constructor injection)
- Mapping entities with JPA and letting Spring Data generate queries from method names
- Keeping business rules in services and HTTP concerns in controllers
- Using Java records as DTOs and Bean Validation for input checks
- Centralized error handling with `@RestControllerAdvice`
- Making date-based logic testable by injecting a `Clock`
- Unit tests with Mockito vs. web-layer tests with MockMvc vs. full integration tests

## Next steps

- Pagination and search (`?title=`, `?author=`) on the book list
- Reservations / waiting list when there are no copies
- Loan renewal (extend the due date once)
- Authentication (Spring Security + JWT) with librarian and member roles
- Database migrations with Flyway
- Docker Compose with PostgreSQL

## License

[MIT](LICENSE) © 2026 Paulo Santos
