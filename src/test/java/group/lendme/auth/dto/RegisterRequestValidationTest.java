package group.lendme.auth.dto;

import group.lendme.user.AccountType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static RegisterRequest request(String idNumber, AccountType type, String password) {
        return new RegisterRequest("Jane", "Doe", idNumber, type, "+254712345678", "jane@example.com", password);
    }

    private static Set<String> invalidFields(RegisterRequest req) {
        return validator.validate(req).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void validRequestPasses() {
        assertThat(invalidFields(request("12345678", AccountType.BORROWER, "secret#123"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456", "123456789", "abcdefgh"})
    void rejectsBadIdNumber(String idNumber) {
        assertThat(invalidFields(request(idNumber, AccountType.BORROWER, "secret#123"))).containsExactly("idNumber");
    }

    @Test
    void requiresAccountType() {
        assertThat(invalidFields(request("12345678", null, "secret#123"))).containsExactly("accountType");
    }

    @ParameterizedTest
    @ValueSource(strings = {"onlyletters", "letters123", "letters#!", "s#1"})
    void rejectsWeakPasswords(String password) {
        assertThat(invalidFields(request("12345678", AccountType.LENDER, password))).containsExactly("password");
    }
}
