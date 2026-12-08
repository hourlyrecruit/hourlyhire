package com.hourlyhire.ai.service.impl;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SkillSynonymMapper {

    private static final Map<String, String> SYNONYMS = Map.ofEntries(
            Map.entry("electrical technician", "electrician"),
            Map.entry("electrical worker", "electrician"),
            Map.entry("wiring technician", "electrician"),
            Map.entry("electrician", "electrician"),

            Map.entry("plumbing technician", "plumber"),
            Map.entry("plumbing worker", "plumber"),
            Map.entry("plumber", "plumber"),

            Map.entry("woodworker", "carpenter"),
            Map.entry("wood working technician", "carpenter"),
            Map.entry("carpenter", "carpenter"),

            Map.entry("ac technician", "air conditioning technician"),
            Map.entry("air conditioner technician", "air conditioning technician"),
            Map.entry("hvac technician", "air conditioning technician"),

            Map.entry("house painter", "painter"),
            Map.entry("wall painter", "painter"),
            Map.entry("painter", "painter")
    );

    public String normalizeSkillName(String skillName) {

        if (skillName == null || skillName.isBlank()) {
            return null;
        }

        String normalized = skillName.trim()
                .toLowerCase()
                .replaceAll("\\s+", " ");

        return SYNONYMS.getOrDefault(normalized, normalized);
    }

    // Check whether the supplied name exists as a configured synonym
    public boolean isSupportedSynonym(String skillName) {

        if (skillName == null || skillName.isBlank()) {
            return false;
        }

        return SYNONYMS.containsKey(
                skillName.trim()
                        .toLowerCase()
                        .replaceAll("\\s+", " ")
        );
    }
}