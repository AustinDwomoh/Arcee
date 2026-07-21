package edu.augustana.csc305.project.controller;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import edu.augustana.csc305.project.models.Court;
import edu.augustana.csc305.project.models.Matches;
import edu.augustana.csc305.project.models.Referee;
import edu.augustana.csc305.project.models.Student;
import edu.augustana.csc305.project.models.Team;
import edu.augustana.csc305.project.models.Tournament;

public class AppCache {

    // ====================================
    // Shared cache entry with timestamp
    // ====================================
    private static class Entry<T> {
        final T value;
        final long timestamp;

        Entry(T value) {
            this.value = value;
            this.timestamp = System.currentTimeMillis();
        }
    }

    // ====================================
    // Generic cache engine (per-type TTL)
    // ====================================
    private static class CacheMap<K, V> {
        private final long ttl;
        private final Map<K, Entry<V>> map = new ConcurrentHashMap<>();

        CacheMap(long ttlMillis) {
            this.ttl = ttlMillis;
        }

        public V get(K key) {
            Entry<V> entry = map.get(key);
            if (entry == null)
                return null;

            long age = System.currentTimeMillis() - entry.timestamp;
            if (age > ttl) {
                map.remove(key); // expired → drop
                return null;
            }

            return entry.value;
        }

        public void put(K key, V value) {
            map.put(key, new Entry<>(value));
        }

        public void remove(K key) {
            map.remove(key);
        }

        public void clear() {
            map.clear();
        }

        /** Cleanup expired items */
        public void clean() {
            long now = System.currentTimeMillis();
            map.entrySet().removeIf(e -> now - e.getValue().timestamp > ttl);
        }
    }

    // ====================================
    // Automatic cleanup scheduler
    // ====================================
    static {
        ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor();
        cleaner.scheduleAtFixedRate(() -> {
            TeamsCache.cache.clean();
            RefereeCache.cache.clean();
            StudentCache.cache.clean();
            CourtCache.byId.clean();
            CourtCache.nameToId.clean();
            MatchCache.cache.clean();
            TournamentCache.cache.clean();
            OtpCache.cache.clean();
        }, 30, 30, TimeUnit.SECONDS); // run every 30 sec
    }

    // ====================================
    // INDIVIDUAL CACHES
    // Each with custom TTL
    // ====================================

    public static class TeamsCache {
        // Teams rarely change → long TTL
        private static final CacheMap<String, Team> cache = new CacheMap<>(1 * 60 * 1000); // 5 min

        public static Team get(String name) {
            return cache.get(name);
        }

        public static void put(String name, Team t) {
            cache.put(name, t);
        }

        public static void clear() {
            cache.clear();
        }
    }

    public static class RefereeCache {
        private static final CacheMap<UUID, Referee> cache = new CacheMap<>(60 * 60 * 1000);

        public static Referee get(UUID id) {
            return cache.get(id);
        }

        public static void put(UUID id, Referee r) {
            cache.put(id, r);
        }

        public static void clear() {
            cache.clear();
        }
    }

    public static class StudentCache {
        private static final CacheMap<UUID, Student> cache = new CacheMap<>(2 * 60 * 1000);

        public static Student get(UUID id) {
            return cache.get(id);
        }

        public static void put(UUID id, Student s) {
            cache.put(id, s);
        }

        public static void clear() {
            cache.clear();
        }
    }

    public static class CourtCache {
        private static final CacheMap<Integer, Court> byId = new CacheMap<>(60 * 60 * 1000);
        private static final CacheMap<String, Integer> nameToId = new CacheMap<>(60 * 60 * 1000);

        public static Court get(int id) {
            return byId.get(id);
        }

        public static Court get(String name) {
            Integer id = nameToId.get(name);
            return (id == null) ? null : byId.get(id);
        }

        public static void put(int id, String name, Court c) {
            byId.put(id, c);
            nameToId.put(name, id);
        }

        public static void clear() {
            byId.clear();
            nameToId.clear();
        }
    }

    public static class MatchCache {
        // Matches change fast → short TTL
        private static final CacheMap<Long, Matches> cache = new CacheMap<>(20 * 1000); // 20 seconds

        public static Matches get(Long id) {
            return cache.get(id);
        }

        public static void put(Long id, Matches m) {
            cache.put(id, m);
        }

        public static void clear() {
            cache.clear();
        }
    }

    public static class TournamentCache {
        // Tournaments change infrequently → long TTL
        private static final CacheMap<Long, Tournament> cache = new CacheMap<>(2 * 60 * 1000); // 2 min

        public static Tournament get(Long id) {
            return cache.get(id);
        }

        public static Tournament get(String name) {
            // Linear search by name
            for (Map.Entry<Long, Entry<Tournament>> e : cache.map.entrySet()) {
                if (e.getValue().value.getName().equalsIgnoreCase(name)) {
                    // Check TTL
                    long age = System.currentTimeMillis() - e.getValue().timestamp;
                    if (age <= cache.ttl) {
                        return e.getValue().value;
                    } else {
                        cache.map.remove(e.getKey()); // expired
                        return null;
                    }
                }
            }
            return null;
        }

        public static void put(Long id, Tournament t) {
            cache.put(id, t);
        }

        public static void clear() {
            cache.clear();
        }
    }

    public static class OtpCache {
        private static final CacheMap<String, String> cache = new CacheMap<>(10 * 60 * 1000); // 10 min TTL

        public static void put(String email, String code) {
            cache.put(email, code);
        }

        public static String get(String email) {
            return cache.get(email);
        }

        public static void remove(String email) {
            cache.remove(email);
        }

        public static void clear() {
            cache.clear();
        }

    }
}
