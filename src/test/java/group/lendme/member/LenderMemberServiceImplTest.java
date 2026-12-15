package group.lendme.member;

import group.lendme.loan.Loan;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.TestLoans;
import group.lendme.loan.application.LoanApplicationRepository;
import group.lendme.member.dto.BorrowerMember;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A lender's members: who borrowed from them, and who only sent a request. */
class LenderMemberServiceImplTest {

    private final LoanRepository loans = mock(LoanRepository.class);
    private final LoanApplicationRepository applications = mock(LoanApplicationRepository.class);
    private final LenderMemberService service = new LenderMemberServiceImpl(loans, applications);

    @Test
    void someoneWhoOnlySentARequestIsAMemberToo() {
        TestLoans.Submitted waiting = TestLoans.submittedApplication(LocalDate.of(2026, 3, 1));
        UUID lenderId = waiting.lender().getId();
        when(applications.findByReviewerId(lenderId)).thenReturn(List.of(waiting.application()));
        when(loans.findByLenderId(lenderId)).thenReturn(List.of());

        List<BorrowerMember> members = service.membersOf(lenderId);

        assertThat(members).singleElement().satisfies(m -> {
            assertThat(m.id()).isEqualTo(waiting.borrower().getId());
            assertThat(m.requestsCount()).isEqualTo(1);
            assertThat(m.requestsAwaiting()).isEqualTo(1);
            assertThat(m.lastRequestOn()).isEqualTo(LocalDate.of(2026, 3, 1));
            assertThat(m.loansCount()).isZero();
            assertThat(m.standing()).isNull();
        });
    }

    @Test
    void aBorrowerIsListedOnceWithTheirRequestAndLoan() {
        Loan loan = TestLoans.openLoan(LocalDate.of(2026, 1, 1));
        UUID lenderId = loan.getLender().getId();
        when(applications.findByReviewerId(lenderId)).thenReturn(List.of(loan.getApplication()));
        when(loans.findByLenderId(lenderId)).thenReturn(List.of(loan));

        List<BorrowerMember> members = service.membersOf(lenderId);

        assertThat(members).singleElement().satisfies(m -> {
            assertThat(m.requestsCount()).isEqualTo(1);
            assertThat(m.requestsAwaiting()).isZero();              // approved
            assertThat(m.loansCount()).isEqualTo(1);
            assertThat(m.outstanding()).isEqualByComparingTo("1100");
            assertThat(m.standing()).hasToString("ACTIVE");
        });
    }
}
