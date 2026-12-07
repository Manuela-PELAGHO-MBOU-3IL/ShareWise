package com.sharewise.expenses.api;

import com.sharewise.expenses.application.ExpenseNotFoundException;
import com.sharewise.expenses.application.ExpenseService;
import com.sharewise.expenses.application.port.in.ExpenseDetails;
import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.OriginalAmount;
import com.sharewise.expenses.domain.Share;
import com.sharewise.expenses.domain.SplitType;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import com.sharewise.expenses.domain.ExpenseId;
import com.sharewise.groups.application.GroupService;
import com.sharewise.identity.application.CurrentAccount;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * REST endpoints of the expenses module (see the contract in the implementation plan).
 * Translates HTTP/JSON to use case calls; contains no business rules.
 *
 * Only members of a group can read or change its expenses: the logged-in account
 * (set by the authentication filter) is checked against the groups module first.
 */
@RestController
public class ExpenseController {

    private final ExpenseService service;
    private final GroupService groups;

    public ExpenseController(ExpenseService service, GroupService groups) {
        this.service = service;
        this.groups = groups;
    }

    @PostMapping("/groups/{groupId}/expenses")
    public ResponseEntity<ExpenseResponse> recordExpense(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                         @PathVariable String groupId,
                                                         @RequestBody ExpenseRequest request) {
        requireMember(GroupId.of(groupId), me);
        Expense expense = service.recordExpense(GroupId.of(groupId), request.toDetails());
        return ResponseEntity.status(HttpStatus.CREATED).body(ExpenseResponse.from(expense));
    }

    @GetMapping("/groups/{groupId}/expenses")
    public List<ExpenseResponse> listExpenses(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                              @PathVariable String groupId) {
        requireMember(GroupId.of(groupId), me);
        return service.listExpenses(GroupId.of(groupId)).stream().map(ExpenseResponse::from).toList();
    }

    @GetMapping("/expenses/{expenseId}")
    public ExpenseResponse getExpense(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                      @PathVariable String expenseId) {
        Expense expense = service.getActiveExpense(ExpenseId.of(expenseId));
        requireMember(expense.getGroupId(), me);
        return ExpenseResponse.from(expense);
    }

    @PutMapping("/expenses/{expenseId}")
    public ExpenseResponse correctExpense(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                          @PathVariable String expenseId, @RequestBody ExpenseRequest request) {
        requireMemberOfExpenseGroup(ExpenseId.of(expenseId), me);
        return ExpenseResponse.from(service.correctExpense(ExpenseId.of(expenseId), request.toDetails()));
    }

    @DeleteMapping("/expenses/{expenseId}")
    public ResponseEntity<Void> deleteExpense(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                              @PathVariable String expenseId) {
        requireMemberOfExpenseGroup(ExpenseId.of(expenseId), me);
        service.deleteExpense(ExpenseId.of(expenseId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/expenses/split-preview")
    public List<AmountLine> previewSplit(@RequestBody SplitPreviewRequest request) {
        List<Share> shares = service.previewSplit(request.amount(), request.currency(),
                parseMethod(request.splitMethod()), toParticipantLines(request.participants()));
        return shares.stream().map(s -> new AmountLine(s.member().value(), s.amount().amount())).toList();
    }

    // ----- Access checks: 403 if the account is not in the group, 404 if the group does not exist -----

    private void requireMember(GroupId groupId, CurrentAccount me) {
        groups.memberIdOf(groupId, me.accountId());
    }

    private void requireMemberOfExpenseGroup(ExpenseId expenseId, CurrentAccount me) {
        requireMember(service.getActiveExpense(expenseId).getGroupId(), me);
    }

    // ----- Error handling (the other errors are handled by the global ApiExceptionHandler) -----

    @ExceptionHandler(ExpenseNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ExpenseNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    // ----- Request and response bodies -----

    public record AmountLine(String memberId, BigDecimal amount) {
    }

    public record ParticipantRequest(String memberId, BigDecimal value) {
    }

    public record ExpenseRequest(String description, BigDecimal amount, String currency, LocalDate date,
                                 List<AmountLine> payments, String splitMethod,
                                 List<ParticipantRequest> participants) {

        ExpenseDetails toDetails() {
            List<ExpenseDetails.PaymentLine> paymentLines = payments == null ? List.of() : payments.stream()
                    .map(p -> new ExpenseDetails.PaymentLine(memberId(p.memberId()), p.amount()))
                    .toList();
            return new ExpenseDetails(description, amount, currency, date, paymentLines,
                    parseMethod(splitMethod), toParticipantLines(participants));
        }
    }

    public record SplitPreviewRequest(BigDecimal amount, String currency, String splitMethod,
                                      List<ParticipantRequest> participants) {
    }

    public record SplitResponse(String method, List<ParticipantRequest> participants) {
    }

    // What the user typed when the expense was entered in another currency than the group's (otherwise null).
    // rate: units of the group currency for 1 unit of this currency.
    public record OriginalResponse(BigDecimal amount, String currency, BigDecimal rate) {
        static OriginalResponse from(OriginalAmount o) {
            return new OriginalResponse(o.amount().amount(), o.amount().currency().getCurrencyCode(), o.rate());
        }
    }

    // amount and currency: the expense in the currency of the group, the one used for the balances.
    public record ExpenseResponse(String id, String groupId, String description, BigDecimal amount,
                                  String currency, OriginalResponse original, LocalDate date, long version,
                                  List<AmountLine> payments, SplitResponse split,
                                  List<AmountLine> shares, List<AmountLine> netAmounts) {

        static ExpenseResponse from(Expense e) {
            Map<MemberId, BigDecimal> values = e.getSplitMethod().values();
            return new ExpenseResponse(
                    e.getId().value(),
                    e.getGroupId().value(),
                    e.getDescription(),
                    e.getTotal().amount(),
                    e.getTotal().currency().getCurrencyCode(),
                    e.getOriginal().map(OriginalResponse::from).orElse(null),
                    e.getDate(),
                    e.getVersion(),
                    e.getPayments().stream().map(p -> line(p.payer(), p.amount())).toList(),
                    new SplitResponse(e.getSplitMethod().type().name(),
                            e.getSplitMethod().participants().stream()
                                    .map(m -> new ParticipantRequest(m.value(), values.get(m)))
                                    .toList()),
                    e.getShares().stream().map(s -> line(s.member(), s.amount())).toList(),
                    e.netAmounts().entrySet().stream().map(n -> line(n.getKey(), n.getValue())).toList());
        }

        private static AmountLine line(MemberId member, Money amount) {
            return new AmountLine(member.value(), amount.amount());
        }
    }

    // ----- Parsing helpers -----

    private static List<ExpenseDetails.ParticipantLine> toParticipantLines(List<ParticipantRequest> participants) {
        if (participants == null) {
            return List.of();
        }
        return participants.stream()
                .map(p -> new ExpenseDetails.ParticipantLine(memberId(p.memberId()), p.value()))
                .toList();
    }

    private static MemberId memberId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A member id is required");
        }
        return MemberId.of(value);
    }

    private static SplitType parseMethod(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A split method is required");
        }
        try {
            return SplitType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown split method: " + value);
        }
    }
}
