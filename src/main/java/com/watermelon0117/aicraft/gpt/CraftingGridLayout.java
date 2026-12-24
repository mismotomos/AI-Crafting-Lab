package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Describes the exact geometry of the AI table's ordered 3x3 grid.
 *
 * The ingredient multiset is deliberately not enough to identify a recipe:
 * moving an ingredient to another cell changes the layout signature and the
 * prompt context. This class describes geometry only; it does not invent a
 * gameplay category or claim a mechanic.
 */
public final class CraftingGridLayout {
    private CraftingGridLayout() {
    }

    public record Layout(
            String occupancyMask,
            String itemIdentityPattern,
            List<Integer> rowCounts,
            List<Integer> columnCounts,
            int occupiedSlots,
            int distinctItemIdentities,
            boolean horizontalSymmetry,
            boolean verticalSymmetry,
            boolean rotationalSymmetry,
            int connectedComponents,
            int isolatedSlots,
            String itemGroups,
            String motifId,
            String motifDescription,
            String signature
    ) {
    }

    /** Builds a layout from the nine actual ItemStacks, preserving namespaced identity. */
    public static Layout analyze(ItemStackArray recipe) {
        if (recipe == null || recipe.items == null || recipe.items.length != 9) {
            return analyze(new String[9]);
        }
        String[] identities = new String[9];
        for (int i = 0; i < 9; i++) {
            ItemStack stack = recipe.items[i];
            if (stack == null || stack.isEmpty()) {
                identities[i] = "";
                continue;
            }
            Item item = stack.getItem();
            var id = BuiltInRegistries.ITEM.getKey(item);
            identities[i] = id == null ? item.getClass().getName() : id.toString();
        }
        return analyze(identities);
    }

    /**
     * Pure identity-based analyzer used by verification fixtures. Empty cells
     * may be null, blank, "empty", or "EMPTY". Full IDs should be supplied.
     */
    public static Layout analyze(String[] slotIdentities) {
        String[] ids = new String[9];
        if (slotIdentities != null) {
            System.arraycopy(slotIdentities, 0, ids, 0, Math.min(9, slotIdentities.length));
        }
        for (int i = 0; i < 9; i++) {
            ids[i] = normalizeIdentity(ids[i]);
        }

        Map<String, Character> symbols = new LinkedHashMap<>();
        Map<Character, List<Integer>> slotsBySymbol = new LinkedHashMap<>();
        char[] occupancy = new char[9];
        char[] itemPattern = new char[9];
        Arrays.fill(occupancy, '.');
        Arrays.fill(itemPattern, '.');

        int[] rows = new int[3];
        int[] columns = new int[3];
        int occupied = 0;
        for (int i = 0; i < 9; i++) {
            String id = ids[i];
            if (id.isEmpty()) continue;
            occupied++;
            occupancy[i] = 'X';
            rows[i / 3]++;
            columns[i % 3]++;
            char symbol = symbols.computeIfAbsent(id, ignored -> (char) ('A' + symbols.size()));
            itemPattern[i] = symbol;
            slotsBySymbol.computeIfAbsent(symbol, ignored -> new ArrayList<>()).add(i);
        }

        String occupancyMask = rowsOf(occupancy);
        String identityMask = rowsOf(itemPattern);
        StringBuilder groups = new StringBuilder();
        for (Map.Entry<String, Character> entry : symbols.entrySet()) {
            if (!groups.isEmpty()) groups.append("; ");
            List<Integer> positions = slotsBySymbol.get(entry.getValue());
            groups.append(entry.getValue()).append('=').append(entry.getKey())
                    .append("@[").append(join(positions)).append(']');
        }

        boolean horizontal = symmetric(occupancy, true);
        boolean vertical = symmetric(occupancy, false);
        boolean rotational = symmetric180(occupancy);
        int components = connectedComponents(occupancy);
        int isolated = isolatedSlots(occupancy);
        String motifId = motifId(occupancyMask);
        String motifDescription = motifDescription(motifId);
        String signature = occupancyMask + "|" + identityMask + "|" + groups;

        return new Layout(
                occupancyMask,
                identityMask,
                List.of(rows[0], rows[1], rows[2]),
                List.of(columns[0], columns[1], columns[2]),
                occupied,
                symbols.size(),
                horizontal,
                vertical,
                rotational,
                components,
                isolated,
                groups.toString().isEmpty() ? "none" : groups.toString(),
                motifId,
                motifDescription,
                signature
        );
    }

    public static String describe(ItemStackArray recipe) {
        return describe(analyze(recipe));
    }

    public static String describe(String[] slotIdentities) {
        return describe(analyze(slotIdentities));
    }

    public static String describe(Layout layout) {
        if (layout == null) return "Crafting layout: UNKNOWN.";
        return "Exact 3x3 geometry (row-major slot order 0..8):\n"
                + "occupancy_mask=" + layout.occupancyMask() + "\n"
                + "item_identity_pattern=" + layout.itemIdentityPattern() + "\n"
                + "row_counts_top_to_bottom=" + layout.rowCounts() + "\n"
                + "column_counts_left_to_right=" + layout.columnCounts() + "\n"
                + "occupied_slots=" + layout.occupiedSlots()
                + "; distinct_item_identities=" + layout.distinctItemIdentities() + "\n"
                + "symmetry_horizontal=" + layout.horizontalSymmetry()
                + "; symmetry_vertical=" + layout.verticalSymmetry()
                + "; symmetry_180=" + layout.rotationalSymmetry() + "\n"
                + "connected_components=" + layout.connectedComponents()
                + "; isolated_slots=" + layout.isolatedSlots() + "\n"
                + "item_groups=" + layout.itemGroups() + "\n"
                + "geometric_motif=" + layout.motifId() + " (" + layout.motifDescription() + ")\n"
                + "layout_signature=" + layout.signature() + "\n"
                + "RULE: slot coordinates are semantic. The same ingredient multiset in different cells is a different recipe; do not flatten, sort, or treat the grid as shapeless.";
    }

    /** Three conservative names for an unsupported layout; none claims a tool mechanic. */
    public static String suggestedName(String materialName, Layout layout, int variant, boolean russian) {
        String material = materialName == null || materialName.isBlank()
                ? (russian ? "Материальная" : "Crafted")
                : materialName.trim();
        int index = Math.floorMod(variant, 3);
        String[] english = switch (layout == null ? "custom_grid" : layout.motifId()) {
            case "split_top_corners_over_base" -> new String[]{
                    "Corner Base Assembly", "Timber Support Layout", "Corner-Balanced Formation"};
            case "horizontal_row" -> new String[]{
                    "Horizontal Assembly", "Layered Row", "Linear Formation"};
            case "vertical_column" -> new String[]{
                    "Vertical Assembly", "Stacked Formation", "Column Layout"};
            case "outer_frame" -> new String[]{
                    "Frame Assembly", "Border Formation", "Enclosed Layout"};
            case "plus_cross" -> new String[]{
                    "Cross Assembly", "Center-Supported Layout", "Balanced Formation"};
            case "diagonal_line" -> new String[]{
                    "Diagonal Assembly", "Offset Formation", "Diagonal Layout"};
            case "four_corners" -> new String[]{
                    "Corner Assembly", "Four-Corner Frame", "Corner Layout"};
            default -> new String[]{
                    "Grid Assembly", "Structured Formation", "Material Layout"};
        };
        String[] russianNames = switch (layout == null ? "custom_grid" : layout.motifId()) {
            case "split_top_corners_over_base" -> new String[]{
                    "Угловая сборка", "Конструкция с опорным основанием", "Симметричная деревянная форма"};
            case "horizontal_row" -> new String[]{
                    "Горизонтальная сборка", "Материальный ряд", "Линейная конструкция"};
            case "vertical_column" -> new String[]{
                    "Вертикальная сборка", "Составная колонна", "Структурированная стойка"};
            case "outer_frame" -> new String[]{
                    "Рамочная сборка", "Контурная конструкция", "Замкнутая форма"};
            case "plus_cross" -> new String[]{
                    "Крестовая сборка", "Центральная конструкция", "Сбалансированная форма"};
            case "diagonal_line" -> new String[]{
                    "Диагональная сборка", "Смещённая конструкция", "Диагональная форма"};
            case "four_corners" -> new String[]{
                    "Угловая сборка", "Четырёхугольная рамка", "Угловая конструкция"};
            default -> new String[]{
                    "Сборка по сетке", "Структурированная форма", "Материальная композиция"};
        };
        return material + " " + (russian ? russianNames[index] : english[index]);
    }

    public static String safeKey(Layout layout) {
        if (layout == null) return "unknown_layout";
        String value = layout.motifId() + "_" + layout.occupancyMask().replace('/', '_')
                + "_" + layout.itemIdentityPattern().replace('/', '_').toLowerCase(java.util.Locale.ROOT);
        return value.replaceAll("[^a-z0-9_]+", "_");
    }

    private static String normalizeIdentity(String id) {
        if (id == null) return "";
        String value = id.trim();
        return value.isEmpty() || value.equalsIgnoreCase("empty") ? "" : value;
    }

    private static String rowsOf(char[] cells) {
        return new String(cells, 0, 3) + "/" + new String(cells, 3, 3)
                + "/" + new String(cells, 6, 3);
    }

    private static String join(List<Integer> values) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.append(',');
            out.append(values.get(i));
        }
        return out.toString();
    }

    private static boolean symmetric(char[] cells, boolean horizontal) {
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                int other = horizontal ? y * 3 + (2 - x) : (2 - y) * 3 + x;
                if ((cells[y * 3 + x] == '.') != (cells[other] == '.')) return false;
            }
        }
        return true;
    }

    private static boolean symmetric180(char[] cells) {
        for (int i = 0; i < 9; i++) {
            if ((cells[i] == '.') != (cells[8 - i] == '.')) return false;
        }
        return true;
    }

    private static int connectedComponents(char[] cells) {
        boolean[] visited = new boolean[9];
        int components = 0;
        for (int i = 0; i < 9; i++) {
            if (cells[i] == '.' || visited[i]) continue;
            components++;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(i);
            visited[i] = true;
            while (!queue.isEmpty()) {
                int current = queue.removeFirst();
                int x = current % 3;
                int y = current / 3;
                int[] neighbours = {
                        x > 0 ? current - 1 : -1,
                        x < 2 ? current + 1 : -1,
                        y > 0 ? current - 3 : -1,
                        y < 2 ? current + 3 : -1
                };
                for (int neighbour : neighbours) {
                    if (neighbour >= 0 && !visited[neighbour] && cells[neighbour] == 'X') {
                        visited[neighbour] = true;
                        queue.addLast(neighbour);
                    }
                }
            }
        }
        return components;
    }

    private static int isolatedSlots(char[] cells) {
        int isolated = 0;
        for (int i = 0; i < 9; i++) {
            if (cells[i] != 'X') continue;
            int x = i % 3;
            int y = i / 3;
            boolean hasNeighbour = (x > 0 && cells[i - 1] == 'X')
                    || (x < 2 && cells[i + 1] == 'X')
                    || (y > 0 && cells[i - 3] == 'X')
                    || (y < 2 && cells[i + 3] == 'X');
            if (!hasNeighbour) isolated++;
        }
        return isolated;
    }

    private static String motifId(String mask) {
        return switch (mask) {
            case "X.X/.../XXX" -> "split_top_corners_over_base";
            case "XXX/.../..." , ".../XXX/...", ".../.../XXX" -> "horizontal_row";
            case "X../X../X..", ".X./.X./.X.", "..X/..X/..X" -> "vertical_column";
            case "XXX/X.X/XXX" -> "outer_frame";
            case ".X./XXX/.X." -> "plus_cross";
            case "X../.X./..X", "..X/.X./X.." -> "diagonal_line";
            case "X.X/.../X.X" -> "four_corners";
            default -> "custom_grid";
        };
    }

    private static String motifDescription(String motifId) {
        return switch (motifId) {
            case "split_top_corners_over_base" -> "two separated top-corner cells above one continuous bottom row";
            case "horizontal_row" -> "one complete horizontal row";
            case "vertical_column" -> "one complete vertical column";
            case "outer_frame" -> "occupied outer border with the center empty";
            case "plus_cross" -> "center cell and its four orthogonal neighbours";
            case "diagonal_line" -> "three cells on a diagonal";
            case "four_corners" -> "four corner cells with the center row and column empty";
            default -> "custom or mixed 3x3 arrangement; preserve every exact slot";
        };
    }
}
