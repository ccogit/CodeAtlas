package lab.migration.host;

import lab.migration.domain.*;
import java.util.*;

/** Setzt die Sätze eines Vertrags zu einem HostPolicy zusammen. */
public class HostDecoder {
    public HostPolicy decode(List<HostRecord> records) {
        var rest = new ArrayDeque<HostRecord>(records);
        int line = records.get(0).line();
        HostVertrag vertrag = vertrag(take(rest, "VERTRAG", line));
        HostVorgang vorgang = new HostVorgang(take(rest, "VORGANG", line).get(0) /* VORGANG.AEND_NR */);
        HostPartner partner = partner(take(rest, "PARTNER", line));
        HostBeitrag beitrag = beitrag(take(rest, "BEITRAG", line));
        var risiken = new ArrayList<HostRisiko>();
        while (!rest.isEmpty()) risiken.add(risiko(rest, line));
        return new HostPolicy(vertrag, vorgang, partner, beitrag, List.copyOf(risiken));
    }

    private HostVertrag vertrag(List<String> parts) {
        return new HostVertrag(
                parts.get(0) /* VERTRAG.VTR_NR */,
                parts.get(1) /* VERTRAG.SPARTE */,
                parts.get(2) /* VERTRAG.TARIF */,
                parts.get(3) /* VERTRAG.BEGINN */,
                parts.get(4) /* VERTRAG.ABLAUF */,
                parts.get(5) /* VERTRAG.STATUS */);
    }

    private HostPartner partner(List<String> parts) {
        return new HostPartner(
                parts.get(0) /* PARTNER.KD_NR */,
                parts.get(1) /* PARTNER.VERMIT */);
    }

    private HostBeitrag beitrag(List<String> parts) {
        return new HostBeitrag(
                parts.get(0) /* BEITRAG.BEITR_CT */,
                parts.get(1) /* BEITRAG.ZAHL_W */,
                parts.get(2) /* BEITRAG.WAEHR */);
    }

    /** Ein RISIKO und alle direkt folgenden DECKUNGEN. */
    private HostRisiko risiko(Deque<HostRecord> rest, int line) {
        List<String> parts = take(rest, "RISIKO", line);
        var deckungen = new ArrayList<HostDeckung>();
        while (!rest.isEmpty() && rest.peek().type().equals("DECKUNG")) deckungen.add(deckung(rest, line));
        return new HostRisiko(
                parts.get(0) /* RISIKO.RIS_NR */,
                parts.get(1) /* RISIKO.PLZ */,
                parts.get(2) /* RISIKO.LAND */,
                List.copyOf(deckungen));
    }

    private HostDeckung deckung(Deque<HostRecord> rest, int line) {
        List<String> parts = take(rest, "DECKUNG", line);
        List<String> excess = take(rest, "SELBSTBETEILIGUNG", line);
        return new HostDeckung(
                parts.get(0) /* DECKUNG.DECK_ART */,
                parts.get(1) /* DECKUNG.VSUM_CT */,
                new HostSelbstbeteiligung(excess.get(0) /* SELBSTBETEILIGUNG.SELB_CT */));
    }

    private List<String> take(Deque<HostRecord> rest, String type, int contractLine) {
        HostRecord next = rest.poll();
        if (next == null) throw new HostStructureException(contractLine, "missing " + type);
        if (!next.type().equals(type))
            throw new HostStructureException(next.line(), "expected " + type + " but found " + next.type());
        return next.fields();
    }
}
