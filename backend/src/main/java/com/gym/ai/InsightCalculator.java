package com.gym.ai;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Turns a member's workout log into stats and plain-language observations.
 * Pure logic (no database, no LLM), so it is deterministic and unit-testable.
 */
public final class InsightCalculator {

    private InsightCalculator() {
    }

    public record Entry(LocalDate date, String type, int minutes) {
    }

    public record Stats(int sessionsLast7, int sessionsPrev7, int sessionsLast30,
                        int minutesLast7, int minutesLast30, int streakDays,
                        String favoriteType, double favoriteShare, double avgPerWeek) {
    }

    public static Stats stats(List<Entry> entries, LocalDate today) {
        int last7 = 0, prev7 = 0, last30 = 0, last28 = 0, min7 = 0, min30 = 0;
        Set<LocalDate> days = new HashSet<>();
        Map<String, Integer> typeCounts = new TreeMap<>();

        for (Entry e : entries) {
            if (e.date().isAfter(today)) {
                continue;
            }
            long ago = ChronoUnit.DAYS.between(e.date(), today);
            days.add(e.date());
            if (ago <= 6) {
                last7++;
                min7 += e.minutes();
            } else if (ago <= 13) {
                prev7++;
            }
            if (ago <= 27) {
                last28++;
            }
            if (ago <= 29) {
                last30++;
                min30 += e.minutes();
                typeCounts.merge(e.type(), 1, Integer::sum);
            }
        }

        String favorite = "None yet";
        int favoriteCount = 0;
        for (Map.Entry<String, Integer> t : typeCounts.entrySet()) {
            if (t.getValue() > favoriteCount) {
                favorite = t.getKey();
                favoriteCount = t.getValue();
            }
        }
        double share = last30 == 0 ? 0 : (double) favoriteCount / last30;

        LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }

        double avg = Math.round(last28 / 4.0 * 10) / 10.0;
        return new Stats(last7, prev7, last30, min7, min30, streak, favorite, share, avg);
    }

    public static List<String> observations(Stats s) {
        List<String> out = new ArrayList<>();
        if (s.sessionsLast30() == 0) {
            out.add("You haven't logged any sessions in the last 30 days. Log your first workout to start seeing insights.");
            return out;
        }

        if (s.sessionsLast7() == 0) {
            out.add("No sessions logged in the past 7 days - even a 20-minute session restarts your momentum.");
        } else if (s.sessionsLast7() >= 5) {
            out.add("Big week: " + s.sessionsLast7() + " sessions. Make sure you schedule at least one full rest day for recovery.");
        } else {
            out.add("You trained " + s.sessionsLast7() + (s.sessionsLast7() == 1 ? " time" : " times") + " in the past 7 days.");
        }

        if (s.sessionsPrev7() > 0 && s.sessionsLast7() > s.sessionsPrev7()) {
            out.add("That's up from " + s.sessionsPrev7() + " the week before - nice progress.");
        } else if (s.sessionsLast7() < s.sessionsPrev7()) {
            out.add("That's down from " + s.sessionsPrev7() + " the week before - try booking your next sessions in advance.");
        }

        if (s.streakDays() >= 3) {
            out.add("You're on a " + s.streakDays() + "-day streak. Keep it going, but rest when your body asks for it.");
        }

        if (s.avgPerWeek() < 3) {
            out.add("You're averaging " + s.avgPerWeek() + " sessions a week. Aiming for 3 a week is a good target - consistency beats intensity.");
        }

        if (s.sessionsLast30() >= 5 && s.favoriteShare() > 0.6) {
            out.add("Most of your sessions are " + s.favoriteType() + ". Mixing in a different type (like mobility or cardio) improves balance.");
        }
        return out;
    }
}
