// LendMe integration authored by Wilson Mutua.
package group.lendme.member;

import group.lendme.dashboard.LoanPortfolio;
import group.lendme.loan.Loan;
import group.lendme.loan.LoanRepository;
import group.lendme.loan.application.LoanApplication;
import group.lendme.loan.application.LoanApplicationRepository;
import group.lendme.member.dto.BorrowerMember;
import group.lendme.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LenderMemberServiceImpl implements LenderMemberService {

    /** Requests waiting for me first, then whoever owes me most. */
    private static final Comparator<BorrowerMember> MOST_RELEVANT_FIRST =
            Comparator.comparingLong(BorrowerMember::requestsAwaiting).reversed()
                    .thenComparing(BorrowerMember::outstanding, Comparator.reverseOrder())
                    .thenComparing(BorrowerMember::firstName);

    private final LoanRepository loans;
    private final LoanApplicationRepository applications;

    @Transactional(readOnly = true)
    @Override
    public List<BorrowerMember> membersOf(UUID lenderId) {
        Map<User, List<LoanApplication>> requestsBy = applications.findByReviewerId(lenderId).stream()
                .collect(Collectors.groupingBy(LoanApplication::getApplicant));
        Map<User, List<Loan>> loansBy = loans.findByLenderId(lenderId).stream()
                .collect(Collectors.groupingBy(Loan::getBorrower));

        // a member is anyone who borrowed from me or sent me a request
        Set<User> members = new LinkedHashSet<>(requestsBy.keySet());
        members.addAll(loansBy.keySet());

        return members.stream()
                .map(member -> BorrowerMember.of(member,
                        requestsBy.getOrDefault(member, List.of()),
                        new LoanPortfolio(loansBy.getOrDefault(member, List.of()))))
                .sorted(MOST_RELEVANT_FIRST)
                .toList();
    }
}
