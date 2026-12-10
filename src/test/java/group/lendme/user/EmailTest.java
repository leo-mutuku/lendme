package group.lendme.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTest {

    @Test
    void masksAllButFirstTwoCharactersOfTheName() {
        assertThat(new Email("le.mutuku@gmail.com").masked()).isEqualTo("le****@gmail.com");
    }

    @Test
    void masksVeryShortNames() {
        assertThat(new Email("a@b.co").masked()).isEqualTo("a****@b.co");
    }
}
