// file: src/main/java/fr/example/gui/parser/GuiParser.java
package fr.example.gui.parser;

import fr.example.gui.GuiScreen;
import fr.example.gui.elements.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;

public final class GuiParser {

    private GuiParser() {}

    public static GuiScreen parse(Path file) {

        String screenId =
                file.getFileName().toString().replace(".gui", "");

        GuiScreen screen = new GuiScreen(screenId);

        GuiBlock root = new GuiBlock("__root__");

        Deque<GuiElement> stack = new ArrayDeque<>();
        stack.push(root);

        Deque<GuiList> listStack = new ArrayDeque<>();
        Deque<GuiBlock> listTemplateBlocks = new ArrayDeque<>();

        try (BufferedReader br = Files.newBufferedReader(file)) {

            String line;
            while ((line = br.readLine()) != null) {

                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("//"))
                    continue;

                if (line.startsWith("gui ") && line.endsWith("{")) {
                    continue;
                }

                if (line.endsWith("{")) {

                    String header = line.substring(0, line.length() - 1).trim();

                    String type;
                    String id;

                    int firstSpace = header.indexOf(' ');
                    if (firstSpace < 0) {
                        type = header;
                        id = type + "_" + System.nanoTime();
                    } else {
                        type = header.substring(0, firstSpace).trim();
                        id = header.substring(firstSpace + 1).trim();
                        id = stripQuotes(id);
                        if (id.isEmpty()) id = type + "_" + System.nanoTime();
                    }

                    GuiElement element = create(type, id);

                    if (element instanceof GuiList list) {

                        GuiListTemplate tpl = new GuiListTemplate();
                        list.setTemplate(tpl);

                        GuiElement parent = stack.peek();
                        if (parent instanceof GuiBlock b) b.add(list);
                        else screen.addElement(list);

                        stack.push(list);
                        listStack.push(list);
                        continue;
                    }

                    if (!listStack.isEmpty()
                            && stack.peek() instanceof GuiList
                            && element instanceof GuiBlock block) {

                        listTemplateBlocks.push(block);
                        stack.push(block);
                        continue;
                    }

                    GuiElement parent = stack.peek();
                    if (parent instanceof GuiBlock b) b.add(element);
                    else screen.addElement(element);

                    stack.push(element);
                    continue;
                }

                if (line.equals("}")) {

                    GuiElement closed = stack.pop();

                    if (!listTemplateBlocks.isEmpty()
                            && closed == listTemplateBlocks.peek()) {

                        GuiBlock tplBlock = listTemplateBlocks.pop();
                        GuiList currentList = listStack.peek();

                        for (GuiElement child : tplBlock.getChildren()) {
                            currentList.getTemplate().add(child);
                        }
                        continue;
                    }

                    if (closed instanceof GuiList) {
                        listStack.pop();
                    }
                    continue;
                }

                if (line.contains("=")) {
                    String[] kv = line.split("=", 2);
                    String key = kv[0].trim();
                    Object value = parseValue(kv[1].trim());

                    GuiElement target = stack.peek();
                    boolean isRootTarget = (target == root);

                    if (isRootTarget) {

                        if ("blocks_input".equals(key)) {
                            if (value instanceof Boolean b) screen.setBlocksMapInput(b);
                            else if (value instanceof Number n) screen.setBlocksMapInput(n.intValue() != 0);
                            else screen.setBlocksMapInput("true".equalsIgnoreCase(value.toString()));
                            continue;
                        }

                        if ("movable".equals(key)) {
                            if (value instanceof Boolean b) screen.setMovable(b);
                            else if (value instanceof Number n) screen.setMovable(n.intValue() != 0);
                            else screen.setMovable("true".equalsIgnoreCase(value.toString()));
                            continue;
                        }
                    }

                    applyProperty(target, key, value);
                }
            }

        } catch (IOException e) {
            throw new RuntimeException("GUI parse error: " + screenId, e);
        }

        for (GuiElement e : root.getChildren()) {
            screen.addElement(e);
        }

        return screen;
    }

    private static GuiElement create(String type, String id) {
        return switch (type) {
            case "picture" -> new GuiPicture(id);
            case "text" -> new GuiText(id);
            case "dynamic_text" -> new GuiText(id);
            case "button" -> new GuiButton(id);
            case "list" -> new GuiList(id);
            case "block" -> new GuiBlock(id);
            case "ghost" -> new GuiGhost(id);
            case "half_donut" -> new GuiHalfDonut(id);
            case "party_color" -> new GuiPartyColor(id);
            case "slider" -> new GuiSlider(id);

            case "scrollbar", "v_scrollbar" -> new GuiScrollBar(id);
            case "h_scrollbar", "hscrollbar" -> new GuiHScrollBar(id);

            case "progress_bar" -> new GuiProgressBar(id);

            case "national_projects_tree", "national_project_tree" -> new GuiNationalProjectsTree(id);

            default -> throw new RuntimeException("Unknown GUI element: " + type);
        };
    }

    private static void applyProperty(GuiElement e, String key, Object v) {

        if (e instanceof GuiNationalProjectsTree t) {
            switch (key) {
                case "dataset" -> t.setDataset(v == null ? null : v.toString());

                case "scroll_x", "scrollX" -> {
                    String s = v == null ? null : v.toString().trim();
                    if (s != null && s.startsWith("@")) s = s.substring(1).trim();
                    t.setScrollX(s);
                }

                case "scroll_y", "scrollY", "tree_scroll_y", "scroll_y_tree", "scrollYTree" -> {
                    String s = v == null ? null : v.toString().trim();
                    if (s != null && s.startsWith("@")) s = s.substring(1).trim();
                    t.setScrollY(s);
                }

                case "select_action_prefix", "selectActionPrefix" ->
                        t.setSelectActionPrefix(v == null ? null : v.toString());

                default -> { }
            }

            if ("dataset".equals(key)
                    || "scroll_x".equals(key) || "scrollX".equals(key)
                    || "scroll_y".equals(key) || "scrollY".equals(key)
                    || "tree_scroll_y".equals(key) || "scroll_y_tree".equals(key) || "scrollYTree".equals(key)
                    || "select_action_prefix".equals(key) || "selectActionPrefix".equals(key)) {
                return;
            }
        }

        if (e instanceof GuiProgressBar pb) {
            switch (key) {
                case "color" -> {
                    pb.setColor(v == null ? null : v.toString());
                    return;
                }
                case "background" -> {
                    pb.setBackground(v == null ? null : v.toString());
                    return;
                }
                case "value" -> {
                    pb.setValue(v == null ? null : v.toString());
                    return;
                }
                case "border" -> {
                    pb.setBorder(v == null ? null : v.toString());
                    return;
                }
                case "draw_border" -> {
                    pb.setDrawBorder(parseBool(v));
                    return;
                }
                default -> {
                }
            }
        }

        switch (key) {
            case "x" -> { if (v instanceof Number n) e.setX(n.intValue()); }
            case "y" -> { if (v instanceof Number n) e.setY(n.intValue()); }
            case "width" -> setW(e, v);
            case "height" -> setH(e, v);

            case "anchor" -> {
                if (v instanceof String s) e.setAnchor(s);
            }

            case "source" -> {
                if (e instanceof GuiPicture p) p.setSource(v.toString());
            }

            case "text", "value" -> {
                if (e instanceof GuiText t) t.setText(v.toString());
                if (e instanceof GuiButton b) b.setText(v.toString());
            }

            case "background" -> {
                if (e instanceof GuiButton b) b.setBackground(v.toString());
            }

            case "transparent" -> {
                if (e instanceof GuiButton b && v instanceof Boolean bool) b.setTransparent(bool);
                else if (e instanceof GuiButton b && v instanceof Number n) b.setTransparent(n.intValue() != 0);
                else if (e instanceof GuiButton b) b.setTransparent("true".equalsIgnoreCase(v.toString()));
            }

            case "drag_handle", "dragHandle" -> {
                if (v instanceof Boolean b) e.setDragHandle(b);
                else if (v instanceof Number n) e.setDragHandle(n.intValue() != 0);
                else e.setDragHandle("true".equalsIgnoreCase(v.toString()));
            }

            case "visible" -> {
                if (v instanceof Boolean b) {
                    e.setVisible(b);
                    e.setVisibleBinding(null);
                } else if (v instanceof Number n) {
                    int iv = n.intValue();
                    e.setVisible(iv != 0);
                    e.setVisibleBinding(null);
                } else {
                    String s = v.toString().trim();
                    if (s.startsWith("@")) {
                        e.setVisible(true);
                        e.setVisibleBinding(s);
                    } else if ("false".equalsIgnoreCase(s) || "0".equals(s)) {
                        e.setVisible(false);
                        e.setVisibleBinding(null);
                    } else {
                        e.setVisible(true);
                        e.setVisibleBinding(null);
                    }
                }
            }

            case "visibleBinding", "visible_binding" -> {
                String s = v == null ? null : v.toString().trim();
                if (s == null || s.isBlank()) {
                    e.setVisibleBinding(null);
                } else {
                    if (!s.startsWith("@")) s = "@" + s;
                    e.setVisible(true);
                    e.setVisibleBinding(s);
                }
            }

            case "data" -> {
                if (e instanceof GuiHalfDonut d) {
                    String s = v == null ? null : v.toString().trim();
                    if (s != null && s.startsWith("@")) {
                        s = s.substring(1).trim();
                    }
                    d.setData(s);
                }
            }

            case "side" -> {
                if (e instanceof GuiHalfDonut d) d.setSide(v.toString());
            }

            case "slot_height" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setSlotHeight(n.intValue());
            }
            case "slot_spacing_y", "slot_spacing" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setSlotSpacingY(n.intValue());
            }
            case "slot_spacing_x" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setSlotSpacingX(n.intValue());
            }
            case "slot_width" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setSlotWidth(n.intValue());
            }
            case "maxXslot", "max_x_slot" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setMaxXslot(n.intValue());
            }
            case "maxYslot", "max_y_slot" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setMaxYslot(n.intValue());
            }
            case "maxslot", "max_slots" -> {
                if (e instanceof GuiList list && v instanceof Number n) list.setMaxSlots(n.intValue());
            }
            case "count" -> {
                if (e instanceof GuiList list) {
                    if (v instanceof Number n) list.setCount(n.intValue());
                    else list.setCountBinding(v.toString());
                }
            }

            case "enabledBinding", "enabled_binding", "enabled" -> {
                if (e instanceof GuiButton b) {
                    String s = v.toString().trim();
                    b.setEnabledBinding(s);
                }
            }

            case "scroll_y", "scrollY" -> {
                if (e instanceof GuiList list) {
                    String s = v.toString().trim();
                    if (s.startsWith("@")) s = s.substring(1).trim();
                    list.setScrollYBinding(s);
                }
            }

            case "scroll_x", "scrollX" -> {
                if (e instanceof GuiList list) {
                    String s = v.toString().trim();
                    if (s.startsWith("@")) s = s.substring(1).trim();
                    list.setScrollXBinding(s);
                }
            }

            case "max_width", "maxWidth" -> {
                if (e instanceof GuiText t && v instanceof Number n) t.setMaxWidth(n.intValue());
                else if (e instanceof GuiText t) {
                    try { t.setMaxWidth(Integer.parseInt(v.toString().trim())); } catch (Exception ignored) {}
                }
            }

            case "min" -> {
                if (e instanceof GuiSlider s && v instanceof Number n) s.setMin(n.floatValue());
                else if (e instanceof GuiSlider s) s.setMin(v.toString());
            }
            case "max" -> {
                if (e instanceof GuiSlider s && v instanceof Number n) s.setMax(n.floatValue());
                else if (e instanceof GuiSlider s) s.setMax(v.toString());
            }
            case "step" -> {
                if (e instanceof GuiSlider s && v instanceof Number n) s.setStep(n.floatValue());
                else if (e instanceof GuiSlider s) s.setStep(v.toString());
            }

            case "bind" -> {
                String s = v.toString().trim();
                if (s.startsWith("@")) s = s.substring(1).trim();

                if (e instanceof GuiSlider sl) sl.setBind(s);
                if (e instanceof GuiScrollBar sb) sb.setBind(s);
            }

            case "action" -> {
                if (e instanceof GuiButton b) b.setAction(v.toString());
                if (e instanceof GuiSlider s) s.setAction(v.toString());
            }

            case "right_click_action", "rightClickAction", "right_click" -> {
                if (e instanceof GuiButton b) {
                    b.setRightClickAction(v == null ? null : v.toString());
                }
            }

            case "bind_scroll" -> {
                if (e instanceof GuiScrollBar sb) {
                    String s = v.toString().trim();
                    if (s.startsWith("@")) s = s.substring(1).trim();
                    sb.setBind(s);
                }
            }

            case "target" -> {
                if (e instanceof GuiScrollBar sb) sb.setTarget(v.toString());
            }

            case "tooltip" -> e.setTooltip(v == null ? null : v.toString());
        }
    }

    private static boolean parseBool(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.intValue() != 0;
        return "true".equalsIgnoreCase(v.toString().trim()) || "1".equals(v.toString().trim());
    }

    private static Object parseValue(String raw) {

        raw = raw.trim();

        if (raw.startsWith("\"") && raw.endsWith("\"")) {
            return raw.substring(1, raw.length() - 1);
        }

        if ("true".equalsIgnoreCase(raw)) return true;
        if ("false".equalsIgnoreCase(raw)) return false;

        if ("0".equals(raw)) return 0;
        if ("1".equals(raw)) return 1;

        try {
            if (raw.contains(".")) return Float.parseFloat(raw);
            return Integer.parseInt(raw);
        } catch (Exception ignored) {}

        return raw;
    }

    private static void setW(GuiElement e, Object v) {
        if (v instanceof Number n) {
            float f = n.floatValue();
            if (f > 0 && f <= 1) e.setWidthPercent(f);
            else e.setWidth((int) f);
        }
    }

    private static void setH(GuiElement e, Object v) {
        if (v instanceof Number n) {
            float f = n.floatValue();
            if (f > 0 && f <= 1) e.setHeightPercent(f);
            else e.setHeight((int) f);
        }
    }

    private static String stripQuotes(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}