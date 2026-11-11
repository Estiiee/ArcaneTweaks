package com.estie.arcanetweaks.util;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class LangRenamer {
    private record Rule(Pattern pattern, String replacement) {}
    
    private static final List<Rule> RULES_BLOCK = Map.ofEntries(
                    Map.entry("Blackstone", "Pyroxenite"),
                    Map.entry("Nether Brick", "Komatiite"),
                    Map.entry("Soul Sand", "Scoria"),
                    Map.entry("End Stone", "Iridiphyre"),
                    Map.entry("Dripstone", "Aragonite"),
                    Map.entry("Ominous Stone", "Schist"),
                    Map.entry("Siltstone", "Argillite"),
                    Map.entry("Grimstone", "Kimberlite"),
                    Map.entry("Voidstone", "Kamacite"),
                    Map.entry("Deepslate", "Migmatite"),
                    Map.entry("Radrock", "Coesite"),
                    Map.entry("Netherite", "Nethersteel")
            ).entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()))
            .map(e -> new Rule(
                    Pattern.compile("\\b" + Pattern.quote(e.getKey()) + "(s?)\\b"),
                    e.getValue() + "$1"))
            .toList();
    
    private static final List<Rule> RULES_ITEM = Map.ofEntries(
                    Map.entry("Netherite", "Nethersteel")
            ).entrySet().stream()
            .sorted((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()))
            .map(e -> new Rule(
                    Pattern.compile("\\b" + Pattern.quote(e.getKey()) + "(s?)\\b"),
                    e.getValue() + "$1"))
            .toList();
    
    public static String apply(String key, String value) {
        if (key.startsWith("block.")) {
            for (Rule r : RULES_BLOCK) {
                value = r.pattern().matcher(value).replaceAll(r.replacement());
            }
        }
        if (key.startsWith("item.")) {
            for (Rule r : RULES_ITEM) {
                value = r.pattern().matcher(value).replaceAll(r.replacement());
            }
        }
        return value;
    }
}