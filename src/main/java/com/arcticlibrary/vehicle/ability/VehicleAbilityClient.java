//Human Made, AI Edited (0 created, 3 deleted, 2 modified)
package com.arcticlibrary.vehicle.ability;

import com.arcticlibrary.utils.ColorUtils;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Pair;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Client-side ability bar rendering and number-key input. */
public final class VehicleAbilityClient {
    private static final Character[] ABILITY_KEYBINDINGS = new Character[]{'1','2','3','4','5','6','7','8','9','0','-','=','[',']','\\'};
    private static final Pair<Character, Integer>[] KEYBINDING_MAPPINGS = new Pair[] {
        new Pair<>('1', GLFW.GLFW_KEY_1),
            new Pair<>('2', GLFW.GLFW_KEY_2),
            new Pair<>('3', GLFW.GLFW_KEY_3),
            new Pair<>('4', GLFW.GLFW_KEY_4),
            new Pair<>('5', GLFW.GLFW_KEY_5),
            new Pair<>('6', GLFW.GLFW_KEY_6),
            new Pair<>('7', GLFW.GLFW_KEY_7),
            new Pair<>('8', GLFW.GLFW_KEY_8),
            new Pair<>('9', GLFW.GLFW_KEY_9),
            new Pair<>('0', GLFW.GLFW_KEY_0),
            new Pair<>('-', GLFW.GLFW_KEY_MINUS),
            new Pair<>('=', GLFW.GLFW_KEY_EQUAL),
            new Pair<>('[', GLFW.GLFW_KEY_LEFT_BRACKET),
            new Pair<>(']', GLFW.GLFW_KEY_RIGHT_BRACKET),
            new Pair<>('\\', GLFW.GLFW_KEY_BACKSLASH)
    };
    private static final int MIN_ABILITY_COUNT = 0;

    private static int selectedSlot;
    private static int selectedForDuration;
    /** The ability each held key was pressed for, as the slots can change while it's held. */
    private static final Map<Integer, VehicleAbility> heldKeys = new HashMap<>();

    private VehicleAbilityClient() {}
    public static List<VehicleAbility> getAbilities(AbilityVehicle abilityVehicle) {
        EntityAbilityInstance instance = abilityVehicle.getAbilityInstance();
        return instance.getVehicleAbilities();
    }

    /** The abilities in the bar. The number keys have to use this list too, else they don't match the slots. */
    private static List<VehicleAbility> getVisibleAbilities(AbilityVehicle abilityVehicle, PlayerEntity player) {
        return getAbilities(abilityVehicle)
                .stream()
                .filter(e->e.canSee((Entity) abilityVehicle, player))
                .toList();
    }

    private static int wrapAroundSlot(int selectedSlot) {
        int maxAbilityIndex = ABILITY_KEYBINDINGS.length - 1;
        if (selectedSlot < 0) selectedSlot = maxAbilityIndex; else if (selectedSlot > maxAbilityIndex) selectedSlot = 0;
        return selectedSlot;
    }

    public static AbilityVehicle getCurrentVehicle(MinecraftClient client) {
        if (client.player == null) return null;
        Entity vehicle = client.player.getVehicle();
        if (vehicle == null || vehicle.getControllingPassenger() == null || !vehicle.getControllingPassenger().getUuid().equals(client.player.getUuid())) return null;
        if (!(vehicle instanceof AbilityVehicle abilityVehicle)) return null;
        List<VehicleAbility> abilities = getAbilities(abilityVehicle);
        if (abilities.isEmpty()) return null;
        return abilityVehicle;
    }

    public static boolean handleKey(int key, int action) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null) return false;

        AbilityVehicle vehicle = getCurrentVehicle(client);
        if (vehicle == null) {
            releaseAll();
            return false;
        }

        selectedSlot = wrapAroundSlot(selectedSlot);
        Pair<Character, Integer> selectedKeyMapping = Arrays.stream(KEYBINDING_MAPPINGS)
                .filter(e->key==e.getRight())
                .findFirst()
                .orElse(null);
        if (selectedKeyMapping == null) return false;
        int slot = key - GLFW.GLFW_KEY_1;
        if (key < GLFW.GLFW_KEY_0 || key > GLFW.GLFW_KEY_9) {
            // Need to handle special cases.
            int index = List.of(ABILITY_KEYBINDINGS)
                    .indexOf(selectedKeyMapping.getLeft());
            if (index == -1) return false;
            slot = index;
        }


        if (action == GLFW.GLFW_RELEASE) {
            VehicleAbility released = heldKeys.remove(key);
            if (released != null && released.getActivation() == Activation.HOLD) send(client, released, false);
            return true;
        }

        List<VehicleAbility> abilities = getVisibleAbilities(vehicle, client.player);
        if (slot >= abilities.size()) return true;

        VehicleAbility ability = abilities.get(slot);
        if (action == GLFW.GLFW_PRESS) {
            selectedSlot = slot;
            selectedForDuration = 0;
            // Not skipped if the key is still in the map, as a release is missed when a screen opens in between.
            heldKeys.put(key, ability);
            if (vehicle.getAbilityInstance().canExecute(vehicle, client.player, ability)) {
                send(client, ability, true);
            }
            return true;
        }
        return action == GLFW.GLFW_REPEAT;
    }

    private static void send(MinecraftClient client, VehicleAbility ability, boolean pressed) {
        ClientPlayNetworking.send(new VehicleAbilityPacket(ability.getId(), pressed, !client.options.getPerspective().isFirstPerson()));
    }

    public static void releaseAll() {
        if (heldKeys.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        AbilityVehicle vehicle = getCurrentVehicle(client);
        if (vehicle != null) {
            for (VehicleAbility ability : heldKeys.values()) {
                if (ability.getActivation() == Activation.HOLD) {
                    send(client, ability, false);
                }
            }
        }
        heldKeys.clear();
    }

    public static void render(DrawContext context, MinecraftClient client) {
        var vehicle = (Entity & AbilityVehicle) getCurrentVehicle(client);
        if (vehicle == null) {
            releaseAll();
            return;
        }

        List<VehicleAbility> abilities = getVisibleAbilities(vehicle, client.player);
        if (abilities.isEmpty()) return;
        selectedSlot = Math.min(selectedSlot, abilities.size() - 1);

        int slotSize = 24;
        int gap = 2;
        int totalWidth = abilities.size() * slotSize + (abilities.size() - 1) * gap;
        int left = (client.getWindow().getScaledWidth() - totalWidth) / 2;
        int top = client.getWindow().getScaledHeight() - 27;

        for (int i = 0; i < abilities.size(); i++) {
            VehicleAbility vehicleAbility = abilities.get(i);
            if (!vehicleAbility.getActivation().isStayHighlighted()
                    && selectedForDuration >= vehicleAbility.getActivation().getHighlightDuration()) {
                selectedSlot = -1;
            }

            if (selectedSlot == i) selectedForDuration++;
            boolean isPossible = vehicle.canUse(client.player,vehicleAbility);

            // alphaLeft = 1 means non-selected colour;
            float alphaLeft = selectedSlot != i
                    ? 1f
                    : vehicleAbility.getActivation().isStayHighlighted()
                      ? 0f
                      : 1-Math.clamp((float) selectedForDuration / vehicleAbility.getActivation().getHighlightDuration(),0.0f,1.0f);

            int x = left + i * (slotSize + gap);

            int cooldownTicks = vehicleAbility.getCooldownTicks();
            double cooldownLeft = cooldownTicks <= 0
                    ? 0
                    : MathHelper.clamp((double) vehicle.getCooldownTimeLeft(vehicleAbility) / cooldownTicks, 0.0, 1.0);

            int backgroundColor = isPossible ? 0xFFFFA500 : 0xFFFF3333;
            int foregroundColor = isPossible ? 0xD0443320 : 0xB0200000;

            int background = ColorUtils.blendColors(backgroundColor, 0xB0202020, alphaLeft);
            int foreground = ColorUtils.blendColors(foregroundColor, 0xA0101010, alphaLeft);

            context.fill(x, top, x + slotSize, top + slotSize, background);
            context.fill(x + 1, top + 1, x + slotSize - 1, top + slotSize - 1, foreground);

            Identifier icon = vehicleAbility.getIcon(vehicle);
            context.drawTexture(icon, x + 4, top + 4, 0, 0, 16, 16, 16, 16);
            if (!isPossible) context.drawTexture(Identifier.of("textures/item/barrier.png"),x+4,top+4,0,0,16,16,16,16);
            if (cooldownLeft > 0) {
                int inner = slotSize - 2;
                int fillTop = top + 1 + MathHelper.floor(inner * (1.0f - (float) cooldownLeft));
                context.fill(x + 1, fillTop, x + slotSize - 1, top + slotSize - 1, 0x7FFFFFFF);
            }
            context.drawText(client.textRenderer, ABILITY_KEYBINDINGS[i].toString(),
                    x + 2, top + 1, 0xFFFFFFFF, true);
        }
    }
}
