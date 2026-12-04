package map;

import common.Direction;
import common.Position;
import exception.InvalidMapException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MapLoader {
    private static final String ALLOWED_SYMBOLS = "#DR.PEBXSGL";

    public GameMap load(String file) throws InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(file));
        } catch (IOException e) {
            throw new InvalidMapException("File map tidak dapat dibaca: " + file);
        }
        List<String> rows = new ArrayList<>();
        Position[] arena = null;
        Position remote = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("ARENA")) {
                int[] values = parseNumbers(line, 4);
                arena = new Position[] {new Position(values[0], values[1]), new Position(values[2], values[3])};
            } else if (line.startsWith("REMOTE")) {
                int[] values = parseNumbers(line, 2);
                remote = new Position(values[0], values[1]);
            } else {
                rows.add(line);
            }
        }
        if (rows.size() != GameMap.HEIGHT) {
            throw new InvalidMapException("Map harus memiliki " + GameMap.HEIGHT + " baris, ditemukan " + rows.size() + ".");
        }
        if (arena == null) {
            throw new InvalidMapException("Baris ARENA x1 y1 x2 y2 belum ditentukan.");
        }
        if (remote == null) {
            throw new InvalidMapException("Baris REMOTE x y belum ditentukan.");
        }
        char[][] layout = new char[GameMap.HEIGHT][];
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            if (row.length() != GameMap.WIDTH) {
                throw new InvalidMapException("Baris " + (y + 1) + " harus " + GameMap.WIDTH + " kolom, ditemukan " + row.length() + ".");
            }
            for (char c : row.toCharArray()) {
                if (ALLOWED_SYMBOLS.indexOf(c) < 0) {
                    throw new InvalidMapException("Simbol '" + c + "' pada baris " + (y + 1) + " tidak dikenal.");
                }
            }
            layout[y] = row.toCharArray();
        }
        GameMap map = new GameMap(layout, arena[0], arena[1], remote);
        validate(map);
        return map;
    }

    private int[] parseNumbers(String line, int count) throws InvalidMapException {
        String[] parts = line.split("\\s+");
        if (parts.length != count + 1) {
            throw new InvalidMapException("Format salah: " + line);
        }
        int[] values = new int[count];
        try {
            for (int i = 0; i < count; i++) {
                values[i] = Integer.parseInt(parts[i + 1]);
            }
        } catch (NumberFormatException e) {
            throw new InvalidMapException("Angka tidak valid: " + line);
        }
        return values;
    }

    public void validate(GameMap map) throws InvalidMapException {
        if (map.getWidth() != GameMap.WIDTH || map.getHeight() != GameMap.HEIGHT) {
            throw new InvalidMapException("Ukuran map harus 14 x 10.");
        }
        requireCount(map, 'P', 1, "spawn Player");
        requireCount(map, 'E', 5, "spawn Normal Enemy");
        requireCount(map, 'B', 1, "spawn Boss");
        requireCount(map, 'X', 1, "pintu keluar");
        if (map.countSymbol('#') == 0 || map.countSymbol('D') == 0) {
            throw new InvalidMapException("Map wajib memiliki Indestructible Block dan Destructible Block.");
        }
        if (!map.isInside(map.getRemotePosition()) || map.getSymbolAt(map.getRemotePosition()) != 'D') {
            throw new InvalidMapException("REMOTE harus berada pada Destructible Block.");
        }
        if (!map.isInArena(map.getBossSpawn())) {
            throw new InvalidMapException("Spawn Boss harus berada di dalam ARENA.");
        }
        Set<Position> reachable = reachableFrom(map, map.getPlayerSpawn());
        if (!reachable.contains(map.getBossSpawn())) {
            throw new InvalidMapException("Player tidak memiliki jalur menuju area boss.");
        }
        if (!reachable.contains(map.getExit())) {
            throw new InvalidMapException("Player tidak memiliki jalur menuju pintu keluar.");
        }
    }

    private void requireCount(GameMap map, char symbol, int expected, String name) throws InvalidMapException {
        int actual = map.countSymbol(symbol);
        if (actual != expected) {
            throw new InvalidMapException("Jumlah " + name + " harus " + expected + ", ditemukan " + actual + ".");
        }
    }

    private Set<Position> reachableFrom(GameMap map, Position start) {
        Set<Position> visited = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = current.translate(d);
                if (map.isInside(next) && map.getSymbolAt(next) != '#' && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }
}
