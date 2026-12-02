package com.globalcorp.heritage.auth;

import java.util.Locale;
import java.util.Random;

import org.springframework.stereotype.Component;

import com.globalcorp.heritage.support.Seeds;

import net.datafaker.Faker;

/**
 * Builds the display name shown in the header and the greeting. Until globalcorp-identity
 * exists, the first name is the username the person typed (capitalized) and the last name is
 * generated from it, so "jane" is always "Jane" plus the same surname.
 */
@Component
public class DisplayNames {

    public String forUsername(String username) {
        Faker faker = new Faker(Locale.US, new Random(Seeds.forUser("identity", username)));
        return firstName(username) + " " + faker.name().lastName();
    }

    /**
     * The username up to its first separator, capitalized: "jane" and "jane.doe@corp.com" are both
     * "Jane". A username with no usable leading text is shown as typed.
     */
    public static String firstName(String username) {
        String name = username == null ? "" : username.trim();
        for (String part : name.split("[._@-]+")) {
            if (!part.isEmpty()) {
                return part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1);
            }
        }
        return name;
    }
}
