package com.globalcorp.heritage.retail;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

import com.globalcorp.heritage.retail.RetailModels.Address;
import com.globalcorp.heritage.retail.RetailModels.PaymentCard;
import com.globalcorp.heritage.retail.RetailModels.Profile;
import com.globalcorp.heritage.support.Seeds;

/**
 * Generates a customer's shipping address and card for stub mode. Deterministic per username,
 * using its own seed so the order history generated from the "retail" seed does not change.
 * Only the last four card digits are generated; no full card number ever exists.
 */
final class StubProfiles {

    private static final List<String> FIRST = List.of("Avery", "Jordan", "Morgan", "Riley", "Casey", "Taylor",
            "Quinn", "Harper", "Rowan", "Emerson", "Sage", "Parker", "Dakota", "Reese", "Skyler", "Logan");
    private static final List<String> LAST = List.of("Alvarez", "Brooks", "Chen", "Dalton", "Ellis", "Foster",
            "Grant", "Hayes", "Ibarra", "Jensen", "Kowalski", "Lindqvist", "Moreno", "Nakamura", "Okafor", "Patel");
    private static final List<String> STREETS = List.of("Maple Street", "Oak Avenue", "Cedar Lane", "Lakeview Drive",
            "Ridge Road", "Willow Court", "Sunset Boulevard", "Elm Street", "Hillcrest Way", "Park Place");
    private static final List<String[]> CITIES = List.of(
            new String[] {"Springfield", "IL", "627"}, new String[] {"Portland", "OR", "972"},
            new String[] {"Austin", "TX", "787"}, new String[] {"Columbus", "OH", "432"},
            new String[] {"Denver", "CO", "802"}, new String[] {"Raleigh", "NC", "276"},
            new String[] {"Madison", "WI", "537"}, new String[] {"Tucson", "AZ", "857"},
            new String[] {"Boise", "ID", "837"}, new String[] {"Providence", "RI", "029"});
    private static final List<String> BRANDS = List.of("VISA", "MASTERCARD", "AMEX", "DISCOVER");

    private StubProfiles() {
    }

    static Profile generate(String username, LocalDate today) {
        Random random = new Random(Seeds.forUser("retail-profile", username));
        String name = pick(random, FIRST) + " " + pick(random, LAST);
        String[] city = CITIES.get(random.nextInt(CITIES.size()));
        String line2 = random.nextInt(4) == 0 ? "Apt " + (1 + random.nextInt(40)) : "";
        Address address = new Address(name, (100 + random.nextInt(8900)) + " " + pick(random, STREETS), line2,
                city[0], city[1], city[2] + "%02d".formatted(random.nextInt(100)), "US");

        // Expires 1 to 4 years from today, so the card is always current.
        LocalDate expires = today.plusMonths(12L + random.nextInt(36));
        PaymentCard card = new PaymentCard(pick(random, BRANDS), "%04d".formatted(random.nextInt(10_000)),
                expires.getMonthValue(), expires.getYear(), name.toUpperCase());
        return new Profile(address, card);
    }

    private static String pick(Random random, List<String> values) {
        return values.get(random.nextInt(values.size()));
    }
}
