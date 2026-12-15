# LendMe – UML diagrams

PlantUML sources (`*.puml`) with the rendered images (`*.svg`) next to them.
The diagrams are drawn from the code on this branch: class, field and method
names are the real ones, so a diagram can be checked against the source file.

| # | Diagram | Type | Code it describes |
|---|---------|------|-------------------|
| 1 | [Domain model](01-domain-model.svg) | Class | `user`, `loan.offer`, `loan.application`, `loan`, `repayment`, `payment`, `common.entity` |
| 2 | [Loan State pattern and LoanStatusJob](02-loan-state-pattern.svg) | Class | `Loan`, `LoanState`, `ActiveState`, `OverdueState`, `CompletedState`, `DefaultedState`, `LoanStatus`, `LoanStatusJob` |
| 3 | [Lifecycles](03-state-machines.svg) | State machine | `LoanOffer` (OfferStatus), `LoanApplication` (ApplicationStatus), `Loan` (LoanStatus) |
| 4 | [Service layer](04-service-layer.svg) | Class | controllers, service interfaces and their `…Impl` classes, `EmailSender`, events and `LoanNotifier` |
| 5 | [Login and session mode](05-login-and-mode.svg) | Sequence | `AuthService.login` → `verifyLogin` → `chooseMode` |
| 6 | [Apply, approve, repay](06-apply-approve-repay.svg) | Sequence | `LoanApplicationService`, `LoanApplication.approve`, `LoanService.repay` |
| 7 | [Daily status job](07-loan-status-job.svg) | Sequence | `LoanStatusJob.runDaily` → `LoanService.checkDueDates` |
| 8 | [Transactions, dashboards, lender's members](08-transactions-and-dashboards.svg) | Class | `Transaction`, `TransactionService`, `LoanPortfolio`, `DashboardService`, `LenderMemberService` |

## OOP concepts and patterns shown

| Concept / pattern | Where |
|---|---|
| **Inheritance** | every entity extends `BaseEntity` (id, audit dates, version) – diagram 1 |
| **Encapsulation** | entities have no setters; state changes only through methods such as `LoanApplication.approve()`, `User.addAccountType()`; `Loan.setState()` is package-private – diagrams 1, 2 |
| **Value objects** | `Email`, `PhoneNumber`, `NationalId` are immutable records that validate themselves – diagram 1 |
| **State (GoF)** | `Loan` (context) delegates to `LoanState`; each state decides the next one with `loan.setState(...)` – diagrams 2, 3, 7 |
| **Polymorphism / Strategy** | `EmailSender` has two implementations, chosen by configuration (`SmtpEmailSender`, `LogEmailSender`) – diagram 4 |
| **Dependency inversion** | controllers and jobs depend on service interfaces, never on `…Impl` classes – diagram 4 |
| **Observer** | `LoanServiceImpl` publishes `LoanStatusChangedEvent` / `RepaymentRecordedEvent`; `LoanNotifier` listens and emails – diagrams 4, 6, 7 |
| **Information expert** | `LoanPortfolio` computes every dashboard figure from its loans; `User.memberStatus()` says where a member stands and `User.verifyIdentity()` refuses unless it is KYC_PENDING – diagrams 1, 8 |
| **Factory method** | `Loan.open(...)` is the only way to create a loan, called from `LoanApplication.approve()` – diagrams 1, 6; `Transaction.disbursementOf` / `Transaction.of` – diagram 8 |

## Differences from the first hand-drawn diagrams

| Hand-drawn | Code | Why |
|---|---|---|
| `Borrower` and `Lender` as classes | one `User` with `accountTypes` (BORROWER, LENDER or both) | a person can borrow and lend; the session's **mode** says which one they are acting as. On each application and loan the user takes the borrower or lender position |
| `LoanApplication` statuses | `SUBMITTED → UNDER_REVIEW → APPROVED / REJECTED`, plus `WITHDRAWN` | review is optional: a lender can approve or reject straight from SUBMITTED |
| `Loan.setState(state)` | `~ setState(newState : LoanState)` (package-private) | only the state classes may switch the loan; it also updates the stored `status` column |
| `LoanStatusJob` | `LoanStatusJob` → `LoanService.checkDueDates(today)` | the job only says *when*; each loan's state decides *what* the date means |

## Regenerating the images

The diagrams share `style.iuml`. With Docker (nothing to install):

```bash
cd docs/uml
docker run --rm --user "$(id -u):$(id -g)" -v "$PWD":/data -w /data plantuml/plantuml -tsvg 0*.puml
```

Or with the PlantUML plugin of IntelliJ IDEA / VS Code, which previews `.puml` files directly.
Update the diagram in the same commit as a code change that alters it.
