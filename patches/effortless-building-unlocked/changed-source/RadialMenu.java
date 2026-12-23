/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.renderer.state.gui.GuiElementRenderState
 *  net.minecraft.client.resources.language.I18n
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Holder
 *  net.minecraft.locale.Language
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.chat.Style
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.world.entity.player.Player
 *  org.joml.Matrix3x2fc
 *  org.joml.Vector4f
 */
package nl.requios.effortlessbuilding.screen;

import java.util.ArrayList;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import nl.requios.effortlessbuilding.AllIcons;
import nl.requios.effortlessbuilding.buildmode.BuildModeEnum;
import nl.requios.effortlessbuilding.buildmode.BuildModes;
import nl.requios.effortlessbuilding.buildmode.BuildSettings;
import nl.requios.effortlessbuilding.buildmode.ModeOptions;
import nl.requios.effortlessbuilding.compat.ae2.AE2Integration;
import nl.requios.effortlessbuilding.mixin.GuiGraphicsAccessor;
import nl.requios.effortlessbuilding.network.BuildModeHintC2SPacket;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.screen.ClientConfigScreen;
import nl.requios.effortlessbuilding.screen.ModifiersScreen;
import nl.requios.effortlessbuilding.screen.RadialMenuGuiElement;
import nl.requios.effortlessbuilding.screen.ServerConfigScreen;
import nl.requios.effortlessbuilding.utilities.KeyBindings;
import org.joml.Matrix3x2fc;
import org.joml.Vector4f;

public class RadialMenu
extends Screen {
    public static final RadialMenu instance = new RadialMenu();
    private final Vector4f radialButtonColor = new Vector4f(0.0f, 0.0f, 0.0f, 0.5f);
    private final Vector4f sideButtonColor = new Vector4f(0.5f, 0.5f, 0.5f, 0.5f);
    private final Vector4f disabledSideButtonColor = new Vector4f(0.25f, 0.25f, 0.25f, 0.45f);
    private final Vector4f disabledHighlightColor = new Vector4f(0.35f, 0.35f, 0.35f, 0.55f);
    private final Vector4f highlightColor = new Vector4f(0.6f, 0.8f, 1.0f, 0.6f);
    private final Vector4f selectedColor = new Vector4f(0.0f, 0.5f, 1.0f, 0.5f);
    private final Vector4f highlightSelectedColor = new Vector4f(0.2f, 0.7f, 1.0f, 0.7f);
    private final int whiteTextColor = -1;
    private final int watermarkTextColor = -2004318072;
    private final int descriptionTextColor = -578254712;
    private final int optionTextColor = -286331137;
    private final double ringInnerEdge = 30.0;
    private final double ringOuterEdge = 65.0;
    private final double categoryLineWidth = 2.0;
    private final double textDistance = 75.0;
    private final double buttonDistance = 105.0;
    private final float fadeSpeed = 0.4f;
    private final int buildModeDescriptionHeight = 100;
    private final int actionDescriptionWidth = 200;
    public BuildModeEnum switchTo = null;
    public ModeOptions.ActionEnum doAction = null;
    public boolean performedActionUsingMouse;
    private float visibility;

    public RadialMenu() {
        super((Component)Component.translatable((String)"effortlessbuilding.screen.radial_menu"));
    }

    public boolean isVisible() {
        return Minecraft.getInstance().gui.screen() instanceof RadialMenu;
    }

    protected void init() {
        super.init();
        this.performedActionUsingMouse = false;
        this.visibility = 0.0f;
    }

    public void tick() {
        super.tick();
        if (!KeyBindings.isKeyDown(KeyBindings.openRadialMenu)) {
            this.onClose();
        }
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        BuildModeEnum currentBuildMode = BuildModes.CLIENT.getBuildMode();
        graphics.pose().pushMatrix();
        this.visibility += 0.4f * partialTicks;
        if (this.visibility > 1.0f) {
            this.visibility = 1.0f;
        }
        double scale = 0.8 + 0.2 * (double)this.visibility;
        int bgColor = (int)(this.visibility * 150.0f) << 24;
        graphics.fill(0, 0, this.width, this.height, bgColor);
        RadialMenuGuiElement element = new RadialMenuGuiElement((Matrix3x2fc)graphics.pose());
        double middleX = (double)this.width / 2.0;
        double middleY = (double)this.height / 2.0;
        int mouseXX = (int)(this.minecraft.mouseHandler.xpos() * (double)this.minecraft.getWindow().getGuiScaledWidth() / (double)this.minecraft.getWindow().getScreenWidth());
        int mouseYY = (int)(this.minecraft.mouseHandler.ypos() * (double)this.minecraft.getWindow().getGuiScaledHeight() / (double)this.minecraft.getWindow().getScreenHeight());
        double mouseXCenter = (double)mouseXX - middleX;
        double mouseYCenter = (double)mouseYY - middleY;
        double mouseRadians = Math.atan2(mouseYCenter, mouseXCenter);
        double quarterCircle = 1.5707963267948966;
        if (mouseRadians < -1.5707963267948966) {
            mouseRadians += Math.PI * 2;
        }
        double adjustedMouseRadians = mouseRadians;
        ArrayList<MenuRegion> modes = new ArrayList<MenuRegion>();
        ArrayList<MenuButton> buttons = new ArrayList<MenuButton>();
        for (BuildModeEnum mode : BuildModeEnum.values()) {
            modes.add(new MenuRegion(mode));
        }
        buttons.add(new MenuButton(ModeOptions.ActionEnum.OPEN_MODIFIER_SETTINGS, -157.0, -13.0, Direction.UP));
        buttons.add(new MenuButton(ModeOptions.ActionEnum.UNDO, -131.0, -13.0, Direction.UP));
        buttons.add(new MenuButton(ModeOptions.ActionEnum.REDO, -105.0, -13.0, Direction.UP));
        if (this.minecraft.player != null) {
            this.minecraft.player.permissions();
            if (true) {
                buttons.add(new MenuButton(ModeOptions.ActionEnum.OPEN_SERVER_CONFIG, -157.0, 13.0, Direction.DOWN));
            }
        }
        buttons.add(new MenuButton(ModeOptions.ActionEnum.OPEN_CLIENT_CONFIG, -131.0, 13.0, Direction.DOWN));
        MenuButton replaceBtn = new MenuButton(ModeOptions.ActionEnum.CYCLE_REPLACE_MODE, -105.0, 13.0, Direction.DOWN);
        ModeOptions.ActionEnum currentReplaceAction = BuildSettings.CLIENT.getReplaceModeActionEnum();
        replaceBtn.iconOverride = currentReplaceAction.icon;
        replaceBtn.name = I18n.get((String)"effortlessbuilding.action.replace_mode", (Object[])new Object[0]);
        replaceBtn.subtitle = I18n.get((String)currentReplaceAction.getNameKey(), (Object[])new Object[0]);
        replaceBtn.description = Language.getInstance().has(currentReplaceAction.getDescriptionKey()) ? I18n.get((String)currentReplaceAction.getDescriptionKey(), (Object[])new Object[0]) : "";
        buttons.add(replaceBtn);
        ModeOptions.OptionEnum[] options = currentBuildMode.options;
        for (int i = 0; i < options.length; ++i) {
            for (int j = 0; j < options[i].actions.length; ++j) {
                ModeOptions.ActionEnum action = options[i].actions[j];
                buttons.add(new MenuButton(action, 105.0 + (double)(j * 26), -13 + i * 39, Direction.DOWN));
            }
        }
        this.switchTo = null;
        this.doAction = null;
        this.drawRadialButtonBackgrounds(currentBuildMode, element, middleX, middleY, mouseXCenter, mouseYCenter, mouseRadians, 1.5707963267948966, modes, scale);
        this.drawSideButtonBackgrounds(element, middleX, middleY, mouseXCenter, mouseYCenter, buttons, scale);
        ((GuiGraphicsAccessor)graphics).effortlessbuilding$getGuiRenderState().addGuiElement((GuiElementRenderState)element);
        this.drawIcons(graphics, middleX, middleY, modes, buttons, scale);
        this.drawTexts(graphics, currentBuildMode, middleX, middleY, modes, buttons, options, mouseXX, mouseYY, scale);
        graphics.pose().popMatrix();
    }

    private void drawRadialButtonBackgrounds(BuildModeEnum currentBuildMode, RadialMenuGuiElement element, double middleX, double middleY, double mouseXCenter, double mouseYCenter, double mouseRadians, double quarterCircle, ArrayList<MenuRegion> modes, double scale) {
        if (!modes.isEmpty()) {
            int totalModes = Math.max(3, modes.size());
            double fragment = 0.015707963267948967;
            double fragment2 = 0.007853981633974483;
            double radiansPerObject = Math.PI * 2 / (double)totalModes;
            double innerEdge = 30.0 * scale;
            double outerEdge = 65.0 * scale;
            for (int i = 0; i < modes.size(); ++i) {
                MenuRegion menuRegion = modes.get(i);
                double beginRadians = (double)i * radiansPerObject - quarterCircle;
                double endRadians = (double)(i + 1) * radiansPerObject - quarterCircle;
                menuRegion.x1 = Math.cos(beginRadians);
                menuRegion.x2 = Math.cos(endRadians);
                menuRegion.y1 = Math.sin(beginRadians);
                menuRegion.y2 = Math.sin(endRadians);
                double x1m1 = Math.cos(beginRadians + 0.015707963267948967) * innerEdge;
                double x2m1 = Math.cos(endRadians - 0.015707963267948967) * innerEdge;
                double y1m1 = Math.sin(beginRadians + 0.015707963267948967) * innerEdge;
                double y2m1 = Math.sin(endRadians - 0.015707963267948967) * innerEdge;
                double x1m2 = Math.cos(beginRadians + 0.007853981633974483) * outerEdge;
                double x2m2 = Math.cos(endRadians - 0.007853981633974483) * outerEdge;
                double y1m2 = Math.sin(beginRadians + 0.007853981633974483) * outerEdge;
                double y2m2 = Math.sin(endRadians - 0.007853981633974483) * outerEdge;
                boolean isSelected = currentBuildMode.ordinal() == i;
                boolean isMouseInQuad = this.inTriangle(x1m1, y1m1, x2m2, y2m2, x2m1, y2m1, mouseXCenter, mouseYCenter) || this.inTriangle(x1m1, y1m1, x1m2, y1m2, x2m2, y2m2, mouseXCenter, mouseYCenter);
                boolean isHighlighted = beginRadians <= mouseRadians && mouseRadians <= endRadians && isMouseInQuad;
                Vector4f color = this.radialButtonColor;
                if (isSelected) {
                    color = this.selectedColor;
                }
                if (isHighlighted) {
                    color = this.highlightColor;
                }
                if (isSelected && isHighlighted) {
                    color = this.highlightSelectedColor;
                }
                if (isHighlighted) {
                    menuRegion.highlighted = true;
                    this.switchTo = menuRegion.mode;
                }
                element.addQuad((float)(middleX + x1m1), (float)(middleY + y1m1), (float)(middleX + x2m1), (float)(middleY + y2m1), (float)(middleX + x2m2), (float)(middleY + y2m2), (float)(middleX + x1m2), (float)(middleY + y1m2), color.x(), color.y(), color.z(), color.w());
                Vector4f catColor = menuRegion.mode.category.color;
                double categoryLineOuterEdge = 32.0 * scale;
                double x1m3 = Math.cos(beginRadians + 0.015707963267948967) * categoryLineOuterEdge;
                double x2m3 = Math.cos(endRadians - 0.015707963267948967) * categoryLineOuterEdge;
                double y1m3 = Math.sin(beginRadians + 0.015707963267948967) * categoryLineOuterEdge;
                double y2m3 = Math.sin(endRadians - 0.015707963267948967) * categoryLineOuterEdge;
                element.addQuad((float)(middleX + x1m1), (float)(middleY + y1m1), (float)(middleX + x2m1), (float)(middleY + y2m1), (float)(middleX + x2m3), (float)(middleY + y2m3), (float)(middleX + x1m3), (float)(middleY + y1m3), catColor.x(), catColor.y(), catColor.z(), catColor.w());
            }
        }
    }

    private void drawSideButtonBackgrounds(RadialMenuGuiElement element, double middleX, double middleY, double mouseXCenter, double mouseYCenter, ArrayList<MenuButton> buttons, double scale) {
        for (MenuButton btn : buttons) {
            double bx1 = btn.x1 * scale;
            double bx2 = btn.x2 * scale;
            double by1 = btn.y1 * scale;
            double by2 = btn.y2 * scale;
            boolean isHighlighted = bx1 <= mouseXCenter && bx2 >= mouseXCenter && by1 <= mouseYCenter && by2 >= mouseYCenter;
            boolean isSelected = btn.enabled && (btn.action == ModeOptions.getBuildSpeed() || btn.action == ModeOptions.getFill() || btn.action == ModeOptions.getCubeFill() || btn.action == ModeOptions.getRaisedEdge() || btn.action == ModeOptions.getLineThickness() || btn.action == ModeOptions.getCircleStart() || btn.action == ModeOptions.ActionEnum.CYCLE_REPLACE_MODE && BuildSettings.CLIENT.getReplaceMode() != BuildSettings.ReplaceMode.ONLY_AIR);
            Vector4f color = this.sideButtonColor;
            if (isSelected) {
                color = this.selectedColor;
            }
            if (isHighlighted) {
                color = this.highlightColor;
            }
            if (isSelected && isHighlighted) {
                color = this.highlightSelectedColor;
            }
            if (isHighlighted) {
                btn.highlighted = true;
                this.doAction = btn.action;
            }
            element.addQuad((float)(middleX + bx1), (float)(middleY + by1), (float)(middleX + bx1), (float)(middleY + by2), (float)(middleX + bx2), (float)(middleY + by2), (float)(middleX + bx2), (float)(middleY + by1), color.x(), color.y(), color.z(), color.w());
        }
    }

    private void drawIcons(GuiGraphicsExtractor graphics, double middleX, double middleY, ArrayList<MenuRegion> modes, ArrayList<MenuButton> buttons, double scale) {
        double y;
        double x;
        for (MenuRegion menuRegion : modes) {
            x = (menuRegion.x1 + menuRegion.x2) * 0.5 * 49.25 * scale;
            y = (menuRegion.y1 + menuRegion.y2) * 0.5 * 49.25 * scale;
            menuRegion.mode.icon.render(graphics, (int)(middleX + x - 8.0), (int)(middleY + y - 8.0));
        }
        for (MenuButton button : buttons) {
            x = (button.x1 + button.x2) / 2.0 * scale;
            y = (button.y1 + button.y2) / 2.0 * scale;
            button.getIcon().render(graphics, (int)(middleX + x - 8.0), (int)(middleY + y - 8.0));
        }
    }

    private void drawTexts(GuiGraphicsExtractor graphics, BuildModeEnum currentBuildMode, double middleX, double middleY, ArrayList<MenuRegion> modes, ArrayList<MenuButton> buttons, ModeOptions.OptionEnum[] options, int mouseX, int mouseY, double scale) {
        String ae2Status;
        for (int i = 0; i < currentBuildMode.options.length; ++i) {
            ModeOptions.OptionEnum option = options[i];
            graphics.text(this.font, I18n.get((String)option.name, (Object[])new Object[0]), (int)(middleX + 105.0 * scale - 9.0), (int)middleY - 37 + i * 39, -286331137, true);
        }
        String credits = "Effortless Building";
        graphics.text(this.font, credits, this.width - this.font.width(credits) - 4, this.height - 10, -2004318072, true);
        if (this.minecraft.player != null && !(ae2Status = AE2Integration.getStatusString((Player)this.minecraft.player)).isEmpty()) {
            int ae2Color = ae2Status.contains("\u2713") ? -12264124 : -5592406;
            graphics.text(this.font, ae2Status, 4, this.height - 10, ae2Color, true);
        }
        for (MenuRegion menuRegion : modes) {
            if (!menuRegion.highlighted) continue;
            double x = (menuRegion.x1 + menuRegion.x2) * 0.5;
            double y = (menuRegion.y1 + menuRegion.y2) * 0.5;
            int fixed_x = (int)(x * 75.0 * scale);
            int n = (int)(y * 75.0 * scale);
            Objects.requireNonNull(this.font);
            int fixed_y = n - 9 / 2;
            String text = I18n.get((String)menuRegion.mode.getNameKey(), (Object[])new Object[0]);
            if (x <= -0.2) {
                fixed_x -= this.font.width(text);
            } else if (-0.2 <= x && x <= 0.2) {
                fixed_x -= this.font.width(text) / 2;
            }
            graphics.text(this.font, text, (int)middleX + fixed_x, (int)middleY + fixed_y, -1, true);
            graphics.text(this.font, text, (int)middleX + fixed_x, (int)middleY + fixed_y, -1, true);
            text = I18n.get((String)menuRegion.mode.getDescriptionKey(), (Object[])new Object[0]);
            graphics.text(this.font, text, (int)(middleX - (double)((float)this.font.width(text) / 2.0f)), (int)middleY + 100, -578254712, true);
        }
        for (MenuButton button : buttons) {
            if (!button.highlighted) continue;
            ArrayList<MutableComponent> tooltip = new ArrayList<MutableComponent>();
            tooltip.add(Component.literal((String)button.name).withStyle(ChatFormatting.AQUA));
            if (!button.subtitle.isEmpty()) {
                tooltip.add(Component.literal((String)button.subtitle).withStyle(ChatFormatting.WHITE));
            }
            if (!button.description.isEmpty()) {
                String[] paragraphs = button.description.split("\n");
                for (int pi = 0; pi < paragraphs.length; ++pi) {
                    String paragraph = paragraphs[pi];
                    if (paragraph.isEmpty()) {
                        tooltip.add(Component.empty());
                        continue;
                    }
                    for (FormattedText line : this.font.getSplitter().splitLines(paragraph, 200, Style.EMPTY)) {
                        tooltip.add(Component.literal((String)line.getString()).withStyle(ChatFormatting.GRAY));
                    }
                }
            }
            graphics.setComponentTooltipForNextFrame(this.font, tooltip, mouseX, mouseY);
        }
    }

    private boolean inTriangle(double x1, double y1, double x2, double y2, double x3, double y3, double x, double y) {
        double ab = (x1 - x) * (y2 - y) - (x2 - x) * (y1 - y);
        double bc = (x2 - x) * (y3 - y) - (x3 - x) * (y2 - y);
        double ca = (x3 - x) * (y1 - y) - (x1 - x) * (y3 - y);
        return this.sign(ab) == this.sign(bc) && this.sign(bc) == this.sign(ca);
    }

    private int sign(double n) {
        return n > 0.0 ? 1 : -1;
    }

    private double getBlitOffset() {
        return 0.0;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean flag) {
        this.performAction(true);
        return super.mouseClicked(event, flag);
    }

    public void onClose() {
        super.onClose();
        if (!this.performedActionUsingMouse) {
            this.performAction(false);
        }
    }

    /*
     * Enabled aggressive block sorting
     */
    private void performAction(boolean fromMouseClick) {
        ModeOptions.ActionEnum action;
        if (this.switchTo != null) {
            RadialMenu.playRadialMenuSound();
            BuildModes.CLIENT.setBuildMode(this.switchTo);
            if (this.switchTo != BuildModeEnum.DISABLED) {
                PacketHandler.sendToServer(new BuildModeHintC2SPacket());
            }
            if (this.minecraft.player != null) {
                this.minecraft.player.sendOverlayMessage((Component)Component.translatable((String)this.switchTo.getNameKey()));
            }
            if (fromMouseClick) {
                this.performedActionUsingMouse = true;
            }
        }
        if ((action = this.doAction) == null) return;
        RadialMenu.playRadialMenuSound();
        if (action == ModeOptions.ActionEnum.OPEN_MODIFIER_SETTINGS) {
            this.performedActionUsingMouse = true;
            this.minecraft.setScreenAndShow((Screen)new ModifiersScreen());
            return;
        }
        if (action == ModeOptions.ActionEnum.OPEN_SERVER_CONFIG) {
            if (!this.minecraft.isLocalServer()) {
                if (this.minecraft.player == null) {
                    if (this.minecraft.player == null) return;
                    this.minecraft.player.sendOverlayMessage((Component)Component.translatable((String)"effortlessbuilding.message.not_operator"));
                    if (!fromMouseClick) return;
                    this.performedActionUsingMouse = true;
                    return;
                }
                this.minecraft.player.permissions();
            }
            this.performedActionUsingMouse = true;
            this.minecraft.setScreenAndShow((Screen)new ServerConfigScreen());
            return;
        }
        if (action == ModeOptions.ActionEnum.OPEN_CLIENT_CONFIG) {
            this.performedActionUsingMouse = true;
            this.minecraft.setScreenAndShow((Screen)new ClientConfigScreen());
            return;
        }
        ModeOptions.performAction((Player)this.minecraft.player, action);
        if (!fromMouseClick) return;
        this.performedActionUsingMouse = true;
    }

    public static void playRadialMenuSound() {
        float volume = 0.1f;
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)0.1f));
    }

    static class MenuRegion {
        public final BuildModeEnum mode;
        public double x1;
        public double x2;
        public double y1;
        public double y2;
        public boolean highlighted;

        public MenuRegion(BuildModeEnum mode) {
            this.mode = mode;
        }
    }

    private static class MenuButton {
        public final ModeOptions.ActionEnum action;
        public AllIcons iconOverride;
        public double x1;
        public double x2;
        public double y1;
        public double y2;
        public boolean highlighted;
        public boolean enabled = true;
        public String name;
        public String subtitle = "";
        public String description = "";
        public Direction textSide;

        public MenuButton(ModeOptions.ActionEnum action, double x, double y, Direction textSide) {
            this.name = I18n.get((String)action.getNameKey(), (Object[])new Object[0]);
            if (action == ModeOptions.ActionEnum.UNDO) {
                this.description = this.description + "[Ctrl+" + KeyBindings.undo.getTranslatedKeyMessage().getString() + "]";
            } else if (action == ModeOptions.ActionEnum.REDO) {
                this.description = this.description + "[Ctrl+" + KeyBindings.redo.getTranslatedKeyMessage().getString() + "]";
            } else if (action == ModeOptions.ActionEnum.OPEN_MODIFIER_SETTINGS) {
                this.description = this.description + "[" + KeyBindings.openModifiersScreen.getTranslatedKeyMessage().getString() + "]";
            }
            if (Language.getInstance().has(action.getDescriptionKey())) {
                this.description = I18n.get((String)action.getDescriptionKey(), (Object[])new Object[0]);
            }
            this.action = action;
            this.x1 = x - 10.0;
            this.x2 = x + 10.0;
            this.y1 = y - 10.0;
            this.y2 = y + 10.0;
            this.textSide = textSide;
        }

        public AllIcons getIcon() {
            return this.iconOverride != null ? this.iconOverride : this.action.icon;
        }
    }
}
