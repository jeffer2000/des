package com.example.desmembrar.client;

import java.util.*;
import net.minecraft.client.model.ModelPart;

public final class Limbs {
    private static final String[][] NAMES = {
        {"right_arm", "right_front_leg", "right_wing", "right_fin", "arms"},
        {"left_arm", "left_front_leg", "left_wing", "left_fin"},
        {"right_hind_leg", "right_leg"},
        {"left_hind_leg", "left_leg"},
        {"head"}
    };
    /** id de entidad -> bits de partes arrancadas */
    public static final Map<Integer, Integer> REMOVED = new HashMap<>();

    public static ModelPart find(ModelPart root, int slot) {
        for (String name : NAMES[slot])
            for (ModelPart p : root.traverse())
                if (p.hasChild(name)) return p.getChild(name);
        return null; // slimes, peces, etc.: solo sale sangre
    }
}
