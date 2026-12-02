import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/* =====================================================================
 * Specification Pattern for Match Filtering
 * ===================================================================== */

// ---------------------------------------------------------------------
// 1. Supporting domain types
// ---------------------------------------------------------------------
enum Sport { PADEL, FOOTBALL, BASKETBALL, TENNIS }

enum SkillLevel { BEGINNER, INTERMEDIATE, ADVANCED }

class Location {
    private final double latitude;
    private final double longitude;

    Location(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

   
    double distanceTo(Location other) {
        final double R = 6371.0;
        double dLat = Math.toRadians(other.latitude - latitude);
        double dLon = Math.toRadians(other.longitude - longitude);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}

class Match {
    private final String matchId;
    private final Sport sport;
    private final LocalDateTime dateTime;
    private final Location location;
    private final SkillLevel minSkill;
    private final SkillLevel maxSkill;
    private final double costPerPlayer;
    private final boolean beginnerFriendly;

    Match(String matchId, Sport sport, LocalDateTime dateTime, Location location,
          SkillLevel minSkill, SkillLevel maxSkill, double costPerPlayer,
          boolean beginnerFriendly) {
        this.matchId = matchId;
        this.sport = sport;
        this.dateTime = dateTime;
        this.location = location;
        this.minSkill = minSkill;
        this.maxSkill = maxSkill;
        this.costPerPlayer = costPerPlayer;
        this.beginnerFriendly = beginnerFriendly;
    }

    String getMatchId()          { return matchId; }
    Sport getSport()             { return sport; }
    LocalDateTime getDateTime()  { return dateTime; }
    Location getLocation()       { return location; }
    SkillLevel getMinSkill()     { return minSkill; }
    SkillLevel getMaxSkill()     { return maxSkill; }
    double getCostPerPlayer()    { return costPerPlayer; }
    boolean isBeginnerFriendly() { return beginnerFriendly; }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %.0f SAR | beginner-friendly=%b",
                matchId, sport, dateTime, costPerPlayer, beginnerFriendly);
    }
}

// ---------------------------------------------------------------------
// 2. Specification interface 
// ---------------------------------------------------------------------
interface Specification<T> {

    boolean isSatisfiedBy(T candidate);

    default Specification<T> and(Specification<T> other) {
        return new AndSpecification<>(this, other);
    }

    default Specification<T> or(Specification<T> other) {
        return new OrSpecification<>(this, other);
    }

    default Specification<T> not() {
        return new NotSpecification<>(this);
    }
}

// ---------------------------------------------------------------------
// 3. Composite specifications 
// ---------------------------------------------------------------------
class AndSpecification<T> implements Specification<T> {
    private final Specification<T> left;
    private final Specification<T> right;

    AndSpecification(Specification<T> left, Specification<T> right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
        return left.isSatisfiedBy(candidate) && right.isSatisfiedBy(candidate);
    }
}

class OrSpecification<T> implements Specification<T> {
    private final Specification<T> left;
    private final Specification<T> right;

    OrSpecification(Specification<T> left, Specification<T> right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
        return left.isSatisfiedBy(candidate) || right.isSatisfiedBy(candidate);
    }
}

class NotSpecification<T> implements Specification<T> {
    private final Specification<T> inner;

    NotSpecification(Specification<T> inner) {
        this.inner = inner;
    }

    @Override
    public boolean isSatisfiedBy(T candidate) {
        return !inner.isSatisfiedBy(candidate);
    }
}

// ---------------------------------------------------------------------
// 4. Concrete specifications 
// ---------------------------------------------------------------------
class SportSpecification implements Specification<Match> {
    private final Sport sport;
    SportSpecification(Sport sport) { this.sport = sport; }
    @Override
    public boolean isSatisfiedBy(Match match) {
        return match.getSport() == sport;
    }
}
class DateSpecification implements Specification<Match> {
    private final LocalDate date;
    DateSpecification(LocalDate date) { this.date = date; }

    @Override
    public boolean isSatisfiedBy(Match match) {
        return match.getDateTime().toLocalDate().equals(date);
    }
}
class DistanceSpecification implements Specification<Match> {
    private final Location userLocation;
    private final double maxDistanceKm;
    DistanceSpecification(Location userLocation, double maxDistanceKm) {
        this.userLocation = userLocation;
        this.maxDistanceKm = maxDistanceKm;
    }
    @Override
    public boolean isSatisfiedBy(Match match) {
        return userLocation.distanceTo(match.getLocation()) <= maxDistanceKm;
    }
}
class SkillLevelSpecification implements Specification<Match> {
    private final SkillLevel playerLevel;
    SkillLevelSpecification(SkillLevel playerLevel) { this.playerLevel = playerLevel; }
    @Override
    public boolean isSatisfiedBy(Match match) {
        return playerLevel.ordinal() >= match.getMinSkill().ordinal()
                && playerLevel.ordinal() <= match.getMaxSkill().ordinal();
    }
}
class PriceSpecification implements Specification<Match> {
    private final double maxPrice;
    PriceSpecification(double maxPrice) { this.maxPrice = maxPrice; }
    @Override
    public boolean isSatisfiedBy(Match match) {
        return match.getCostPerPlayer() <= maxPrice;
    }
}
class BeginnerFriendlySpecification implements Specification<Match> {
    @Override
    public boolean isSatisfiedBy(Match match) {
        return match.isBeginnerFriendly();
    }
}

// ---------------------------------------------------------------------
// 5. Context class
// ---------------------------------------------------------------------
class MatchSearchService {

    List<Match> search(List<Match> matches, Specification<Match> specification) {
        return matches.stream()
                .filter(specification::isSatisfiedBy)
                .collect(Collectors.toList());
    }
}

// ---------------------------------------------------------------------
// 6. Example usage
//    "Beginner-friendly Padel match within 5 km and at most 50 SAR"
// ---------------------------------------------------------------------
public class SpecificationDemo_SE323 {

    public static void main(String[] args) {
        Location player = new Location(24.7136, 46.6753);  
        LocalDateTime evening = LocalDateTime.now().plusDays(1).withHour(20).withMinute(0);

        List<Match> matches = new ArrayList<>();
        matches.add(new Match("M1", Sport.PADEL, evening, new Location(24.7200, 46.6800),
                SkillLevel.BEGINNER, SkillLevel.INTERMEDIATE, 40, true));
        matches.add(new Match("M2", Sport.PADEL, evening, new Location(24.7300, 46.6900),
                SkillLevel.INTERMEDIATE, SkillLevel.ADVANCED, 80, false));
        matches.add(new Match("M3", Sport.FOOTBALL, evening, new Location(24.7150, 46.6770),
                SkillLevel.BEGINNER, SkillLevel.ADVANCED, 30, true));
        matches.add(new Match("M4", Sport.PADEL, evening, new Location(24.9000, 46.9000),
                SkillLevel.BEGINNER, SkillLevel.BEGINNER, 45, true));

        Specification<Match> filter =
                new SportSpecification(Sport.PADEL)
                        .and(new BeginnerFriendlySpecification())
                        .and(new DistanceSpecification(player, 5.0))
                        .and(new PriceSpecification(50.0));

        MatchSearchService service = new MatchSearchService();
        List<Match> results = service.search(matches, filter);

        System.out.println("Matches found: " + results.size());
        results.forEach(System.out::println);        
        Specification<Match> advanced =
                new SportSpecification(Sport.PADEL)
                        .or(new SportSpecification(Sport.TENNIS))
                        .and(new BeginnerFriendlySpecification().not());

        System.out.println("\nAdvanced racket matches: " + service.search(matches, advanced).size());
    }
}