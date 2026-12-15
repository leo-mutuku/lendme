// LendMe integration authored by Wilson Mutua.
package group.lendme.member;

import group.lendme.member.dto.BorrowerMember;

import java.util.List;
import java.util.UUID;

/**
 * The members a lender deals with: who borrowed from them or sent a request to their offers.
 * LenderMemberController depends on this interface; LenderMemberServiceImpl is the implementation.
 */
public interface LenderMemberService {

    /** One entry per member, with their requests and loans with this lender; waiting requests first. */
    List<BorrowerMember> membersOf(UUID lenderId);
}
