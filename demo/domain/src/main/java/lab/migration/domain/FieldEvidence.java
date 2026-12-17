package lab.migration.domain;


/** instance nennt das konkrete Objekt, z. B. 004711, 004711/1 (Risiko) oder 004711/1/LIABILITY (Deckung). */
public record FieldEvidence(String instance, String target, String source, String rule, String input, String output) {}
