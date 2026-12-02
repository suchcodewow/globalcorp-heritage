package com.globalcorp.heritage.retail;

import java.util.List;
import java.util.Map;

/**
 * Marketing copy for the quick view, keyed by SKU. The retail API carries only the sales
 * fields (name, category, price), so the words and bullet points live in the UI.
 */
public final class ProductContent {

    public record Copy(String description, List<String> highlights) {
    }

    private static final Map<String, Copy> BY_SKU = Map.ofEntries(
            Map.entry("GC-1001", new Copy(
                    "Over-ear headphones that block out train, office and open-plan noise.",
                    List.of("Active noise cancelling", "30 hour battery", "Folds flat for travel"))),
            Map.entry("GC-1002", new Copy(
                    "A pocket-sized stick that turns any HDMI screen into a streaming TV.",
                    List.of("4K HDR playback", "Voice remote", "Plugs in behind the TV"))),
            Map.entry("GC-1003", new Copy(
                    "A watch that tracks workouts, sleep and notifications from your wrist.",
                    List.of("Heart rate and sleep tracking", "Water resistant", "Five day battery"))),
            Map.entry("GC-1004", new Copy(
                    "Set your phone down and it charges. No cable to find or plug in.",
                    List.of("15W fast wireless charging", "Non-slip surface", "Works through most cases"))),
            Map.entry("GC-2001", new Copy(
                    "A pre-seasoned 12 inch skillet that goes from stovetop to oven to campfire.",
                    List.of("Pre-seasoned cast iron", "Oven safe", "Holds heat for even searing"))),
            Map.entry("GC-2002", new Copy(
                    "A glass carafe, ceramic dripper and filters for a slow, clean cup of coffee.",
                    List.of("Glass carafe and ceramic dripper", "Reusable filter", "Makes about four cups"))),
            Map.entry("GC-2003", new Copy(
                    "Washed linen sheets that soften with every wash. Queen size.",
                    List.of("Fitted sheet, flat sheet and two pillowcases", "Breathable in summer", "Machine washable"))),
            Map.entry("GC-3001", new Copy(
                    "Trail shoes with a grippy lug sole for loose dirt, roots and wet rock.",
                    List.of("Rock plate under the forefoot", "Quick-dry mesh upper", "Cushioned midsole"))),
            Map.entry("GC-3002", new Copy(
                    "A double-walled steel bottle that keeps drinks cold all day or hot for hours.",
                    List.of("Double-wall vacuum insulation", "Leak-proof lid", "Fits most cup holders"))),
            Map.entry("GC-3003", new Copy(
                    "A freestanding tent that sleeps two and packs down small enough for a backpack.",
                    List.of("Two doors and two vestibules", "Rainfly included", "Sets up in about ten minutes"))),
            Map.entry("GC-4001", new Copy(
                    "Three hardcover notebooks with lay-flat binding and numbered pages.",
                    List.of("Lay-flat binding", "Numbered pages", "Ribbon bookmark in each"))),
            Map.entry("GC-4002", new Copy(
                    "A desk chair with lumbar support, adjustable arms and a breathable mesh back.",
                    List.of("Adjustable lumbar support", "Height-adjustable arms", "Tilt lock"))));

    private ProductContent() {
    }

    public static Copy forProduct(RetailModels.Product product) {
        return BY_SKU.getOrDefault(product.sku(),
                new Copy("From our " + product.category() + " range.", List.of()));
    }

    /** Path of the bundled product photo, which works for any SKU that ships with one. */
    public static String imagePath(String sku) {
        return "/img/products/" + sku + ".jpg";
    }
}
