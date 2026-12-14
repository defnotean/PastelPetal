package ca.defnotean.pastelpetal.item;

import java.util.UUID;

public final class VisitChecks {
    public static void run() {
        UUID visitor = UUID.randomUUID(), host = UUID.randomUUID(), other = UUID.randomUUID();
        assert !VisitRequests.request(visitor, visitor, 0);
        assert VisitRequests.request(visitor, host, 0);
        assert !VisitRequests.request(visitor, other, 1);
        assert !VisitRequests.respond(visitor, other, 2, true);
        assert !VisitRequests.matches(visitor, host, 3, true);
        assert VisitRequests.respond(visitor, host, 4, true);
        assert VisitRequests.matches(visitor, host, 5, true);
        assert !VisitRequests.matches(other, host, 5, true);
        assert VisitRequests.respond(visitor, host, 6, false);
        assert !VisitRequests.matches(visitor, host, 7, true);
        assert VisitRequests.request(visitor, host, 10);
        assert !VisitRequests.respond(visitor, host, 1210, true);
        assert VisitRequests.request(visitor, host, 1220);
        assert VisitRequests.respond(visitor, host, 1230, true);
        assert !VisitRequests.matches(visitor, host, 2430, true);
        assert VisitRequests.request(visitor, host, 2500);
        assert VisitRequests.respond(visitor, host, 2510, true);
        VisitRequests.consume(visitor);
        assert !VisitRequests.matches(visitor, host, 2511, true);
        assert VisitRequests.request(visitor, host, 2520);
        VisitRequests.clear(host);
        assert !VisitRequests.respond(visitor, host, 2521, true);
    }
}
