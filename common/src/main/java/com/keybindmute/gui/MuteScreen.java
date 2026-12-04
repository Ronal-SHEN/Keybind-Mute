package com.keybindmute.gui;

import com.keybindmute.KeyGroup;
import com.keybindmute.MuteConfig;
import com.keybindmute.Texts;
import com.keybindmute.MuteManager;
import com.keybindmute.compat.MalilibCompat;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Lists every mod that has keybinds, each with a one-click mute toggle. */
public class MuteScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_WIDTH = 320;
    private static final int TOGGLE_WIDTH = 80;
    private static final int LIST_TOP = 56;
    private static final int TOOLTIP_LINES = 16;

    private final Screen parent;
    private final List<AbstractWidget> rowWidgets = new ArrayList<>();
    private List<KeyGroup> groups = List.of();
    private String filter = "";
    private int page;

    public MuteScreen(Screen parent) {
        super(Texts.tr("keybindmute.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        groups = MuteManager.apply();

        addRenderableWidget(centered(this.title, 8, 12));

        EditBox search = new EditBox(this.font, this.width / 2 - 100, 28, 200, 18,
                Texts.tr("keybindmute.search"));
        search.setHint(Texts.tr("keybindmute.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(filter);
        search.setResponder(text -> {
            filter = text;
            page = 0;
            refreshRows();
        });
        addRenderableWidget(search);

        int y = this.height - 26;
        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Texts.tr("keybindmute.unmute_all"), b -> {
            MuteManager.unmuteAll();
            refreshRows();
        }).bounds(cx - 155, y, 100, 20).build());
        addRenderableWidget(Button.builder(placementLabel(), b -> {
            MuteConfig cfg = MuteConfig.get();
            cfg.buttonPlacement = cfg.buttonPlacement.next();
            cfg.save();
            b.setMessage(placementLabel());
        }).bounds(cx - 50, y, 100, 20).tooltip(Tooltip.create(Texts.tr("keybindmute.placement.tooltip"))).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(cx + 55, y, 100, 20).build());

        refreshRows();
    }

    private static Component placementLabel() {
        return Texts.tr("keybindmute.placement", Texts.tr(MuteConfig.get().buttonPlacement.translationKey()));
    }

    private int rowsPerPage() {
        return Math.max(1, (this.height - LIST_TOP - 56) / ROW_HEIGHT);
    }

    private List<KeyGroup> visibleGroups() {
        if (filter.isBlank()) {
            return groups;
        }
        String f = filter.toLowerCase(Locale.ROOT).trim();
        List<KeyGroup> out = new ArrayList<>();
        for (KeyGroup g : groups) {
            if (g.name().toLowerCase(Locale.ROOT).contains(f) || g.id().toLowerCase(Locale.ROOT).contains(f)) {
                out.add(g);
            }
        }
        return out;
    }

    private void refreshRows() {
        groups = MuteManager.groups();
        rowWidgets.forEach(this::removeWidget);
        rowWidgets.clear();

        List<KeyGroup> visible = visibleGroups();
        Map<InputConstants.Key, List<String>> owners = MuteManager.activeKeyOwners(groups);
        int perPage = rowsPerPage();
        int pages = Math.max(1, (visible.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int x0 = this.width / 2 - ROW_WIDTH / 2;
        int infoX = x0 + 150;
        int infoWidth = ROW_WIDTH - TOGGLE_WIDTH - 150 - 4;
        int from = page * perPage;
        for (int i = from; i < Math.min(visible.size(), from + perPage); i++) {
            KeyGroup group = visible.get(i);
            int y = LIST_TOP + (i - from) * ROW_HEIGHT;
            boolean muted = MuteManager.isGroupMuted(group.id());
            Tooltip tooltip = Tooltip.create(tooltipFor(group, owners, muted));

            StringWidget name = new StringWidget(x0, y, 146, 20,
                    Component.literal(group.name()).withStyle(muted ? ChatFormatting.GRAY : ChatFormatting.WHITE), this.font)
                    .setMaxWidth(146);
            name.setTooltip(tooltip);
            addRow(name);

            StringWidget info = new StringWidget(infoX, y, infoWidth, 20, infoFor(group, owners), this.font)
                    .setMaxWidth(infoWidth);
            info.setTooltip(tooltip);
            addRow(info);

            Component state = muted
                    ? Texts.tr("keybindmute.state.muted").withStyle(ChatFormatting.RED)
                    : Texts.tr("keybindmute.state.active").withStyle(ChatFormatting.GREEN);
            addRow(Button.builder(state, b -> {
                MuteManager.setGroupMuted(group.id(), !MuteManager.isGroupMuted(group.id()));
                refreshRows();
            }).bounds(x0 + ROW_WIDTH - TOGGLE_WIDTH, y, TOGGLE_WIDTH, 20).tooltip(tooltip).build());
        }

        if (visible.isEmpty()) {
            addRow(centered(Texts.tr("keybindmute.empty").withStyle(ChatFormatting.GRAY), LIST_TOP, 20));
        }

        if (pages > 1) {
            int y = this.height - 50;
            int cx = this.width / 2;
            Button prev = Button.builder(Component.literal("<"), b -> {
                page--;
                refreshRows();
            }).bounds(cx - 60, y, 20, 20).build();
            prev.active = page > 0;
            Button next = Button.builder(Component.literal(">"), b -> {
                page++;
                refreshRows();
            }).bounds(cx + 40, y, 20, 20).build();
            next.active = page < pages - 1;
            addRow(prev);
            addRow(centered(Texts.tr("keybindmute.page", page + 1, pages), y, 20));
            addRow(next);
        }
    }

    /** StringWidget draws left-aligned, so center it by sizing it to the text. */
    private StringWidget centered(Component text, int y, int height) {
        int w = this.font.width(text);
        return new StringWidget(this.width / 2 - w / 2, y, w, height, text, this.font);
    }

    private void addRow(AbstractWidget widget) {
        rowWidgets.add(addRenderableWidget(widget));
    }

    private static Component infoFor(KeyGroup group, Map<InputConstants.Key, List<String>> owners) {
        MutableComponent info = Component.empty();
        if (!group.keys().isEmpty()) {
            info.append(Texts.tr("keybindmute.row.keys", group.keys().size()).withStyle(ChatFormatting.GRAY));
            int conflicts = 0;
            for (KeyMapping mapping : group.keys()) {
                if (!otherOwners(group, mapping, owners).isEmpty()) {
                    conflicts++;
                }
            }
            if (conflicts > 0) {
                info.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
                info.append(Texts.tr("keybindmute.row.conflicts", conflicts).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (!group.hotkeys().isEmpty()) {
            if (!group.keys().isEmpty()) {
                info.append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY));
            }
            info.append(Texts.tr("keybindmute.row.malilib", group.hotkeys().size()).withStyle(ChatFormatting.GRAY));
        }
        return info;
    }

    /** Names of other groups whose active keybinds use the same key as {@code mapping}. */
    private static Set<String> otherOwners(KeyGroup group, KeyMapping mapping, Map<InputConstants.Key, List<String>> owners) {
        InputConstants.Key key = MuteManager.realKey(mapping);
        Set<String> others = new LinkedHashSet<>();
        if (key.equals(InputConstants.UNKNOWN)) {
            return others;
        }
        for (String id : owners.getOrDefault(key, List.of())) {
            if (!id.equals(group.id())) {
                others.add(id);
            }
        }
        return others;
    }

    private Component tooltipFor(KeyGroup group, Map<InputConstants.Key, List<String>> owners, boolean muted) {
        MutableComponent text = Texts.tr(muted ? "keybindmute.tooltip.click_unmute" : "keybindmute.tooltip.click_mute")
                .withStyle(ChatFormatting.AQUA);
        int shown = 0;
        int total = group.size();
        for (KeyMapping mapping : group.keys()) {
            if (shown == TOOLTIP_LINES) {
                break;
            }
            Component line = Component.translatable(mapping.getName()).append(": ")
                    .append(MuteManager.realKey(mapping).getDisplayName());
            Set<String> others = otherOwners(group, mapping, owners);
            if (!others.isEmpty()) {
                line = Texts.tr("keybindmute.tooltip.conflict", line, String.join(", ", namesOf(others)))
                        .withStyle(ChatFormatting.YELLOW);
            }
            text.append("\n").append(line);
            shown++;
        }
        for (MalilibCompat.Hotkey hotkey : group.hotkeys()) {
            if (shown == TOOLTIP_LINES) {
                break;
            }
            text.append("\n").append(Component.literal(hotkey.name() + ": " + hotkey.keys()));
            shown++;
        }
        if (total > shown) {
            text.append("\n").append(Texts.tr("keybindmute.tooltip.more", total - shown)
                    .withStyle(ChatFormatting.GRAY));
        }
        return text;
    }

    private List<String> namesOf(Set<String> ids) {
        List<String> names = new ArrayList<>();
        for (String id : ids) {
            String name = id;
            for (KeyGroup g : groups) {
                if (g.id().equals(id)) {
                    name = g.name();
                    break;
                }
            }
            names.add(name);
        }
        return names;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int perPage = rowsPerPage();
        int pages = Math.max(1, (visibleGroups().size() + perPage - 1) / perPage);
        int target = Math.max(0, Math.min(pages - 1, page - (int) Math.signum(scrollY)));
        if (target != page) {
            page = target;
            refreshRows();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        Screens.open(parent);
    }
}
