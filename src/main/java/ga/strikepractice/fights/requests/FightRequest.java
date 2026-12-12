package ga.strikepractice.fights.requests;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.fights.Fight;

import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.Collection;
import java.util.HashSet;

@APIClass
public interface FightRequest {
    String DUEL_REQUEST = "SPDuelRequest";

    String PARTY_REQUESTS = "SPPartyRequest";

    static void addDuelRequest(Player player, DuelRequest duelRequest) {
        Collection<DuelRequest> duelRequests = getDuelRequestsForPlayer(player);
        duelRequests.removeIf(candidateDuelRequest -> candidateDuelRequest.hasExpired()
                || duelRequest.getDueler().equals(candidateDuelRequest.getDueler()));
        duelRequests.add(duelRequest);
    }

    static Collection<DuelRequest> getDuelRequestsForPlayer(Player player) {
        MetadataValue metadataValue = StrikePractice.getInstance().getMetadata(player, "SPDuelRequest");
        if (metadataValue != null && metadataValue.value() != null && metadataValue.value() instanceof Collection) {
            return (Collection<DuelRequest>) metadataValue.value();
        }
        HashSet<DuelRequest> requests = new HashSet<>(2);
        player.setMetadata("SPDuelRequest", new FixedMetadataValue(StrikePractice.getInstance(), requests));
        return requests;
    }

    static void addPartyRequest(Player player, PartyVsPartyRequest partyVsPartyRequest) {
        Collection<PartyVsPartyRequest> partyVsPartyRequests = getPartyRequestsForPlayer(player);
        partyVsPartyRequests.removeIf(candidatePartyVsPartyRequest -> candidatePartyVsPartyRequest.hasExpired()
                || candidatePartyVsPartyRequest.getDueler().equals(partyVsPartyRequest.getDueler()));
        partyVsPartyRequests.add(partyVsPartyRequest);
    }

    static Collection<PartyVsPartyRequest> getPartyRequestsForPlayer(Player player) {
        MetadataValue metadataValue = StrikePractice.getInstance().getMetadata(player, "SPPartyRequest");
        if (metadataValue != null && metadataValue.value() != null && metadataValue.value() instanceof Collection) {
            return (Collection<PartyVsPartyRequest>) metadataValue.value();
        }
        HashSet<PartyVsPartyRequest> requests = new HashSet<>(2);
        player.setMetadata("SPPartyRequest", new FixedMetadataValue(StrikePractice.getInstance(), requests));
        return requests;
    }

    static void clearAll(Player player) {
        player.removeMetadata("SPDuelRequest", StrikePractice.getInstance());
        player.removeMetadata("SPPartyRequest", StrikePractice.getInstance());
    }

    boolean hasExpired();

    Fight getFight();
}
