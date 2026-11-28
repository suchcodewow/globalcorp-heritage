package com.globalcorp.heritage.auth;

import java.util.Locale;
import java.util.Random;

import org.springframework.stereotype.Component;

import com.globalcorp.heritage.support.Seeds;

import net.datafaker.Faker;

/**
 * Builds the friendly display name shown in the header. Until globalcorp-identity exists,
 * the name is generated from the username, so "jdoe" always shows the same person.
 */
@Component
public class DisplayNames {

    public String forUsername(String username) {
        Faker faker = new Faker(Locale.US, new Random(Seeds.forUser("identity", username)));
        return faker.name().firstName() + " " + faker.name().lastName();
    }
}
