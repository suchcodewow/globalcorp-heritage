package com.globalcorp.heritage.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class CurrentUserTest {

    @Test
    void normalizesUsernames() {
        assertThat(CurrentUser.normalize("  JDoe ")).isEqualTo("jdoe");
        assertThat(CurrentUser.normalize(null)).isEmpty();
    }

    @Test
    void derivesFirstNameAndInitials() {
        CurrentUser u = new CurrentUser("jdoe", "Jane Q Doe");
        assertThat(u.firstName()).isEqualTo("Jane");
        assertThat(u.initials()).isEqualTo("JQ");
        assertThat(new CurrentUser("x", "Prince").initials()).isEqualTo("P");
    }

    @Test
    void roundTripsThroughSession() {
        MockHttpSession session = new MockHttpSession();
        assertThat(CurrentUser.from(session)).isNull();
        new CurrentUser("jdoe", "Jane Doe").saveTo(session);
        assertThat(CurrentUser.from(session).username()).isEqualTo("jdoe");
    }

    @Test
    void displayNameIsStablePerUsername() {
        DisplayNames names = new DisplayNames();
        assertThat(names.forUsername("jdoe")).isEqualTo(names.forUsername("jdoe")).contains(" ");
        assertThat(names.forUsername("jdoe")).isNotEqualTo(names.forUsername("asmith"));
    }

    @Test
    void firstNameIsTheUsernameAsTyped() {
        assertThat(DisplayNames.firstName("jane")).isEqualTo("Jane");
        assertThat(DisplayNames.firstName("jane.doe@corp.com")).isEqualTo("Jane");
        assertThat(DisplayNames.firstName("bob99")).isEqualTo("Bob99");
        assertThat(new DisplayNames().forUsername("shawn")).startsWith("Shawn ");
    }
}
