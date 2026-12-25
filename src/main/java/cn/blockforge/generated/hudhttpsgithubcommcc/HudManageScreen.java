package cn.blockforge.generated.hudhttpsgithubcommcc;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import cn.blockforge.generated.hudhttpsgithubcommcc.HudSettings.Widget;
import static cn.blockforge.generated.hudhttpsgithubcommcc.HudOptionScreen.tr;

final class HudManageScreen extends Screen {
    private final Screen parent;
    private final boolean profiles;
    private int page;
    private String profileName = "";
    private Component status = Component.empty();

    HudManageScreen(Screen parent, boolean profiles) {
        super(tr(profiles ? "profiles" : "draw_order"));
        this.parent = parent; this.profiles = profiles;
    }
    @Override protected void init() {
        int w = Math.min(width - 12,300), x = (width - w) / 2;
        int capacity = Math.max(1,(height - (profiles ? 98 : 75)) / 22);
        List<String> saves = List.of();
        if (profiles) {
            try { saves = HudProfiles.saved(); } catch (IOException e) { status = tr("profile_error"); }
            var field = new EditBox(font,x,28,w - 57,18,tr("profile_name"));
            field.setMaxLength(36);
            field.setHint(tr("profile_name"));
            field.setValue(profileName);
            addRenderableWidget(field);
            Button save = button(x + w - 54,27,54,tr("save_profile"),b -> {
                String name = profileName;
                if (!HudProfiles.exists(name)) profile(name,true);
                else confirm("overwrite_profile",() -> profile(name,true));
            });
            save.active = HudProfiles.valid(profileName);
            field.setResponder(name -> { profileName = name; save.active = HudProfiles.valid(name); });
        }
        var order = profiles ? List.<Widget>of() : HudOptions.paintOrder();
        int size = profiles ? 2 + saves.size() : order.size(), last = (size - 1) / capacity;
        page = Math.min(last,page);
        for (int i = page * capacity; i < size && i < (page + 1) * capacity; i++) {
            int row = i, y = (profiles ? 51 : 27) + (i % capacity) * 22;
            if (profiles) {
                if (i == 0) {
                    button(x,y,w,tr("classic_profile"),b -> confirm("confirm_classic",() -> {
                        HudProfiles.classic(); status = tr("loaded_profile");
                    }));
                    continue;
                }
                if (i == 1) {
                    button(x,y,w,tr("vanilla_profile"),b -> confirm("confirm_load_profile",() -> {
                        HudProfiles.vanilla(); status = tr("loaded_profile");
                    }));
                    continue;
                }
                String name = saves.get(i - 2);
                button(x,y,w - 57,Component.literal(name),b -> {
                    profileName = name;
                    rebuildWidgets();
                });
                button(x + w - 54,y,54,tr("load_profile"),b -> confirm("confirm_load_profile",() -> profile(name,false)));
            } else {
                button(x,y,w - 98,order.get(i).label(),b -> {}).active = false;
                button(x + w - 96,y,22,Component.literal("⇈"),b -> move(row,0)).active = i > 0;
                button(x + w - 72,y,22,Component.literal("↑"),b -> move(row,row - 1)).active = i > 0;
                button(x + w - 48,y,22,Component.literal("↓"),b -> move(row,row + 1)).active = i + 1 < size;
                button(x + w - 24,y,24,Component.literal("⇊"),b -> move(row,size - 1)).active = i + 1 < size;
            }
        }
        button(x,height - 26,22,Component.literal("‹"),b -> { page--; rebuildWidgets(); }).active = page > 0;
        button(x + w - 22,height - 26,22,Component.literal("›"),b -> { page++; rebuildWidgets(); }).active = page < last;
        button(x + 24,height - 26,w - 48,Component.translatable("gui.done"),b -> onClose());
    }
    private void move(int from,int to) {
        var order = new ArrayList<>(HudOptions.paintOrder());
        order.add(to,order.remove(from));
        for (int i = 0; i < order.size(); i++) HudOptions.priority(order.get(i)).set(i);
        HudSettings.spec().save();
        page = to / Math.max(1,(height - 75) / 22);
        rebuildWidgets();
    }
    private void confirm(String key, Runnable apply) {
        minecraft.setScreen(new ConfirmScreen(yes -> {
            minecraft.setScreen(this);
            if (yes) apply.run();
        },tr(key),Component.empty()));
    }
    private void profile(String name,boolean save) {
        try {
            if (save) HudProfiles.save(name); else HudProfiles.load(name);
            status = tr(save ? "saved_profile" : "loaded_profile");
        } catch (IOException | IllegalArgumentException e) { status = tr("profile_error"); }
        rebuildWidgets();
    }
    private Button button(int x,int y,int w,Component label,Button.OnPress action) {
        return addRenderableWidget(Button.builder(label,action).bounds(x,y,w,20).build());
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial) {
        renderBackground(g);
        g.drawCenteredString(font,title,width / 2,11,0xFFFFFF);
        g.drawCenteredString(font,profiles ? status : tr("order_hint"),width / 2,height - 39,0xDDDDDD);
        super.render(g,x,y,partial);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
